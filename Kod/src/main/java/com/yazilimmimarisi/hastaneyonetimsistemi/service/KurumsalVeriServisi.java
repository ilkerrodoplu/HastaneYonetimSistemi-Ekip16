package com.yazilimmimarisi.hastaneyonetimsistemi.service;

import com.yazilimmimarisi.hastaneyonetimsistemi.entity.Admin;
import com.yazilimmimarisi.hastaneyonetimsistemi.entity.Brans;
import com.yazilimmimarisi.hastaneyonetimsistemi.entity.CalismaSaati;
import com.yazilimmimarisi.hastaneyonetimsistemi.entity.Doktor;
import com.yazilimmimarisi.hastaneyonetimsistemi.entity.Izin;
import com.yazilimmimarisi.hastaneyonetimsistemi.entity.Poliklinik;
import com.yazilimmimarisi.hastaneyonetimsistemi.enums.Gun;
import com.yazilimmimarisi.hastaneyonetimsistemi.enums.IzinDurumu;
import com.yazilimmimarisi.hastaneyonetimsistemi.exception.KuralIhlaliException;
import com.yazilimmimarisi.hastaneyonetimsistemi.repository.BransRepository;
import com.yazilimmimarisi.hastaneyonetimsistemi.repository.CalismaSaatiRepository;
import com.yazilimmimarisi.hastaneyonetimsistemi.repository.DoktorRepository;
import com.yazilimmimarisi.hastaneyonetimsistemi.repository.IzinRepository;
import com.yazilimmimarisi.hastaneyonetimsistemi.repository.PoliklinikRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

import static com.yazilimmimarisi.hastaneyonetimsistemi.util.Dogrulama.temiz;

/**
 * Hastanenin kurumsal verisi: branş, poliklinik, doktor çalışma saatleri ve izinler. Kural ihlalinde
 * KuralIhlaliException fırlatır; mesaj kullanıcıya gösterilir. Branş ve poliklinik silinmez, pasife alınır.
 */
@Service
@Transactional
public class KurumsalVeriServisi {

    private final BransRepository bransRepository;
    private final PoliklinikRepository poliklinikRepository;
    private final DoktorRepository doktorRepository;
    private final CalismaSaatiRepository calismaSaatiRepository;
    private final IzinRepository izinRepository;
    private final IslemKaydiServisi islemKaydiServisi;

    public KurumsalVeriServisi(BransRepository bransRepository, PoliklinikRepository poliklinikRepository,
                               DoktorRepository doktorRepository, CalismaSaatiRepository calismaSaatiRepository,
                               IzinRepository izinRepository, IslemKaydiServisi islemKaydiServisi) {
        this.bransRepository = bransRepository;
        this.poliklinikRepository = poliklinikRepository;
        this.doktorRepository = doktorRepository;
        this.calismaSaatiRepository = calismaSaatiRepository;
        this.izinRepository = izinRepository;
        this.islemKaydiServisi = islemKaydiServisi;
    }

    // ---------- Branş

    @Transactional(readOnly = true)
    public List<Brans> branslar() {
        return bransRepository.findAllByOrderByAd();
    }

    public Brans bransEkle(String ad, Integer randevuSuresiDk) {
        return bransYaz(new Brans(), ad, randevuSuresiDk);
    }

    /** Süre değişirse mevcut randevular saklanan bitişlerini korur; yeni randevular yeni süreyle açılır. */
    public Brans bransGuncelle(Integer id, String ad, Integer randevuSuresiDk) {
        return bransYaz(brans(id), ad, randevuSuresiDk);
    }

    public void bransAktiflik(Integer id, boolean aktif) {
        brans(id).setAktif(aktif);
    }

    private Brans bransYaz(Brans b, String ad, Integer sure) {
        String a = zorunluAd(ad, "Branş adı");
        if (!a.equalsIgnoreCase(Objects.toString(b.getAd(), "")) && bransRepository.existsByAdIgnoreCase(a)) {
            throw new KuralIhlaliException("Bu adla bir branş var.");
        }
        if (sure == null || sure < 5 || sure > 240) {
            throw new KuralIhlaliException("Randevu süresi 5 ile 240 dakika arasında olmalı.");
        }
        b.setAd(a);
        b.setRandevuSuresiDk(sure);
        return bransRepository.save(b);
    }

    private Brans brans(Integer id) {
        return bransRepository.findById(id).orElseThrow(() -> new KuralIhlaliException("Branş bulunamadı."));
    }

    // ---------- Poliklinik

    @Transactional(readOnly = true)
    public List<Poliklinik> poliklinikler() {
        return poliklinikRepository.hepsi();
    }

    public Poliklinik poliklinikEkle(Integer bransId, String ad, String konum) {
        return poliklinikYaz(new Poliklinik(), bransId, ad, konum);
    }

    public Poliklinik poliklinikGuncelle(Integer id, Integer bransId, String ad, String konum) {
        return poliklinikYaz(poliklinik(id), bransId, ad, konum);
    }

    public void poliklinikAktiflik(Integer id, boolean aktif) {
        poliklinik(id).setAktif(aktif);
    }

    private Poliklinik poliklinikYaz(Poliklinik p, Integer bransId, String ad, String konum) {
        String a = zorunluAd(ad, "Poliklinik adı");
        if (!a.equalsIgnoreCase(Objects.toString(p.getAd(), "")) && poliklinikRepository.existsByAdIgnoreCase(a)) {
            throw new KuralIhlaliException("Bu adla bir poliklinik var.");
        }
        String k = temiz(konum);
        if (k != null && k.length() > 150) {
            throw new KuralIhlaliException("Konum en fazla 150 karakter olabilir.");
        }
        if (bransId == null) {
            throw new KuralIhlaliException("Branş seçilmeli.");
        }
        Brans b = brans(bransId);
        if (!b.isAktif() && (p.getBrans() == null || !b.getId().equals(p.getBrans().getId()))) {
            throw new KuralIhlaliException("Pasif branşa poliklinik bağlanamaz.");
        }
        p.setBrans(b);
        p.setAd(a);
        p.setKonum(k);
        return poliklinikRepository.save(p);
    }

    private Poliklinik poliklinik(Integer id) {
        return poliklinikRepository.findById(id).orElseThrow(() -> new KuralIhlaliException("Poliklinik bulunamadı."));
    }

    // ---------- Çalışma saatleri

    /** Önce haftalık satırlar (Pazartesi → Pazar), sonra tarihli satırlar; her biri saat sırasıyla. */
    @Transactional(readOnly = true)
    public List<CalismaSaati> calismaSaatleri(Integer doktorId) {
        return calismaSaatiRepository.findByDoktor(doktor(doktorId)).stream()
                .sorted(Comparator.comparing((CalismaSaati c) -> c.getTarih() != null)
                        .thenComparing(c -> c.getGun() == null ? 0 : c.getGun().ordinal())
                        .thenComparing(c -> c.getTarih() == null ? LocalDate.MIN : c.getTarih())
                        .thenComparing(CalismaSaati::getBaslangicSaati))
                .toList();
    }

    /**
     * Haftalık ({@code gun}) ya da tek güne özel ({@code tarih}) satır; tam biri dolu olmalı. Aynı günün
     * satırları çakışamaz. Öğle arası iki ayrı satırla verilir. Tarihli satır o günün haftalık programının yerine geçer.
     */
    public CalismaSaati calismaSaatiEkle(Integer doktorId, Gun gun, LocalDate tarih, LocalTime bas, LocalTime bit) {
        Doktor d = doktor(doktorId);
        if ((gun == null) == (tarih == null)) {
            throw new KuralIhlaliException("Haftanın günü ya da tek bir tarih seçilmeli (ikisi birden değil).");
        }
        if (tarih != null && tarih.isBefore(LocalDate.now())) {
            throw new KuralIhlaliException("Geçmiş bir tarihe çalışma saati eklenemez.");
        }
        if (bas == null || bit == null || !bit.isAfter(bas)) {
            throw new KuralIhlaliException("Bitiş saati başlangıçtan sonra olmalı.");
        }
        List<CalismaSaati> ayniGun = gun != null
                ? calismaSaatiRepository.findByDoktorAndGun(d, gun)
                : calismaSaatiRepository.findByDoktorAndTarih(d, tarih);
        if (ayniGun.stream().anyMatch(c -> c.getBaslangicSaati().isBefore(bit) && c.getBitisSaati().isAfter(bas))) {
            throw new KuralIhlaliException("Bu saatler o günün başka bir çalışma aralığıyla çakışıyor.");
        }
        CalismaSaati c = new CalismaSaati();
        c.setDoktor(d);
        c.setGun(gun);
        c.setTarih(tarih);
        c.setBaslangicSaati(bas);
        c.setBitisSaati(bit);
        return calismaSaatiRepository.save(c);
    }

    /** Satır gerçekten silinir (randevu bağlı değil). Satırın belirtilen doktora ait olduğu doğrulanır. */
    public void calismaSaatiSil(Integer doktorId, Integer satirId) {
        CalismaSaati satir = calismaSaatiRepository.findById(satirId)
                .filter(c -> c.getDoktor().getId().equals(doktorId))
                .orElseThrow(() -> new KuralIhlaliException("Çalışma saati bulunamadı."));
        calismaSaatiRepository.delete(satir);
    }

    /** Satır gerçekten silinir (randevu bağlı değil). Var olan randevular etkilenmez. */
    public void calismaSaatiSil(Integer id) {
        calismaSaatiRepository.delete(calismaSaatiRepository.findById(id)
                .orElseThrow(() -> new KuralIhlaliException("Çalışma saati bulunamadı.")));
    }

    /**
     * Bir haftalık günün tüm çalışma aralıklarını seçilen hedef günlere kopyalar.
     * Hedef günde çakışan aralık varsa o satır atlanır; kopyalanan satır sayısı döner.
     */
    public int calismaSaatiKopyala(Integer doktorId, Gun kaynakGun, List<Gun> hedefGunler) {
        Doktor d = doktor(doktorId);
        if (kaynakGun == null || hedefGunler == null || hedefGunler.isEmpty()) {
            throw new KuralIhlaliException("Kaynak gün ve en az bir hedef gün seçilmeli.");
        }
        List<CalismaSaati> kaynak = calismaSaatiRepository.findByDoktorAndGun(d, kaynakGun);
        if (kaynak.isEmpty()) {
            throw new KuralIhlaliException("Kopyalanacak kaynak günde tanımlı çalışma saati yok.");
        }
        int eklenen = 0;
        for (Gun hedef : hedefGunler) {
            if (hedef == null || hedef == kaynakGun) {
                continue;
            }
            List<CalismaSaati> mevcutlar = new java.util.ArrayList<>(calismaSaatiRepository.findByDoktorAndGun(d, hedef));
            for (CalismaSaati k : kaynak) {
                boolean cakisiyor = mevcutlar.stream().anyMatch(
                        c -> c.getBaslangicSaati().isBefore(k.getBitisSaati()) && c.getBitisSaati().isAfter(k.getBaslangicSaati()));
                if (!cakisiyor) {
                    CalismaSaati yeni = new CalismaSaati();
                    yeni.setDoktor(d);
                    yeni.setGun(hedef);
                    yeni.setBaslangicSaati(k.getBaslangicSaati());
                    yeni.setBitisSaati(k.getBitisSaati());
                    mevcutlar.add(calismaSaatiRepository.save(yeni));
                    eklenen++;
                }
            }
        }
        if (eklenen == 0) {
            throw new KuralIhlaliException("Hedef günlerdeki saatler zaten tanımlı ya da çakışıyor.");
        }
        return eklenen;
    }

    // ---------- İzin

    @Transactional(readOnly = true)
    public List<Izin> doktorIzinleri(Doktor doktor) {
        return izinRepository.findByDoktorOrderByBaslangicDesc(doktor);
    }

    @Transactional(readOnly = true)
    public List<Izin> bekleyenIzinler() {
        return izinRepository.durumdakiler(IzinDurumu.BEKLIYOR);
    }

    @Transactional(readOnly = true)
    public long bekleyenIzinSayisi() {
        return izinRepository.countByDurum(IzinDurumu.BEKLIYOR);
    }

    /** Doktor izin talep eder (tam gün için 00:00 - ertesi gün 00:00; bugün de olabilir). Bekleyen ya da onaylı izinle çakışamaz. */
    public Izin izinTalepEt(Doktor doktor, LocalDateTime bas, LocalDateTime bit, String aciklama) {
        if (bas == null || bit == null || !bit.isAfter(bas)) {
            throw new KuralIhlaliException("İzin bitişi başlangıcından sonra olmalı.");
        }
        // Bugünün tam gün izni 00:00'da başlar: gün geçmemişse ve izin bitmemişse kabul edilir
        if (bas.isBefore(LocalDate.now().atStartOfDay()) || !bit.isAfter(LocalDateTime.now())) {
            throw new KuralIhlaliException("Geçmiş için izin istenemez.");
        }
        String a = temiz(aciklama);
        if (a != null && a.length() > 500) {
            throw new KuralIhlaliException("Açıklama en fazla 500 karakter olabilir.");
        }
        if (izinRepository.existsByDoktorAndDurumInAndBaslangicBeforeAndBitisAfter(
                doktor, List.of(IzinDurumu.BEKLIYOR, IzinDurumu.ONAYLANDI), bit, bas)) {
            throw new KuralIhlaliException("Bu aralıkta bekleyen ya da onaylı bir izniniz var.");
        }
        Izin izin = new Izin();
        izin.setDoktor(doktor);
        izin.setBaslangic(bas);
        izin.setBitis(bit);
        izin.setAciklama(a);
        return izinRepository.save(izin);
    }

    /**
     * Admin bekleyen izni onaylar ya da reddeder. Onaylı izin süresinde yeni randevu verilmez (IzinKontrol).
     * O aralıkta önceden alınmış randevulara dokunulmaz (açık karar, TASARIM.md bölüm 11).
     */
    public void izinKarari(Admin admin, Integer izinId, boolean onay) {
        Izin izin = izinRepository.findById(izinId).orElseThrow(() -> new KuralIhlaliException("İzin bulunamadı."));
        if (izin.getDurum() != IzinDurumu.BEKLIYOR) {
            throw new KuralIhlaliException("Bu izin için karar zaten verilmiş.");
        }
        izin.setDurum(onay ? IzinDurumu.ONAYLANDI : IzinDurumu.REDDEDILDI);
        izin.setKararVeren(admin);
        izin.setKararTarihi(LocalDateTime.now());
        islemKaydiServisi.kaydet(admin, onay ? "IZIN_ONAYLANDI" : "IZIN_REDDEDILDI",
                "izin", izin.getId(), IzinDurumu.BEKLIYOR.name(), izin.getDurum().name(), null);
    }

    // ---------- Yardımcılar

    private Doktor doktor(Integer id) {
        return doktorRepository.findById(id).orElseThrow(() -> new KuralIhlaliException("Doktor bulunamadı."));
    }

    private static String zorunluAd(String ad, String alan) {
        String a = temiz(ad);
        if (a == null) {
            throw new KuralIhlaliException(alan + " zorunlu.");
        }
        if (a.length() > 100) {
            throw new KuralIhlaliException(alan + " en fazla 100 karakter olabilir.");
        }
        return a;
    }
}
