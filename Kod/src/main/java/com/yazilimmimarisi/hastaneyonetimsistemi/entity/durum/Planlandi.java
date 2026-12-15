package com.yazilimmimarisi.hastaneyonetimsistemi.entity.durum;

import com.yazilimmimarisi.hastaneyonetimsistemi.entity.Randevu;

import java.time.LocalDateTime;

public class Planlandi extends RandevuDurumu {

    public Planlandi() {
        super("PLANLANDI", "Planlandı");
    }

    @Override
    public void geldiIsaretle(Randevu randevu) {
        randevu.setDurum(new Geldi());
    }

    @Override
    public void gelmediIsaretle(Randevu randevu) {
        randevu.setDurum(new Gelmedi());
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
        if (onayGerekir) {
            randevu.setDurum(new OnayBekliyor());
        }
    }

    @Override
    public boolean saatDegistirilebilir() {
        return true;
    }
}
