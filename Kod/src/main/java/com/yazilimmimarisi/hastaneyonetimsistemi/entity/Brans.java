package com.yazilimmimarisi.hastaneyonetimsistemi.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "brans")
@Getter
@Setter
public class Brans {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false, unique = true, length = 100)
    private String ad;

    /** Yeni randevuların süresi. Mevcut randevular kendi bitiş saatini saklar. */
    @Column(nullable = false)
    private int randevuSuresiDk;

    private boolean aktif = true;
}
