package com.yazilimmimarisi.hastaneyonetimsistemi.service.olay;

/** Observer: randevu olaylarından haberdar olmak isteyen bileşen. */
public interface RandevuGozlemcisi {

    void olayGerceklesti(RandevuOlayi olay);
}
