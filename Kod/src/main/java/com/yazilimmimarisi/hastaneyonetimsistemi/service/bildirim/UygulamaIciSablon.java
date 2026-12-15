package com.yazilimmimarisi.hastaneyonetimsistemi.service.bildirim;

import com.yazilimmimarisi.hastaneyonetimsistemi.dto.Mesaj;
import com.yazilimmimarisi.hastaneyonetimsistemi.entity.Randevu;
import com.yazilimmimarisi.hastaneyonetimsistemi.service.olay.RandevuOlayi;

/** Uygulama içi ailenin şablonu: bildirim listesinde tek satır, konu yok. */
public class UygulamaIciSablon implements MesajSablonu {

    @Override
    public Mesaj olustur(RandevuOlayi olay) {
        Randevu r = olay.getRandevu();
        return new Mesaj(null, MesajSablonu.olayCumlesi(olay)
                + " (" + MesajSablonu.doktorAdi(r) + ", " + r.getBaslangic().format(TARIH) + ")");
    }
}
