package com.yazilimmimarisi.hastaneyonetimsistemi.util;

/** Ekranda gösterilen kişisel veriyi kısaltır. */
public final class Maskeleme {

    private Maskeleme() {
    }

    /** TC kimlik numarası: ilk 3 ve son 2 hane görünür (ör. 123******01). */
    public static String tc(String tc) {
        if (tc == null || tc.length() < 6) {
            return "***";
        }
        return tc.substring(0, 3) + "*".repeat(tc.length() - 5) + tc.substring(tc.length() - 2);
    }

    /** Günlük için e-posta: ilk 2 harf ve alan adı (ör. ay***@ornek.test). Satır sonu ve denetim karakterleri atılır. */
    public static String eposta(String eposta) {
        String s = eposta == null ? "" : eposta.replaceAll("\\p{Cntrl}", "").strip();
        int at = s.indexOf('@');
        return at < 0 ? "***" : s.substring(0, Math.min(2, at)) + "***" + s.substring(at, Math.min(s.length(), at + 60));
    }
}
