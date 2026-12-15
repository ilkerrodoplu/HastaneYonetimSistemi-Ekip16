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
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

/** Denetim kaydı. Şifre, kod ve not metni buraya yazılmaz. */
@Entity
@Table(name = "islem_kaydi")
@Getter
@Setter
public class IslemKaydi {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    /** Boşsa işlemi sistem yapmıştır. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "yapan_id")
    private Kullanici yapan;

    @Column(nullable = false, length = 50)
    private String islemTuru;

    @Column(nullable = false, length = 50)
    private String tabloAdi;

    /** Bilerek yabancı anahtar değil: silinen kaydın izi kalsın. */
    private Integer kayitId;

    private String eskiDeger;

    private String yeniDeger;

    private String gerekce;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime tarih;
}
