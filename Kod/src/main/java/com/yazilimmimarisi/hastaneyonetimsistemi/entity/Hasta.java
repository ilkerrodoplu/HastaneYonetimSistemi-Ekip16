package com.yazilimmimarisi.hastaneyonetimsistemi.entity;

import com.yazilimmimarisi.hastaneyonetimsistemi.util.Maskeleme;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.util.Locale;

@Entity
@Table(name = "hasta")
@Getter
@Setter
public class Hasta extends Kullanici {

    @Column(nullable = false, unique = true, length = 50)
    private String hastaNo;

    @Column(nullable = false, unique = true, length = 11)
    private String tcKimlikNo;

    private LocalDate dogumTarihi;

    @Column(length = 20)
    private String cinsiyet;

    private String adres;

    /** Listelerde gösterilen TC (ör. 123******01). */
    public String getTcMaskeli() {
        return Maskeleme.tc(tcKimlikNo);
    }

    /** Ad-soyad parçası (Türkçe küçük harf), tam TC ya da hasta no ile arama. Hasta araması ve randevu süzgeci kullanır. */
    public boolean aramayaUyar(String aranan) {
        String parca = aranan.strip();
        Locale turkce = Locale.forLanguageTag("tr");
        return (getAd() + " " + getSoyad()).toLowerCase(turkce).contains(parca.toLowerCase(turkce))
                || tcKimlikNo.equals(parca) || hastaNo.equalsIgnoreCase(parca);
    }

    @Override
    public String getRol() {
        return "HASTA";
    }
}
