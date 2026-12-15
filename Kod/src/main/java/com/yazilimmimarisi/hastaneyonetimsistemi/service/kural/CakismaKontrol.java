package com.yazilimmimarisi.hastaneyonetimsistemi.service.kural;

import com.yazilimmimarisi.hastaneyonetimsistemi.dto.RandevuTalebi;
import com.yazilimmimarisi.hastaneyonetimsistemi.entity.durum.IptalEdildi;
import com.yazilimmimarisi.hastaneyonetimsistemi.entity.durum.Reddedildi;
import com.yazilimmimarisi.hastaneyonetimsistemi.exception.KuralIhlaliException;
import com.yazilimmimarisi.hastaneyonetimsistemi.repository.RandevuRepository;

import java.util.List;

/** Aynı doktora çakışan randevu verilmez. İptal ve red edilenler saati boşaltır. */
public class CakismaKontrol extends KuralKontrol {

    private final RandevuRepository randevuRepository;

    public CakismaKontrol(RandevuRepository randevuRepository) {
        this.randevuRepository = randevuRepository;
    }

    @Override
    protected void dogrula(RandevuTalebi talep) {
        if (randevuRepository.cakisanVarMi(talep.getDoktor(), talep.getBaslangic(), talep.getBitis(),
                List.of(new IptalEdildi(), new Reddedildi()))) {
            throw new KuralIhlaliException("Doktorun bu saatte başka bir randevusu var.");
        }
    }
}
