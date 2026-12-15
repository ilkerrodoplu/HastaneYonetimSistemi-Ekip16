package com.yazilimmimarisi.hastaneyonetimsistemi.service;

import com.yazilimmimarisi.hastaneyonetimsistemi.dto.BildirimSatiri;
import com.yazilimmimarisi.hastaneyonetimsistemi.entity.Bildirim;
import com.yazilimmimarisi.hastaneyonetimsistemi.entity.Kullanici;
import com.yazilimmimarisi.hastaneyonetimsistemi.enums.BildirimKanal;
import com.yazilimmimarisi.hastaneyonetimsistemi.repository.BildirimRepository;
import com.yazilimmimarisi.hastaneyonetimsistemi.repository.KullaniciRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Kullanıcının uygulama içi bildirimleri (e-posta kayıtları listelenmez). Her rolün ekranı kullanır. */
@Service
@Transactional
public class BildirimServisi {

    private final BildirimRepository bildirimRepository;
    private final KullaniciRepository kullaniciRepository;

    public BildirimServisi(BildirimRepository bildirimRepository, KullaniciRepository kullaniciRepository) {
        this.bildirimRepository = bildirimRepository;
        this.kullaniciRepository = kullaniciRepository;
    }

    @Transactional(readOnly = true)
    public long okunmamisSayisi(Kullanici kullanici) {
        return bildirimRepository.countByKullaniciAndKanalAndOkunduMuFalse(kullanici, BildirimKanal.UYGULAMA);
    }

    /** Oturum e-postasından okunmamış bildirim sayısı (ör. ortak şifre değiştirme sayfasındaki menü rozeti). */
    @Transactional(readOnly = true)
    public long okunmamisSayisiEpostayla(String eposta) {
        if (eposta == null || eposta.isBlank()) {
            return 0L;
        }
        return kullaniciRepository.findByEpostaIgnoreCase(eposta.trim())
                .map(this::okunmamisSayisi)
                .orElse(0L);
    }

    /**
     * Bildirimleri en yeni önce döndürür ve hepsini okundu yapar. {@code yeni} açılıştan önceki hâldir.
     * Toplu update sorgusu kullanılmaz: bellekteki nesneleri güncellemez, aynı istekte eski değer okunurdu.
     */
    public List<BildirimSatiri> bildirimleriAc(Kullanici kullanici) {
        List<Bildirim> liste = bildirimRepository.findByKullaniciAndKanalOrderByIdDesc(kullanici, BildirimKanal.UYGULAMA);
        List<BildirimSatiri> satirlar = liste.stream()
                .map(b -> new BildirimSatiri(b.getMesaj(), b.getOlusturulmaTarihi(), !b.isOkunduMu()))
                .toList();
        liste.forEach(b -> b.setOkunduMu(true));
        return satirlar;
    }
}
