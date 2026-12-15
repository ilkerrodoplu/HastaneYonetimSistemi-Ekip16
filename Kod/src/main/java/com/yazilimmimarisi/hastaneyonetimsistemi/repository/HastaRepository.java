package com.yazilimmimarisi.hastaneyonetimsistemi.repository;

import com.yazilimmimarisi.hastaneyonetimsistemi.entity.Hasta;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface HastaRepository extends JpaRepository<Hasta, Integer> {

    Optional<Hasta> findByTcKimlikNo(String tcKimlikNo);

    boolean existsByTcKimlikNo(String tcKimlikNo);

    boolean existsByHastaNo(String hastaNo);
}
