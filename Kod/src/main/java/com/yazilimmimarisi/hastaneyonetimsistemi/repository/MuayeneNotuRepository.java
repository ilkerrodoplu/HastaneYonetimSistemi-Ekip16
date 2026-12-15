package com.yazilimmimarisi.hastaneyonetimsistemi.repository;

import com.yazilimmimarisi.hastaneyonetimsistemi.entity.Hasta;
import com.yazilimmimarisi.hastaneyonetimsistemi.entity.MuayeneNotu;
import com.yazilimmimarisi.hastaneyonetimsistemi.entity.Randevu;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MuayeneNotuRepository extends JpaRepository<MuayeneNotu, Integer> {

    Optional<MuayeneNotu> findByRandevu(Randevu randevu);

    List<MuayeneNotu> findByRandevuHasta(Hasta hasta);
}
