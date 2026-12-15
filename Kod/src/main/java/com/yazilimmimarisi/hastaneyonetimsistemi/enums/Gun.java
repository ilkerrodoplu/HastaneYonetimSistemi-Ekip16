package com.yazilimmimarisi.hastaneyonetimsistemi.enums;

import java.time.DayOfWeek;

public enum Gun {
    PAZARTESI,
    SALI,
    CARSAMBA,
    PERSEMBE,
    CUMA,
    CUMARTESI,
    PAZAR;

    /** Sıra DayOfWeek ile aynı (MONDAY = PAZARTESI). */
    public static Gun of(DayOfWeek gun) {
        return values()[gun.ordinal()];
    }
}
