package com.yazilimmimarisi.hastaneyonetimsistemi.config;

/**
 * Singleton: randevu süre ve kullanım sınırlarının tek kaynağı. Değerler sabittir; değişirse yalnızca bu kurucu değişir.
 * Zincir, kanal stratejisi ve Facade aynı değerleri okur; değer iki yerde ayrı yazılıp birbirinden kopamaz.
 */
public final class RandevuKurallari {

    private static final RandevuKurallari instance = new RandevuKurallari();

    private final int iptalSiniriSaat;
    private final int onaySiniriSaat;
    private final int ileriTarihSiniriGun;
    private final int enFazlaAktifRandevu;
    private final int enFazlaAramaGunu;

    private RandevuKurallari() {
        iptalSiniriSaat = 24;
        onaySiniriSaat = 12;
        ileriTarihSiniriGun = 30;
        enFazlaAktifRandevu = 5;
        enFazlaAramaGunu = 90;
    }

    public static RandevuKurallari getInstance() {
        return instance;
    }

    /** Hasta, randevuya bu kadar saat kalana kadar iptal edebilir veya saatini değiştirebilir. */
    public int getIptalSiniriSaat() {
        return iptalSiniriSaat;
    }

    /** Online randevu en az bu kadar saat sonrası için alınır; onaysızsa bu sürede sistem iptal eder. */
    public int getOnaySiniriSaat() {
        return onaySiniriSaat;
    }

    /** En fazla bu kadar gün sonrasına randevu alınır. */
    public int getIleriTarihSiniriGun() {
        return ileriTarihSiniriGun;
    }

    /** Bir hastanın aynı anda sahip olabileceği en fazla gelecek aktif / onay bekleyen randevu sayısı. */
    public int getEnFazlaAktifRandevu() {
        return enFazlaAktifRandevu;
    }

    /** Randevu arama / yoğunluk raporlarında tek sorguda izin verilen en geniş gün aralığı. */
    public int getEnFazlaAramaGunu() {
        return enFazlaAramaGunu;
    }
}
