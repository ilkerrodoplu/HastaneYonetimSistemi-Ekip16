package com.yazilimmimarisi.hastaneyonetimsistemi.security;

import com.yazilimmimarisi.hastaneyonetimsistemi.repository.KullaniciRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Her oturumlu istekte hesabın hâlâ aktif olduğunu veritabanından doğrular.
 * Pasife alınan kullanıcıların (özellikle controller metodunda kullanıcı nesnesi almayan uçlarda)
 * eski oturum çereziyle erişime devam etmesini engeller.
 */
public class AktifKullaniciFiltresi extends OncePerRequestFilter {

    private final KullaniciRepository kullaniciRepository;

    public AktifKullaniciFiltresi(KullaniciRepository kullaniciRepository) {
        this.kullaniciRepository = kullaniciRepository;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest istek) {
        String yol = istek.getServletPath();
        return yol.startsWith("/css/") || yol.startsWith("/js/") || yol.startsWith("/vendor/")
                || yol.equals("/error") || yol.equals("/giris");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest istek, HttpServletResponse yanit, FilterChain zincir)
            throws ServletException, IOException {
        Authentication oturum = SecurityContextHolder.getContext().getAuthentication();
        if (oturum != null && oturum.isAuthenticated() && !(oturum instanceof AnonymousAuthenticationToken)) {
            boolean pasif = kullaniciRepository.findByEpostaIgnoreCase(oturum.getName())
                    .map(k -> !k.isAktif())
                    .orElse(true); // hesap yok ya da e-postası değişti: eski oturum geçersiz
            if (pasif) {
                HttpSession session = istek.getSession(false);
                if (session != null) {
                    session.invalidate();
                }
                SecurityContextHolder.clearContext();
                yanit.sendRedirect(istek.getContextPath() + "/giris?hata");
                return;
            }
        }
        zincir.doFilter(istek, yanit);
    }
}
