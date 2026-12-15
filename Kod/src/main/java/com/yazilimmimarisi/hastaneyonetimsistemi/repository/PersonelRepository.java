package com.yazilimmimarisi.hastaneyonetimsistemi.repository;

import com.yazilimmimarisi.hastaneyonetimsistemi.entity.Personel;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PersonelRepository extends JpaRepository<Personel, Integer> {

    List<Personel> findAllByOrderByAdAscSoyadAsc();

    boolean existsBySicilNo(String sicilNo);
}
