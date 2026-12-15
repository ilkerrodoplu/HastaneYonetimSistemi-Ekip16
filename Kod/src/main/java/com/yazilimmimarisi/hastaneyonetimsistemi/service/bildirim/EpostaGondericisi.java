package com.yazilimmimarisi.hastaneyonetimsistemi.service.bildirim;

import com.yazilimmimarisi.hastaneyonetimsistemi.dto.Mesaj;
import com.yazilimmimarisi.hastaneyonetimsistemi.entity.Bildirim;
import com.yazilimmimarisi.hastaneyonetimsistemi.entity.Kullanici;
import com.yazilimmimarisi.hastaneyonetimsistemi.entity.Randevu;
import com.yazilimmimarisi.hastaneyonetimsistemi.enums.BildirimKanal;
import com.yazilimmimarisi.hastaneyonetimsistemi.enums.GonderimDurumu;
import com.yazilimmimarisi.hastaneyonetimsistemi.repository.BildirimRepository;
import com.yazilimmimarisi.hastaneyonetimsistemi.service.EpostaIletici;

/**
 * E-posta kaydını BEKLIYOR olarak yazar; e-postayı EpostaIletici commit'ten sonra gönderir
 * ve sonuç (GONDERILDI / HATA) kayda işlenir.
 */
public class EpostaGondericisi implements BildirimGonderici {

    private final EpostaIletici iletici;
    private final BildirimRepository bildirimRepository;

    public EpostaGondericisi(EpostaIletici iletici, BildirimRepository bildirimRepository) {
        this.iletici = iletici;
        this.bildirimRepository = bildirimRepository;
    }

    @Override
    public void gonder(Kullanici alici, Randevu randevu, Mesaj mesaj) {
        Bildirim kayit = bildirimRepository.save(
                BildirimGonderici.kayit(alici, randevu, BildirimKanal.EPOSTA, mesaj, GonderimDurumu.BEKLIYOR));
        Integer kayitId = kayit.getId();
        iletici.commitSonrasiGonder(alici.getEposta(), mesaj.getKonu(), mesaj.getGovde(),
                durum -> bildirimRepository.durumGuncelle(kayitId, durum));
    }
}
