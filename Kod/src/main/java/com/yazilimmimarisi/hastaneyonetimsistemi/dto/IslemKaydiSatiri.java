package com.yazilimmimarisi.hastaneyonetimsistemi.dto;

import com.yazilimmimarisi.hastaneyonetimsistemi.entity.IslemKaydi;
import com.yazilimmimarisi.hastaneyonetimsistemi.entity.Kullanici;
import lombok.Value;

import java.time.LocalDateTime;

/** Denetim kaydı listesi satırı. Şifre, kod ve klinik not metni içermez. */
@Value
public class IslemKaydiSatiri {

    LocalDateTime tarih;
    String yapan;
    String yapanRol;
    String islemTuru;
    String tabloAdi;
    String eskiDeger;
    String yeniDeger;
    String gerekce;

    public static IslemKaydiSatiri of(IslemKaydi k) {
        Kullanici y = k.getYapan();
        String yapanAdi = y == null ? "Sistem" : y.getAd() + " " + y.getSoyad();
        String rol = y == null ? "SISTEM" : y.getRol();
        return new IslemKaydiSatiri(k.getTarih(), yapanAdi, rol, k.getIslemTuru(), k.getTabloAdi(),
                k.getEskiDeger(), k.getYeniDeger(), k.getGerekce());
    }
}
