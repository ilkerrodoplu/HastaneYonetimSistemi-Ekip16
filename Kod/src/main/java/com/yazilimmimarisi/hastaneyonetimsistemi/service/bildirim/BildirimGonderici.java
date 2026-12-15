package com.yazilimmimarisi.hastaneyonetimsistemi.service.bildirim;

import com.yazilimmimarisi.hastaneyonetimsistemi.dto.Mesaj;
import com.yazilimmimarisi.hastaneyonetimsistemi.entity.Bildirim;
import com.yazilimmimarisi.hastaneyonetimsistemi.entity.Kullanici;
import com.yazilimmimarisi.hastaneyonetimsistemi.entity.Randevu;
import com.yazilimmimarisi.hastaneyonetimsistemi.enums.BildirimKanal;
import com.yazilimmimarisi.hastaneyonetimsistemi.enums.GonderimDurumu;

/** Ürün 2: mesajı kanalına iletir ve bildirim tablosuna kaydeder. */
public interface BildirimGonderici {

    void gonder(Kullanici alici, Randevu randevu, Mesaj mesaj);

    static Bildirim kayit(Kullanici alici, Randevu randevu, BildirimKanal kanal, Mesaj mesaj, GonderimDurumu durum) {
        Bildirim b = new Bildirim();
        b.setKullanici(alici);
        b.setRandevu(randevu);
        b.setKanal(kanal);
        b.setMesaj(mesaj.getGovde());
        b.setGonderimDurumu(durum);
        return b;
    }
}
