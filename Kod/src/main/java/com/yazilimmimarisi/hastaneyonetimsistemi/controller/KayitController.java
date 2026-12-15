package com.yazilimmimarisi.hastaneyonetimsistemi.controller;

import com.yazilimmimarisi.hastaneyonetimsistemi.dto.HastaKayitFormu;
import com.yazilimmimarisi.hastaneyonetimsistemi.security.GirisKorumasi;
import com.yazilimmimarisi.hastaneyonetimsistemi.service.HastaServisi;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

import java.util.ArrayList;
import java.util.List;

/** Hastanın kendi kaydı (herkese açık). */
@Controller
public class KayitController {

    private final HastaServisi hastaServisi;
    private final GirisKorumasi korumasi;

    public KayitController(HastaServisi hastaServisi, GirisKorumasi korumasi) {
        this.hastaServisi = hastaServisi;
        this.korumasi = korumasi;
    }

    @GetMapping("/kayit")
    public String kayitFormu(Model model) {
        model.addAttribute("form", new HastaKayitFormu());
        return "kayit";
    }

    /**
     * Açılan hesaplar ve kayıtlı bilgiye takılan denemeler IP başına sayılır: form ne TC / e-posta yoklamak ne de
     * toplu sahte hesap açmak için kullanılabilir. Yalnızca alan hatası olan gönderim sayılmaz.
     */
    @PostMapping("/kayit")
    public String kayitOl(@ModelAttribute("form") HastaKayitFormu form, BindingResult baglama, Model model,
                          HttpServletRequest istek) {
        String anahtar = GirisKorumasi.KAYIT + istek.getRemoteAddr();
        List<String> hatalar = new ArrayList<>();
        if (baglama.hasFieldErrors("dogumTarihi")) {
            hatalar.add("Doğum tarihi geçerli değil.");
        }
        if (korumasi.kilitli(anahtar)) {
            hatalar.add("Çok fazla deneme yapıldı. 15 dakika sonra yeniden deneyin.");
        } else {
            hatalar.addAll(hastaServisi.kayitOl(form));
            if (hatalar.isEmpty() || hatalar.contains(HastaServisi.KAYIT_ALINAMADI)) {
                korumasi.say(anahtar);
            }
        }
        if (hatalar.isEmpty()) {
            return "redirect:/giris?kayitOldu";
        }
        form.setSifre(null);
        form.setSifreTekrar(null);
        model.addAttribute("hatalar", hatalar);
        return "kayit";
    }
}
