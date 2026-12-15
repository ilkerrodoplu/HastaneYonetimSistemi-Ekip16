package com.yazilimmimarisi.hastaneyonetimsistemi.entity.durum;

import com.yazilimmimarisi.hastaneyonetimsistemi.entity.Randevu;
import com.yazilimmimarisi.hastaneyonetimsistemi.exception.GecersizDurumGecisiException;

import java.time.LocalDateTime;

/**
 * State: randevunun davranışı bulunduğu duruma göre değişir.
 * Varsayılan olarak her geçiş yasaktır; somut durum yalnızca izin verdiği geçişi ezer, if/else yoktur.
 */
public abstract class RandevuDurumu {

    private final String kod;
    private final String etiket;

    protected RandevuDurumu(String kod, String etiket) {
        this.kod = kod;
        this.etiket = etiket;
    }

    /** Ekranda gösterilen ad (ör. "Onay bekliyor"). */
    public String getEtiket() {
        return etiket;
    }

    /** Veritabanında saklanan değer (ör. ONAY_BEKLIYOR). */
    public String getKod() {
        return kod;
    }

    public void onayla(Randevu randevu) {
        throw gecersiz("onayla");
    }

    public void reddet(Randevu randevu) {
        throw gecersiz("reddet");
    }

    public void iptalEt(Randevu randevu, String neden) {
        throw gecersiz("iptal et");
    }

    /**
     * Randevuyu başka saate taşır. Eski saat boşalır, çünkü çakışma ve boş saat sorguları randevunun güncel saatine bakar.
     *
     * @param onayGerekir hasta değiştirdiyse true: onaylı randevu yeniden onaya düşer
     */
    public void saatDegistir(Randevu randevu, LocalDateTime baslangic, LocalDateTime bitis, boolean onayGerekir) {
        throw gecersiz("saat değiştir");
    }

    public void geldiIsaretle(Randevu randevu) {
        throw gecersiz("geldi işaretle");
    }

    public void gelmediIsaretle(Randevu randevu) {
        throw gecersiz("gelmedi işaretle");
    }

    public void tamamla(Randevu randevu) {
        throw gecersiz("tamamla");
    }

    /** Muayene notu yalnızca hasta muayene edildiyse yazılır (GELDI, TAMAMLANDI). */
    public boolean notYazilabilir() {
        return false;
    }

    /** Randevunun saati yalnızca onay bekleyen veya planlanmış durumdayken değiştirilebilir. */
    public boolean saatDegistirilebilir() {
        return false;
    }

    private GecersizDurumGecisiException gecersiz(String islem) {
        return new GecersizDurumGecisiException("Durumu " + kod + " olan randevu için '" + islem + "' yapılamaz.");
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof RandevuDurumu d && kod.equals(d.kod);
    }

    @Override
    public int hashCode() {
        return kod.hashCode();
    }

    @Override
    public String toString() {
        return kod;
    }
}
