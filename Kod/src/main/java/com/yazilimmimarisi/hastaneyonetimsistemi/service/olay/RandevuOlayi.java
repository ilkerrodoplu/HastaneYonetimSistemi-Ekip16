package com.yazilimmimarisi.hastaneyonetimsistemi.service.olay;

import com.yazilimmimarisi.hastaneyonetimsistemi.entity.Kullanici;
import com.yazilimmimarisi.hastaneyonetimsistemi.entity.Randevu;
import com.yazilimmimarisi.hastaneyonetimsistemi.enums.OlayTuru;
import lombok.Value;

import java.time.LocalDateTime;

/** {@code yapan} boşsa işlemi sistem yapmıştır; {@code eskiDurum} oluşturmada boştur. */
@Value
public class RandevuOlayi {

    OlayTuru tur;
    Randevu randevu;
    Kullanici yapan;
    String eskiDurum;
    /** Yalnızca GUNCELLENDI olayında dolu: taşınmadan önceki saat. */
    LocalDateTime eskiBaslangic;
}
