package com.yazilimmimarisi.hastaneyonetimsistemi.dto;

import com.yazilimmimarisi.hastaneyonetimsistemi.entity.Randevu;
import lombok.Value;

import java.time.LocalDateTime;

/**
 * Personel ve admin listelerindeki randevu. Şikâyet ve muayene notu bilerek yoktur (Admin ve Personel notları
 * görmez); TC maskelidir. Hasta ve doktor ekranları Randevu'nun kendisini kullanır.
 */
@Value
public class RandevuSatiri {

    Integer id;
    LocalDateTime baslangic;
    LocalDateTime bitis;
    String durumKodu;
    String durumEtiketi;
    /** Onay bekliyor ya da planlandı: saat değiştirme ve iptal düğmeleri gösterilir. */
    boolean saatDegistirilebilir;
    String kanal;
    Integer hastaId;
    String hastaAdi;
    String hastaNo;
    String tcMaskeli;
    String hastaTelefon;
    Integer doktorId;
    String doktorAdi;
    String poliklinik;
    String iptalKaynagi;
    String iptalNedeni;

    public static RandevuSatiri of(Randevu r) {
        return new RandevuSatiri(r.getId(), r.getBaslangic(), r.getBitis(),
                r.getDurum().getKod(), r.getDurum().getEtiket(),
                r.getDurum().saatDegistirilebilir(), r.getKanal().name(),
                r.getHasta().getId(), r.getHasta().getAd() + " " + r.getHasta().getSoyad(),
                r.getHasta().getHastaNo(), r.getHasta().getTcMaskeli(), r.getHasta().getTelefon(),
                r.getDoktor().getId(), r.getDoktor().getTamAd(), r.getDoktor().getPoliklinik().getAd(),
                r.getIptalKaynagi() == null ? null : r.getIptalKaynagi().name(), r.getIptalNedeni());
    }
}
