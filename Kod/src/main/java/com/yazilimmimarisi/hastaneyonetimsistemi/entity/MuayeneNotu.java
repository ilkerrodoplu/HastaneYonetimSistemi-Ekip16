package com.yazilimmimarisi.hastaneyonetimsistemi.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

/** Doktor yazar ve düzeltir, hasta yalnızca okur. Erişimi RandevuFacade denetler. */
@Entity
@Table(name = "muayene_notu")
@Getter
@Setter
public class MuayeneNotu {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "randevu_id", nullable = false, unique = true)
    private Randevu randevu;

    @Column(nullable = false)
    private String notMetni;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime olusturulmaTarihi;

    @UpdateTimestamp
    private LocalDateTime guncellenmeTarihi;
}
