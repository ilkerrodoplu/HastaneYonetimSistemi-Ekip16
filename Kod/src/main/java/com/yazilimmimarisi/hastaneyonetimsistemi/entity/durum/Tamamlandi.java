package com.yazilimmimarisi.hastaneyonetimsistemi.entity.durum;

/** Son durum: geçiş yok, not düzeltilebilir. */
public class Tamamlandi extends RandevuDurumu {

    public Tamamlandi() {
        super("TAMAMLANDI", "Tamamlandı");
    }

    @Override
    public boolean notYazilabilir() {
        return true;
    }
}
