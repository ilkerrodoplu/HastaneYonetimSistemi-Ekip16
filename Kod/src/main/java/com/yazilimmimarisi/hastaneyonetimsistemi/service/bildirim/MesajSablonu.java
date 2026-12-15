package com.yazilimmimarisi.hastaneyonetimsistemi.service.bildirim;

import com.yazilimmimarisi.hastaneyonetimsistemi.dto.Mesaj;
import com.yazilimmimarisi.hastaneyonetimsistemi.entity.Doktor;
import com.yazilimmimarisi.hastaneyonetimsistemi.entity.Randevu;
import com.yazilimmimarisi.hastaneyonetimsistemi.entity.durum.OnayBekliyor;
import com.yazilimmimarisi.hastaneyonetimsistemi.enums.Kanal;
import com.yazilimmimarisi.hastaneyonetimsistemi.service.olay.RandevuOlayi;

import java.time.format.DateTimeFormatter;

/** Ürün 1: olaydan kanala uygun metni üretir. Not metinleri (şikâyet, muayene) hiçbir şablona girmez. */
public interface MesajSablonu {

    DateTimeFormatter TARIH = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    Mesaj olustur(RandevuOlayi olay);

    /** İki kanalın ortak cümlesi: ne oldu. */
    static String olayCumlesi(RandevuOlayi olay) {
        return switch (olay.getTur()) {
            case OLUSTURULDU -> olay.getRandevu().getKanal() == Kanal.ONLINE
                    ? "Randevu talebiniz alındı, hastane onayı bekleniyor."
                    : "Randevunuz oluşturuldu.";
            case ONAYLANDI -> "Randevunuz onaylandı.";
            case REDDEDILDI -> "Randevu talebiniz reddedildi.";
            case IPTAL_EDILDI -> "Randevunuz iptal edildi.";
            case GUNCELLENDI -> olay.getRandevu().getDurum().equals(new OnayBekliyor())
                    ? "Randevunuzun yeni saati alındı, hastane onayı bekleniyor."
                    : "Randevunuzun saati değişti.";
            default -> "Randevunuzun durumu güncellendi.";
        };
    }

    static String doktorAdi(Randevu randevu) {
        Doktor d = randevu.getDoktor();
        return d.getUnvan().getEtiket() + " " + d.getAd() + " " + d.getSoyad();
    }
}
