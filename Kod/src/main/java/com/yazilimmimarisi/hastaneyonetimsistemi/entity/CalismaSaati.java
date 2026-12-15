package com.yazilimmimarisi.hastaneyonetimsistemi.entity;

import com.yazilimmimarisi.hastaneyonetimsistemi.enums.Gun;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Haftalık satır ({@code gun}) ya da o günün haftalık programının yerine geçen özel satır ({@code tarih}).
 * Tam olarak biri dolu olur (schema.sql CHECK). Öğle arası iki satırla tanımlanır.
 */
@Entity
@Table(name = "calisma_saati")
@Getter
@Setter
public class CalismaSaati {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "doktor_id", nullable = false)
    private Doktor doktor;

    @Enumerated(EnumType.STRING)
    @Column(length = 15)
    private Gun gun;

    private LocalDate tarih;

    @Column(nullable = false)
    private LocalTime baslangicSaati;

    @Column(nullable = false)
    private LocalTime bitisSaati;
}
