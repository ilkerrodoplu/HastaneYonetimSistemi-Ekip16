package com.yazilimmimarisi.hastaneyonetimsistemi.repository;

import com.yazilimmimarisi.hastaneyonetimsistemi.entity.CalismaSaati;
import com.yazilimmimarisi.hastaneyonetimsistemi.entity.Doktor;
import com.yazilimmimarisi.hastaneyonetimsistemi.enums.Gun;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface CalismaSaatiRepository extends JpaRepository<CalismaSaati, Integer> {

    List<CalismaSaati> findByDoktor(Doktor doktor);

    List<CalismaSaati> findByDoktorAndTarih(Doktor doktor, LocalDate tarih);

    List<CalismaSaati> findByDoktorAndGun(Doktor doktor, Gun gun);

    /** O günün geçerli satırları: tarihli satır varsa haftalık programın yerine geçer. */
    default List<CalismaSaati> gununSatirlari(Doktor doktor, LocalDate gun) {
        List<CalismaSaati> tarihli = findByDoktorAndTarih(doktor, gun);
        return tarihli.isEmpty() ? findByDoktorAndGun(doktor, Gun.of(gun.getDayOfWeek())) : tarihli;
    }
}
