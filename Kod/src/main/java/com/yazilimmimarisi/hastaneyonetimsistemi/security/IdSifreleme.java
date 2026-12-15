package com.yazilimmimarisi.hastaneyonetimsistemi.security;

import org.springframework.format.AnnotationFormatterFactory;
import org.springframework.format.FormatterRegistry;
import org.springframework.format.Parser;
import org.springframework.format.Printer;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import javax.crypto.Cipher;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Veritabanı id'si adreste ve sayfa kaynağında görünmez: 7 yerine 22 karakterlik şifreli hâli yazılır.
 * Şablonda {@code ${@gizli.gizle(r.id)}} veya tür bağlı {@code ${@gizli.gizle('randevu', r.id)}},
 * geri çözme {@link GizliId} ile kendiliğinden yapılır.
 * <p>
 * 16 baytlık AES-256 bloğunun ilk 12 baytı varlık türüne (domain) özgü SHA-256 etiketidir;
 * sabit zamanlı doğrulama yapılır. Böylece örneğin bir branşın şifreli id'si başka bir varlık
 * (randevu, hasta, doktor vb.) ucunda kullanılamaz. Yetki kontrolünün yerine geçmez, ona ektir.
 */
@Component("gizli")
public class IdSifreleme implements AnnotationFormatterFactory<GizliId>, WebMvcConfigurer {

    private static final SecretKeySpec ANAHTAR = new SecretKeySpec(rastgele(), "AES");
    private static final ConcurrentHashMap<String, byte[]> ETIKETLER = new ConcurrentHashMap<>();
    /** Hiçbir kaydın id'si değil: "kayıt bulunamadı" ile aynı cevabı (404) verir. */
    private static final Integer OLMAYAN = -1;

    private static byte[] rastgele() {
        byte[] b = new byte[32]; // AES-256
        new SecureRandom().nextBytes(b);
        return b;
    }

    private static byte[] etiket(String tur) {
        String anahtar = tur == null ? "" : tur;
        return ETIKETLER.computeIfAbsent(anahtar, t -> {
            try {
                byte[] ozet = MessageDigest.getInstance("SHA-256").digest(("hastane-id:" + t).getBytes(StandardCharsets.UTF_8));
                return Arrays.copyOf(ozet, 12);
            } catch (NoSuchAlgorithmException e) {
                throw new IllegalStateException(e);
            }
        });
    }

    /** Varsayılan (türsüz) şifreleme; null ise null. */
    public static String gizle(Integer id) {
        return gizle("", id);
    }

    /** Varlık türüne bağlı şifreleme; null ise null. */
    public static String gizle(String tur, Integer id) {
        if (id == null) {
            return null;
        }
        ByteBuffer blok = ByteBuffer.allocate(16);
        blok.put(etiket(tur));
        blok.putInt(id);
        return Base64.getUrlEncoder().withoutPadding()
                .encodeToString(aes(Cipher.ENCRYPT_MODE, blok.array()));
    }

    /** Varsayılan (türsüz) çözümleme. */
    public static Integer coz(String metin) {
        return coz("", metin);
    }

    /**
     * Varlık türüne bağlı çözümleme. Düz sayı, bozuk, uydurma veya başka türe ait şifreli metin
     * {@link #OLMAYAN} olur; hata fırlatılmaz (Spring'in düz sayıya dönmesini engellemek için).
     */
    public static Integer coz(String tur, String metin) {
        if (metin == null) {
            return OLMAYAN;
        }
        byte[] sifreli;
        try {
            sifreli = Base64.getUrlDecoder().decode(metin);
        } catch (IllegalArgumentException e) {
            return OLMAYAN;
        }
        if (sifreli.length != 16) {
            return OLMAYAN;
        }
        byte[] acik = aes(Cipher.DECRYPT_MODE, sifreli);
        byte[] beklenen = etiket(tur);
        byte[] gelen = Arrays.copyOf(acik, 12);
        return MessageDigest.isEqual(beklenen, gelen) ? ByteBuffer.wrap(acik, 12, 4).getInt() : OLMAYAN;
    }

    private static byte[] aes(int kip, byte[] blok) {
        try {
            Cipher c = Cipher.getInstance("AES/ECB/NoPadding"); // tek 16-bayt blok + 96-bit domain etiketi
            c.init(kip, ANAHTAR);
            return c.doFinal(blok);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    @Override
    public void addFormatters(FormatterRegistry kayit) {
        kayit.addFormatterForFieldAnnotation(this);
    }

    @Override
    public Set<Class<?>> getFieldTypes() {
        return Set.of(Integer.class);
    }

    @Override
    public Printer<?> getPrinter(GizliId isaret, Class<?> tip) {
        String tur = isaret.value();
        return (Integer id, Locale yerel) -> gizle(tur, id);
    }

    @Override
    public Parser<?> getParser(GizliId isaret, Class<?> tip) {
        String tur = isaret.value();
        return (metin, yerel) -> coz(tur, metin);
    }
}
