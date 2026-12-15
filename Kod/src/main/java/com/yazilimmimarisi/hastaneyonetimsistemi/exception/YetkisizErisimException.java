package com.yazilimmimarisi.hastaneyonetimsistemi.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Kullanıcı, başkasına ait bir randevuda işlem yapmaya ya da not okumaya çalıştı.
 * Mesaj ve durum kodu (404) olmayan randevuyla aynıdır: numaraları deneyen biri hangilerinin
 * var olduğunu öğrenemez.
 */
@ResponseStatus(HttpStatus.NOT_FOUND)
public class YetkisizErisimException extends RuntimeException {

    public YetkisizErisimException() {
        super("Randevu bulunamadı.");
    }
}
