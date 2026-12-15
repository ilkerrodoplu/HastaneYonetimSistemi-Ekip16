package com.yazilimmimarisi.hastaneyonetimsistemi.controller;

import com.yazilimmimarisi.hastaneyonetimsistemi.entity.Doktor;
import com.yazilimmimarisi.hastaneyonetimsistemi.entity.Randevu;
import com.yazilimmimarisi.hastaneyonetimsistemi.enums.Gun;
import com.yazilimmimarisi.hastaneyonetimsistemi.security.GizliId;
import com.yazilimmimarisi.hastaneyonetimsistemi.service.KurumsalVeriServisi;
import com.yazilimmimarisi.hastaneyonetimsistemi.service.RandevuFacade;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

import static com.yazilimmimarisi.hastaneyonetimsistemi.controller.IslemSonucu.yap;
import static com.yazilimmimarisi.hastaneyonetimsistemi.security.IdSifreleme.gizle;

/**
 * Doktor ekranları: günlük ve haftalık takvim, randevu ayrıntısı (iki not), geldi / gelmedi / tamamlandı, iptal,
 * muayene notu, izin talebi, kendi branşı, polikliniği ve çalışma saatleri. Doktor yalnızca kendi randevularını görür (Facade denetler).
 */
@Controller
@RequestMapping("/doktor")
public class DoktorController {

    private final RandevuFacade randevuFacade;
    private final KurumsalVeriServisi kurumsalVeriServisi;

    public DoktorController(RandevuFacade randevuFacade, KurumsalVeriServisi kurumsalVeriServisi) {
        this.randevuFacade = randevuFacade;
        this.kurumsalVeriServisi = kurumsalVeriServisi;
    }

    @GetMapping
    public String takvim(Doktor doktor, @RequestParam(required = false)
                         @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate tarih, Model model) {
        LocalDate gun = tarih == null ? LocalDate.now() : tarih;
        model.addAttribute("tarih", gun);
        model.addAttribute("randevular", randevuFacade.doktorTakvimi(doktor, gun));
        return "doktor/takvim";
    }

    /** Seçilen günün haftası, pazartesiden pazara. */
    @GetMapping("/hafta")
    public String hafta(Doktor doktor, @RequestParam(required = false)
                        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate tarih, Model model) {
        LocalDate gun = tarih == null ? LocalDate.now() : tarih;
        model.addAttribute("tarih", gun);
        model.addAttribute("bugun", LocalDate.now());
        model.addAttribute("gunler", Gun.values());
        model.addAttribute("hafta", randevuFacade.doktorHaftasi(doktor, gun));
        return "doktor/hafta";
    }

    @GetMapping("/randevular/{id}")
    public String randevu(Doktor doktor, @PathVariable @GizliId("randevu") Integer id, Model model) {
        Randevu r = randevuFacade.randevuAyrintisi(doktor, id);
        model.addAttribute("randevu", r);
        model.addAttribute("sikayetNotu", randevuFacade.sikayetNotuOku(doktor, id));
        model.addAttribute("muayeneNotu", randevuFacade.muayeneNotuOku(doktor, id).orElse(null));
        model.addAttribute("gunGeldi", !LocalDate.now().isBefore(r.getBaslangic().toLocalDate()));
        model.addAttribute("saatGeldi", !LocalDateTime.now().isBefore(r.getBaslangic()));
        model.addAttribute("notYazilabilir", r.getDurum().notYazilabilir());
        return "doktor/randevu";
    }

    @PostMapping("/randevular/{id}/geldi")
    public String geldi(Doktor doktor, @PathVariable @GizliId("randevu") Integer id, RedirectAttributes y) {
        return yap(y, "/doktor/randevular/" + gizle("randevu", id), "Hasta geldi olarak işaretlendi.",
                () -> randevuFacade.geldiIsaretle(doktor, id));
    }

    @PostMapping("/randevular/{id}/gelmedi")
    public String gelmedi(Doktor doktor, @PathVariable @GizliId("randevu") Integer id, RedirectAttributes y) {
        return yap(y, "/doktor/randevular/" + gizle("randevu", id), "Hasta gelmedi olarak işaretlendi.",
                () -> randevuFacade.gelmediIsaretle(doktor, id));
    }

    @PostMapping("/randevular/{id}/tamamla")
    public String tamamla(Doktor doktor, @PathVariable @GizliId("randevu") Integer id, RedirectAttributes y) {
        return yap(y, "/doktor/randevular/" + gizle("randevu", id), "Muayene tamamlandı.",
                () -> randevuFacade.tamamla(doktor, id));
    }

    @PostMapping("/randevular/{id}/iptal")
    public String iptal(Doktor doktor, @PathVariable @GizliId("randevu") Integer id,
                        @RequestParam(required = false) String neden, RedirectAttributes y) {
        return yap(y, "/doktor/randevular/" + gizle("randevu", id), "Randevu iptal edildi; hastaya bildirim gitti.",
                () -> randevuFacade.iptalEt(doktor, id, neden));
    }

    @PostMapping("/randevular/{id}/not")
    public String muayeneNotu(Doktor doktor, @PathVariable @GizliId("randevu") Integer id,
                              @RequestParam String metin, RedirectAttributes y) {
        return yap(y, "/doktor/randevular/" + gizle("randevu", id), "Muayene notu kaydedildi.",
                () -> randevuFacade.muayeneNotuYaz(doktor, id, metin));
    }

    @GetMapping("/izinler")
    public String izinler(Doktor doktor, Model model) {
        model.addAttribute("izinler", kurumsalVeriServisi.doktorIzinleri(doktor));
        model.addAttribute("bugun", LocalDate.now());
        model.addAttribute("simdi", LocalDateTime.now().truncatedTo(ChronoUnit.MINUTES));
        return "doktor/izinler";
    }

    /** Tam gün izin: başlangıç o gün 00:00, bitiş ertesi gün 00:00. */
    @PostMapping("/izinler")
    public String izinTalebi(Doktor doktor,
                             @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime baslangic,
                             @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime bitis,
                             @RequestParam(required = false) String aciklama, RedirectAttributes y) {
        return yap(y, "/doktor/izinler", "İzin talebiniz yönetime iletildi.",
                () -> kurumsalVeriServisi.izinTalepEt(doktor, baslangic, bitis, aciklama));
    }

    @GetMapping("/calisma-saatleri")
    public String calismaSaatleri(Doktor doktor, Model model) {
        model.addAttribute("doktor", doktor);
        model.addAttribute("calismaSaatleri", kurumsalVeriServisi.calismaSaatleri(doktor.getId()));
        return "doktor/calisma-saatleri";
    }
}
