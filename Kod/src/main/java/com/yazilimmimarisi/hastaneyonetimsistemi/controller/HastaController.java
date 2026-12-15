package com.yazilimmimarisi.hastaneyonetimsistemi.controller;

import com.yazilimmimarisi.hastaneyonetimsistemi.config.RandevuKurallari;
import com.yazilimmimarisi.hastaneyonetimsistemi.dto.RandevuSatiri;
import com.yazilimmimarisi.hastaneyonetimsistemi.entity.Hasta;
import com.yazilimmimarisi.hastaneyonetimsistemi.entity.Randevu;
import com.yazilimmimarisi.hastaneyonetimsistemi.exception.GecersizDurumGecisiException;
import com.yazilimmimarisi.hastaneyonetimsistemi.exception.KuralIhlaliException;
import com.yazilimmimarisi.hastaneyonetimsistemi.exception.YetkisizErisimException;
import com.yazilimmimarisi.hastaneyonetimsistemi.security.GizliId;
import com.yazilimmimarisi.hastaneyonetimsistemi.service.BildirimServisi;
import com.yazilimmimarisi.hastaneyonetimsistemi.service.HastaServisi;
import com.yazilimmimarisi.hastaneyonetimsistemi.service.RandevuFacade;
import com.yazilimmimarisi.hastaneyonetimsistemi.util.Maskeleme;
import org.springframework.dao.DataIntegrityViolationException;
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
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static com.yazilimmimarisi.hastaneyonetimsistemi.controller.IslemSonucu.SAAT_DOLDU;
import static com.yazilimmimarisi.hastaneyonetimsistemi.controller.IslemSonucu.yap;
import static com.yazilimmimarisi.hastaneyonetimsistemi.security.IdSifreleme.gizle;

/**
 * Hasta ekranları: randevularım, doktor arayıp uygun saatten randevu alma, saat değiştirme, iptal, profil ve bildirimler.
 * Randevu işlemleri yalnızca RandevuFacade'dan; profil HastaServisi'nden, bildirimler BildirimServisi'nden.
 */
@Controller
@RequestMapping("/hasta")
public class HastaController {

    private final RandevuFacade randevuFacade;
    private final HastaServisi hastaServisi;
    private final BildirimServisi bildirimServisi;

    public HastaController(RandevuFacade randevuFacade, HastaServisi hastaServisi, BildirimServisi bildirimServisi) {
        this.randevuFacade = randevuFacade;
        this.hastaServisi = hastaServisi;
        this.bildirimServisi = bildirimServisi;
    }

    /** Her hasta sayfasının menüsündeki okunmamış bildirim sayısı. */
    @ModelAttribute("okunmamisBildirim")
    public long okunmamisBildirim(Hasta hasta) {
        return bildirimServisi.okunmamisSayisi(hasta);
    }

    @GetMapping
    public String randevularim(Hasta hasta, Model model) {
        LocalDateTime simdi = LocalDateTime.now();
        Map<Boolean, List<Randevu>> ayrik = randevuFacade.hastaninRandevulari(hasta).stream()
                .collect(Collectors.partitioningBy(r ->
                        "GELDI".equals(r.getDurum().getKod())
                                || (r.getBaslangic().isAfter(simdi) && r.getDurum().saatDegistirilebilir())));
        List<Randevu> yaklasan = new ArrayList<>(ayrik.get(true));
        Collections.reverse(yaklasan); // en yakın önce
        Set<Integer> islemYapilabilirIds = yaklasan.stream()
                .filter(randevuFacade::hastaIslemYapabilir)
                .map(Randevu::getId)
                .collect(Collectors.toSet());
        model.addAttribute("yaklasan", yaklasan);
        model.addAttribute("iptalSiniriSaat", RandevuKurallari.getInstance().getIptalSiniriSaat());
        model.addAttribute("islemYapilabilirIds", islemYapilabilirIds);
        model.addAttribute("gecmis", ayrik.get(false));
        model.addAttribute("muayeneNotlari", randevuFacade.muayeneNotlari(hasta));
        return "hasta/randevular";
    }

    @GetMapping("/randevu-al")
    public String randevuAl(@RequestParam(required = false) @GizliId("brans") Integer bransId,
                            @RequestParam(required = false) String ara,
                            @RequestParam(required = false) @GizliId("doktor") Integer doktorId,
                            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate tarih,
                            Model model) {
        model.addAttribute("branslar", randevuFacade.aktifBranslar());
        model.addAttribute("bransId", bransId);
        model.addAttribute("ara", ara);
        model.addAttribute("doktorlar", randevuFacade.doktorAra(bransId, ara));
        if (doktorId != null) {
            LocalDate bugun = LocalDate.now();
            LocalDate gun = tarih == null ? bugun : tarih;
            try {
                model.addAttribute("doktor", randevuFacade.doktor(doktorId));
                model.addAttribute("saatler", randevuFacade.uygunSaatler(doktorId, gun));
            } catch (KuralIhlaliException e) {
                model.addAttribute("hata", e.getMessage());
            }
            model.addAttribute("tarih", gun);
            model.addAttribute("enErken", bugun);
            model.addAttribute("enGec", randevuFacade.sonRandevuGunu());
        }
        return "hasta/randevu-al";
    }

    @PostMapping("/randevu-al")
    public String randevuTalebiGonder(Hasta hasta, @RequestParam @GizliId("doktor") Integer doktorId,
                                      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime baslangic,
                                      @RequestParam(required = false) String hastaNotu,
                                      RedirectAttributes yonlendirme) {
        try {
            randevuFacade.hastaRandevuAl(hasta, doktorId, baslangic, hastaNotu);
            yonlendirme.addFlashAttribute("basari",
                    "Randevu talebiniz alındı. Hastane onayladığında bildirim alacaksınız.");
            return "redirect:/hasta";
        } catch (KuralIhlaliException e) {
            yonlendirme.addFlashAttribute("hata", e.getMessage());
        } catch (DataIntegrityViolationException e) { // aynı saati aynı anda başka biri aldı (benzersiz indeks)
            yonlendirme.addFlashAttribute("hata", SAAT_DOLDU);
        }
        yonlendirme.addFlashAttribute("hastaNotu", hastaNotu);
        yonlendirme.addAttribute("doktorId", gizle("doktor", doktorId));
        yonlendirme.addAttribute("tarih", baslangic.toLocalDate().toString()); // ISO; yerel biçim (12/19/26) GET'te okunmaz
        return "redirect:/hasta/randevu-al";
    }

    @GetMapping("/profil")
    public String profil(Hasta hasta, Model model) {
        model.addAttribute("hasta", hasta);
        model.addAttribute("tcMaskeli", Maskeleme.tc(hasta.getTcKimlikNo()));
        model.addAttribute("telefon", hasta.getTelefon());
        model.addAttribute("adres", hasta.getAdres());
        return "hasta/profil";
    }

    @PostMapping("/profil")
    public String profilGuncelle(Hasta hasta, @RequestParam(required = false) String telefon,
                                 @RequestParam(required = false) String adres,
                                 Model model, RedirectAttributes yonlendirme) {
        List<String> hatalar = hastaServisi.profilGuncelle(hasta, telefon, adres);
        if (hatalar.isEmpty()) {
            yonlendirme.addFlashAttribute("basari", "Bilgileriniz kaydedildi.");
            return "redirect:/hasta/profil";
        }
        model.addAttribute("hatalar", hatalar);
        model.addAttribute("hasta", hasta);
        model.addAttribute("tcMaskeli", Maskeleme.tc(hasta.getTcKimlikNo()));
        model.addAttribute("telefon", telefon);
        model.addAttribute("adres", adres);
        return "hasta/profil";
    }

    /** Açılınca hepsi okundu olur; menüdeki sayı sıfırlanır. */
    @GetMapping("/bildirimler")
    public String bildirimler(Hasta hasta, Model model) {
        model.addAttribute("bildirimler", bildirimServisi.bildirimleriAc(hasta));
        model.addAttribute("okunmamisBildirim", 0L);
        return "hasta/bildirimler";
    }

    @GetMapping("/randevular/{id}/saat")
    public String saatSec(Hasta hasta, @PathVariable @GizliId("randevu") Integer id,
                          @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate tarih,
                          Model model, RedirectAttributes yonlendirme) {
        Randevu randevu = randevuFacade.randevuAyrintisi(hasta, id);
        if (!randevu.getDurum().saatDegistirilebilir()) {
            yonlendirme.addFlashAttribute("hata", "Bu durumdaki randevunun saati değiştirilemez.");
            return "redirect:/hasta";
        }
        if (!randevuFacade.hastaIslemYapabilir(randevu)) {
            yonlendirme.addFlashAttribute("hata", "Randevuya " + RandevuKurallari.getInstance().getIptalSiniriSaat()
                    + " saatten az kaldığı için saati değiştirilemez.");
            return "redirect:/hasta";
        }
        RandevuSatiri r = RandevuSatiri.of(randevu);
        LocalDate gun = tarih == null ? r.getBaslangic().toLocalDate() : tarih;
        model.addAttribute("randevu", r);
        model.addAttribute("tarih", gun);
        model.addAttribute("enErken", LocalDate.now());
        model.addAttribute("enGec", randevuFacade.sonRandevuGunu());
        model.addAttribute("saatler", randevuFacade.uygunSaatler(r.getDoktorId(), gun));
        return "hasta/randevu-saat";
    }

    @PostMapping("/randevular/{id}/saat")
    public String saatDegistir(Hasta hasta, @PathVariable @GizliId("randevu") Integer id,
                               @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime baslangic,
                               RedirectAttributes y) {
        String sonuc = yap(y, "/hasta/randevular/" + gizle("randevu", id) + "/saat?tarih=" + baslangic.toLocalDate(),
                "Randevunuzun saati değişti. Hastane onayladığında bildirim alacaksınız.", SAAT_DOLDU,
                () -> randevuFacade.randevuGuncelle(hasta, id, baslangic));
        return y.getFlashAttributes().containsKey("basari") ? "redirect:/hasta" : sonuc;
    }

    @PostMapping("/randevular/{id}/iptal")
    public String iptalEt(Hasta hasta, @PathVariable @GizliId("randevu") Integer id, RedirectAttributes yonlendirme) {
        try {
            randevuFacade.iptalEt(hasta, id);
            yonlendirme.addFlashAttribute("basari", "Randevunuz iptal edildi.");
        } catch (KuralIhlaliException | GecersizDurumGecisiException | YetkisizErisimException e) {
            yonlendirme.addFlashAttribute("hata", e.getMessage());
        }
        return "redirect:/hasta";
    }
}
