package com.yazilimmimarisi.hastaneyonetimsistemi.entity;

import com.yazilimmimarisi.hastaneyonetimsistemi.enums.BildirimKanal;
import com.yazilimmimarisi.hastaneyonetimsistemi.enums.GonderimDurumu;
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

/** Gönderilen her bildirimin kaydı. Mesaja not metni yazılmaz. */
@Entity
@Table(name = "bildirim")
@Getter
@Setter
public class Bildirim {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "kullanici_id", nullable = false)
    private Kullanici kullanici;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "randevu_id")
    private Randevu randevu;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private BildirimKanal kanal;

    @Column(nullable = false)
    private String mesaj;

    /** Uygulama içi bildirim yazıldığında GONDERILDI; e-posta commit sonrası gönderilene kadar BEKLIYOR. */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private GonderimDurumu gonderimDurumu;

    private boolean okunduMu;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime olusturulmaTarihi;
}
