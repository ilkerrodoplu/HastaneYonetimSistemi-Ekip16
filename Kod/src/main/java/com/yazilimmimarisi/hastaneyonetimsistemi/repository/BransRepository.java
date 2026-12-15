package com.yazilimmimarisi.hastaneyonetimsistemi.repository;

import com.yazilimmimarisi.hastaneyonetimsistemi.entity.Brans;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BransRepository extends JpaRepository<Brans, Integer> {

    List<Brans> findByAktifTrueOrderByAd();

    List<Brans> findAllByOrderByAd();

    boolean existsByAdIgnoreCase(String ad);
}
