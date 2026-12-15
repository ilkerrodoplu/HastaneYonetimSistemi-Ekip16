package com.yazilimmimarisi.hastaneyonetimsistemi.security;

import com.yazilimmimarisi.hastaneyonetimsistemi.util.Maskeleme;
import lombok.extern.slf4j.Slf4j;
import jakarta.servlet.http.HttpServletRequest;
import lombok.Value;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.authentication.event.AuthenticationFailureBadCredentialsEvent;
import org.springframework.security.authentication.event.AuthenticationSuccessEvent;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Deneme sınırı: aynı anahtara 5 sayımdan sonra 15 dakika kilit. Anahtar, girişte e-postadır; doğrulama kodu
 * isteğinde {@link #KOD} + e-posta, kayıtta {@link #KAYIT} + IP. Ayrıca tek IP'den yapılan toplu başarısız
 * giriş / şifre sıfırlama denemeleri {@value #IP_SINIR} sınırıyla kısıtlanır (password spraying koruması).
 * <p>
 * Bellek üst sınırı {@value #EN_FAZLA_KAYIT} ile sabitlenmiştir ve temizlik sıklığı kısıtlıdır: rastgele
 * anahtar yağmuruyla bellek tükenmesi veya O(N) CPU yükü oluşturulamaz.
 */
@Slf4j
@Component
public class GirisKorumasi {

    public static final String KOD = "kod:";
    public static final String KAYIT = "kayit:";
    public static final String IP_GIRIS = "ip:giris:";
    public static final String IP_SIFRE = "ip:sifre:";

    static final int SINIR = 5;
    static final int IP_SINIR = 30;
    static final Duration SURE = Duration.ofMinutes(15);
    private static final int ANAHTAR_EN_FAZLA = 200;
    static final int EN_FAZLA_KAYIT = 10_000;
    private static final long TEMIZLIK_ARALIGI_MS = 30_000L;

    @Value
    private static class Sayac {
        int adet;
        Instant son;

        boolean gecerli() {
            return Instant.now().isBefore(son.plus(SURE));
        }
    }

    private final ConcurrentHashMap<String, Sayac> sayaclar = new ConcurrentHashMap<>();
    private final AtomicLong sonTemizlikMs = new AtomicLong(0);

    public boolean kilitli(String anahtar) {
        return kilitli(anahtar, SINIR);
    }

    public boolean ipKilitli(String anahtar) {
        return kilitli(anahtar, IP_SINIR);
    }

    private boolean kilitli(String anahtar, int sinir) {
        Sayac s = sayaclar.get(duzelt(anahtar));
        return s != null && s.gecerli() && s.getAdet() >= sinir;
    }

    /** Bir deneme sayar (varsayılan sınır: 5). Kilitliyken sayılan deneme kilidi uzatmaz. */
    public void say(String anahtar) {
        say(anahtar, SINIR);
    }

    /** IP bazlı toplu deneme sayar (sınır: 30). */
    public void ipSay(String anahtar) {
        say(anahtar, IP_SINIR);
    }

    private void say(String anahtar, int sinir) {
        String a = duzelt(anahtar);
        if (a.length() > ANAHTAR_EN_FAZLA) {
            return;
        }
        if (sayaclar.size() >= EN_FAZLA_KAYIT && !sayaclar.containsKey(a)) {
            yerAc();
        }
        sayaclar.compute(a, (x, eski) -> {
            if (eski == null || !eski.gecerli()) {
                return new Sayac(1, Instant.now());
            }
            return eski.getAdet() >= sinir ? eski : new Sayac(eski.getAdet() + 1, Instant.now());
        });
    }

    public void sifirla(String anahtar) {
        sayaclar.remove(duzelt(anahtar));
    }

    /** Testler ve izleme için mevcut kayıt sayısı. */
    public int kayitSayisi() {
        return sayaclar.size();
    }

    @Scheduled(fixedDelayString = "PT5M")
    public void suresiDolanlariTemizle() {
        sayaclar.values().removeIf(s -> !s.gecerli());
    }

    /**
     * Harita üst sınıra ulaştığında önce (en fazla 30 sn'de bir) süresi dolanları siler.
     * Hâlâ doluysa (aktif rastgele anahtar saldırısı) en düşük sayaçlı ve en eski kayıtları atarak
     * hem belleği sabit tutar hem de gerçek kilitleri korur.
     */
    private void yerAc() {
        long simdi = System.currentTimeMillis();
        long onceki = sonTemizlikMs.get();
        if (simdi - onceki >= TEMIZLIK_ARALIGI_MS && sonTemizlikMs.compareAndSet(onceki, simdi)) {
            sayaclar.values().removeIf(s -> !s.gecerli());
        }
        if (sayaclar.size() < EN_FAZLA_KAYIT) {
            return;
        }
        int silinecek = Math.max(1, EN_FAZLA_KAYIT / 10);
        sayaclar.entrySet().stream()
                .sorted(Comparator.comparingInt((Map.Entry<String, Sayac> e) -> e.getValue().getAdet())
                        .thenComparing(e -> e.getValue().getSon()))
                .limit(silinecek)
                .map(Map.Entry::getKey)
                .toList()
                .forEach(sayaclar::remove);
    }

    @EventListener
    void yanlisSifre(AuthenticationFailureBadCredentialsEvent olay) {
        String eposta = olay.getAuthentication().getName();
        say(eposta);
        String ip = mevcutIstekIp();
        log.warn("Başarısız giriş: {} (IP {}){}", Maskeleme.eposta(eposta), ip,
                kilitli(eposta) ? ", hesap 15 dakika kilitli" : "");
        if (ip != null) {
            ipSay(IP_GIRIS + ip);
        }
    }

    @EventListener
    void dogruSifre(AuthenticationSuccessEvent olay) {
        sifirla(olay.getAuthentication().getName());
    }

    private static String mevcutIstekIp() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attrs) {
            HttpServletRequest req = attrs.getRequest();
            return req.getRemoteAddr();
        }
        return null;
    }

    /** Hesap aramasıyla aynı kırpma (trim): farklı olsaydı aynı hesaba değişik yazımla sınırsız denenirdi. */
    private static String duzelt(String anahtar) {
        return anahtar == null ? "" : anahtar.trim().toLowerCase(Locale.ROOT);
    }
}
