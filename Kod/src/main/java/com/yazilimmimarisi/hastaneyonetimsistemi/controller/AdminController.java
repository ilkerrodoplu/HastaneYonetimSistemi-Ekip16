package com.yazilimmimarisi.hastaneyonetimsistemi.controller;

import com.yazilimmimarisi.hastaneyonetimsistemi.dto.HesapFormu;
import com.yazilimmimarisi.hastaneyonetimsistemi.dto.RandevuSatiri;
import com.yazilimmimarisi.hastaneyonetimsistemi.entity.Admin;
import com.yazilimmimarisi.hastaneyonetimsistemi.entity.Izin;
import com.yazilimmimarisi.hastaneyonetimsistemi.entity.durum.RandevuDurumuConverter;
import com.yazilimmimarisi.hastaneyonetimsistemi.enums.AdminTipi;
import com.yazilimmimarisi.hastaneyonetimsistemi.security.GizliId;
import com.yazilimmimarisi.hastaneyonetimsistemi.service.HesapServisi;
import com.yazilimmimarisi.hastaneyonetimsistemi.service.IslemKaydiServisi;
import com.yazilimmimarisi.hastaneyonetimsistemi.service.KurumsalVeriServisi;
import com.yazilimmimarisi.hastaneyonetimsistemi.service.RandevuFacade;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static com.yazilimmimarisi.hastaneyonetimsistemi.controller.IslemSonucu.SAAT_DOLDU;
import static com.yazilimmimarisi.hastaneyonetimsistemi.controller.IslemSonucu.yap;
import static com.yazilimmimarisi.hastaneyonetimsistemi.security.IdSifreleme.gizle;

/**
 * Admin ekranları (randevu tarafı): özet, onay bekleyenler, onay / red / iptal, bütün randevular, doktor yoğunluğu,
 * izin kararları, işlem kayıtları ve (yalnızca süper admin, /admin/adminler) admin hesapları.
 * Listeler notsuz RandevuSatiri'dir.
 */
@Controller
@RequestMapping("/admin")
public class AdminController {

    private final RandevuFacade randevuFacade;
    private final KurumsalVeriServisi kurumsalVeriServisi;
    private final HesapServisi hesapServisi;
    private final IslemKaydiServisi islemKaydiServisi;

    public AdminController(RandevuFacade randevuFacade, KurumsalVeriServisi kurumsalVeriServisi,
                           HesapServisi hesapServisi, IslemKaydiServisi islemKaydiServisi) {
        this.randevuFacade = randevuFacade;
        this.kurumsalVeriServisi = kurumsalVeriServisi;
        this.hesapServisi = hesapServisi;
        this.islemKaydiServisi = islemKaydiServisi;
    }

    /** Menüde "Adminler" bağlantısını yalnızca süper admine göstermek için. */
    @ModelAttribute("superAdmin")
    public boolean superAdmin(Admin admin) {
        return admin.getAdminTipi() == AdminTipi.SUPER;
    }

    @GetMapping
    public String ozet(Model model) {
        model.addAttribute("onayBekleyenSayisi", randevuFacade.onayBekleyenSayisi());
        model.addAttribute("bekleyenIzinSayisi", kurumsalVeriServisi.bekleyenIzinSayisi());
        return "admin/anasayfa";
    }

    // ---------- Randevular

    @GetMapping("/onay-bekleyenler")
    public String onayBekleyenler(Model model) {
        model.addAttribute("randevular", randevuFacade.onayBekleyenler());
        return "admin/onay-bekleyenler";
    }

    @PostMapping("/randevular/{id}/onayla")
    public String onayla(Admin admin, @PathVariable @GizliId("randevu") Integer id, RedirectAttributes y) {
        return yap(y, "/admin/onay-bekleyenler", "Randevu onaylandı; hastaya bildirim gitti.",
                () -> randevuFacade.onayla(admin, id));
    }

    @PostMapping("/randevular/{id}/reddet")
    public String reddet(Admin admin, @PathVariable @GizliId("randevu") Integer id, RedirectAttributes y) {
        return yap(y, "/admin/onay-bekleyenler", "Randevu reddedildi; hastaya bildirim gitti.",
                () -> randevuFacade.reddet(admin, id));
    }

    @GetMapping("/randevular/{id}/saat")
    public String saatSec(Admin admin, @PathVariable @GizliId("randevu") Integer id,
                          @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate tarih,
                          Model model, RedirectAttributes y) {
        RandevuSatiri r = randevuFacade.randevuSatiri(admin, id);
        if (!r.isSaatDegistirilebilir()) {
            y.addFlashAttribute("hata", "Bu durumdaki randevunun saati değiştirilemez.");
            return "redirect:/admin/randevular?tarih=" + r.getBaslangic().toLocalDate();
        }
        LocalDate gun = tarih == null ? r.getBaslangic().toLocalDate() : tarih;
        model.addAttribute("randevu", r);
        model.addAttribute("tarih", gun);
        model.addAttribute("enErken", LocalDate.now());
        model.addAttribute("enGec", randevuFacade.sonRandevuGunu());
        model.addAttribute("saatler", randevuFacade.bankoUygunSaatler(r.getDoktorId(), gun));
        return "admin/randevu-saat";
    }

    @PostMapping("/randevular/{id}/saat")
    public String saatDegistir(Admin admin, @PathVariable @GizliId("randevu") Integer id,
                               @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime baslangic,
                               RedirectAttributes y) {
        String sonuc = yap(y, "/admin/randevular/" + gizle("randevu", id) + "/saat?tarih=" + baslangic.toLocalDate(),
                "Randevunun saati değişti; hastaya bildirim gitti.", SAAT_DOLDU,
                () -> randevuFacade.randevuGuncelle(admin, id, baslangic));
        return y.getFlashAttributes().containsKey("basari")
                ? "redirect:/admin/randevular?tarih=" + baslangic.toLocalDate() : sonuc;
    }

    @PostMapping("/randevular/{id}/iptal")
    public String iptal(Admin admin, @PathVariable @GizliId("randevu") Integer id,
                        @RequestParam(required = false) String neden,
                        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate tarih,
                        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate bitis,
                        RedirectAttributes y) {
        String hedef = "/admin/randevular";
        if (tarih != null) {
            hedef += "?tarih=" + tarih + (bitis != null && !bitis.isBefore(tarih) ? "&bitis=" + bitis : "");
        }
        return yap(y, hedef, "Randevu iptal edildi; hastaya bildirim gitti.",
                () -> randevuFacade.iptalEt(admin, id, neden));
    }

    @GetMapping({"/randevular", "/randevular/ara"}) // ara: süzgeç sonucunun adresi elle açılırsa liste gelsin
    public String randevular(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate tarih,
                             @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate bitis,
                             @RequestParam(required = false) @GizliId("doktor") Integer doktorId,
                             @RequestParam(required = false) String durum, Model model) {
        return randevuListesi(tarih, bitis, doktorId, null, durum, model);
    }

    /** Süzgeç formu POST ile: hasta adı veya TC adres satırına, tarayıcı geçmişine ve sunucu günlüğüne düşmez. */
    @PostMapping("/randevular/ara")
    public String randevuAra(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate tarih,
                             @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate bitis,
                             @RequestParam(required = false) @GizliId("doktor") Integer doktorId,
                             @RequestParam(required = false) String hasta,
                             @RequestParam(required = false) String durum, Model model) {
        return randevuListesi(tarih, bitis, doktorId, hasta, durum, model);
    }

    /** [tarih, bitis] günleri; tarih yoksa bugün, bitiş yoksa (ya da başlangıçtan önceyse) tek gün. */
    private String randevuListesi(LocalDate tarih, LocalDate bitis, Integer doktorId, String hasta, String durum,
                                  Model model) {
        LocalDate bugun = LocalDate.now();
        LocalDate bas = tarih == null ? bugun : tarih;
        LocalDate bit = bitis == null || bitis.isBefore(bas) ? bas : randevuFacade.aralikSinirla(bas, bitis);
        model.addAttribute("bugun", bugun);
        model.addAttribute("tarih", bas);
        model.addAttribute("bitis", bit);
        model.addAttribute("gunSayisi", ChronoUnit.DAYS.between(bas, bit) + 1);
        model.addAttribute("doktorId", doktorId);
        model.addAttribute("hastaAranan", hasta);
        model.addAttribute("durum", durum);
        model.addAttribute("doktorlar", hesapServisi.doktorlar());
        model.addAttribute("durumlar", RandevuDurumuConverter.hepsi());
        model.addAttribute("randevular", randevuFacade.randevuAra(bas, bit, doktorId, hasta, durum));
        return "admin/randevular";
    }

    /** Varsayılan: bugünden itibaren 7 gün. */
    @GetMapping("/yogunluk")
    public String yogunluk(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate bas,
                           @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate bit,
                           Model model) {
        LocalDate b = bas == null ? LocalDate.now() : bas;
        LocalDate s = bit == null || bit.isBefore(b) ? b.plusDays(6) : randevuFacade.aralikSinirla(b, bit);
        model.addAttribute("bas", b);
        model.addAttribute("bit", s);
        model.addAttribute("doktorlar", randevuFacade.doktorYogunlugu(b, s));
        return "admin/yogunluk";
    }

    // ---------- İşlem kayıtları (denetim izi)

    @GetMapping("/islem-kayitlari")
    public String islemKayitlari(@RequestParam(required = false) String tablo, Model model) {
        model.addAttribute("tablo", tablo);
        model.addAttribute("kayitlar", islemKaydiServisi.sonKayitlar(tablo));
        return "admin/islem-kayitlari";
    }

    // ---------- İzinler

    @GetMapping("/izinler")
    public String izinler(Model model) {
        List<Izin> izinler = kurumsalVeriServisi.bekleyenIzinler();
        model.addAttribute("izinler", izinler);
        model.addAttribute("cakisanRandevular", randevuFacade.izinlerleCakisanlar(izinler));
        return "admin/izinler";
    }

    @PostMapping("/izinler/{id}/onayla")
    public String izinOnayla(Admin admin, @PathVariable @GizliId("izin") Integer id, RedirectAttributes y) {
        return yap(y, "/admin/izinler", "İzin onaylandı.", () -> kurumsalVeriServisi.izinKarari(admin, id, true));
    }

    @PostMapping("/izinler/{id}/reddet")
    public String izinReddet(Admin admin, @PathVariable @GizliId("izin") Integer id, RedirectAttributes y) {
        return yap(y, "/admin/izinler", "İzin reddedildi.", () -> kurumsalVeriServisi.izinKarari(admin, id, false));
    }

    // ---------- Adminler (GuvenlikAyari: yalnızca SUPER_ADMIN)

    @GetMapping("/adminler")
    public String adminler(Model model) {
        model.addAttribute("adminler", hesapServisi.adminler());
        if (!model.containsAttribute("form")) {
            model.addAttribute("form", new HesapFormu());
        }
        return "admin/adminler";
    }

    @PostMapping("/adminler")
    public String adminEkle(Admin admin, @ModelAttribute HesapFormu form, RedirectAttributes y) {
        List<String> hatalar = hesapServisi.adminEkle(admin, form);
        if (hatalar.isEmpty()) {
            y.addFlashAttribute("basari", "Admin eklendi. Geçici şifre e-postasına gönderilecek.");
        } else {
            y.addFlashAttribute("form", form);
            y.addFlashAttribute("hatalar", hatalar);
        }
        return "redirect:/admin/adminler";
    }

    @PostMapping("/adminler/{id}/kaldir")
    public String adminKaldir(Admin admin, @PathVariable @GizliId("admin") Integer id, RedirectAttributes y) {
        return yap(y, "/admin/adminler", "Admin pasife alındı.", () -> hesapServisi.adminAktiflik(admin, id, false));
    }

    @PostMapping("/adminler/{id}/gecici-sifre")
    public String adminGeciciSifre(Admin admin, @PathVariable @GizliId("admin") Integer id, RedirectAttributes y) {
        return yap(y, "/admin/adminler", AdminVeriController.GECICI_SIFRE_YENILENDI,
                () -> hesapServisi.geciciSifreYenile(admin, id));
    }

    @PostMapping("/adminler/{id}/aktif")
    public String adminAktif(Admin admin, @PathVariable @GizliId("admin") Integer id,
                             @RequestParam boolean aktif, RedirectAttributes y) {
        return yap(y, "/admin/adminler", aktif ? "Admin hesabı aktifleştirildi." : "Admin pasife alındı.",
                () -> hesapServisi.adminAktiflik(admin, id, aktif));
    }
}
