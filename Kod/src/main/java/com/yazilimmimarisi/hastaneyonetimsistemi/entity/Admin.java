package com.yazilimmimarisi.hastaneyonetimsistemi.entity;

import com.yazilimmimarisi.hastaneyonetimsistemi.enums.AdminTipi;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/** Süper admin ayrı sınıf değildir; {@link AdminTipi#SUPER} ile ayrılır. */
@Entity
@Table(name = "admin")
@Getter
@Setter
public class Admin extends Kullanici {

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private AdminTipi adminTipi = AdminTipi.ADMIN;

    @Override
    public String getRol() {
        return adminTipi == AdminTipi.SUPER ? "SUPER_ADMIN" : "ADMIN";
    }
}
