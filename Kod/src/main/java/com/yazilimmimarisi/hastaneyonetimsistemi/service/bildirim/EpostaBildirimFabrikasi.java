package com.yazilimmimarisi.hastaneyonetimsistemi.service.bildirim;

import com.yazilimmimarisi.hastaneyonetimsistemi.repository.BildirimRepository;
import com.yazilimmimarisi.hastaneyonetimsistemi.service.EpostaIletici;
import org.springframework.stereotype.Component;

/** E-posta ailesi: EpostaSablonu + EpostaGondericisi. */
@Component
public class EpostaBildirimFabrikasi extends BildirimFabrikasi {

    private final EpostaIletici iletici;
    private final BildirimRepository bildirimRepository;

    public EpostaBildirimFabrikasi(EpostaIletici iletici, BildirimRepository bildirimRepository) {
        this.iletici = iletici;
        this.bildirimRepository = bildirimRepository;
    }

    @Override
    protected MesajSablonu sablonOlustur() {
        return new EpostaSablonu();
    }

    @Override
    protected BildirimGonderici gondericiOlustur() {
        return new EpostaGondericisi(iletici, bildirimRepository);
    }
}
