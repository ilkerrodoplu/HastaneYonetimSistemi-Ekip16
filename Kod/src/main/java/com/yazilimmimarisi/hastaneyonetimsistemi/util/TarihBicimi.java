package com.yazilimmimarisi.hastaneyonetimsistemi.util;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/**
 * Tarih sütunları SQL'in kendi türleridir: DATE, TIME, TIMESTAMP. SQLite bu türleri kendi tarih biçiminde tutar:
 * {@code 2026-12-13}, {@code 09:00:00}, {@code 2026-12-13 09:00:00}. Sürücü ise bırakılırsa okunmayan bir sayı
 * (1970'ten beri milisaniye) yazar; bu çeviriciler SQLite'ın biçimini yazdırır. Bütün entity'lere kendiliğinden
 * uygulanır. Değerler doğru sıralanır ve SQLite'ın date(), strftime() gibi işlevleriyle kullanılabilir.
 */
public final class TarihBicimi {

    private static final DateTimeFormatter TARIH_SAAT = DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm:ss");
    private static final DateTimeFormatter SAAT = DateTimeFormatter.ofPattern("HH:mm:ss");

    private TarihBicimi() {
    }

    /** Tarih ve saat, tablodaki biçimiyle (ör. işlem kaydında). */
    public static String metin(LocalDateTime t) {
        return t == null ? null : t.format(TARIH_SAAT);
    }

    @Converter(autoApply = true)
    public static class TarihSaat implements AttributeConverter<LocalDateTime, String> {

        @Override
        public String convertToDatabaseColumn(LocalDateTime t) {
            return metin(t);
        }

        @Override
        public LocalDateTime convertToEntityAttribute(String s) {
            return s == null ? null : LocalDateTime.parse(s, TARIH_SAAT);
        }
    }

    @Converter(autoApply = true)
    public static class Tarih implements AttributeConverter<LocalDate, String> {

        @Override
        public String convertToDatabaseColumn(LocalDate t) {
            return t == null ? null : t.toString();
        }

        @Override
        public LocalDate convertToEntityAttribute(String s) {
            return s == null ? null : LocalDate.parse(s);
        }
    }

    @Converter(autoApply = true)
    public static class Saat implements AttributeConverter<LocalTime, String> {

        @Override
        public String convertToDatabaseColumn(LocalTime t) {
            return t == null ? null : t.format(SAAT);
        }

        @Override
        public LocalTime convertToEntityAttribute(String s) {
            return s == null ? null : LocalTime.parse(s, SAAT);
        }
    }
}
