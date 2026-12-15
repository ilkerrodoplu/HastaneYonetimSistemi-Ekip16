package com.yazilimmimarisi.hastaneyonetimsistemi.service.bildirim;

import com.yazilimmimarisi.hastaneyonetimsistemi.repository.BildirimRepository;
import org.springframework.stereotype.Component;

/** Uygulama içi aile: UygulamaIciSablon + UygulamaIciGonderici. */
@Component
public class UygulamaIciBildirimFabrikasi extends BildirimFabrikasi {

    private final BildirimRepository bildirimRepository;

    public UygulamaIciBildirimFabrikasi(BildirimRepository bildirimRepository) {
        this.bildirimRepository = bildirimRepository;
    }

    @Override
    protected MesajSablonu sablonOlustur() {
        return new UygulamaIciSablon();
    }

    @Override
    protected BildirimGonderici gondericiOlustur() {
        return new UygulamaIciGonderici(bildirimRepository);
    }
}
