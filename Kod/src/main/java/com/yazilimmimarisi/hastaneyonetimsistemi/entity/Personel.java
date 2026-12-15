package com.yazilimmimarisi.hastaneyonetimsistemi.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/** Hasta kabul (banko) görevlisi. */
@Entity
@Table(name = "personel")
@Getter
@Setter
public class Personel extends Kullanici {

    @Column(nullable = false, unique = true, length = 50)
    private String sicilNo;

    @Override
    public String getRol() {
        return "PERSONEL";
    }
}
