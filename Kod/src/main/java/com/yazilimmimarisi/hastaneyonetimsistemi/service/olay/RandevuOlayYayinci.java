package com.yazilimmimarisi.hastaneyonetimsistemi.service.olay;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Observer'daki konu (subject). Olayı yayınlayan, kimin dinlediğini bilmez;
 * yeni bir tepki (ör. SMS) yayıncıya dokunmadan yeni bir gözlemciyle eklenir.
 */
@Component
public class RandevuOlayYayinci {

    private final List<RandevuGozlemcisi> gozlemciler = new ArrayList<>();

    /** Spring, RandevuGozlemcisi uygulayan tüm bileşenleri buraya verir. */
    public RandevuOlayYayinci(List<RandevuGozlemcisi> baslangicGozlemcileri) {
        baslangicGozlemcileri.forEach(this::gozlemciEkle);
    }

    public void gozlemciEkle(RandevuGozlemcisi gozlemci) {
        gozlemciler.add(gozlemci);
    }

    public void olayYayinla(RandevuOlayi olay) {
        gozlemciler.forEach(g -> g.olayGerceklesti(olay));
    }
}
