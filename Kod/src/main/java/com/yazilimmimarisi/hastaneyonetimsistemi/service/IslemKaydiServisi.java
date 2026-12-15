package com.yazilimmimarisi.hastaneyonetimsistemi.service;

import com.yazilimmimarisi.hastaneyonetimsistemi.dto.IslemKaydiSatiri;
import com.yazilimmimarisi.hastaneyonetimsistemi.entity.IslemKaydi;
import com.yazilimmimarisi.hastaneyonetimsistemi.entity.Kullanici;
import com.yazilimmimarisi.hastaneyonetimsistemi.repository.IslemKaydiRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Güvenlik ve yönetim olaylarının denetim izi (islem_kaydi).
 * Şifre, doğrulama kodu ve klinik not metni hiçbir zaman kaydedilmez.
 */
@Service
@Transactional
public class IslemKaydiServisi {

    static final int LISTE_SINIRI = 200;

    private final IslemKaydiRepository islemKaydiRepository;

    public IslemKaydiServisi(IslemKaydiRepository islemKaydiRepository) {
        this.islemKaydiRepository = islemKaydiRepository;
    }

    public void kaydet(Kullanici yapan, String islemTuru, String tabloAdi, Integer kayitId,
                       String eskiDeger, String yeniDeger, String gerekce) {
        IslemKaydi kayit = new IslemKaydi();
        kayit.setYapan(yapan);
        kayit.setIslemTuru(islemTuru);
        kayit.setTabloAdi(tabloAdi);
        kayit.setKayitId(kayitId);
        kayit.setEskiDeger(eskiDeger);
        kayit.setYeniDeger(yeniDeger);
        kayit.setGerekce(gerekce);
        islemKaydiRepository.save(kayit);
    }

    @Transactional(readOnly = true)
    public List<IslemKaydiSatiri> sonKayitlar(String tablo) {
        String suzgec = tablo == null || tablo.isBlank() ? null : tablo.trim();
        return islemKaydiRepository.sonKayitlar(suzgec, PageRequest.of(0, LISTE_SINIRI)).stream()
                .map(IslemKaydiSatiri::of)
                .toList();
    }
}
