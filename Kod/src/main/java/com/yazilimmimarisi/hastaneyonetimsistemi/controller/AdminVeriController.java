package com.yazilimmimarisi.hastaneyonetimsistemi.controller;

import com.yazilimmimarisi.hastaneyonetimsistemi.dto.HastaKayitFormu;
import com.yazilimmimarisi.hastaneyonetimsistemi.dto.HesapFormu;
import com.yazilimmimarisi.hastaneyonetimsistemi.entity.Admin;
import com.yazilimmimarisi.hastaneyonetimsistemi.entity.Doktor;
import com.yazilimmimarisi.hastaneyonetimsistemi.entity.Hasta;
import com.yazilimmimarisi.hastaneyonetimsistemi.entity.Kullanici;
import com.yazilimmimarisi.hastaneyonetimsistemi.entity.Personel;
import com.yazilimmimarisi.hastaneyonetimsistemi.enums.AdminTipi;
import com.yazilimmimarisi.hastaneyonetimsistemi.enums.Gun;
import com.yazilimmimarisi.hastaneyonetimsistemi.enums.Unvan;
import com.yazilimmimarisi.hastaneyonetimsistemi.security.GizliId;
import com.yazilimmimarisi.hastaneyonetimsistemi.service.HastaServisi;
import com.yazilimmimarisi.hastaneyonetimsistemi.service.HesapServisi;
import com.yazilimmimarisi.hastaneyonetimsistemi.service.KurumsalVeriServisi;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import static com.yazilimmimarisi.hastaneyonetimsistemi.controller.IslemSonucu.yap;
import static com.yazilimmimarisi.hastaneyonetimsistemi.security.IdSifreleme.gizle;

/**
 * Admin kurumsal veri ekranları: branş, poliklinik, doktor (ve çalışma saatleri), personel ve hasta kayıtları.
 * Kayıtlar silinmez, pasife alınır; yalnızca çalışma saati satırı gerçekten silinir.
 */
@Controller
@RequestMapping("/admin")
public class AdminVeriController {

    static final String GECICI_SIFRE_YENILENDI = "Yeni geçici şifre bir dakika içinde hesabın e-postasına gönderilecek.";

    private final KurumsalVeriServisi kurumsalVeriServisi;
    private final HesapServisi hesapServisi;
    private final HastaServisi hastaServisi;

    public AdminVeriController(KurumsalVeriServisi kurumsalVeriServisi, HesapServisi hesapServisi,
                               HastaServisi hastaServisi) {
        this.kurumsalVeriServisi = kurumsalVeriServisi;
        this.hesapServisi = hesapServisi;
        this.hastaServisi = hastaServisi;
    }

    @ModelAttribute("superAdmin")
    public boolean superAdmin(Admin admin) {
        return admin.getAdminTipi() == AdminTipi.SUPER;
    }

    // ---------- Branş

    @GetMapping("/branslar")
    public String branslar(Model model) {
        model.addAttribute("branslar", kurumsalVeriServisi.branslar());
        return "admin/branslar";
    }

    @PostMapping("/branslar")
    public String bransEkle(@RequestParam(required = false) String ad,
                            @RequestParam(required = false) Integer randevuSuresiDk, RedirectAttributes y) {
        return yap(y, "/admin/branslar", "Branş eklendi.", () -> kurumsalVeriServisi.bransEkle(ad, randevuSuresiDk));
    }

    @PostMapping("/branslar/{id}")
    public String bransGuncelle(@PathVariable @GizliId("brans") Integer id, @RequestParam(required = false) String ad,
                                @RequestParam(required = false) Integer randevuSuresiDk, RedirectAttributes y) {
        return yap(y, "/admin/branslar", "Branş güncellendi.",
                () -> kurumsalVeriServisi.bransGuncelle(id, ad, randevuSuresiDk));
    }

    @PostMapping("/branslar/{id}/aktif")
    public String bransAktif(@PathVariable @GizliId("brans") Integer id, @RequestParam boolean aktif, RedirectAttributes y) {
        return yap(y, "/admin/branslar", aktif ? "Branş aktifleştirildi." : "Branş pasife alındı.",
                () -> kurumsalVeriServisi.bransAktiflik(id, aktif));
    }

    // ---------- Poliklinik

    @GetMapping("/poliklinikler")
    public String poliklinikler(Model model) {
        model.addAttribute("poliklinikler", kurumsalVeriServisi.poliklinikler());
        model.addAttribute("branslar", kurumsalVeriServisi.branslar());
        return "admin/poliklinikler";
    }

    @PostMapping("/poliklinikler")
    public String poliklinikEkle(@RequestParam(required = false) @GizliId("brans") Integer bransId,
                                 @RequestParam(required = false) String ad,
                                 @RequestParam(required = false) String konum, RedirectAttributes y) {
        return yap(y, "/admin/poliklinikler", "Poliklinik eklendi.",
                () -> kurumsalVeriServisi.poliklinikEkle(bransId, ad, konum));
    }

    @PostMapping("/poliklinikler/{id}")
    public String poliklinikGuncelle(@PathVariable @GizliId("poliklinik") Integer id,
                                     @RequestParam(required = false) @GizliId("brans") Integer bransId,
                                     @RequestParam(required = false) String ad,
                                     @RequestParam(required = false) String konum, RedirectAttributes y) {
        return yap(y, "/admin/poliklinikler", "Poliklinik güncellendi.",
                () -> kurumsalVeriServisi.poliklinikGuncelle(id, bransId, ad, konum));
    }

    @PostMapping("/poliklinikler/{id}/aktif")
    public String poliklinikAktif(@PathVariable @GizliId("poliklinik") Integer id,
                                  @RequestParam boolean aktif, RedirectAttributes y) {
        return yap(y, "/admin/poliklinikler", aktif ? "Poliklinik aktifleştirildi." : "Poliklinik pasife alındı.",
                () -> kurumsalVeriServisi.poliklinikAktiflik(id, aktif));
    }

    // ---------- Doktor

    @GetMapping("/doktorlar")
    public String doktorlar(Model model) {
        model.addAttribute("doktorlar", hesapServisi.doktorlar());
        return "admin/doktorlar";
    }

    @GetMapping("/doktorlar/yeni")
    public String doktorYeni(Model model) {
        return doktorFormu(model, null, HesapFormu::new);
    }

    @PostMapping("/doktorlar")
    public String doktorEkle(Admin admin, @ModelAttribute HesapFormu form, BindingResult baglama, RedirectAttributes y) {
        List<String> hatalar = new ArrayList<>();
        if (baglama.hasFieldErrors("unvan")) {
            hatalar.add("Unvan geçerli değil.");
        }
        if (hatalar.isEmpty()) {
            hatalar.addAll(hesapServisi.doktorEkle(admin, form));
        }
        return hesapSonucu(y, form, hatalar, "/admin/doktorlar/yeni", "/admin/doktorlar",
                "Doktor eklendi. Geçici şifre e-postasına gönderilecek.");
    }

    @GetMapping("/doktorlar/{id}")
    public String doktorDuzenle(@PathVariable @GizliId("doktor") Integer id, Model model) {
        Doktor d = hesapServisi.doktor(id);
        return doktorFormu(model, d, () -> {
            HesapFormu f = hesapFormu(d);
            f.setSicilNo(d.getSicilNo());
            f.setUnvan(d.getUnvan());
            f.setPoliklinikId(d.getPoliklinik().getId());
            return f;
        });
    }

    @PostMapping("/doktorlar/{id}")
    public String doktorGuncelle(Admin admin, @PathVariable @GizliId("doktor") Integer id,
                                 @ModelAttribute HesapFormu form, BindingResult baglama, RedirectAttributes y) {
        List<String> hatalar = new ArrayList<>();
        if (baglama.hasFieldErrors("unvan")) {
            hatalar.add("Unvan geçerli değil.");
        }
        if (hatalar.isEmpty()) {
            hatalar.addAll(hesapServisi.doktorGuncelle(admin, id, form));
        }
        return hesapSonucu(y, form, hatalar, "/admin/doktorlar/" + gizle("doktor", id),
                "/admin/doktorlar", "Doktor bilgileri güncellendi.");
    }

    @PostMapping("/doktorlar/{id}/gecici-sifre")
    public String doktorGeciciSifre(Admin admin, @PathVariable @GizliId("doktor") Integer id, RedirectAttributes y) {
        return yap(y, "/admin/doktorlar/" + gizle("doktor", id), GECICI_SIFRE_YENILENDI,
                () -> hesapServisi.geciciSifreYenile(admin, id));
    }

    @PostMapping("/doktorlar/{id}/aktif")
    public String doktorAktif(Admin admin, @PathVariable @GizliId("doktor") Integer id,
                              @RequestParam boolean aktif, RedirectAttributes y) {
        return yap(y, "/admin/doktorlar", aktif ? "Doktor hesabı aktifleştirildi." : "Doktor hesabı pasife alındı.",
                () -> hesapServisi.doktorAktiflik(admin, id, aktif));
    }

    private String doktorFormu(Model model, Doktor doktor, Supplier<HesapFormu> bos) {
        model.addAttribute("doktor", doktor);
        model.addAttribute("poliklinikler", kurumsalVeriServisi.poliklinikler());
        model.addAttribute("unvanlar", Unvan.values());
        if (!model.containsAttribute("form")) {
            model.addAttribute("form", bos.get());
        }
        return "admin/doktor-form";
    }

    // ---------- Çalışma saatleri

    @GetMapping("/doktorlar/{id}/calisma-saatleri")
    public String calismaSaatleri(@PathVariable @GizliId("doktor") Integer id, Model model) {
        model.addAttribute("doktor", hesapServisi.doktor(id));
        model.addAttribute("calismaSaatleri", kurumsalVeriServisi.calismaSaatleri(id));
        model.addAttribute("gunler", Gun.values());
        model.addAttribute("bugun", LocalDate.now());
        return "admin/calisma-saatleri";
    }

    /** Haftalık satır için {@code gun}, tek güne özel satır için {@code tarih}; tam biri. */
    @PostMapping("/doktorlar/{id}/calisma-saatleri")
    public String calismaSaatiEkle(@PathVariable @GizliId("doktor") Integer id,
                                   @RequestParam(required = false) Gun gun,
                                   @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate tarih,
                                   @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime baslangicSaati,
                                   @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime bitisSaati,
                                   RedirectAttributes y) {
        return yap(y, "/admin/doktorlar/" + gizle("doktor", id) + "/calisma-saatleri", "Çalışma saati eklendi.",
                () -> kurumsalVeriServisi.calismaSaatiEkle(id, gun, tarih, baslangicSaati, bitisSaati));
    }

    @PostMapping("/doktorlar/{id}/calisma-saatleri/kopyala")
    public String calismaSaatiKopyala(@PathVariable @GizliId("doktor") Integer id,
                                      @RequestParam(required = false) Gun kaynakGun,
                                      @RequestParam(required = false) List<Gun> hedefGunler,
                                      RedirectAttributes y) {
        return yap(y, "/admin/doktorlar/" + gizle("doktor", id) + "/calisma-saatleri",
                "Çalışma saatleri seçilen günlere kopyalandı.",
                () -> kurumsalVeriServisi.calismaSaatiKopyala(id, kaynakGun, hedefGunler));
    }

    @PostMapping("/doktorlar/{id}/calisma-saatleri/{satirId}/sil")
    public String calismaSaatiSil(@PathVariable @GizliId("doktor") Integer id,
                                  @PathVariable @GizliId("saat") Integer satirId, RedirectAttributes y) {
        return yap(y, "/admin/doktorlar/" + gizle("doktor", id) + "/calisma-saatleri", "Çalışma saati silindi.",
                () -> kurumsalVeriServisi.calismaSaatiSil(id, satirId));
    }

    // ---------- Personel

    @GetMapping("/personeller")
    public String personeller(Model model) {
        model.addAttribute("personeller", hesapServisi.personeller());
        return "admin/personeller";
    }

    @GetMapping("/personeller/yeni")
    public String personelYeni(Model model) {
        return personelFormu(model, null, HesapFormu::new);
    }

    @PostMapping("/personeller")
    public String personelEkle(Admin admin, @ModelAttribute HesapFormu form, RedirectAttributes y) {
        return hesapSonucu(y, form, hesapServisi.personelEkle(admin, form), "/admin/personeller/yeni", "/admin/personeller",
                "Personel eklendi. Geçici şifre e-postasına gönderilecek.");
    }

    @GetMapping("/personeller/{id}")
    public String personelDuzenle(@PathVariable @GizliId("personel") Integer id, Model model) {
        Personel p = hesapServisi.personel(id);
        return personelFormu(model, p, () -> {
            HesapFormu f = hesapFormu(p);
            f.setSicilNo(p.getSicilNo());
            return f;
        });
    }

    @PostMapping("/personeller/{id}")
    public String personelGuncelle(Admin admin, @PathVariable @GizliId("personel") Integer id,
                                   @ModelAttribute HesapFormu form, RedirectAttributes y) {
        return hesapSonucu(y, form, hesapServisi.personelGuncelle(admin, id, form), "/admin/personeller/" + gizle("personel", id),
                "/admin/personeller", "Personel bilgileri güncellendi.");
    }

    @PostMapping("/personeller/{id}/gecici-sifre")
    public String personelGeciciSifre(Admin admin, @PathVariable @GizliId("personel") Integer id, RedirectAttributes y) {
        return yap(y, "/admin/personeller/" + gizle("personel", id), GECICI_SIFRE_YENILENDI,
                () -> hesapServisi.geciciSifreYenile(admin, id));
    }

    @PostMapping("/personeller/{id}/aktif")
    public String personelAktif(Admin admin, @PathVariable @GizliId("personel") Integer id,
                                @RequestParam boolean aktif, RedirectAttributes y) {
        return yap(y, "/admin/personeller", aktif ? "Personel hesabı aktifleştirildi." : "Personel hesabı pasife alındı.",
                () -> hesapServisi.personelAktiflik(admin, id, aktif));
    }

    private String personelFormu(Model model, Personel personel, Supplier<HesapFormu> bos) {
        model.addAttribute("personel", personel);
        if (!model.containsAttribute("form")) {
            model.addAttribute("form", bos.get());
        }
        return "admin/personel-form";
    }

    // ---------- Hasta

    @GetMapping("/hastalar")
    public String hastalar(Model model) {
        model.addAttribute("hastalar", List.of());
        return "admin/hastalar";
    }

    /** Arama POST ile: aranan TC adres satırına, tarayıcı geçmişine ve sunucu günlüğüne düşmez. */
    @PostMapping("/hastalar/ara")
    public String hastaAra(@RequestParam(required = false) String ara, Model model) {
        model.addAttribute("ara", ara);
        model.addAttribute("hastalar", hastaServisi.hastaAra(ara));
        return "admin/hastalar";
    }

    @GetMapping("/hastalar/yeni")
    public String hastaYeni(Model model) {
        return hastaFormu(model, null, HastaKayitFormu::new);
    }

    @PostMapping("/hastalar")
    public String hastaEkle(Admin admin, @ModelAttribute HastaKayitFormu form, BindingResult baglama, RedirectAttributes y) {
        List<String> hatalar = new ArrayList<>();
        if (baglama.hasFieldErrors("dogumTarihi")) {
            hatalar.add("Doğum tarihi geçerli değil.");
        }
        if (hatalar.isEmpty()) {
            hatalar.addAll(hastaServisi.hastaOlustur(admin, form));
        }
        String kart = hatalar.isEmpty() ? "/admin/hastalar/" + gizle("hasta", hastaServisi.tcIleHasta(form.getTcKimlikNo()).getId()) : null;
        return hesapSonucu(y, form, hatalar, "/admin/hastalar/yeni", kart,
                "Hasta kaydedildi. Geçici şifre e-postasına gönderilecek.");
    }

    /** Admin TC'yi açık görür ve düzeltir (personel listelerde yalnızca maskeli görür). */
    @GetMapping("/hastalar/{id}")
    public String hastaDuzenle(@PathVariable @GizliId("hasta") Integer id, Model model) {
        Hasta h = hastaServisi.hasta(id);
        return hastaFormu(model, h, () -> {
            HastaKayitFormu f = new HastaKayitFormu();
            f.setAd(h.getAd());
            f.setSoyad(h.getSoyad());
            f.setEposta(h.getEposta());
            f.setTelefon(h.getTelefon());
            f.setTcKimlikNo(h.getTcKimlikNo());
            f.setDogumTarihi(h.getDogumTarihi());
            f.setCinsiyet(h.getCinsiyet());
            f.setAdres(h.getAdres());
            return f;
        });
    }

    @PostMapping("/hastalar/{id}")
    public String hastaGuncelle(Admin admin, @PathVariable @GizliId("hasta") Integer id,
                                @ModelAttribute HastaKayitFormu form, BindingResult baglama, RedirectAttributes y) {
        List<String> hatalar = new ArrayList<>();
        if (baglama.hasFieldErrors("dogumTarihi")) {
            hatalar.add("Doğum tarihi geçerli değil.");
        }
        if (hatalar.isEmpty()) {
            hatalar.addAll(hastaServisi.hastaDuzelt(admin, id, form));
        }
        return hesapSonucu(y, form, hatalar, "/admin/hastalar/" + gizle("hasta", id),
                "/admin/hastalar/" + gizle("hasta", id), "Hasta bilgileri güncellendi.");
    }

    @PostMapping("/hastalar/{id}/gecici-sifre")
    public String hastaGeciciSifre(Admin admin, @PathVariable @GizliId("hasta") Integer id, RedirectAttributes y) {
        return yap(y, "/admin/hastalar/" + gizle("hasta", id), GECICI_SIFRE_YENILENDI,
                () -> hesapServisi.geciciSifreYenile(admin, id));
    }

    @PostMapping("/hastalar/{id}/aktif")
    public String hastaAktif(Admin admin, @PathVariable @GizliId("hasta") Integer id,
                             @RequestParam boolean aktif, RedirectAttributes y) {
        return yap(y, "/admin/hastalar/" + gizle("hasta", id),
                aktif ? "Hasta hesabı aktifleştirildi." : "Hasta hesabı pasife alındı.",
                () -> hastaServisi.aktiflikDegistir(admin, id, aktif));
    }

    private String hastaFormu(Model model, Hasta hasta, Supplier<HastaKayitFormu> bos) {
        model.addAttribute("hasta", hasta);
        if (!model.containsAttribute("form")) {
            model.addAttribute("form", bos.get());
        }
        return "admin/hasta-form";
    }

    // ---------- Ortak

    private static HesapFormu hesapFormu(Kullanici k) {
        HesapFormu f = new HesapFormu();
        f.setAd(k.getAd());
        f.setSoyad(k.getSoyad());
        f.setEposta(k.getEposta());
        f.setTelefon(k.getTelefon());
        return f;
    }

    /** Hata varsa formu ve hataları forma geri taşır; yoksa başarı mesajıyla listeye döner. */
    private static String hesapSonucu(RedirectAttributes y, Object form, List<String> hatalar,
                                      String formAdresi, String basariAdresi, String basari) {
        if (!hatalar.isEmpty()) {
            y.addFlashAttribute("form", form);
            y.addFlashAttribute("hatalar", hatalar);
            return "redirect:" + formAdresi;
        }
        y.addFlashAttribute("basari", basari);
        return "redirect:" + basariAdresi;
    }
}
