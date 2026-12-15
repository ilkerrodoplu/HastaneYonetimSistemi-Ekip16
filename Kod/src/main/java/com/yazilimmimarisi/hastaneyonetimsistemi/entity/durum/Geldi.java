package com.yazilimmimarisi.hastaneyonetimsistemi.entity.durum;

import com.yazilimmimarisi.hastaneyonetimsistemi.entity.Randevu;

public class Geldi extends RandevuDurumu {

    public Geldi() {
        super("GELDI", "Geldi");
    }

    @Override
    public void tamamla(Randevu randevu) {
        randevu.setDurum(new Tamamlandi());
    }

    @Override
    public boolean notYazilabilir() {
        return true;
    }
}
