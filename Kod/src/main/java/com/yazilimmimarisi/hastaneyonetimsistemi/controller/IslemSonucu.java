package com.yazilimmimarisi.hastaneyonetimsistemi.controller;

import lombok.extern.slf4j.Slf4j;
import com.yazilimmimarisi.hastaneyonetimsistemi.exception.GecersizDurumGecisiException;
import com.yazilimmimarisi.hastaneyonetimsistemi.exception.KuralIhlaliException;
import com.yazilimmimarisi.hastaneyonetimsistemi.exception.YetkisizErisimException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Form gönderiminin ortak sonu: işlemi yapar, sonucu flash basari / hata olarak taşır ve yönlendirir. */
@Slf4j
final class IslemSonucu {

    static final String SAAT_DOLDU = "Bu saat az önce doldu. Lütfen başka bir saat seçin.";
    private static final String GENEL_BUTUNLUK_HATASI = "İşlem tamamlanamadı. Aynı kayıt eşzamanlı olarak değişmiş olabilir.";

    private IslemSonucu() {
    }

    static String yap(RedirectAttributes yonlendirme, String hedef, String basari, Runnable islem) {
        return yap(yonlendirme, hedef, basari, GENEL_BUTUNLUK_HATASI, islem);
    }

    static String yap(RedirectAttributes yonlendirme, String hedef, String basari,
                      String butunlukHatasi, Runnable islem) {
        try {
            islem.run();
            yonlendirme.addFlashAttribute("basari", basari);
        } catch (KuralIhlaliException | GecersizDurumGecisiException | YetkisizErisimException e) {
            yonlendirme.addFlashAttribute("hata", e.getMessage());
        } catch (DataIntegrityViolationException e) {
            log.warn("Veri kısıtı ihlali ({}): {}", hedef.split("\\?")[0], e.getMostSpecificCause().getMessage());
            yonlendirme.addFlashAttribute("hata", butunlukHatasi);
        }
        return "redirect:" + hedef;
    }
}
