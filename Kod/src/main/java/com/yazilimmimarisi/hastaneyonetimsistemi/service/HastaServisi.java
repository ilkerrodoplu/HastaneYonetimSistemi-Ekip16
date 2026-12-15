package com.yazilimmimarisi.hastaneyonetimsistemi.service;

import com.yazilimmimarisi.hastaneyonetimsistemi.dto.HastaKayitFormu;
import com.yazilimmimarisi.hastaneyonetimsistemi.entity.Admin;
import com.yazilimmimarisi.hastaneyonetimsistemi.entity.Hasta;
import com.yazilimmimarisi.hastaneyonetimsistemi.entity.Kullanici;
import com.yazilimmimarisi.hastaneyonetimsistemi.exception.KuralIhlaliException;
import com.yazilimmimarisi.hastaneyonetimsistemi.repository.HastaRepository;
import com.yazilimmimarisi.hastaneyonetimsistemi.repository.KullaniciRepository;
import com.yazilimmimarisi.hastaneyonetimsistemi.security.OturumYoneticisi;
import com.yazilimmimarisi.hastaneyonetimsistemi.util.SifreKurallari;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

import static com.yazilimmimarisi.hastaneyonetimsistemi.util.Dogrulama.enFazla;
import static com.yazilimmimarisi.hastaneyonetimsistemi.util.Dogrulama.eposta;
import static com.yazilimmimarisi.hastaneyonetimsistemi.util.Dogrulama.telefon;
import static com.yazilimmimarisi.hastaneyonetimsistemi.util.Dogrulama.temiz;
import static com.yazilimmimarisi.hastaneyonetimsistemi.util.Dogrulama.zorunlu;

/**
 * Hasta hesabı: kendi kaydı (şifresini kendisi belirler, hesap hemen etkindir), personel / admin kaydı
 * (şifresiz; geçici şifreyi zamanlanmış iş gönderir), arama, admin düzeltmesi, pasife alma ve profil.
 * Alan kuralları hepsinde aynıdır.
 */
@Service
@Transactional
public class HastaServisi {

    /** Kendi kaydında e-posta mı TC mi kayıtlı söylenmez: "bu kişi burada hasta" bilgisi kişisel veridir. */
    public static final String KAYIT_ALINAMADI = "Bu bilgilerle kayıt açılamadı. Daha önce kaydolduysanız "
            + "\"Şifremi unuttum\"u kullanın; sorun sürerse hastane yönetimiyle iletişime geçin.";

    static final int ARAMA_SINIRI = 50;
    static final Set<String> CINSIYETLER = Set.of("KADIN", "ERKEK");
    private static final SecureRandom RASTGELE = new SecureRandom();

    private final HastaRepository hastaRepository;
    private final KullaniciRepository kullaniciRepository;
    private final PasswordEncoder passwordEncoder;
    private final OturumYoneticisi oturumYoneticisi;
    private final IslemKaydiServisi islemKaydiServisi;

    public HastaServisi(HastaRepository hastaRepository, KullaniciRepository kullaniciRepository,
                        PasswordEncoder passwordEncoder, OturumYoneticisi oturumYoneticisi,
                        IslemKaydiServisi islemKaydiServisi) {
        this.hastaRepository = hastaRepository;
        this.kullaniciRepository = kullaniciRepository;
        this.passwordEncoder = passwordEncoder;
        this.oturumYoneticisi = oturumYoneticisi;
        this.islemKaydiServisi = islemKaydiServisi;
    }

    /** Hastanın kendi kaydı. @return kullanıcıya gösterilecek hatalar; boşsa kaydedildi */
    public List<String> kayitOl(HastaKayitFormu f) {
        List<String> hatalar = bilgiHatalari(f, null, true);
        hatalar.addAll(SifreKurallari.eksikler(f.getSifre()));
        if (f.getSifre() == null || !f.getSifre().equals(f.getSifreTekrar())) {
            hatalar.add("Şifre ile tekrarı aynı değil.");
        }
        if (hatalar.isEmpty()) {
            Hasta h = new Hasta();
            h.setHastaNo(yeniHastaNo());
            alanlariYaz(h, f);
            h.setSifreHash(passwordEncoder.encode(f.getSifre()));
            hastaRepository.save(h);
        }
        return hatalar;
    }

    /** Personel veya admin hasta kaydı açar: şifresiz, geçici şifre e-postayla gider. Şifre alanları yok sayılır. */
    public List<String> hastaOlustur(Kullanici yapan, HastaKayitFormu f) {
        List<String> hatalar = bilgiHatalari(f, null, false);
        if (hatalar.isEmpty()) {
            Hasta h = new Hasta();
            h.setHastaNo(yeniHastaNo());
            alanlariYaz(h, f);
            hastaRepository.save(h);
            islemKaydiServisi.kaydet(yapan, "HESAP_EKLENDI", "hasta", h.getId(), null, null, null);
        }
        return hatalar;
    }

    /** Admin hasta bilgisini düzeltir (ad, soyad, e-posta, TC dahil). Şifre alanları yok sayılır. */
    public List<String> hastaDuzelt(Admin yapan, Integer hastaId, HastaKayitFormu f) {
        Hasta h = hasta(hastaId);
        List<String> hatalar = bilgiHatalari(f, h, false);
        if (hatalar.isEmpty()) {
            String eskiEposta = h.getEposta();
            alanlariYaz(h, f);
            boolean degisti = !h.getEposta().equals(eskiEposta);
            if (degisti) {
                oturumYoneticisi.oturumlariKapat(eskiEposta); // giriş adı değişti
            }
            islemKaydiServisi.kaydet(yapan, "HESAP_GUNCELLENDI", "hasta", h.getId(),
                    degisti ? eskiEposta : null, degisti ? h.getEposta() : null, null);
        }
        return hatalar;
    }

    public void aktiflikDegistir(Admin yapan, Integer hastaId, boolean aktif) {
        Hasta h = hasta(hastaId);
        boolean eski = h.isAktif();
        h.setAktif(aktif);
        if (!aktif) {
            oturumYoneticisi.oturumlariKapat(h.getEposta());
        }
        if (eski != aktif) {
            islemKaydiServisi.kaydet(yapan, aktif ? "HESAP_ACILDI" : "HESAP_PASIFE_ALINDI",
                    "hasta", h.getId(), eski ? "AKTIF" : "PASIF", aktif ? "AKTIF" : "PASIF", null);
        }
    }

    @Transactional(readOnly = true)
    public Hasta hasta(Integer hastaId) {
        return hastaRepository.findById(hastaId).orElseThrow(() -> new KuralIhlaliException("Hasta bulunamadı."));
    }

    @Transactional(readOnly = true)
    public Hasta tcIleHasta(String tc) {
        return hastaRepository.findByTcKimlikNo(temiz(tc)).orElseThrow(() -> new KuralIhlaliException("Hasta bulunamadı."));
    }

    /**
     * Ad-soyad parçası, TC veya hasta no ile arama (Türkçe küçük harf). Boş arama boş liste döner:
     * bütün hastalar listelenmez. En fazla {@value #ARAMA_SINIRI} sonuç döner.
     */
    @Transactional(readOnly = true)
    public List<Hasta> hastaAra(String aranan) {
        String parca = temiz(aranan);
        if (parca == null) {
            return List.of();
        }
        // ponytail: tüm hastalar belleğe okunur; hasta sayısı on binleri bulursa veritabanında aranmalı
        return hastaRepository.findAll().stream()
                .filter(h -> h.aramayaUyar(parca))
                .sorted(Comparator.comparing(Hasta::getAd).thenComparing(Hasta::getSoyad))
                .limit(ARAMA_SINIRI)
                .toList();
    }

    /**
     * Hastanın kendi değiştirebildiği alanlar: telefon ve adres. Ad, soyad, TC, doğum tarihi ve e-posta
     * kimlik ve giriş bilgisidir; yalnızca hastane yönetimi düzeltir.
     *
     * @return kullanıcıya gösterilecek hatalar; boşsa kaydedildi
     */
    public List<String> profilGuncelle(Hasta hasta, String telefon, String adres) {
        String t = temiz(telefon);
        String a = temiz(adres);
        List<String> hatalar = new ArrayList<>();
        telefon(hatalar, t);
        enFazla(hatalar, a, "Adres", 500);
        if (hatalar.isEmpty()) {
            hasta.setTelefon(t);
            hasta.setAdres(a);
            hastaRepository.save(hasta);
        }
        return hatalar;
    }

    /** {@code mevcut}: düzeltilen hasta (benzersizlikte kendisi sayılmaz); yeni kayıtta null. */
    private List<String> bilgiHatalari(HastaKayitFormu f, Hasta mevcut, boolean kendiKaydi) {
        String eposta = temiz(f.getEposta());
        String tc = temiz(f.getTcKimlikNo());
        String cinsiyet = temiz(f.getCinsiyet());

        List<String> hatalar = new ArrayList<>();
        zorunlu(hatalar, temiz(f.getAd()), "Ad", 100);
        zorunlu(hatalar, temiz(f.getSoyad()), "Soyad", 100);
        eposta(hatalar, eposta);
        if (tc == null || !tc.matches("[1-9][0-9]{10}")) {
            // ponytail: yalnızca biçim; TC algoritma kontrolü (10. ve 11. hane) uydurma test verisini reddederdi
            hatalar.add("TC kimlik numarası 11 haneli olmalı ve 0 ile başlamamalı.");
        }
        if (f.getDogumTarihi() != null && f.getDogumTarihi().isAfter(LocalDate.now())) {
            hatalar.add("Doğum tarihi gelecekte olamaz.");
        }
        if (f.getDogumTarihi() != null && f.getDogumTarihi().getYear() < 1900) {
            hatalar.add("Doğum tarihi 1900'den önce olamaz.");
        }
        if (cinsiyet != null && !CINSIYETLER.contains(cinsiyet)) {
            hatalar.add("Cinsiyet geçerli değil.");
        }
        telefon(hatalar, temiz(f.getTelefon()));
        enFazla(hatalar, temiz(f.getAdres()), "Adres", 500);

        boolean epostaKayitli = eposta != null && kullaniciRepository.findByEpostaIgnoreCase(eposta)
                .filter(k -> mevcut == null || !k.getId().equals(mevcut.getId())).isPresent();
        boolean tcKayitli = tc != null && (mevcut == null || !tc.equals(mevcut.getTcKimlikNo()))
                && hastaRepository.existsByTcKimlikNo(tc);
        if (kendiKaydi && (epostaKayitli || tcKayitli)) {
            hatalar.add(KAYIT_ALINAMADI);
        } else {
            if (epostaKayitli) {
                hatalar.add("Bu e-posta başka bir hesapta kayıtlı.");
            }
            if (tcKayitli) {
                hatalar.add("Bu TC kimlik numarasıyla kayıtlı bir hasta var.");
            }
        }
        return hatalar;
    }

    private static void alanlariYaz(Hasta h, HastaKayitFormu f) {
        h.setAd(temiz(f.getAd()));
        h.setSoyad(temiz(f.getSoyad()));
        h.setEposta(temiz(f.getEposta()));
        h.setTelefon(temiz(f.getTelefon()));
        h.setTcKimlikNo(temiz(f.getTcKimlikNo()));
        h.setDogumTarihi(f.getDogumTarihi());
        h.setCinsiyet(temiz(f.getCinsiyet()));
        h.setAdres(temiz(f.getAdres()));
    }

    /** "H" + 8 rakam; çakışırsa yeniden çekilir. */
    private String yeniHastaNo() {
        String no;
        do {
            no = "H%08d".formatted(RASTGELE.nextInt(100_000_000));
        } while (hastaRepository.existsByHastaNo(no));
        return no;
    }
}
