package com.yazilimmimarisi.hastaneyonetimsistemi.dto;

import com.yazilimmimarisi.hastaneyonetimsistemi.enums.Unvan;
import com.yazilimmimarisi.hastaneyonetimsistemi.security.GizliId;
import lombok.Data;

/** Admin'in açtığı ya da düzelttiği doktor, personel ve admin hesabı. Rolüne göre kullanılmayan alanlar boş kalır. */
@Data
public class HesapFormu {

    private String ad;
    private String soyad;
    private String eposta;
    private String telefon;
    /** Doktor ve personel. */
    private String sicilNo;
    /** Yalnızca doktor. */
    private Unvan unvan;
    /** Yalnızca doktor. */
    @GizliId("poliklinik")
    private Integer poliklinikId;
}
