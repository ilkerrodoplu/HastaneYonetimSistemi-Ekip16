package com.yazilimmimarisi.hastaneyonetimsistemi.service.kural;

import com.yazilimmimarisi.hastaneyonetimsistemi.dto.RandevuTalebi;
import com.yazilimmimarisi.hastaneyonetimsistemi.enums.IzinDurumu;
import com.yazilimmimarisi.hastaneyonetimsistemi.exception.KuralIhlaliException;
import com.yazilimmimarisi.hastaneyonetimsistemi.repository.IzinRepository;

/** Onaylı izin süresine randevu verilmez. */
public class IzinKontrol extends KuralKontrol {

    private final IzinRepository izinRepository;

    public IzinKontrol(IzinRepository izinRepository) {
        this.izinRepository = izinRepository;
    }

    @Override
    protected void dogrula(RandevuTalebi talep) {
        if (izinRepository.existsByDoktorAndDurumAndBaslangicBeforeAndBitisAfter(
                talep.getDoktor(), IzinDurumu.ONAYLANDI, talep.getBitis(), talep.getBaslangic())) {
            throw new KuralIhlaliException("Doktor seçilen saatte izinli.");
        }
    }
}
