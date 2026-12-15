package com.yazilimmimarisi.hastaneyonetimsistemi.repository;

import com.yazilimmimarisi.hastaneyonetimsistemi.entity.IslemKaydi;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface IslemKaydiRepository extends JpaRepository<IslemKaydi, Integer> {

    @Query("""
            select k from IslemKaydi k left join fetch k.yapan
            where (:tablo is null or k.tabloAdi = :tablo)
            order by k.id desc""")
    List<IslemKaydi> sonKayitlar(String tablo, Pageable sayfa);
}
