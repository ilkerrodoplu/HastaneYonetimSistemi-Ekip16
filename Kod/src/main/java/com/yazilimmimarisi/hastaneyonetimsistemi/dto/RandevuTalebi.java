package com.yazilimmimarisi.hastaneyonetimsistemi.dto;

import com.yazilimmimarisi.hastaneyonetimsistemi.entity.Doktor;
import lombok.Value;

import java.time.LocalDateTime;

/** Zincirden geçecek randevu isteği. Bitiş, branş süresinden hesaplanmış olarak gelir. */
@Value
public class RandevuTalebi {

    Doktor doktor;
    LocalDateTime baslangic;
    LocalDateTime bitis;
}
