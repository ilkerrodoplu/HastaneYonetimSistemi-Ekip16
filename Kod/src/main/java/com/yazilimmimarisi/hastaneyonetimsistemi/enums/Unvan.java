package com.yazilimmimarisi.hastaneyonetimsistemi.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum Unvan {
    PROF_DR("Prof. Dr."),
    DOC_DR("Doç. Dr."),
    DR_OGR_UYESI("Dr. Öğr. Üyesi"),
    OP_DR("Op. Dr."),
    UZM_DR("Uzm. Dr.");

    private final String etiket;
}
