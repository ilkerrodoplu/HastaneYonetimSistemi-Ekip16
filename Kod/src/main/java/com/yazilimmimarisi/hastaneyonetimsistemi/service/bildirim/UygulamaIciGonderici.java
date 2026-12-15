package com.yazilimmimarisi.hastaneyonetimsistemi.service.bildirim;

import com.yazilimmimarisi.hastaneyonetimsistemi.dto.Mesaj;
import com.yazilimmimarisi.hastaneyonetimsistemi.entity.Kullanici;
import com.yazilimmimarisi.hastaneyonetimsistemi.entity.Randevu;
import com.yazilimmimarisi.hastaneyonetimsistemi.enums.BildirimKanal;
import com.yazilimmimarisi.hastaneyonetimsistemi.enums.GonderimDurumu;
import com.yazilimmimarisi.hastaneyonetimsistemi.repository.BildirimRepository;

/**
 * Uygulama içi bildirim, bildirim tablosundaki satırın kendisidir: kullanıcı listesinde okunmamış görür.
 * Randevu değişikliğiyle aynı transaction'da yazılır; değişiklik geri alınırsa bildirim de kalmaz.
 */
public class UygulamaIciGonderici implements BildirimGonderici {

    private final BildirimRepository bildirimRepository;

    public UygulamaIciGonderici(BildirimRepository bildirimRepository) {
        this.bildirimRepository = bildirimRepository;
    }

    @Override
    public void gonder(Kullanici alici, Randevu randevu, Mesaj mesaj) {
        bildirimRepository.save(
                BildirimGonderici.kayit(alici, randevu, BildirimKanal.UYGULAMA, mesaj, GonderimDurumu.GONDERILDI));
    }
}
