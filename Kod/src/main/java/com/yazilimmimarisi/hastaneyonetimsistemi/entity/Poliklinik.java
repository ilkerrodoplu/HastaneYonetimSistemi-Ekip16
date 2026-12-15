package com.yazilimmimarisi.hastaneyonetimsistemi.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "poliklinik")
@Getter
@Setter
public class Poliklinik {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "brans_id", nullable = false)
    private Brans brans;

    @Column(nullable = false, unique = true, length = 100)
    private String ad;

    @Column(length = 150)
    private String konum;

    private boolean aktif = true;
}
