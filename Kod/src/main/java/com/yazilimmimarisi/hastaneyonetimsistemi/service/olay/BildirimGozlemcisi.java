package com.yazilimmimarisi.hastaneyonetimsistemi.service.olay;

import com.yazilimmimarisi.hastaneyonetimsistemi.entity.Kullanici;
import com.yazilimmimarisi.hastaneyonetimsistemi.enums.OlayTuru;
import com.yazilimmimarisi.hastaneyonetimsistemi.service.bildirim.BildirimFabrikasi;
import org.springframework.stereotype.Component;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Hastayı randevusundaki değişiklikten haberdar eder. Her olayda tüm fabrikaları (e-posta, uygulama içi)
 * çağırır; hangi kanalların olduğunu bilmez, Spring hepsini listeye koyar.
 */
@Component
public class BildirimGozlemcisi implements RandevuGozlemcisi {

    /** Hastanın bilmesi gereken olaylar. Geldi / gelmedi / tamamlandı muayenede olduğu için bildirilmez. */
    private static final Set<OlayTuru> BILDIRILEN =
            EnumSet.of(OlayTuru.OLUSTURULDU, OlayTuru.ONAYLANDI, OlayTuru.REDDEDILDI, OlayTuru.IPTAL_EDILDI,
                    OlayTuru.GUNCELLENDI);

    private final List<BildirimFabrikasi> fabrikalar;

    public BildirimGozlemcisi(List<BildirimFabrikasi> fabrikalar) {
        this.fabrikalar = fabrikalar;
    }

    @Override
    public void olayGerceklesti(RandevuOlayi olay) {
        if (!BILDIRILEN.contains(olay.getTur())) {
            return;
        }
        Kullanici alici = olay.getRandevu().getHasta();
        fabrikalar.forEach(f -> f.bildir(alici, olay));
    }
}
