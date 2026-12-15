package com.yazilimmimarisi.hastaneyonetimsistemi.service.bildirim;

import com.yazilimmimarisi.hastaneyonetimsistemi.dto.Mesaj;
import com.yazilimmimarisi.hastaneyonetimsistemi.entity.Kullanici;
import com.yazilimmimarisi.hastaneyonetimsistemi.service.olay.RandevuOlayi;

/**
 * Abstract Factory: bir bildirim kanalının birbirine uyan ürün ailesini (şablon + gönderici) üretir.
 * <p>
 * E-posta şablonu (konu, uzun metin) yalnızca e-posta göndericisiyle, uygulama içi kısa metin yalnızca
 * uygulama içi göndericiyle kullanılır; aileler karışamaz. Yeni kanal (ör. SMS) yeni bir fabrika ve iki
 * ürünle eklenir, BildirimGozlemcisi değişmez.
 */
public abstract class BildirimFabrikasi {

    protected abstract MesajSablonu sablonOlustur();

    protected abstract BildirimGonderici gondericiOlustur();

    /** Ortak akış: aynı ailenin şablonu mesajı üretir, göndericisi iletir. */
    public void bildir(Kullanici alici, RandevuOlayi olay) {
        Mesaj mesaj = sablonOlustur().olustur(olay);
        gondericiOlustur().gonder(alici, olay.getRandevu(), mesaj);
    }
}
