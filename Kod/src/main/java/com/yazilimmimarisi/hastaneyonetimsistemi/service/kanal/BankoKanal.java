package com.yazilimmimarisi.hastaneyonetimsistemi.service.kanal;

import com.yazilimmimarisi.hastaneyonetimsistemi.dto.RandevuTalebi;
import com.yazilimmimarisi.hastaneyonetimsistemi.entity.durum.Planlandi;
import com.yazilimmimarisi.hastaneyonetimsistemi.entity.durum.RandevuDurumu;
import com.yazilimmimarisi.hastaneyonetimsistemi.enums.Kanal;

/** Personelin bankoda açtığı randevu: onay gerekmez, doğrudan planlanır. */
public class BankoKanal implements KanalStratejisi {

    @Override
    public Kanal kanal() {
        return Kanal.BANKO;
    }

    @Override
    public RandevuDurumu baslangicDurumu() {
        return new Planlandi();
    }

    @Override
    public void kanalKurali(RandevuTalebi talep) {
        // Bankoda ek kural yok.
    }
}
