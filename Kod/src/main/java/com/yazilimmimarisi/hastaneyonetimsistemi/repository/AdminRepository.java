package com.yazilimmimarisi.hastaneyonetimsistemi.repository;

import com.yazilimmimarisi.hastaneyonetimsistemi.entity.Admin;
import com.yazilimmimarisi.hastaneyonetimsistemi.enums.AdminTipi;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AdminRepository extends JpaRepository<Admin, Integer> {

    boolean existsByAdminTipi(AdminTipi adminTipi);

    List<Admin> findByAdminTipi(AdminTipi adminTipi);

    List<Admin> findAllByOrderByAdAscSoyadAsc();
}
