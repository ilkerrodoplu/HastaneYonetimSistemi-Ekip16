package com.yazilimmimarisi.hastaneyonetimsistemi.service.kural;

import com.yazilimmimarisi.hastaneyonetimsistemi.dto.RandevuTalebi;
import com.yazilimmimarisi.hastaneyonetimsistemi.entity.Doktor;
import com.yazilimmimarisi.hastaneyonetimsistemi.exception.KuralIhlaliException;

/** Pasife alınmış doktora, polikliniğe veya branşa randevu verilmez. Zincirin ilk halkası. */
public class AktifKontrol extends KuralKontrol {

    @Override
    protected void dogrula(RandevuTalebi talep) {
        Doktor doktor = talep.getDoktor();
        if (!doktor.isAktif() || !doktor.getPoliklinik().isAktif() || !doktor.getPoliklinik().getBrans().isAktif()) {
            throw new KuralIhlaliException("Seçilen doktor şu anda randevu vermiyor.");
        }
    }
}
