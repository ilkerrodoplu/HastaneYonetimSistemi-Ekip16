package com.yazilimmimarisi.hastaneyonetimsistemi.service.kanal;

import com.yazilimmimarisi.hastaneyonetimsistemi.config.RandevuKurallari;
import com.yazilimmimarisi.hastaneyonetimsistemi.dto.RandevuTalebi;
import com.yazilimmimarisi.hastaneyonetimsistemi.entity.durum.OnayBekliyor;
import com.yazilimmimarisi.hastaneyonetimsistemi.entity.durum.RandevuDurumu;
import com.yazilimmimarisi.hastaneyonetimsistemi.enums.Kanal;
import com.yazilimmimarisi.hastaneyonetimsistemi.exception.KuralIhlaliException;

import java.time.LocalDateTime;

/** Hastanın uzaktan aldığı randevu: admin onayı bekler, onay için en az 12 saat kalmalı. */
public class OnlineKanal implements KanalStratejisi {

    @Override
    public Kanal kanal() {
        return Kanal.ONLINE;
    }

    @Override
    public RandevuDurumu baslangicDurumu() {
        return new OnayBekliyor();
    }

    @Override
    public void kanalKurali(RandevuTalebi talep) {
        int saat = RandevuKurallari.getInstance().getOnaySiniriSaat();
        if (talep.getBaslangic().isBefore(LocalDateTime.now().plusHours(saat))) {
            throw new KuralIhlaliException("Online randevu en az " + saat + " saat sonrası için alınabilir.");
        }
    }
}
