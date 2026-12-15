package com.yazilimmimarisi.hastaneyonetimsistemi.dto;

import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

/** Hastanın kendi kaydı. Doğrulama HastaServisi'nde. */
@Data
public class HastaKayitFormu {

    private String ad;
    private String soyad;
    private String eposta;
    private String telefon;
    private String tcKimlikNo;
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate dogumTarihi;
    private String cinsiyet;
    private String adres;
    private String sifre;
    private String sifreTekrar;
}
