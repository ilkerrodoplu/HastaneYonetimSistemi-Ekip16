package com.yazilimmimarisi.hastaneyonetimsistemi.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * İş kuralı ihlali. Mesajı kullanıcıya olduğu gibi gösterilir.
 * Controller yakalamazsa (ör. adresteki id yok) 404 döner.
 */
@ResponseStatus(HttpStatus.NOT_FOUND)
public class KuralIhlaliException extends RuntimeException {

    public KuralIhlaliException(String mesaj) {
        super(mesaj);
    }
}
