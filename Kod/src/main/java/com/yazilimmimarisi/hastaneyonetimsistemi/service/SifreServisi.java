package com.yazilimmimarisi.hastaneyonetimsistemi.service;

import com.yazilimmimarisi.hastaneyonetimsistemi.entity.Kullanici;
import com.yazilimmimarisi.hastaneyonetimsistemi.enums.GonderimDurumu;
import com.yazilimmimarisi.hastaneyonetimsistemi.repository.KullaniciRepository;
import com.yazilimmimarisi.hastaneyonetimsistemi.security.GirisKorumasi;
import com.yazilimmimarisi.hastaneyonetimsistemi.security.OturumYoneticisi;
import com.yazilimmimarisi.hastaneyonetimsistemi.util.SifreKurallari;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Geçici şifre, doğrulama kodu ve şifre değiştirme. Şifreler yalnızca BCrypt hash olarak saklanır;
 * düz şifre yalnızca e-postada bulunur, bildirim tablosuna ve işlem kaydına yazılmaz.
 */
@Slf4j
@Service
@Transactional
public class SifreServisi {

    static final int GECICI_SIFRE_SAAT = 12;
    static final int KOD_DAKIKA = 15;
    static final int KOD_DENEME = 5;
    static final String GENEL_HATA = "E-posta veya şifre hatalı.";

    private final KullaniciRepository kullaniciRepository;
    private final PasswordEncoder passwordEncoder;
    private final EpostaIletici epostaIletici;
    private final GirisKorumasi korumasi;
    private final OturumYoneticisi oturumYoneticisi;
    private final IslemKaydiServisi islemKaydiServisi;
    /** Olmayan hesaplarda da aynı BCrypt süresini harcamak için açılışta bir kez üretilen sahte özet. */
    private final String sahteHash;

    public SifreServisi(KullaniciRepository kullaniciRepository, PasswordEncoder passwordEncoder,
                        EpostaIletici epostaIletici, GirisKorumasi korumasi,
                        OturumYoneticisi oturumYoneticisi, IslemKaydiServisi islemKaydiServisi) {
        this.kullaniciRepository = kullaniciRepository;
        this.passwordEncoder = passwordEncoder;
        this.epostaIletici = epostaIletici;
        this.korumasi = korumasi;
        this.oturumYoneticisi = oturumYoneticisi;
        this.islemKaydiServisi = islemKaydiServisi;
        this.sahteHash = passwordEncoder.encode("Sahte.Sifre1!");
    }

    /**
     * Sistem Zamanı: şifresiz aktif hesaplara geçici şifre gönderir. Veritabanından eklenen hesaplar,
     * Personel / Admin'in açtığı hesaplar ve şifresi elle boşaltılanlar böyle etkinleşir.
     */
    @Scheduled(initialDelayString = "PT10S", fixedDelayString = "PT1M")
    public void sifresizHesaplaraGeciciSifreGonder() {
        kullaniciRepository.findBySifreHashIsNullAndAktifTrue().forEach(this::geciciSifreVer);
    }

    /** Rastgele geçici şifre üretir, hash'ini saklar ve e-postayla gönderir. 12 saat geçerlidir. */
    public void geciciSifreVer(Kullanici kullanici) {
        String sifre = SifreKurallari.geciciSifreUret();
        kullanici.setSifreHash(passwordEncoder.encode(sifre));
        kullanici.setSifreGeciciMi(true);
        kullanici.setGeciciSifreBitis(LocalDateTime.now().plusHours(GECICI_SIFRE_SAAT));
        kullaniciRepository.save(kullanici);

        Integer id = kullanici.getId();
        String hash = kullanici.getSifreHash();
        epostaIletici.commitSonrasiGonder(kullanici.getEposta(), "Hastane randevu sistemi: geçici şifreniz",
                "Sayın " + kullanici.getAd() + " " + kullanici.getSoyad() + ",\n\n"
                        + "Hesabınız için geçici şifre: " + sifre + "\n\n"
                        + "Bu şifre " + GECICI_SIFRE_SAAT + " saat geçerlidir. Giriş ekranında e-postanız ve bu şifreyle\n"
                        + "giriş yapın; sistem sizden yeni bir şifre belirlemenizi isteyecek.\n\n"
                        + "Bu e-posta otomatik gönderilmiştir.",
                durum -> {
                    if (durum == GonderimDurumu.HATA) {
                        // Kimsenin bilmediği şifre hesabı 12 saat kilitlemesin: şifresiz kalsın, iş yeniden denesin.
                        kullaniciRepository.geciciSifreyiGeriAl(id, hash);
                        log.warn("Geçici şifre e-postası gönderilemedi (kullanıcı id {}); sonraki turda yeniden denenecek.", id);
                    }
                });
    }

    /** Geçici şifreli hesabın süresi doldu mu (giriş ekranındaki "süresi doldu" mesajı için). */
    @Transactional(readOnly = true)
    public boolean geciciSifreSuresiDoldu(String eposta) {
        return kullaniciRepository.findByEpostaIgnoreCase(temiz(eposta))
                .filter(Kullanici::isSifreGeciciMi)
                .map(k -> doldu(k.getGeciciSifreBitis()))
                .orElse(false);
    }

    /**
     * "Şifremi unuttum": hesap aktif ve etkinleşmişse (kendi şifresi var, geçici değil) 6 haneli kod gönderir.
     * Kod 15 dakika geçerlidir, hash olarak saklanır. Hesap yoksa da hiçbir şey belli edilmez: ekran her
     * durumda aynı mesajı gösterir. Aynı hesaba art arda 5 koddan sonra 15 dakika yeni kod gitmez: e-posta
     * yağmuru ve her yeni kodla gelen yeni tahmin hakları sınırlanır.
     */
    public void dogrulamaKoduGonder(String eposta) {
        Kullanici hedef = kullaniciRepository.findByEpostaIgnoreCase(temiz(eposta))
                .filter(Kullanici::isAktif)
                .filter(k -> k.getSifreHash() != null && !k.isSifreGeciciMi())
                .filter(k -> !korumasi.kilitli(GirisKorumasi.KOD + k.getEposta()))
                .orElse(null);
        if (hedef == null) {
            passwordEncoder.matches("000000", sahteHash); // zamanlama farkıyla hesap tespitini engelle
            return;
        }
        korumasi.say(GirisKorumasi.KOD + hedef.getEposta());
        String kod = SifreKurallari.dogrulamaKoduUret();
        hedef.setDogrulamaKodu(passwordEncoder.encode(kod));
        hedef.setKodBitis(LocalDateTime.now().plusMinutes(KOD_DAKIKA));
        hedef.setHataliDeneme(0);
        epostaIletici.commitSonrasiGonder(hedef.getEposta(), "Hastane randevu sistemi: doğrulama kodu",
                "Sayın " + hedef.getAd() + " " + hedef.getSoyad() + ",\n\n"
                        + "Şifre değiştirme için doğrulama kodunuz: " + kod + "\n\n"
                        + "Kod " + KOD_DAKIKA + " dakika geçerlidir. Bu isteği siz yapmadıysanız bu e-postayı\n"
                        + "dikkate almayın; şifreniz değişmez.\n\n"
                        + "Bu e-posta otomatik gönderilmiştir.",
                durum -> { });
    }

    /**
     * E-posta, mevcut şifre (ya da geçici şifre ya da doğrulama kodu) ve iki kez yeni şifreyle şifre değiştirir.
     * Kod varken yapılan her yanlış deneme sayılır; {@value #KOD_DENEME}. yanlışta kod iptal edilir.
     * Yanlış deneme girişteki kilide de sayılır; kilitliyken mevcut şifre kabul edilmez, doğrulama kodu edilir
     * (kodun kendi sınırı var, hesap sahibi kilitten kodla çıkar).
     *
     * @return kullanıcıya gösterilecek hatalar; boşsa şifre değişti
     */
    public List<String> sifreDegistir(String eposta, String mevcutSifre, String yeniSifre, String yeniSifreTekrar) {
        return sifreDegistir(eposta, mevcutSifre, yeniSifre, yeniSifreTekrar, null);
    }

    /**
     * {@code haricOturumId} verilmişse şifre değişiminde kullanıcının mevcut oturumu açık kalır, diğer tüm
     * oturumları sonlandırılır; null ise (oturumsuz / kodla sıfırlama) tüm oturumları sonlandırılır.
     */
    public List<String> sifreDegistir(String eposta, String mevcutSifre, String yeniSifre,
                                      String yeniSifreTekrar, String haricOturumId) {
        Kullanici k = kullaniciRepository.findByEpostaIgnoreCase(temiz(eposta)).filter(Kullanici::isAktif).orElse(null);
        if (k == null || mevcutSifre == null) {
            passwordEncoder.matches(mevcutSifre == null ? "" : mevcutSifre, sahteHash); // zamanlama koruması
            return List.of(GENEL_HATA);
        }
        if (k.getDogrulamaKodu() != null && doldu(k.getKodBitis())) {
            koduSil(k);
        }
        boolean kodla = k.getDogrulamaKodu() != null && passwordEncoder.matches(mevcutSifre, k.getDogrulamaKodu());
        boolean sifreyle = !kodla && !korumasi.kilitli(k.getEposta())
                && k.getSifreHash() != null && passwordEncoder.matches(mevcutSifre, k.getSifreHash());
        if (!kodla && !sifreyle) {
            korumasi.say(k.getEposta());
            if (k.getDogrulamaKodu() != null) {
                k.setHataliDeneme(k.getHataliDeneme() + 1);
                if (k.getHataliDeneme() >= KOD_DENEME) {
                    koduSil(k);
                }
            }
            return List.of(GENEL_HATA);
        }
        if (sifreyle && k.isSifreGeciciMi() && doldu(k.getGeciciSifreBitis())) {
            return List.of("Geçici şifrenizin süresi doldu. Hastane yönetimiyle iletişime geçin.");
        }
        List<String> hatalar = new ArrayList<>(SifreKurallari.eksikler(yeniSifre));
        if (yeniSifre == null || !yeniSifre.equals(yeniSifreTekrar)) {
            hatalar.add("Yeni şifre ile tekrarı aynı değil.");
        }
        if (yeniSifre != null && k.getSifreHash() != null && passwordEncoder.matches(yeniSifre, k.getSifreHash())) {
            hatalar.add("Yeni şifre eskisiyle aynı olamaz.");
        }
        if (hatalar.isEmpty()) {
            k.setSifreHash(passwordEncoder.encode(yeniSifre));
            k.setSifreGeciciMi(false);
            k.setGeciciSifreBitis(null);
            koduSil(k);
            korumasi.sifirla(k.getEposta());
            korumasi.sifirla(GirisKorumasi.KOD + k.getEposta());
            oturumYoneticisi.digerOturumlariKapat(k.getEposta(), haricOturumId);
            islemKaydiServisi.kaydet(k, kodla ? "SIFRE_SIFIRLANDI" : "SIFRE_DEGISTIRILDI",
                    "kullanici", k.getId(), null, null, null);
        }
        return hatalar;
    }

    /** Bitişi olmayan geçici şifre ya da kod süresi dolmuş sayılır. */
    private static boolean doldu(LocalDateTime bitis) {
        return bitis == null || bitis.isBefore(LocalDateTime.now());
    }

    private static void koduSil(Kullanici k) {
        k.setDogrulamaKodu(null);
        k.setKodBitis(null);
        k.setHataliDeneme(0);
    }

    private static String temiz(String eposta) {
        return eposta == null ? "" : eposta.trim();
    }
}
