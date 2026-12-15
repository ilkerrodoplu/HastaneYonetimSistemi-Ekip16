package com.yazilimmimarisi.hastaneyonetimsistemi.service.kanal;

import com.yazilimmimarisi.hastaneyonetimsistemi.dto.RandevuTalebi;
import com.yazilimmimarisi.hastaneyonetimsistemi.entity.durum.RandevuDurumu;
import com.yazilimmimarisi.hastaneyonetimsistemi.enums.Kanal;

/** Strategy: randevunun geldiği kanala göre ilk durum ve kanala özgü kural değişir. */
public interface KanalStratejisi {

    Kanal kanal();

    RandevuDurumu baslangicDurumu();

    /** Kanala özgü kural; ihlalde KuralIhlaliException. */
    void kanalKurali(RandevuTalebi talep);
}
