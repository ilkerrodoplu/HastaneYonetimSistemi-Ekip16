package com.yazilimmimarisi.hastaneyonetimsistemi.dto;

import lombok.Value;

import java.time.LocalDateTime;

/** Bildirim listesindeki bir satır; {@code yeni}: liste açılmadan önce okunmamıştı. */
@Value
public class BildirimSatiri {

    String mesaj;
    LocalDateTime zaman;
    boolean yeni;
}
