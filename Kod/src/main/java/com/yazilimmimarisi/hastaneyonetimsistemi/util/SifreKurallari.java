package com.yazilimmimarisi.hastaneyonetimsistemi.util;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Tek şifre kuralı: kayıtta, şifre değiştirmede ve geçici şifre / kod üretiminde aynı yer. */
public final class SifreKurallari {

    private static final String BUYUK = "ABCDEFGHJKLMNPRSTUVYZ";
    private static final String KUCUK = "abcdefghijkmnprstuvyz";
    private static final String RAKAM = "23456789";
    private static final String OZEL = "!?*.-_";
    private static final SecureRandom RASTGELE = new SecureRandom();

    private SifreKurallari() {
    }

    /** Eksik kuralların kullanıcıya gösterilecek açıklaması; boşsa şifre geçerlidir. */
    public static List<String> eksikler(String sifre) {
        String s = sifre == null ? "" : sifre;
        List<String> eksik = new ArrayList<>();
        if (s.length() < 8) {
            eksik.add("En az 8 karakter olmalı.");
        }
        if (s.chars().noneMatch(Character::isUpperCase)) {
            eksik.add("En az bir büyük harf içermeli.");
        }
        if (s.chars().noneMatch(Character::isDigit)) {
            eksik.add("En az bir rakam içermeli.");
        }
        if (s.chars().allMatch(c -> Character.isLetterOrDigit(c) || Character.isWhitespace(c))) {
            eksik.add("En az bir özel karakter içermeli (ör. . ! ? * -).");
        }
        if (s.getBytes(StandardCharsets.UTF_8).length > 72) { // BCrypt sınırı: uzunu encode() hata fırlatır
            eksik.add("En fazla 72 karakter olabilir (Türkçe harfler 2 sayılır).");
        }
        return eksik;
    }

    /** Kurallara uyan, 12 karakterlik rastgele geçici şifre. Karışan harfler (I, l, O, 0, 1) kullanılmaz. */
    public static String geciciSifreUret() {
        List<Character> karakterler = new ArrayList<>();
        karakterler.add(sec(BUYUK));
        karakterler.add(sec(RAKAM));
        karakterler.add(sec(OZEL));
        while (karakterler.size() < 12) {
            karakterler.add(sec(BUYUK + KUCUK + RAKAM));
        }
        Collections.shuffle(karakterler, RASTGELE);
        StringBuilder sb = new StringBuilder();
        karakterler.forEach(sb::append);
        return sb.toString();
    }

    /** 6 haneli doğrulama kodu (baştaki sıfırlar dahil). */
    public static String dogrulamaKoduUret() {
        return "%06d".formatted(RASTGELE.nextInt(1_000_000));
    }

    private static char sec(String havuz) {
        return havuz.charAt(RASTGELE.nextInt(havuz.length()));
    }
}
