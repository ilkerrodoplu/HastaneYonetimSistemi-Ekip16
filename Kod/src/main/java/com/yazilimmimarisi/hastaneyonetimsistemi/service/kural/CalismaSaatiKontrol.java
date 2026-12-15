package com.yazilimmimarisi.hastaneyonetimsistemi.service.kural;

import com.yazilimmimarisi.hastaneyonetimsistemi.dto.RandevuTalebi;
import com.yazilimmimarisi.hastaneyonetimsistemi.entity.CalismaSaati;
import com.yazilimmimarisi.hastaneyonetimsistemi.exception.KuralIhlaliException;
import com.yazilimmimarisi.hastaneyonetimsistemi.repository.CalismaSaatiRepository;

import java.util.Optional;

/** Randevu, doktorun o günkü çalışma aralıklarından birinin tamamen içinde olmalı. */
public class CalismaSaatiKontrol extends KuralKontrol {

    private final CalismaSaatiRepository calismaSaatiRepository;

    public CalismaSaatiKontrol(CalismaSaatiRepository calismaSaatiRepository) {
        this.calismaSaatiRepository = calismaSaatiRepository;
    }

    @Override
    protected void dogrula(RandevuTalebi talep) {
        if (icindekiSatir(calismaSaatiRepository, talep).isEmpty()) {
            throw new KuralIhlaliException("Seçilen saat doktorun çalışma saatleri dışında.");
        }
    }

    /** Talebi tamamen kapsayan çalışma satırı. SlotKontrol de bunu kullanır. */
    static Optional<CalismaSaati> icindekiSatir(CalismaSaatiRepository repository, RandevuTalebi talep) {
        if (!talep.getBitis().toLocalDate().equals(talep.getBaslangic().toLocalDate())) {
            return Optional.empty();
        }
        return repository.gununSatirlari(talep.getDoktor(), talep.getBaslangic().toLocalDate()).stream()
                .filter(s -> !talep.getBaslangic().toLocalTime().isBefore(s.getBaslangicSaati())
                        && !talep.getBitis().toLocalTime().isAfter(s.getBitisSaati()))
                .findFirst();
    }
}
