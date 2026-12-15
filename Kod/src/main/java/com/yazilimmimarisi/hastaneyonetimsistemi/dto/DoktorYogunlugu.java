package com.yazilimmimarisi.hastaneyonetimsistemi.dto;

import lombok.Value;

/** Bir doktorun seçilen aralıktaki randevu sayısı (iptal edilen ve reddedilenler sayılmaz). */
@Value
public class DoktorYogunlugu {

    Integer doktorId;
    String doktorAdi;
    String poliklinik;
    long randevuSayisi;
}
