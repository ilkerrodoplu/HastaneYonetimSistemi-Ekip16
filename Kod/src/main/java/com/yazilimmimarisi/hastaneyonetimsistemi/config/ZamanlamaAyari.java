package com.yazilimmimarisi.hastaneyonetimsistemi.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Zamanlanmış işleri (Sistem Zamanı aktörü) açar. Testlerde {@code hastane.zamanlama.acik=false}. */
@Configuration
@EnableScheduling
@ConditionalOnProperty(name = "hastane.zamanlama.acik", havingValue = "true", matchIfMissing = true)
public class ZamanlamaAyari {
}
