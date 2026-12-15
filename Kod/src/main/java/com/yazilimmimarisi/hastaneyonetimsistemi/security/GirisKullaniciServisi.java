package com.yazilimmimarisi.hastaneyonetimsistemi.security;

import com.yazilimmimarisi.hastaneyonetimsistemi.entity.Kullanici;
import com.yazilimmimarisi.hastaneyonetimsistemi.repository.KullaniciRepository;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Spring Security'nin giriş için kullanıcıyı e-postayla bulduğu yer. Oturumdaki ad e-postadır. */
@Service
public class GirisKullaniciServisi implements UserDetailsService {

    private final KullaniciRepository kullaniciRepository;
    private final GirisKorumasi korumasi;

    public GirisKullaniciServisi(KullaniciRepository kullaniciRepository, GirisKorumasi korumasi) {
        this.kullaniciRepository = kullaniciRepository;
        this.korumasi = korumasi;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String eposta) {
        String temiz = eposta == null ? "" : eposta.trim();
        Kullanici k = kullaniciRepository.findByEpostaIgnoreCase(temiz)
                .filter(x -> x.getSifreHash() != null)   // şifresiz hesap: geçici şifre henüz gitmedi
                .orElseThrow(() -> new UsernameNotFoundException("E-posta veya şifre hatalı."));
        String[] roller = "SUPER_ADMIN".equals(k.getRol())
                ? new String[]{"SUPER_ADMIN", "ADMIN"} : new String[]{k.getRol()};
        return User.withUsername(k.getEposta())
                .password(k.getSifreHash())
                .roles(roller)
                .disabled(!k.isAktif())
                .accountLocked(korumasi.kilitli(k.getEposta()))
                .credentialsExpired(k.isSifreGeciciMi())
                .build();
    }
}
