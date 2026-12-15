package com.yazilimmimarisi.hastaneyonetimsistemi.entity;

import com.yazilimmimarisi.hastaneyonetimsistemi.entity.durum.RandevuDurumu;
import com.yazilimmimarisi.hastaneyonetimsistemi.entity.durum.RandevuDurumuConverter;
import com.yazilimmimarisi.hastaneyonetimsistemi.enums.IptalKaynagi;
import com.yazilimmimarisi.hastaneyonetimsistemi.enums.Kanal;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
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
import org.hibernate.annotations.Mutability;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.type.descriptor.java.Immutability;

import java.time.LocalDateTime;

/** Yalnızca veri taşır; iş metotları RandevuFacade'ta, geçişler State sınıflarındadır. */
@Entity
@Table(name = "randevu")
@Getter
@Setter
public class Randevu {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "hasta_id", nullable = false)
    private Hasta hasta;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "doktor_id", nullable = false)
    private Doktor doktor;

    @Column(nullable = false)
    private LocalDateTime baslangic;

    /** Oluşturulurken branş süresinden hesaplanıp saklanır. */
    @Column(nullable = false)
    private LocalDateTime bitis;

    @Convert(converter = RandevuDurumuConverter.class)
    @Mutability(Immutability.class)
    @Column(nullable = false, length = 20)
    private RandevuDurumu durum;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Kanal kanal;

    /** Şikâyet notu: randevu alınırken yazılır, sonradan değiştirilemez. */
    @Column(length = 500, updatable = false)
    private String hastaNotu;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "olusturan_id", nullable = false)
    private Kullanici olusturan;

    /** İptal alanları yalnızca durum IPTAL_EDILDI iken dolu. */
    @Enumerated(EnumType.STRING)
    @Column(length = 10)
    private IptalKaynagi iptalKaynagi;

    /** Sistem iptalinde boş. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "iptal_eden_id")
    private Kullanici iptalEden;

    private String iptalNedeni;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime olusturulmaTarihi;

    @UpdateTimestamp
    private LocalDateTime guncellenmeTarihi;
}
