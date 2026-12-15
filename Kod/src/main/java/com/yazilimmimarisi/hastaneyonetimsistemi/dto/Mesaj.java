package com.yazilimmimarisi.hastaneyonetimsistemi.dto;

import lombok.Value;

/** Bir bildirim şablonunun ürettiği metin. Uygulama içi mesajda konu boştur. */
@Value
public class Mesaj {

    String konu;
    String govde;
}
