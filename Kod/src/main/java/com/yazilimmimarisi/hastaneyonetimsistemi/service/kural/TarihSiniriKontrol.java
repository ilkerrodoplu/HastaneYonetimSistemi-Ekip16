package com.yazilimmimarisi.hastaneyonetimsistemi.service.kural;

import com.yazilimmimarisi.hastaneyonetimsistemi.config.RandevuKurallari;
import com.yazilimmimarisi.hastaneyonetimsistemi.dto.RandevuTalebi;
import com.yazilimmimarisi.hastaneyonetimsistemi.exception.KuralIhlaliException;

import java.time.LocalDateTime;

/** Geçmişe ve ileri tarih sınırından sonrasına randevu verilmez. */
public class TarihSiniriKontrol extends KuralKontrol {

    @Override
    protected void dogrula(RandevuTalebi talep) {
        LocalDateTime simdi = LocalDateTime.now();
        if (!talep.getBaslangic().isAfter(simdi)) {
            throw new KuralIhlaliException("Geçmiş bir saate randevu alınamaz.");
        }
        int sinir = RandevuKurallari.getInstance().getIleriTarihSiniriGun();
        if (talep.getBaslangic().isAfter(simdi.plusDays(sinir))) {
            throw new KuralIhlaliException("En fazla " + sinir + " gün sonrasına randevu alınabilir.");
        }
    }
}
