package com.yazilimmimarisi.hastaneyonetimsistemi.service;

import com.yazilimmimarisi.hastaneyonetimsistemi.config.RandevuKurallari;
import com.yazilimmimarisi.hastaneyonetimsistemi.dto.DoktorYogunlugu;
import com.yazilimmimarisi.hastaneyonetimsistemi.dto.RandevuSatiri;
import com.yazilimmimarisi.hastaneyonetimsistemi.dto.RandevuTalebi;
import com.yazilimmimarisi.hastaneyonetimsistemi.entity.Admin;
import com.yazilimmimarisi.hastaneyonetimsistemi.entity.Brans;
import com.yazilimmimarisi.hastaneyonetimsistemi.entity.CalismaSaati;
import com.yazilimmimarisi.hastaneyonetimsistemi.entity.Doktor;
import com.yazilimmimarisi.hastaneyonetimsistemi.entity.Hasta;
import com.yazilimmimarisi.hastaneyonetimsistemi.entity.Izin;
import com.yazilimmimarisi.hastaneyonetimsistemi.entity.Kullanici;
import com.yazilimmimarisi.hastaneyonetimsistemi.entity.MuayeneNotu;
import com.yazilimmimarisi.hastaneyonetimsistemi.entity.Personel;
import com.yazilimmimarisi.hastaneyonetimsistemi.entity.Randevu;
import com.yazilimmimarisi.hastaneyonetimsistemi.entity.durum.IptalEdildi;
import com.yazilimmimarisi.hastaneyonetimsistemi.entity.durum.OnayBekliyor;
import com.yazilimmimarisi.hastaneyonetimsistemi.entity.durum.Planlandi;
import com.yazilimmimarisi.hastaneyonetimsistemi.entity.durum.RandevuDurumu;
import com.yazilimmimarisi.hastaneyonetimsistemi.entity.durum.Reddedildi;
import com.yazilimmimarisi.hastaneyonetimsistemi.enums.IptalKaynagi;
import com.yazilimmimarisi.hastaneyonetimsistemi.enums.IzinDurumu;
import com.yazilimmimarisi.hastaneyonetimsistemi.enums.Kanal;
import com.yazilimmimarisi.hastaneyonetimsistemi.enums.OlayTuru;
import com.yazilimmimarisi.hastaneyonetimsistemi.enums.Unvan;
import com.yazilimmimarisi.hastaneyonetimsistemi.exception.GecersizDurumGecisiException;
import com.yazilimmimarisi.hastaneyonetimsistemi.exception.KuralIhlaliException;
import com.yazilimmimarisi.hastaneyonetimsistemi.exception.YetkisizErisimException;
import com.yazilimmimarisi.hastaneyonetimsistemi.repository.BransRepository;
import com.yazilimmimarisi.hastaneyonetimsistemi.repository.CalismaSaatiRepository;
import com.yazilimmimarisi.hastaneyonetimsistemi.repository.DoktorRepository;
import com.yazilimmimarisi.hastaneyonetimsistemi.repository.HastaRepository;
import com.yazilimmimarisi.hastaneyonetimsistemi.repository.IzinRepository;
import com.yazilimmimarisi.hastaneyonetimsistemi.repository.MuayeneNotuRepository;
import com.yazilimmimarisi.hastaneyonetimsistemi.repository.RandevuRepository;
import com.yazilimmimarisi.hastaneyonetimsistemi.service.kanal.BankoKanal;
import com.yazilimmimarisi.hastaneyonetimsistemi.service.kanal.KanalStratejisi;
import com.yazilimmimarisi.hastaneyonetimsistemi.service.kanal.OnlineKanal;
import com.yazilimmimarisi.hastaneyonetimsistemi.service.kural.AktifKontrol;
import com.yazilimmimarisi.hastaneyonetimsistemi.service.kural.CakismaKontrol;
import com.yazilimmimarisi.hastaneyonetimsistemi.service.kural.CalismaSaatiKontrol;
import com.yazilimmimarisi.hastaneyonetimsistemi.service.kural.IzinKontrol;
import com.yazilimmimarisi.hastaneyonetimsistemi.service.kural.KuralKontrol;
import com.yazilimmimarisi.hastaneyonetimsistemi.service.kural.SlotKontrol;
import com.yazilimmimarisi.hastaneyonetimsistemi.service.kural.TarihSiniriKontrol;
import com.yazilimmimarisi.hastaneyonetimsistemi.service.olay.RandevuOlayYayinci;
import com.yazilimmimarisi.hastaneyonetimsistemi.service.olay.RandevuOlayi;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Facade: controller'ların randevu alt sistemine tek giriş noktası.
 * <p>
 * Arkasında kural zinciri, kanal stratejileri, durum sınıfları, olay yayıncısı ve repository'ler vardır.
 * Controller bunların hiçbirini tanımaz; kurucusunda yalnızca bu sınıfı alır ve tek bir metot çağırır.
 * <p>
 * Rol yetkisi metot imzasındaki türle verilir (ör. Personel için {@code iptalEt} yoktur).
 * Sahiplik burada denetlenir: yalnızca randevunun hastası ve doktoru o randevuda işlem yapar ve notları görür.
 */
@Service
@Transactional
public class RandevuFacade {

    private final RandevuRepository randevuRepository;
    private final DoktorRepository doktorRepository;
    private final HastaRepository hastaRepository;
    private final CalismaSaatiRepository calismaSaatiRepository;
    private final IzinRepository izinRepository;
    private final MuayeneNotuRepository muayeneNotuRepository;
    private final RandevuOlayYayinci olayYayinci;
    private final BransRepository bransRepository;
    private final IslemKaydiServisi islemKaydiServisi;

    private final KuralKontrol kurallar;
    /** Onay anında yeniden denetlenenler; çakışma ve mesai yok (randevu kendi saatini zaten tutuyor). */
    private final KuralKontrol onayKurallari;
    private final KanalStratejisi onlineKanal = new OnlineKanal();
    private final KanalStratejisi bankoKanal = new BankoKanal();

    private static final List<RandevuDurumu> IPTAL_VE_RED = List.of(new IptalEdildi(), new Reddedildi());
    private static final List<RandevuDurumu> AKTIF_DURUMLAR = List.of(new OnayBekliyor(), new Planlandi());

    static final int SIKAYET_NOTU_EN_FAZLA = 500;
    static final int MUAYENE_NOTU_EN_FAZLA = 2000;
    static final int IPTAL_NEDENI_EN_FAZLA = 500;
    private static final Locale TURKCE = Locale.forLanguageTag("tr");

    public RandevuFacade(RandevuRepository randevuRepository,
                         DoktorRepository doktorRepository,
                         HastaRepository hastaRepository,
                         CalismaSaatiRepository calismaSaatiRepository,
                         IzinRepository izinRepository,
                         MuayeneNotuRepository muayeneNotuRepository,
                         RandevuOlayYayinci olayYayinci,
                         BransRepository bransRepository,
                         IslemKaydiServisi islemKaydiServisi) {
        this.randevuRepository = randevuRepository;
        this.doktorRepository = doktorRepository;
        this.hastaRepository = hastaRepository;
        this.calismaSaatiRepository = calismaSaatiRepository;
        this.izinRepository = izinRepository;
        this.muayeneNotuRepository = muayeneNotuRepository;
        this.olayYayinci = olayYayinci;
        this.bransRepository = bransRepository;
        this.islemKaydiServisi = islemKaydiServisi;

        kurallar = new AktifKontrol();
        kurallar.setSonraki(new CalismaSaatiKontrol(calismaSaatiRepository))
                .setSonraki(new SlotKontrol(calismaSaatiRepository))
                .setSonraki(new IzinKontrol(izinRepository))
                .setSonraki(new CakismaKontrol(randevuRepository))
                .setSonraki(new TarihSiniriKontrol());
        onayKurallari = new AktifKontrol();
        onayKurallari.setSonraki(new TarihSiniriKontrol())
                .setSonraki(new IzinKontrol(izinRepository));
    }

    // ---------- Hasta ekranı için okuma

    @Transactional(readOnly = true)
    public List<Brans> aktifBranslar() {
        return bransRepository.findByAktifTrueOrderByAd();
    }

    /** Randevu verilebilecek doktorlar; branş ve ad-soyad parçasıyla (büyük/küçük harf, Türkçe) süzülür. */
    @Transactional(readOnly = true)
    public List<Doktor> doktorAra(Integer bransId, String aranan) {
        String parca = aranan == null ? "" : aranan.strip().toLowerCase(TURKCE);
        return doktorRepository.randevuVerebilenler(bransId).stream()
                .filter(d -> (d.getAd() + " " + d.getSoyad()).toLowerCase(TURKCE).contains(parca))
                .toList();
    }

    /** Liste süzgeci için pasifler dahil bütün doktorlar: geçmiş randevuları da aranabilsin. */
    @Transactional(readOnly = true)
    public List<Doktor> tumDoktorlar() {
        return doktorRepository.hepsi();
    }

    @Transactional(readOnly = true)
    public Doktor doktor(Integer doktorId) {
        return doktorBul(doktorId);
    }

    /** Hastanın tüm randevuları, en yeni başlangıç önce. */
    @Transactional(readOnly = true)
    public List<Randevu> hastaninRandevulari(Hasta hasta) {
        return randevuRepository.hastaninRandevulari(hasta);
    }

    /** Hastanın seçebileceği son gün (ileri tarih sınırı). */
    public LocalDate sonRandevuGunu() {
        return LocalDate.now().plusDays(RandevuKurallari.getInstance().getIleriTarihSiniriGun());
    }

    // ---------- Randevu oluşturma

    /** Hasta, uzaktan randevu alır: ONAY_BEKLIYOR. */
    public Randevu hastaRandevuAl(Hasta hasta, Integer doktorId, LocalDateTime baslangic, String hastaNotu) {
        return olustur(onlineKanal, hasta, hasta, doktorId, baslangic, hastaNotu);
    }

    /** Personel, bankodan randevu açar: doğrudan PLANLANDI. */
    public Randevu bankoRandevuAl(Personel personel, Integer hastaId, Integer doktorId, LocalDateTime baslangic) {
        Hasta hasta = hastaRepository.findById(hastaId)
                .orElseThrow(() -> new KuralIhlaliException("Hasta bulunamadı."));
        return olustur(bankoKanal, hasta, personel, doktorId, baslangic, null);
    }

    private Randevu olustur(KanalStratejisi kanal, Hasta hasta, Kullanici olusturan,
                            Integer doktorId, LocalDateTime baslangic, String hastaNotu) {
        if (!hasta.isAktif()) {
            throw new KuralIhlaliException("Pasif hesapla randevu alınamaz.");
        }
        hastaNotu = metin(hastaNotu, "Şikâyet notu", SIKAYET_NOTU_EN_FAZLA);
        Doktor doktor = doktorBul(doktorId);
        LocalDateTime bitis = baslangic.plusMinutes(randevuSuresi(doktor));
        RandevuTalebi talep = new RandevuTalebi(doktor, baslangic, bitis);

        kurallar.kontrolEt(talep);
        kanal.kanalKurali(talep);
        if (randevuRepository.hastaCakisanVarMi(hasta, baslangic, bitis, IPTAL_VE_RED, null)) {
            throw new KuralIhlaliException("Bu saatte başka bir randevunuz zaten var.");
        }
        if (kanal.kanal() == Kanal.ONLINE) {
            int sinir = RandevuKurallari.getInstance().getEnFazlaAktifRandevu();
            if (randevuRepository.aktifRandevuSayisi(hasta, LocalDateTime.now(), AKTIF_DURUMLAR) >= sinir) {
                throw new KuralIhlaliException("Aynı anda en fazla " + sinir + " adet aktif veya onay bekleyen randevunuz olabilir.");
            }
        }

        Randevu randevu = new Randevu();
        randevu.setHasta(hasta);
        randevu.setDoktor(doktor);
        randevu.setBaslangic(baslangic);
        randevu.setBitis(bitis);
        randevu.setKanal(kanal.kanal());
        randevu.setDurum(kanal.baslangicDurumu());
        randevu.setHastaNotu(hastaNotu);
        randevu.setOlusturan(olusturan);
        randevuRepository.save(randevu);
        olayYayinci.olayYayinla(new RandevuOlayi(OlayTuru.OLUSTURULDU, randevu, olusturan, null, null));
        return randevu;
    }

    /**
     * Hasta ekranının gösterdiği boş saatler. Çalışma satırları branş süresine bölünür ve her aday,
     * randevu alırken çalışan zincirden ve online kanal kuralından geçirilir: listedeki her saat alınabilir.
     */
    @Transactional(readOnly = true)
    public List<LocalDateTime> uygunSaatler(Integer doktorId, LocalDate tarih) {
        return bosSaatler(onlineKanal, doktorId, tarih);
    }

    /** Personelin bankodan verebileceği boş saatler: zincirden geçer, online 12 saat kuralı uygulanmaz. */
    @Transactional(readOnly = true)
    public List<LocalDateTime> bankoUygunSaatler(Integer doktorId, LocalDate tarih) {
        return bosSaatler(bankoKanal, doktorId, tarih);
    }

    /**
     * Günün çalışma satırlarını, onaylı izinlerini ve dolu randevularını tek seferde okuyarak
     * aday saatleri bellekte süzer (N+1 sorgu olmadan, kural zinciriyle birebir aynı sonuç).
     */
    private List<LocalDateTime> bosSaatler(KanalStratejisi kanal, Integer doktorId, LocalDate tarih) {
        Doktor doktor = doktorBul(doktorId);
        if (!doktor.isAktif() || !doktor.getPoliklinik().isAktif() || !doktor.getPoliklinik().getBrans().isAktif()) {
            return List.of();
        }
        List<CalismaSaati> calismaSatirlari = calismaSaatiRepository.gununSatirlari(doktor, tarih);
        if (calismaSatirlari.isEmpty()) {
            return List.of();
        }
        int sure = randevuSuresi(doktor);
        LocalDateTime gunBas = tarih.atStartOfDay();
        LocalDateTime gunBit = tarih.plusDays(1).atStartOfDay();
        List<Izin> izinler = izinRepository.findByDoktorAndDurumAndBaslangicBeforeAndBitisAfter(
                doktor, IzinDurumu.ONAYLANDI, gunBit, gunBas);
        List<Randevu> dolular = randevuRepository.gununAktifRandevulari(doktor, gunBas, gunBit, IPTAL_VE_RED);

        LocalDateTime simdi = LocalDateTime.now();
        LocalDateTime enGec = simdi.plusDays(RandevuKurallari.getInstance().getIleriTarihSiniriGun());
        List<LocalDateTime> saatler = new ArrayList<>();
        for (CalismaSaati satir : calismaSatirlari) {
            LocalDateTime son = tarih.atTime(satir.getBitisSaati());
            for (LocalDateTime t = tarih.atTime(satir.getBaslangicSaati());
                 !t.plusMinutes(sure).isAfter(son); t = t.plusMinutes(sure)) {
                LocalDateTime tBas = t;
                LocalDateTime tBit = tBas.plusMinutes(sure);
                if (!tBas.isAfter(simdi) || tBas.isAfter(enGec)) {
                    continue;
                }
                boolean izinli = izinler.stream().anyMatch(i -> i.getBaslangic().isBefore(tBit) && i.getBitis().isAfter(tBas));
                if (izinli) {
                    continue;
                }
                boolean dolu = dolular.stream().anyMatch(r -> r.getBaslangic().isBefore(tBit) && r.getBitis().isAfter(tBas));
                if (dolu) {
                    continue;
                }
                try {
                    kanal.kanalKurali(new RandevuTalebi(doktor, tBas, tBit));
                    saatler.add(tBas);
                } catch (KuralIhlaliException uygunDegil) {
                    // kanal kuralına uymayan saat (ör. online 12 saat sınırı) gösterilmez
                }
            }
        }
        saatler.sort(null);
        return saatler;
    }

    /**
     * Sistem Zamanı: başlamasına 12 saat veya daha az kalmış ve hâlâ onay bekleyen randevuları
     * otomatik iptal eder, saati boşaltır, hastaya bildirim yollar ve işlem kaydına yazar.
     */
    @Scheduled(initialDelayString = "PT15S", fixedDelayString = "PT1M")
    public int onaysizRandevulariOtomatikIptalEt() {
        LocalDateTime sinir = LocalDateTime.now().plusHours(RandevuKurallari.getInstance().getOnaySiniriSaat());
        List<Randevu> suresiGecenler = randevuRepository.onaySuresiGecenler(new OnayBekliyor(), sinir);
        for (Randevu r : suresiGecenler) {
            iptal(r, null, IptalKaynagi.SISTEM, "Onay süresi dolduğu için sistem tarafından otomatik iptal edildi.");
        }
        return suresiGecenler.size();
    }

    // ---------- Listeler (doktor, personel, admin ekranları)

    /** Doktorun o günkü bütün randevuları (iptal ve redler dahil), saat sırasıyla. */
    @Transactional(readOnly = true)
    public List<Randevu> doktorTakvimi(Doktor doktor, LocalDate gun) {
        return randevuRepository.aralikta(gun.atStartOfDay(), gun.plusDays(1).atStartOfDay(), doktor.getId());
    }

    /** {@code gun}'ün haftası, pazartesiden pazara: gün → o günün randevuları (boş günler dahil). */
    @Transactional(readOnly = true)
    public Map<LocalDate, List<Randevu>> doktorHaftasi(Doktor doktor, LocalDate gun) {
        LocalDate pazartesi = gun.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        Map<LocalDate, List<Randevu>> hafta = new LinkedHashMap<>();
        for (int i = 0; i < 7; i++) {
            hafta.put(pazartesi.plusDays(i), new ArrayList<>());
        }
        randevuRepository.aralikta(pazartesi.atStartOfDay(), pazartesi.plusDays(7).atStartOfDay(), doktor.getId())
                .forEach(r -> hafta.get(r.getBaslangic().toLocalDate()).add(r));
        return hafta;
    }

    /** Randevu ayrıntısı: yalnızca randevunun hastası ya da doktoru açabilir. */
    @Transactional(readOnly = true)
    public Randevu randevuAyrintisi(Kullanici okuyan, Integer randevuId) {
        return ilgiliRandevu(okuyan, randevuId);
    }

    /** Adminin saat değiştirme ekranı için tek randevu (notsuz). */
    @Transactional(readOnly = true)
    public RandevuSatiri randevuSatiri(Admin admin, Integer randevuId) {
        return RandevuSatiri.of(bul(randevuId));
    }

    /**
     * Personel ve admin listesi (notsuz satırlar): [bas, bit] günleri. Doktor, hasta (ad-soyad parçası, TC ya da
     * hasta no) ve durum kodu isteğe bağlı süzgeçtir.
     */
    @Transactional(readOnly = true)
    public List<RandevuSatiri> randevuAra(LocalDate bas, LocalDate bit, Integer doktorId, String hasta, String durumKodu) {
        LocalDate sinirliBit = aralikSinirla(bas, bit);
        return randevuRepository.aralikta(bas.atStartOfDay(), sinirliBit.plusDays(1).atStartOfDay(), doktorId).stream()
                .filter(r -> hasta == null || hasta.isBlank() || r.getHasta().aramayaUyar(hasta))
                .filter(r -> durumKodu == null || durumKodu.isBlank() || r.getDurum().getKod().equals(durumKodu))
                .map(RandevuSatiri::of)
                .toList();
    }

    /** Admin onay listesi: uzaktan alınmış, onay bekleyen randevular, en yakın önce. */
    @Transactional(readOnly = true)
    public List<RandevuSatiri> onayBekleyenler() {
        return randevuRepository.durumdakiler(new OnayBekliyor()).stream().map(RandevuSatiri::of).toList();
    }

    @Transactional(readOnly = true)
    public long onayBekleyenSayisi() {
        return randevuRepository.countByDurum(new OnayBekliyor());
    }

    /** İzin onaylanırsa doktorsuz kalacak randevu sayısı (onay bekleyen ve planlanan): izin id → sayı. */
    @Transactional(readOnly = true)
    public Map<Integer, Long> izinlerleCakisanlar(List<Izin> izinler) {
        return izinler.stream().collect(Collectors.toMap(Izin::getId, i -> randevuRepository.cakisanSayisi(
                i.getDoktor(), i.getBaslangic(), i.getBitis(), AKTIF_DURUMLAR)));
    }

    /** [bas, bit] günleri arasında doktor başına randevu sayısı (iptal ve red sayılmaz), en yoğun önce. */
    @Transactional(readOnly = true)
    public List<DoktorYogunlugu> doktorYogunlugu(LocalDate bas, LocalDate bit) {
        LocalDate sinirliBit = aralikSinirla(bas, bit);
        return randevuRepository.doktorBasinaSayi(bas.atStartOfDay(), sinirliBit.plusDays(1).atStartOfDay(),
                        IPTAL_VE_RED).stream()
                .map(s -> new DoktorYogunlugu((Integer) s[0], ((Unvan) s[3]).getEtiket() + " " + s[1] + " " + s[2],
                        (String) s[4], (Long) s[5]))
                .toList();
    }

    /** Tarih aralığını en fazla {@link RandevuKurallari#getEnFazlaAramaGunu()} güne sınırlar. */
    public LocalDate aralikSinirla(LocalDate bas, LocalDate bit) {
        int enFazla = RandevuKurallari.getInstance().getEnFazlaAramaGunu();
        if (ChronoUnit.DAYS.between(bas, bit) >= enFazla) {
            return bas.plusDays(enFazla - 1L);
        }
        return bit;
    }

    /** Hasta bu randevuda saat değişikliği veya iptal yapabilir mi (durum uygun ve 24 saat sınırı geçilmemiş). */
    public boolean hastaIslemYapabilir(Randevu randevu) {
        int sinir = RandevuKurallari.getInstance().getIptalSiniriSaat();
        return randevu.getDurum().saatDegistirilebilir()
                && !LocalDateTime.now().plusHours(sinir).isAfter(randevu.getBaslangic());
    }

    // ---------- Admin

    /** Talepten bu yana durum değişmiş olabilir: pasif kayıt, geçmiş saat ve onaylı izin yeniden denetlenir. */
    public void onayla(Admin admin, Integer randevuId) {
        Randevu randevu = bul(randevuId);
        onayKurallari.kontrolEt(new RandevuTalebi(randevu.getDoktor(), randevu.getBaslangic(), randevu.getBitis()));
        gecis(OlayTuru.ONAYLANDI, randevu, admin, () -> randevu.getDurum().onayla(randevu));
    }

    public void reddet(Admin admin, Integer randevuId) {
        Randevu randevu = bul(randevuId);
        gecis(OlayTuru.REDDEDILDI, randevu, admin, () -> randevu.getDurum().reddet(randevu));
    }

    // ---------- İptal

    /** Hasta yalnızca kendi randevusunu, başlamasına iptal sınırından fazla varken iptal eder. */
    public void iptalEt(Hasta hasta, Integer randevuId) {
        Randevu randevu = ilgiliRandevu(hasta, randevuId);
        hastaSiniri(randevu, "iptal edilemez");
        iptal(randevu, hasta, IptalKaynagi.HASTA, null);
    }

    public void iptalEt(Doktor doktor, Integer randevuId, String neden) {
        iptal(ilgiliRandevu(doktor, randevuId), doktor, IptalKaynagi.DOKTOR, neden);
    }

    public void iptalEt(Admin admin, Integer randevuId, String neden) {
        iptal(bul(randevuId), admin, IptalKaynagi.ADMIN, neden);
    }

    private void iptal(Randevu randevu, Kullanici yapan, IptalKaynagi kaynak, String neden) {
        String gerekce = metin(neden, "İptal gerekçesi", IPTAL_NEDENI_EN_FAZLA);
        gecis(OlayTuru.IPTAL_EDILDI, randevu, yapan, () -> {
            randevu.getDurum().iptalEt(randevu, gerekce);
            randevu.setIptalKaynagi(kaynak);
            randevu.setIptalEden(yapan);
        });
    }

    /** Hastanın iptal ve saat değişikliği, randevuya sınırdan az kaldıysa yapılamaz. Doktor ve admin bağlı değildir. */
    private static void hastaSiniri(Randevu randevu, String sonuc) {
        int sinir = RandevuKurallari.getInstance().getIptalSiniriSaat();
        if (LocalDateTime.now().plusHours(sinir).isAfter(randevu.getBaslangic())) {
            throw new KuralIhlaliException("Randevuya " + sinir + " saatten az kaldığı için " + sonuc + ".");
        }
    }

    // ---------- Güncelleme (aynı doktorda başka saat)

    /** Hasta kendi randevusunu iptal sınırına kadar taşır; onaylı randevu yeniden onaya düşer. */
    public void randevuGuncelle(Hasta hasta, Integer randevuId, LocalDateTime yeniBaslangic) {
        Randevu randevu = ilgiliRandevu(hasta, randevuId);
        hastaSiniri(randevu, "saati değiştirilemez");
        guncelle(onlineKanal, randevu, hasta, yeniBaslangic, true);
    }

    /** Admin saat sınırına bağlı değildir; randevunun durumu değişmez. */
    public void randevuGuncelle(Admin admin, Integer randevuId, LocalDateTime yeniBaslangic) {
        guncelle(bankoKanal, bul(randevuId), admin, yeniBaslangic, false);
    }

    /**
     * Yeni saat, yeni randevuyla aynı zincirden geçer. Randevunun kendi eski saati de dolu sayılır; yalnızca branş
     * süresi sonradan değiştiyse fark eder (eski saatle kısmen örtüşen bir saat seçilemez).
     */
    private void guncelle(KanalStratejisi kanal, Randevu randevu, Kullanici yapan, LocalDateTime yeniBaslangic,
                          boolean onayGerekir) {
        if (!randevu.getDurum().saatDegistirilebilir()) {
            throw new GecersizDurumGecisiException("Bu durumdaki randevunun saati değiştirilemez.");
        }
        if (yeniBaslangic.equals(randevu.getBaslangic())) {
            throw new KuralIhlaliException("Randevu zaten bu saatte.");
        }
        Doktor doktor = randevu.getDoktor();
        LocalDateTime yeniBitis = yeniBaslangic.plusMinutes(randevuSuresi(doktor));
        RandevuTalebi talep = new RandevuTalebi(doktor, yeniBaslangic, yeniBitis);
        kurallar.kontrolEt(talep);
        kanal.kanalKurali(talep);
        if (randevuRepository.hastaCakisanVarMi(randevu.getHasta(), yeniBaslangic, yeniBitis, IPTAL_VE_RED, randevu.getId())) {
            throw new KuralIhlaliException("Bu saatte başka bir randevunuz zaten var.");
        }
        gecis(OlayTuru.GUNCELLENDI, randevu, yapan,
                () -> randevu.getDurum().saatDegistir(randevu, yeniBaslangic, yeniBitis, onayGerekir));
    }

    // ---------- Doktor

    /** Hasta erken gelebilir: randevunun günü geldiyse işaretlenir. */
    public void geldiIsaretle(Doktor doktor, Integer randevuId) {
        Randevu randevu = ilgiliRandevu(doktor, randevuId);
        if (LocalDate.now().isBefore(randevu.getBaslangic().toLocalDate())) {
            throw new KuralIhlaliException("Randevu günü gelmeden 'geldi' işaretlenemez.");
        }
        gecis(OlayTuru.GELDI, randevu, doktor, () -> randevu.getDurum().geldiIsaretle(randevu));
    }

    public void gelmediIsaretle(Doktor doktor, Integer randevuId) {
        Randevu randevu = ilgiliRandevu(doktor, randevuId);
        if (LocalDateTime.now().isBefore(randevu.getBaslangic())) {
            throw new KuralIhlaliException("Randevu saati gelmeden 'gelmedi' işaretlenemez.");
        }
        gecis(OlayTuru.GELMEDI, randevu, doktor, () -> randevu.getDurum().gelmediIsaretle(randevu));
    }

    public void tamamla(Doktor doktor, Integer randevuId) {
        Randevu randevu = ilgiliRandevu(doktor, randevuId);
        gecis(OlayTuru.TAMAMLANDI, randevu, doktor, () -> randevu.getDurum().tamamla(randevu));
    }

    // ---------- Notlar

    /** Doktor kendi randevusunun muayene notunu, hasta muayene edildiyse (GELDI, TAMAMLANDI) yazar ya da düzeltir. */
    public void muayeneNotuYaz(Doktor doktor, Integer randevuId, String notMetni) {
        Randevu randevu = ilgiliRandevu(doktor, randevuId);
        if (!randevu.getDurum().notYazilabilir()) {
            throw new KuralIhlaliException("Muayene notu yalnızca muayene edilen randevuya yazılır.");
        }
        String metin = metin(notMetni, "Muayene notu", MUAYENE_NOTU_EN_FAZLA);
        if (metin == null) {
            throw new KuralIhlaliException("Muayene notu boş olamaz.");
        }
        MuayeneNotu mevcut = muayeneNotuRepository.findByRandevu(randevu).orElse(null);
        boolean guncelleme = mevcut != null;
        MuayeneNotu not = guncelleme ? mevcut : new MuayeneNotu();
        if (!guncelleme) {
            not.setRandevu(randevu);
        }
        not.setNotMetni(metin);
        muayeneNotuRepository.save(not);
        // Not metni kesinlikle işlem kaydına yazılmaz; yalnızca kim ne zaman işlem yaptı izi tutulur.
        islemKaydiServisi.kaydet(doktor, guncelleme ? "MUAYENE_NOTU_GUNCELLENDI" : "MUAYENE_NOTU_YAZILDI",
                "muayene_notu", not.getId(), null, null, null);
    }

    @Transactional(readOnly = true)
    public Optional<String> muayeneNotuOku(Kullanici okuyan, Integer randevuId) {
        return muayeneNotuRepository.findByRandevu(ilgiliRandevu(okuyan, randevuId)).map(MuayeneNotu::getNotMetni);
    }

    /** Hastanın kendi randevularına yazılmış muayene notları: randevu id → metin. */
    @Transactional(readOnly = true)
    public Map<Integer, String> muayeneNotlari(Hasta hasta) {
        return muayeneNotuRepository.findByRandevuHasta(hasta).stream()
                .collect(Collectors.toMap(n -> n.getRandevu().getId(), MuayeneNotu::getNotMetni));
    }

    @Transactional(readOnly = true)
    public String sikayetNotuOku(Kullanici okuyan, Integer randevuId) {
        return ilgiliRandevu(okuyan, randevuId).getHastaNotu();
    }

    // ---------- Yardımcılar

    /** Kırpar, boş metni null yapar, sınırı denetler. Satır sonu tarayıcıdaki gibi tek karakter sayılır. */
    private static String metin(String s, String alan, int enFazla) {
        String m = s == null || s.isBlank() ? null : s.replace("\r\n", "\n").strip();
        if (m != null && m.length() > enFazla) {
            throw new KuralIhlaliException(alan + " en fazla " + enFazla + " karakter olabilir.");
        }
        return m;
    }

    private Randevu bul(Integer randevuId) {
        return randevuRepository.findById(randevuId)
                .orElseThrow(() -> new KuralIhlaliException("Randevu bulunamadı."));
    }

    /**
     * Yalnızca randevunun hastası ya da doktoru geçer. Rol tabloları kullanici.id'yi paylaştığı için
     * admin veya personel hiçbir zaman bu iki kimlikten biri olamaz; başka bir hasta ya da doktor da olamaz.
     */
    private Randevu ilgiliRandevu(Kullanici kullanici, Integer randevuId) {
        Randevu randevu = bul(randevuId);
        Integer id = kullanici.getId();
        if (!id.equals(randevu.getHasta().getId()) && !id.equals(randevu.getDoktor().getId())) {
            throw new YetkisizErisimException();
        }
        return randevu;
    }

    private Doktor doktorBul(Integer doktorId) {
        return doktorRepository.findById(doktorId)
                .orElseThrow(() -> new KuralIhlaliException("Doktor bulunamadı."));
    }

    private static int randevuSuresi(Doktor doktor) {
        return doktor.getPoliklinik().getBrans().getRandevuSuresiDk();
    }

    /** Durum geçişini yapar ve olayı, geçişten önceki durumla birlikte yayınlar. */
    private void gecis(OlayTuru tur, Randevu randevu, Kullanici yapan, Runnable islem) {
        String eskiDurum = randevu.getDurum().getKod();
        LocalDateTime eskiBaslangic = randevu.getBaslangic();
        islem.run();
        olayYayinci.olayYayinla(new RandevuOlayi(tur, randevu, yapan, eskiDurum,
                tur == OlayTuru.GUNCELLENDI ? eskiBaslangic : null));
    }
}
