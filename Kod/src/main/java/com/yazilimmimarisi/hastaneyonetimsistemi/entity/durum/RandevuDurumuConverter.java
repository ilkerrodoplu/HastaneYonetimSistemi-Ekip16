package com.yazilimmimarisi.hastaneyonetimsistemi.entity.durum;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Durum nesnesini metin olarak saklar ve geri okur. Durumlar durumsuz olduğu için örnekler paylaşılır. */
@Converter
public class RandevuDurumuConverter implements AttributeConverter<RandevuDurumu, String> {

    private static final List<RandevuDurumu> HEPSI = List.of(
            new OnayBekliyor(), new Planlandi(), new Geldi(), new Tamamlandi(),
            new Reddedildi(), new IptalEdildi(), new Gelmedi());

    private static final Map<String, RandevuDurumu> DURUMLAR = HEPSI.stream()
            .collect(Collectors.toMap(RandevuDurumu::getKod, Function.identity()));

    /** Bütün durumlar, akış sırasıyla (liste süzgeçleri için: kod ve etiket). */
    public static List<RandevuDurumu> hepsi() {
        return HEPSI;
    }

    @Override
    public String convertToDatabaseColumn(RandevuDurumu durum) {
        return durum == null ? null : durum.getKod();
    }

    @Override
    public RandevuDurumu convertToEntityAttribute(String kod) {
        if (kod == null) {
            return null;
        }
        RandevuDurumu durum = DURUMLAR.get(kod);
        if (durum == null) {
            throw new IllegalStateException("Bilinmeyen randevu durumu: " + kod);
        }
        return durum;
    }
}
