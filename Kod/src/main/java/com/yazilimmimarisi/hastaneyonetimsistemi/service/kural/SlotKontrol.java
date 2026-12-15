package com.yazilimmimarisi.hastaneyonetimsistemi.service.kural;

import com.yazilimmimarisi.hastaneyonetimsistemi.dto.RandevuTalebi;
import com.yazilimmimarisi.hastaneyonetimsistemi.entity.CalismaSaati;
import com.yazilimmimarisi.hastaneyonetimsistemi.exception.KuralIhlaliException;
import com.yazilimmimarisi.hastaneyonetimsistemi.repository.CalismaSaatiRepository;

import java.time.Duration;

/**
 * Randevu, çalışma aralığının başından itibaren branş süresinin katında başlamalı
 * (09:00'dan başlayan 20 dakikalık branşta 10:00 ve 10:20 geçerli, 10:07 geçersiz).
 * CalismaSaatiKontrol'den sonra çalışır.
 */
public class SlotKontrol extends KuralKontrol {

    private final CalismaSaatiRepository calismaSaatiRepository;

    public SlotKontrol(CalismaSaatiRepository calismaSaatiRepository) {
        this.calismaSaatiRepository = calismaSaatiRepository;
    }

    @Override
    protected void dogrula(RandevuTalebi talep) {
        long sure = Duration.between(talep.getBaslangic(), talep.getBitis()).toMinutes();
        boolean slotBasi = CalismaSaatiKontrol.icindekiSatir(calismaSaatiRepository, talep)
                .map(CalismaSaati::getBaslangicSaati)
                .map(bas -> Duration.between(bas, talep.getBaslangic().toLocalTime()))
                .filter(fark -> fark.toSeconds() % (sure * 60) == 0)
                .isPresent();
        if (!slotBasi) {
            throw new KuralIhlaliException("Seçilen saat geçerli bir randevu saati değil.");
        }
    }
}
