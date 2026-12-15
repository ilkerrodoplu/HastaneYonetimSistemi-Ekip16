package com.yazilimmimarisi.hastaneyonetimsistemi.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Giriş formuna (POST /giris) IP bazlı hız sınırı uygular: çok sayıda farklı e-postayla
 * ortak şifre denemesini (password spraying) engeller.
 */
public class IpGirisFiltresi extends OncePerRequestFilter {

    private final GirisKorumasi korumasi;

    public IpGirisFiltresi(GirisKorumasi korumasi) {
        this.korumasi = korumasi;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest istek, HttpServletResponse yanit, FilterChain zincir)
            throws ServletException, IOException {
        if ("POST".equalsIgnoreCase(istek.getMethod()) && "/giris".equals(istek.getServletPath())) {
            String ipAnahtar = GirisKorumasi.IP_GIRIS + istek.getRemoteAddr();
            if (korumasi.ipKilitli(ipAnahtar)) {
                yanit.sendRedirect(istek.getContextPath() + "/giris?hata");
                return;
            }
        }
        zincir.doFilter(istek, yanit);
    }
}
