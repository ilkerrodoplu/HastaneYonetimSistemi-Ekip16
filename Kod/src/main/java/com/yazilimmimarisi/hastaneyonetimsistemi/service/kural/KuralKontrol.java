package com.yazilimmimarisi.hastaneyonetimsistemi.service.kural;

import com.yazilimmimarisi.hastaneyonetimsistemi.dto.RandevuTalebi;

/**
 * Chain of Responsibility: her halka tek bir kuralı denetler, geçerse talebi sonrakine verir.
 * Yeni kural, mevcut halkalara dokunmadan zincire eklenir.
 */
public abstract class KuralKontrol {

    private KuralKontrol sonraki;

    /** Sonraki halkayı bağlar ve onu döndürür: {@code a.setSonraki(b).setSonraki(c)}. */
    public KuralKontrol setSonraki(KuralKontrol sonraki) {
        this.sonraki = sonraki;
        return sonraki;
    }

    public void kontrolEt(RandevuTalebi talep) {
        dogrula(talep);
        if (sonraki != null) {
            sonraki.kontrolEt(talep);
        }
    }

    /** Kural ihlalinde {@link KuralIhlaliException} fırlatır. */
    protected abstract void dogrula(RandevuTalebi talep);
}
