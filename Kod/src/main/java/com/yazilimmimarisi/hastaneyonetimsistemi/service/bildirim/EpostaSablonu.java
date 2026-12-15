package com.yazilimmimarisi.hastaneyonetimsistemi.service.bildirim;

import com.yazilimmimarisi.hastaneyonetimsistemi.dto.Mesaj;
import com.yazilimmimarisi.hastaneyonetimsistemi.entity.Poliklinik;
import com.yazilimmimarisi.hastaneyonetimsistemi.entity.Randevu;
import com.yazilimmimarisi.hastaneyonetimsistemi.enums.OlayTuru;
import com.yazilimmimarisi.hastaneyonetimsistemi.service.olay.RandevuOlayi;

/** E-posta ailesinin şablonu: konu ve ayrıntılı metin. */
public class EpostaSablonu implements MesajSablonu {

    @Override
    public Mesaj olustur(RandevuOlayi olay) {
        Randevu r = olay.getRandevu();
        Poliklinik p = r.getDoktor().getPoliklinik();
        StringBuilder govde = new StringBuilder()
                .append("Sayın ").append(r.getHasta().getAd()).append(' ').append(r.getHasta().getSoyad()).append(",\n\n")
                .append(MesajSablonu.olayCumlesi(olay)).append("\n\n")
                .append("Doktor: ").append(MesajSablonu.doktorAdi(r)).append('\n')
                .append("Poliklinik: ").append(p.getAd()).append(p.getKonum() == null ? "" : " (" + p.getKonum() + ")").append('\n')
                .append("Tarih: ").append(r.getBaslangic().format(TARIH)).append('\n');
        if (olay.getTur() == OlayTuru.IPTAL_EDILDI && r.getIptalNedeni() != null && !r.getIptalNedeni().isBlank()) {
            govde.append("İptal gerekçesi: ").append(r.getIptalNedeni()).append('\n');
        }
        govde.append("\nBu e-posta otomatik gönderilmiştir.");
        return new Mesaj("Hastane randevusu: " + MesajSablonu.olayCumlesi(olay), govde.toString());
    }
}
