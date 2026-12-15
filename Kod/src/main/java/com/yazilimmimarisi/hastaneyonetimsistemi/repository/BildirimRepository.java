package com.yazilimmimarisi.hastaneyonetimsistemi.repository;

import com.yazilimmimarisi.hastaneyonetimsistemi.entity.Bildirim;
import com.yazilimmimarisi.hastaneyonetimsistemi.entity.Kullanici;
import com.yazilimmimarisi.hastaneyonetimsistemi.enums.BildirimKanal;
import com.yazilimmimarisi.hastaneyonetimsistemi.enums.GonderimDurumu;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

public interface BildirimRepository extends JpaRepository<Bildirim, Integer> {

    /** E-posta gönderildikten sonra, ayrı bir iş parçacığında kendi kısa transaction'ında çalışır. */
    @Transactional
    @Modifying
    @Query("update Bildirim b set b.gonderimDurumu = :durum where b.id = :id")
    void durumGuncelle(Integer id, GonderimDurumu durum);

    List<Bildirim> findByKullaniciAndKanalOrderByIdDesc(Kullanici kullanici, BildirimKanal kanal);

    long countByKullaniciAndKanalAndOkunduMuFalse(Kullanici kullanici, BildirimKanal kanal);
}
