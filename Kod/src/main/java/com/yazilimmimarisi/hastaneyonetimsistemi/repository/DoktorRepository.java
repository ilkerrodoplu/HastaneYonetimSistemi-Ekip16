package com.yazilimmimarisi.hastaneyonetimsistemi.repository;

import com.yazilimmimarisi.hastaneyonetimsistemi.entity.Doktor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface DoktorRepository extends JpaRepository<Doktor, Integer> {

    /** Randevu verilebilecek doktorlar: doktor, poliklinik ve branş aktif. {@code bransId} boşsa tüm branşlar. */
    @Query("""
            select d from Doktor d join fetch d.poliklinik p join fetch p.brans b
            where d.aktif = true and p.aktif = true and b.aktif = true and (:bransId is null or b.id = :bransId)
            order by d.ad, d.soyad""")
    List<Doktor> randevuVerebilenler(Integer bransId);

    /** Admin listesi: pasifler dahil bütün doktorlar. */
    @Query("select d from Doktor d join fetch d.poliklinik p join fetch p.brans order by d.ad, d.soyad")
    List<Doktor> hepsi();

    boolean existsBySicilNo(String sicilNo);
}
