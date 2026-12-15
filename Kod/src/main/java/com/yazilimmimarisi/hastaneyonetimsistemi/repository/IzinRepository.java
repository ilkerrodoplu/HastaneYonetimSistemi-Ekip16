package com.yazilimmimarisi.hastaneyonetimsistemi.repository;

import com.yazilimmimarisi.hastaneyonetimsistemi.entity.Doktor;
import com.yazilimmimarisi.hastaneyonetimsistemi.entity.Izin;
import com.yazilimmimarisi.hastaneyonetimsistemi.enums.IzinDurumu;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

public interface IzinRepository extends JpaRepository<Izin, Integer> {

    long countByDurum(IzinDurumu durum);

    /** [baslangic, bitis) aralığıyla çakışan, verilen durumdaki izin var mı. */
    List<Izin> findByDoktorOrderByBaslangicDesc(Doktor doktor);

    @Query("select i from Izin i join fetch i.doktor where i.durum = :durum order by i.baslangic")
    List<Izin> durumdakiler(IzinDurumu durum);

    /** [baslangic, bitis) aralığıyla çakışan, verilen durumlardan birindeki izin var mı. */
    boolean existsByDoktorAndDurumInAndBaslangicBeforeAndBitisAfter(
            Doktor doktor, Collection<IzinDurumu> durumlar, LocalDateTime bitis, LocalDateTime baslangic);

    boolean existsByDoktorAndDurumAndBaslangicBeforeAndBitisAfter(
            Doktor doktor, IzinDurumu durum, LocalDateTime bitis, LocalDateTime baslangic);

    /** Doktorun belirtilen zaman aralığıyla kesişen onaylı izinleri (uygun saat hesabında toplu okuma için). */
    List<Izin> findByDoktorAndDurumAndBaslangicBeforeAndBitisAfter(
            Doktor doktor, IzinDurumu durum, LocalDateTime bitis, LocalDateTime baslangic);
}
