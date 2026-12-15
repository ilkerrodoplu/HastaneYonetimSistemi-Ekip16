package com.yazilimmimarisi.hastaneyonetimsistemi.repository;

import com.yazilimmimarisi.hastaneyonetimsistemi.entity.Poliklinik;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface PoliklinikRepository extends JpaRepository<Poliklinik, Integer> {

    @Query("select p from Poliklinik p join fetch p.brans order by p.ad")
    List<Poliklinik> hepsi();

    boolean existsByAdIgnoreCase(String ad);
}
