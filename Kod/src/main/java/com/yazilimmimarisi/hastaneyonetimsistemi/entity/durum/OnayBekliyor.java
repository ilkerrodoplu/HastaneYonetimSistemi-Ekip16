package com.yazilimmimarisi.hastaneyonetimsistemi.entity.durum;

import com.yazilimmimarisi.hastaneyonetimsistemi.entity.Randevu;

import java.time.LocalDateTime;

public class OnayBekliyor extends RandevuDurumu {

    public OnayBekliyor() {
        super("ONAY_BEKLIYOR", "Onay bekliyor");
    }

    @Override
    public void onayla(Randevu randevu) {
        randevu.setDurum(new Planlandi());
    }

    @Override
    public void reddet(Randevu randevu) {
        randevu.setDurum(new Reddedildi());
    }

    @Override
    public void iptalEt(Randevu randevu, String neden) {
        randevu.setDurum(new IptalEdildi());
        randevu.setIptalNedeni(neden);
    }

    @Override
    public void saatDegistir(Randevu randevu, LocalDateTime baslangic, LocalDateTime bitis, boolean onayGerekir) {
        randevu.setBaslangic(baslangic);
        randevu.setBitis(bitis);
    }

    @Override
    public boolean saatDegistirilebilir() {
        return true;
    }
}
