package com.yazilimmimarisi.hastaneyonetimsistemi.controller;

import com.yazilimmimarisi.hastaneyonetimsistemi.dto.HastaKayitFormu;
import com.yazilimmimarisi.hastaneyonetimsistemi.entity.Personel;
import com.yazilimmimarisi.hastaneyonetimsistemi.entity.durum.RandevuDurumuConverter;
import com.yazilimmimarisi.hastaneyonetimsistemi.exception.KuralIhlaliException;
import com.yazilimmimarisi.hastaneyonetimsistemi.security.GizliId;
import com.yazilimmimarisi.hastaneyonetimsistemi.service.HastaServisi;
import com.yazilimmimarisi.hastaneyonetimsistemi.service.RandevuFacade;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

import static com.yazilimmimarisi.hastaneyonetimsistemi.controller.IslemSonucu.SAAT_DOLDU;
import static com.yazilimmimarisi.hastaneyonetimsistemi.controller.IslemSonucu.yap;
import static com.yazilimmimarisi.hastaneyonetimsistemi.security.IdSifreleme.gizle;

/**
 * Banko (personel) ekranları: günün randevuları, hasta arama ve kaydı, bankodan randevu (doğrudan PLANLANDI).
 * Personel randevu iptal etmez ve notları görmez: listeler notsuz RandevuSatiri'dir.
 */
@Controller
@RequestMapping("/personel")
public class PersonelController {

    private final RandevuFacade randevuFacade;
    private final HastaServisi hastaServisi;

    public PersonelController(RandevuFacade randevuFacade, HastaServisi hastaServisi) {
        this.randevuFacade = randevuFacade;
        this.hastaServisi = hastaServisi;
    }

    /** Her personel isteğinde hesabın aktif bir Personel hesabı olduğunu doğrular (derinlemesine savunma). */
    @ModelAttribute
    public void aktifPersonel(Personel personel) {
        // GirisYapanCozumleyici türü ve aktifliği denetler
    }

    @GetMapping({"", "/randevular/ara"}) // ara: süzgeç sonucunun adresi elle açılırsa liste gelsin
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
        model.addAttribute("doktorlar", randevuFacade.tumDoktorlar());
        model.addAttribute("durumlar", RandevuDurumuConverter.hepsi());
        model.addAttribute("randevular", randevuFacade.randevuAra(bas, bit, doktorId, hasta, durum));
        return "personel/randevular";
    }

    @GetMapping("/hastalar")
    public String hastalar(Model model) {
        model.addAttribute("hastalar", List.of());
        return "personel/hastalar";
    }

    /** Arama POST ile: aranan TC adres satırına, tarayıcı geçmişine ve sunucu günlüğüne düşmez. */
    @PostMapping("/hastalar/ara")
    public String hastaAra(@RequestParam(required = false) String ara, Model model) {
        model.addAttribute("ara", ara);
        model.addAttribute("hastalar", hastaServisi.hastaAra(ara));
        return "personel/hastalar";
    }

    @GetMapping("/hastalar/yeni")
    public String hastaFormu(Model model) {
        if (!model.containsAttribute("form")) {
            model.addAttribute("form", new HastaKayitFormu());
        }
        return "personel/hasta-yeni";
    }

    /** Hasta şifresiz açılır; geçici şifre e-postasını zamanlanmış iş gönderir. Ardından randevu ekranı açılır. */
    @PostMapping("/hastalar")
    public String hastaKaydet(Personel personel, @ModelAttribute HastaKayitFormu form, BindingResult baglama, RedirectAttributes y) {
        List<String> hatalar = new ArrayList<>();
        if (baglama.hasFieldErrors("dogumTarihi")) {
            hatalar.add("Doğum tarihi geçerli değil.");
        }
        if (hatalar.isEmpty()) {
            hatalar.addAll(hastaServisi.hastaOlustur(personel, form));
        }
        if (!hatalar.isEmpty()) {
            y.addFlashAttribute("form", form);
            y.addFlashAttribute("hatalar", hatalar);
            return "redirect:/personel/hastalar/yeni";
        }
        y.addFlashAttribute("basari", "Hasta kaydedildi. Geçici şifre hastanın e-postasına gönderilecek.");
        // TC adres satırına yazılmaz (tarayıcı geçmişi, sunucu logu); id ile randevu ekranına geçilir
        return "redirect:/personel/randevu-ver?hastaId=" + gizle("hasta", hastaServisi.tcIleHasta(form.getTcKimlikNo()).getId());
    }

    @GetMapping("/randevu-ver")
    public String randevuVer(@RequestParam(required = false) @GizliId("hasta") Integer hastaId,
                             @RequestParam(required = false) @GizliId("brans") Integer bransId,
                             @RequestParam(required = false) String ara,
                             @RequestParam(required = false) @GizliId("doktor") Integer doktorId,
                             @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate tarih,
                             Model model) {
        if (hastaId != null) {
            model.addAttribute("hasta", hastaServisi.hasta(hastaId));
        }
        model.addAttribute("branslar", randevuFacade.aktifBranslar());
        model.addAttribute("bransId", bransId);
        model.addAttribute("ara", ara);
        model.addAttribute("doktorlar", randevuFacade.doktorAra(bransId, ara));
        if (doktorId != null) {
            LocalDate gun = tarih == null ? LocalDate.now() : tarih;
            try {
                model.addAttribute("doktor", randevuFacade.doktor(doktorId));
                model.addAttribute("saatler", randevuFacade.bankoUygunSaatler(doktorId, gun));
            } catch (KuralIhlaliException e) {
                model.addAttribute("hata", e.getMessage());
            }
            model.addAttribute("tarih", gun);
            model.addAttribute("enErken", LocalDate.now());
            model.addAttribute("enGec", randevuFacade.sonRandevuGunu());
        }
        return "personel/randevu-ver";
    }

    @PostMapping("/randevu-ver")
    public String randevuKaydet(Personel personel, @RequestParam @GizliId("hasta") Integer hastaId,
                                @RequestParam @GizliId("doktor") Integer doktorId,
                                @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime baslangic,
                                RedirectAttributes y) {
        String hedef = "/personel/randevu-ver?hastaId=" + gizle("hasta", hastaId) + "&doktorId=" + gizle("doktor", doktorId)
                + "&tarih=" + baslangic.toLocalDate(); // ISO; yerel biçim GET'te okunmaz
        String sonuc = yap(y, hedef, "Randevu verildi (Planlandı).", SAAT_DOLDU,
                () -> randevuFacade.bankoRandevuAl(personel, hastaId, doktorId, baslangic));
        return y.getFlashAttributes().containsKey("basari") ? "redirect:/personel?tarih=" + baslangic.toLocalDate() : sonuc;
    }
}
