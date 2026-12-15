package com.yazilimmimarisi.hastaneyonetimsistemi.repository;

import com.yazilimmimarisi.hastaneyonetimsistemi.entity.Kullanici;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

public interface KullaniciRepository extends JpaRepository<Kullanici, Integer> {

    Optional<Kullanici> findByEpostaIgnoreCase(String eposta);

    /** Henüz şifresi olmayan (ya da veritabanı yöneticisinin şifresini boşalttığı) aktif hesaplar. */
    List<Kullanici> findBySifreHashIsNullAndAktifTrue();

    /**
     * Geçici şifre e-postası gitmediyse hesabı yeniden şifresiz yapar; zamanlanmış iş tekrar dener. Yalnızca gitmeyen
     * şifre silinir: bu arada yeni şifre verildiyse ya da kullanıcı kendi şifresini belirlediyse dokunulmaz.
     */
    @Transactional
    @Modifying
    @Query("update Kullanici k set k.sifreHash = null, k.sifreGeciciMi = false, k.geciciSifreBitis = null where k.id = :id and k.sifreHash = :hash")
    void geciciSifreyiGeriAl(Integer id, String hash);
}
