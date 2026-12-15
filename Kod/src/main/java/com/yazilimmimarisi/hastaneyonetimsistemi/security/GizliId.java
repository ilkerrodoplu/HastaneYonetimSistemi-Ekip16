package com.yazilimmimarisi.hastaneyonetimsistemi.security;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Bu {@code Integer} id tarayıcıya şifreli gider, şifreli gelir (bkz. {@link IdSifreleme}).
 * Adresten veya formdan id alan her controller parametresinde ve form alanında bulunur.
 * {@link #value()} ile varlık türü bağlanabilir (ör. {@code @GizliId("randevu")}): bir varlığın
 * şifreli kimliği başka bir varlık ucunda geçersiz sayılır.
 */
@Target({ElementType.PARAMETER, ElementType.FIELD})
@Retention(RetentionPolicy.RUNTIME)
public @interface GizliId {
    String value() default "";
}
