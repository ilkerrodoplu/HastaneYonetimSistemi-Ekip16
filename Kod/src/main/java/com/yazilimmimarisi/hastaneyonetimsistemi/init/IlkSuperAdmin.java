package com.yazilimmimarisi.hastaneyonetimsistemi.init;

import com.yazilimmimarisi.hastaneyonetimsistemi.entity.Admin;
import com.yazilimmimarisi.hastaneyonetimsistemi.enums.AdminTipi;
import com.yazilimmimarisi.hastaneyonetimsistemi.repository.AdminRepository;
import com.yazilimmimarisi.hastaneyonetimsistemi.repository.KullaniciRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Açılışta süper admin yoksa {@code HASTANE_ILK_ADMIN_EPOSTA} adresiyle şifresiz oluşturur.
 * Geçici şifreyi zamanlanmış iş (SifreServisi) e-postayla gönderir. Sonraki süper adminler yalnızca
 * veritabanından eklenir.
 * <p>
 * Tek süper admin henüz hiç şifre almadıysa (e-posta gitmedi) adresi {@code .env}'deki adrese güncellenir:
 * yanlış veya örnek adresle başlatılan sistem, .env düzeltilip yeniden başlatılınca kendiliğinden düzelir.
 * Şifre almış hesabın adresine dokunulmaz.
 */
@Slf4j
@Component
public class IlkSuperAdmin implements ApplicationRunner {

    private final AdminRepository adminRepository;
    private final KullaniciRepository kullaniciRepository;
    private final String eposta;

    public IlkSuperAdmin(AdminRepository adminRepository, KullaniciRepository kullaniciRepository,
                         @Value("${HASTANE_ILK_ADMIN_EPOSTA:}") String eposta) {
        this.adminRepository = adminRepository;
        this.kullaniciRepository = kullaniciRepository;
        this.eposta = eposta;
    }

    @Override
    public void run(ApplicationArguments args) {
        olustur(eposta);
    }

    /** @return süper admin oluşturulduysa true */
    public boolean olustur(String eposta) {
        List<Admin> superAdminler = adminRepository.findByAdminTipi(AdminTipi.SUPER);
        boolean adresVar = eposta != null && !eposta.isBlank();
        if (superAdminler.size() == 1 && adresVar) {
            adresiGuncelle(superAdminler.get(0), eposta.trim());
        }
        if (!superAdminler.isEmpty()) {
            return false;
        }
        if (!adresVar) {
            log.warn("Süper admin yok ve HASTANE_ILK_ADMIN_EPOSTA ayarlı değil; ilk süper admin oluşturulmadı.");
            return false;
        }
        Admin admin = new Admin();
        admin.setAd("Süper");
        admin.setSoyad("Admin");
        admin.setEposta(eposta.trim());
        admin.setAdminTipi(AdminTipi.SUPER);
        adminRepository.save(admin);
        log.info("İlk süper admin oluşturuldu; geçici şifre e-postayla gönderilecek.");
        return true;
    }

    private void adresiGuncelle(Admin admin, String yeniAdres) {
        if (admin.getSifreHash() != null || admin.getEposta().equalsIgnoreCase(yeniAdres)) {
            return;
        }
        if (kullaniciRepository.findByEpostaIgnoreCase(yeniAdres).isPresent()) {
            log.warn("HASTANE_ILK_ADMIN_EPOSTA başka bir hesapta kullanılıyor; süper adminin adresi değiştirilmedi.");
            return;
        }
        admin.setEposta(yeniAdres);
        adminRepository.save(admin);
        log.info("Henüz şifre almamış süper adminin adresi HASTANE_ILK_ADMIN_EPOSTA'ya güncellendi.");
    }
}
