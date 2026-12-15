package com.yazilimmimarisi.hastaneyonetimsistemi.util;

import java.util.List;

/** Form alanlarının ortak kuralları. Hatalar kullanıcıya gösterilecek cümlelerdir. */
public final class Dogrulama {

    private Dogrulama() {
    }

    /** Boşlukları kırpar; boş metni null yapar. */
    public static String temiz(String s) {
        return s == null || s.isBlank() ? null : s.strip();
    }

    public static void zorunlu(List<String> hatalar, String deger, String alan, int enFazla) {
        if (deger == null) {
            hatalar.add(alan + " zorunlu.");
        } else {
            enFazla(hatalar, deger, alan, enFazla);
        }
    }

    public static void enFazla(List<String> hatalar, String deger, String alan, int enFazla) {
        if (deger != null && deger.length() > enFazla) {
            hatalar.add(alan + " en fazla " + enFazla + " karakter olabilir.");
        }
    }

    /** Zorunlu e-posta: biçim ve uzunluk. */
    public static void eposta(List<String> hatalar, String eposta) {
        zorunlu(hatalar, eposta, "E-posta", 150);
        if (eposta != null && !eposta.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) {
            hatalar.add("E-posta geçerli değil.");
        }
    }

    /** İsteğe bağlı telefon. */
    public static void telefon(List<String> hatalar, String telefon) {
        if (telefon != null && !telefon.matches("[0-9 +()-]{7,20}")) {
            hatalar.add("Telefon geçerli değil.");
        }
    }
}
