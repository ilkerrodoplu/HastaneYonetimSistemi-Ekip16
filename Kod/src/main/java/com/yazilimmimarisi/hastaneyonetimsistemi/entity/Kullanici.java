package com.yazilimmimarisi.hastaneyonetimsistemi.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

/** Tüm hesapların ortak alanları. Rol tabloları (JOINED) kendi id'leriyle bu tabloya bağlanır. */
@Entity
@Table(name = "kullanici")
@Inheritance(strategy = InheritanceType.JOINED)
@Getter
@Setter
public abstract class Kullanici {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false, length = 100)
    private String ad;

    @Column(nullable = false, length = 100)
    private String soyad;

    /** Giriş adı. */
    @Column(nullable = false, unique = true, length = 150)
    private String eposta;

    @Column(length = 20)
    private String telefon;

    /** BCrypt. Boşsa sistem geçici şifre üretip gönderir. */
    private String sifreHash;

    private boolean sifreGeciciMi;

    private LocalDateTime geciciSifreBitis;

    /** Kodun hash'i (düz kod saklanmaz). */
    private String dogrulamaKodu;

    private LocalDateTime kodBitis;

    private int hataliDeneme;

    private boolean aktif = true;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime olusturulmaTarihi;

    public abstract String getRol();
}
