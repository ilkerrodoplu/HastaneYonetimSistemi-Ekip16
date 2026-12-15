package com.yazilimmimarisi.hastaneyonetimsistemi.service.olay;

import com.yazilimmimarisi.hastaneyonetimsistemi.entity.IslemKaydi;
import com.yazilimmimarisi.hastaneyonetimsistemi.repository.IslemKaydiRepository;
import com.yazilimmimarisi.hastaneyonetimsistemi.util.TarihBicimi;
import org.springframework.stereotype.Component;

/** Her randevu olayını islem_kaydi'na yazar; saat değiştiyse eski ve yeni saati de. Not metni yazılmaz. */
@Component
public class IslemKaydiGozlemcisi implements RandevuGozlemcisi {

    private final IslemKaydiRepository islemKaydiRepository;

    public IslemKaydiGozlemcisi(IslemKaydiRepository islemKaydiRepository) {
        this.islemKaydiRepository = islemKaydiRepository;
    }

    @Override
    public void olayGerceklesti(RandevuOlayi olay) {
        IslemKaydi kayit = new IslemKaydi();
        kayit.setYapan(olay.getYapan());
        kayit.setIslemTuru(olay.getTur().name());
        kayit.setTabloAdi("randevu");
        kayit.setKayitId(olay.getRandevu().getId());
        kayit.setEskiDeger(olay.getEskiDurum());
        kayit.setYeniDeger(olay.getRandevu().getDurum().getKod());
        if (olay.getEskiBaslangic() != null) {
            kayit.setEskiDeger(kayit.getEskiDeger() + " " + TarihBicimi.metin(olay.getEskiBaslangic()));
            kayit.setYeniDeger(kayit.getYeniDeger() + " " + TarihBicimi.metin(olay.getRandevu().getBaslangic()));
        }
        kayit.setGerekce(olay.getRandevu().getIptalNedeni());
        islemKaydiRepository.save(kayit);
    }
}
