package com.yazilimmimarisi.hastaneyonetimsistemi.service;

import com.yazilimmimarisi.hastaneyonetimsistemi.dto.HesapFormu;
import com.yazilimmimarisi.hastaneyonetimsistemi.entity.Admin;
import com.yazilimmimarisi.hastaneyonetimsistemi.entity.Doktor;
import com.yazilimmimarisi.hastaneyonetimsistemi.entity.Kullanici;
import com.yazilimmimarisi.hastaneyonetimsistemi.entity.Personel;
import com.yazilimmimarisi.hastaneyonetimsistemi.entity.Poliklinik;
import com.yazilimmimarisi.hastaneyonetimsistemi.enums.AdminTipi;
import com.yazilimmimarisi.hastaneyonetimsistemi.exception.KuralIhlaliException;
import com.yazilimmimarisi.hastaneyonetimsistemi.repository.AdminRepository;
import com.yazilimmimarisi.hastaneyonetimsistemi.repository.DoktorRepository;
import com.yazilimmimarisi.hastaneyonetimsistemi.repository.KullaniciRepository;
import com.yazilimmimarisi.hastaneyonetimsistemi.repository.PersonelRepository;
import com.yazilimmimarisi.hastaneyonetimsistemi.repository.PoliklinikRepository;
import com.yazilimmimarisi.hastaneyonetimsistemi.security.OturumYoneticisi;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;

import static com.yazilimmimarisi.hastaneyonetimsistemi.util.Dogrulama.eposta;
import static com.yazilimmimarisi.hastaneyonetimsistemi.util.Dogrulama.telefon;
import static com.yazilimmimarisi.hastaneyonetimsistemi.util.Dogrulama.temiz;
import static com.yazilimmimarisi.hastaneyonetimsistemi.util.Dogrulama.zorunlu;

/**
 * Admin'in yönettiği hesaplar: doktor ve personel (admin), admin (süper admin). Yeni hesaplar şifresiz açılır;
 * geçici şifreyi zamanlanmış iş e-postayla gönderir. Hesaplar silinmez, pasife alınır.
 */
@Service
@Transactional
public class HesapServisi {

    private final KullaniciRepository kullaniciRepository;
    private final DoktorRepository doktorRepository;
    private final PersonelRepository personelRepository;
    private final AdminRepository adminRepository;
    private final PoliklinikRepository poliklinikRepository;
    private final OturumYoneticisi oturumYoneticisi;
    private final IslemKaydiServisi islemKaydiServisi;

    public HesapServisi(KullaniciRepository kullaniciRepository, DoktorRepository doktorRepository,
                        PersonelRepository personelRepository, AdminRepository adminRepository,
                        PoliklinikRepository poliklinikRepository, OturumYoneticisi oturumYoneticisi,
                        IslemKaydiServisi islemKaydiServisi) {
        this.kullaniciRepository = kullaniciRepository;
        this.doktorRepository = doktorRepository;
        this.personelRepository = personelRepository;
        this.adminRepository = adminRepository;
        this.poliklinikRepository = poliklinikRepository;
        this.oturumYoneticisi = oturumYoneticisi;
        this.islemKaydiServisi = islemKaydiServisi;
    }

    // ---------- Doktor

    @Transactional(readOnly = true)
    public List<Doktor> doktorlar() {
        return doktorRepository.hepsi();
    }

    @Transactional(readOnly = true)
    public Doktor doktor(Integer id) {
        return doktorRepository.findById(id).orElseThrow(() -> new KuralIhlaliException("Doktor bulunamadı."));
    }

    /** @return hatalar; boşsa hesap açıldı */
    public List<String> doktorEkle(Admin yapan, HesapFormu f) {
        return doktorYaz(yapan, new Doktor(), f);
    }

    public List<String> doktorGuncelle(Admin yapan, Integer id, HesapFormu f) {
        return doktorYaz(yapan, doktor(id), f);
    }

    private List<String> doktorYaz(Admin yapan, Doktor d, HesapFormu f) {
        List<String> hatalar = ortakHatalar(d, f);
        sicilHatalari(hatalar, d.getSicilNo(), temiz(f.getSicilNo()), doktorRepository::existsBySicilNo);
        if (f.getUnvan() == null) {
            hatalar.add("Unvan zorunlu.");
        }
        Poliklinik p = f.getPoliklinikId() == null ? null : poliklinikRepository.findById(f.getPoliklinikId()).orElse(null);
        if (p == null) {
            hatalar.add("Poliklinik seçilmeli.");
        } else if (!p.isAktif() && (d.getPoliklinik() == null || !p.getId().equals(d.getPoliklinik().getId()))) {
            hatalar.add("Pasif polikliniğe doktor atanamaz.");
        }
        if (hatalar.isEmpty()) {
            String eskiEposta = d.getEposta();
            ortakAlanlar(d, f);
            d.setSicilNo(temiz(f.getSicilNo()));
            d.setUnvan(f.getUnvan());
            d.setPoliklinik(p);
            doktorRepository.save(d);
            kayitIzi(yapan, d, "doktor", eskiEposta);
        }
        return hatalar;
    }

    // ---------- Personel

    @Transactional(readOnly = true)
    public List<Personel> personeller() {
        return personelRepository.findAllByOrderByAdAscSoyadAsc();
    }

    @Transactional(readOnly = true)
    public Personel personel(Integer id) {
        return personelRepository.findById(id).orElseThrow(() -> new KuralIhlaliException("Personel bulunamadı."));
    }

    public List<String> personelEkle(Admin yapan, HesapFormu f) {
        return personelYaz(yapan, new Personel(), f);
    }

    public List<String> personelGuncelle(Admin yapan, Integer id, HesapFormu f) {
        return personelYaz(yapan, personel(id), f);
    }

    private List<String> personelYaz(Admin yapan, Personel p, HesapFormu f) {
        List<String> hatalar = ortakHatalar(p, f);
        sicilHatalari(hatalar, p.getSicilNo(), temiz(f.getSicilNo()), personelRepository::existsBySicilNo);
        if (hatalar.isEmpty()) {
            String eskiEposta = p.getEposta();
            ortakAlanlar(p, f);
            p.setSicilNo(temiz(f.getSicilNo()));
            personelRepository.save(p);
            kayitIzi(yapan, p, "personel", eskiEposta);
        }
        return hatalar;
    }

    /** Yalnızca doktor hesabını pasife alır ya da açar; pasife alınca aktif oturumlarını sonlandırır. */
    public void doktorAktiflik(Admin yapan, Integer doktorId, boolean aktif) {
        Doktor d = doktor(doktorId);
        aktiflikUygula(yapan, d, "doktor", aktif);
    }

    /** Yalnızca personel hesabını pasife alır ya da açar; pasife alınca aktif oturumlarını sonlandırır. */
    public void personelAktiflik(Admin yapan, Integer personelId, boolean aktif) {
        Personel p = personel(personelId);
        aktiflikUygula(yapan, p, "personel", aktif);
    }

    // ---------- Admin (yalnızca süper admin)

    @Transactional(readOnly = true)
    public List<Admin> adminler() {
        return adminRepository.findAllByOrderByAdAscSoyadAsc();
    }

    /** Yeni admin her zaman ADMIN tipindedir; süper admin yalnızca veritabanından eklenir. */
    public List<String> adminEkle(Admin yapan, HesapFormu f) {
        Admin a = new Admin();
        List<String> hatalar = ortakHatalar(a, f);
        if (hatalar.isEmpty()) {
            ortakAlanlar(a, f);
            a.setAdminTipi(AdminTipi.ADMIN);
            adminRepository.save(a);
            islemKaydiServisi.kaydet(yapan, "ADMIN_EKLENDI", "admin", a.getId(), null, a.getEposta(), null);
        }
        return hatalar;
    }

    /** Normal admini pasife alır ya da tekrar açar. Süper admin değiştirilemez. */
    public void adminAktiflik(Admin yapan, Integer adminId, boolean aktif) {
        Admin a = adminRepository.findById(adminId).orElseThrow(() -> new KuralIhlaliException("Admin bulunamadı."));
        if (a.getAdminTipi() == AdminTipi.SUPER) {
            throw new KuralIhlaliException("Süper admin kaldırılamaz.");
        }
        aktiflikUygula(yapan, a, "admin", aktif);
    }

    // ---------- Geçici şifre

    /**
     * Süresi dolan geçici şifreyi yeniler: hesabı şifresiz bırakır, zamanlanmış iş bir dakika içinde yenisini gönderir.
     * Kendi şifresini belirlemiş hesaba uygulanmaz (onun yolu "Şifremi unuttum"). Admin hesabınınkini yalnızca süper
     * admin yeniler; süper admininki buradan yenilenemez.
     */
    public void geciciSifreYenile(Admin yapan, Integer kullaniciId) {
        Kullanici k = kullaniciRepository.findById(kullaniciId)
                .orElseThrow(() -> new KuralIhlaliException("Hesap bulunamadı."));
        if (k instanceof Admin a && (yapan.getAdminTipi() != AdminTipi.SUPER || a.getAdminTipi() == AdminTipi.SUPER)) {
            throw new KuralIhlaliException("Bu hesabın geçici şifresini yenileyemezsiniz.");
        }
        if (!k.isAktif()) {
            throw new KuralIhlaliException("Pasif hesaba geçici şifre gönderilmez.");
        }
        if (!k.isSifreGeciciMi()) {
            throw new KuralIhlaliException(k.getSifreHash() == null
                    ? "Geçici şifre zaten gönderilmek üzere."
                    : "Bu hesap kendi şifresini belirlemiş; \"Şifremi unuttum\" adımını kullanmalı.");
        }
        k.setSifreHash(null);
        k.setSifreGeciciMi(false);
        k.setGeciciSifreBitis(null);
        islemKaydiServisi.kaydet(yapan, "GECICI_SIFRE_YENILENDI", "kullanici", k.getId(), null, null, null);
    }

    /** Ekleme ve düzeltme izi; e-posta giriş adı olduğu için yalnızca değiştiyse yazılır ve eski oturumlar kapanır. */
    private void kayitIzi(Admin yapan, Kullanici k, String tablo, String eskiEposta) {
        boolean degisti = !k.getEposta().equals(eskiEposta);
        if (degisti) {
            oturumYoneticisi.oturumlariKapat(eskiEposta);
        }
        islemKaydiServisi.kaydet(yapan, eskiEposta == null ? "HESAP_EKLENDI" : "HESAP_GUNCELLENDI", tablo, k.getId(),
                degisti ? eskiEposta : null, degisti ? k.getEposta() : null, null);
    }

    private void aktiflikUygula(Admin yapan, Kullanici k, String tablo, boolean aktif) {
        boolean eski = k.isAktif();
        k.setAktif(aktif);
        if (!aktif) {
            oturumYoneticisi.oturumlariKapat(k.getEposta());
        }
        if (eski != aktif) {
            islemKaydiServisi.kaydet(yapan, aktif ? "HESAP_ACILDI" : "HESAP_PASIFE_ALINDI",
                    tablo, k.getId(), eski ? "AKTIF" : "PASIF", aktif ? "AKTIF" : "PASIF", null);
        }
    }

    // ---------- Ortak

    private List<String> ortakHatalar(Kullanici mevcut, HesapFormu f) {
        List<String> hatalar = new ArrayList<>();
        zorunlu(hatalar, temiz(f.getAd()), "Ad", 100);
        zorunlu(hatalar, temiz(f.getSoyad()), "Soyad", 100);
        String e = temiz(f.getEposta());
        eposta(hatalar, e);
        telefon(hatalar, temiz(f.getTelefon()));
        if (e != null && kullaniciRepository.findByEpostaIgnoreCase(e)
                .filter(k -> !k.getId().equals(mevcut.getId())).isPresent()) {
            hatalar.add("Bu e-posta başka bir hesapta kayıtlı.");
        }
        return hatalar;
    }

    private static void sicilHatalari(List<String> hatalar, String eski, String yeni,
                                      Predicate<String> varMi) {
        zorunlu(hatalar, yeni, "Sicil no", 50);
        if (yeni != null && !Objects.equals(eski, yeni) && varMi.test(yeni)) {
            hatalar.add("Bu sicil no başka bir hesapta kayıtlı.");
        }
    }

    private static void ortakAlanlar(Kullanici k, HesapFormu f) {
        k.setAd(temiz(f.getAd()));
        k.setSoyad(temiz(f.getSoyad()));
        k.setEposta(temiz(f.getEposta()));
        k.setTelefon(temiz(f.getTelefon()));
    }
}
