package com.yazilimmimarisi.hastaneyonetimsistemi.repository;

import com.yazilimmimarisi.hastaneyonetimsistemi.entity.Doktor;
import com.yazilimmimarisi.hastaneyonetimsistemi.entity.Hasta;
import com.yazilimmimarisi.hastaneyonetimsistemi.entity.Randevu;
import com.yazilimmimarisi.hastaneyonetimsistemi.entity.durum.RandevuDurumu;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

public interface RandevuRepository extends JpaRepository<Randevu, Integer> {

    /** Hastanın randevuları, doktor ve poliklinikle birlikte; en yeni başlangıç önce. */
    @Query("select r from Randevu r join fetch r.doktor d join fetch d.poliklinik p join fetch p.brans where r.hasta = :hasta order by r.baslangic desc")
    List<Randevu> hastaninRandevulari(Hasta hasta);

    /** [bas, bit) aralığında başlayan randevular, hasta ve doktorla; {@code doktorId} boşsa tüm doktorlar. */
    @Query("""
            select r from Randevu r join fetch r.hasta join fetch r.doktor d join fetch d.poliklinik
            where r.baslangic >= :bas and r.baslangic < :bit and (:doktorId is null or d.id = :doktorId)
            order by r.baslangic, d.ad""")
    List<Randevu> aralikta(LocalDateTime bas, LocalDateTime bit, Integer doktorId);

    long countByDurum(RandevuDurumu durum);

    @Query("select r from Randevu r join fetch r.hasta join fetch r.doktor d join fetch d.poliklinik where r.durum = :durum order by r.baslangic")
    List<Randevu> durumdakiler(RandevuDurumu durum);

    /** Onay süresi dolmuş (başlangıcı sınırdan önce veya eşit) onay bekleyen randevular. */
    @Query("""
            select r from Randevu r join fetch r.hasta join fetch r.doktor d join fetch d.poliklinik
            where r.durum = :durum and r.baslangic <= :sinir
            order by r.baslangic""")
    List<Randevu> onaySuresiGecenler(RandevuDurumu durum, LocalDateTime sinir);

    /**
     * Doktor başına randevu sayısı: [doktorId, ad, soyad, unvan, poliklinik adı, sayı].
     * Aktif doktorlar 0 randevulu olsa da raporda görünür; pasif doktorlar yalnızca aralıkta randevusu varsa görünür.
     */
    @Query("""
            select d.id, d.ad, d.soyad, d.unvan, d.poliklinik.ad, count(r)
            from Doktor d left join Randevu r on r.doktor = d
                and r.baslangic >= :bas and r.baslangic < :bit and r.durum not in :haric
            where d.aktif = true or r.id is not null
            group by d.id, d.ad, d.soyad, d.unvan, d.poliklinik.ad
            order by count(r) desc, d.ad asc, d.soyad asc""")
    List<Object[]> doktorBasinaSayi(LocalDateTime bas, LocalDateTime bit, Collection<RandevuDurumu> haric);

    /** [baslangic, bitis) aralığıyla çakışan ve durumu {@code haric} dışında olan doktor randevusu var mı. */
    @Query("""
            select count(r) > 0 from Randevu r
            where r.doktor = :doktor and r.baslangic < :bitis and r.bitis > :baslangic and r.durum not in :haric""")
    boolean cakisanVarMi(Doktor doktor, LocalDateTime baslangic, LocalDateTime bitis, Collection<RandevuDurumu> haric);

    /** Doktorun [bas, bit) aralığıyla çakışan, durumu {@code durumlar} içinde olan randevu sayısı (izin kararı ekranı). */
    @Query("""
            select count(r) from Randevu r
            where r.doktor = :doktor and r.baslangic < :bit and r.bitis > :bas and r.durum in :durumlar""")
    long cakisanSayisi(Doktor doktor, LocalDateTime bas, LocalDateTime bit, Collection<RandevuDurumu> durumlar);

    /** Aynı hastanın aynı zaman aralığında başka bir aktif randevusu var mı (saat taşımada kendi kaydı hariç). */
    @Query("""
            select count(r) > 0 from Randevu r
            where r.hasta = :hasta and r.baslangic < :bitis and r.bitis > :baslangic
                and r.durum not in :haric and (:haricId is null or r.id <> :haricId)""")
    boolean hastaCakisanVarMi(Hasta hasta, LocalDateTime baslangic, LocalDateTime bitis,
                              Collection<RandevuDurumu> haric, Integer haricId);

    /** Hastanın gelecekteki aktif / onay bekleyen randevu sayısı (takvim kilitleme / DoS sınırı için). */
    @Query("""
            select count(r) from Randevu r
            where r.hasta = :hasta and r.baslangic > :simdi and r.durum in :durumlar""")
    long aktifRandevuSayisi(Hasta hasta, LocalDateTime simdi, Collection<RandevuDurumu> durumlar);

    /** Doktorun tek bir gündeki iptal/red dışındaki randevuları (uygun saat hesabında N+1 önlemek için). */
    @Query("""
            select r from Randevu r
            where r.doktor = :doktor and r.baslangic < :bit and r.bitis > :bas and r.durum not in :haric""")
    List<Randevu> gununAktifRandevulari(Doktor doktor, LocalDateTime bas, LocalDateTime bit,
                                        Collection<RandevuDurumu> haric);
}
