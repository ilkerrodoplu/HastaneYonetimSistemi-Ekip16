package com.yazilimmimarisi.hastaneyonetimsistemi.entity;

import com.yazilimmimarisi.hastaneyonetimsistemi.enums.Unvan;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/** Tek branşı vardır: poliklinik üzerinden ({@code getPoliklinik().getBrans()}). */
@Entity
@Table(name = "doktor")
@Getter
@Setter
public class Doktor extends Kullanici {

    @Column(nullable = false, unique = true, length = 50)
    private String sicilNo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    private Unvan unvan;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "poliklinik_id", nullable = false)
    private Poliklinik poliklinik;

    /** Unvanla ad soyad (ör. Uzm. Dr. Ayşe Işık). */
    public String getTamAd() {
        return unvan.getEtiket() + " " + getAd() + " " + getSoyad();
    }

    @Override
    public String getRol() {
        return "DOKTOR";
    }
}
