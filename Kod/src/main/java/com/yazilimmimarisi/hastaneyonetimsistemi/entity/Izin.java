package com.yazilimmimarisi.hastaneyonetimsistemi.entity;

import com.yazilimmimarisi.hastaneyonetimsistemi.enums.IzinDurumu;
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
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

/** Tam gün izin, o günün tüm aralığı olarak girilir. */
@Entity
@Table(name = "izin")
@Getter
@Setter
public class Izin {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "doktor_id", nullable = false)
    private Doktor doktor;

    @Column(nullable = false)
    private LocalDateTime baslangic;

    @Column(nullable = false)
    private LocalDateTime bitis;

    private String aciklama;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15)
    private IzinDurumu durum = IzinDurumu.BEKLIYOR;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "karar_veren_id")
    private Admin kararVeren;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime talepTarihi;

    private LocalDateTime kararTarihi;
}
