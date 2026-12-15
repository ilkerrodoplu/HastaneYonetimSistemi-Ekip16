package com.yazilimmimarisi.hastaneyonetimsistemi.security;

import com.yazilimmimarisi.hastaneyonetimsistemi.entity.Kullanici;
import com.yazilimmimarisi.hastaneyonetimsistemi.repository.KullaniciRepository;
import org.springframework.core.MethodParameter;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.List;

/**
 * Controller metodundaki {@code Hasta hasta}, {@code Doktor doktor} gibi parametrelere giriş yapan kullanıcıyı
 * verir. Controller'lar böylece yalnızca RandevuFacade alır, kullanıcıyı kendisi aramaz. Giriş yapan kişi
 * istenen türde değilse (ör. doktor hesabı hasta metoduna) 403 olur.
 */
@Component
public class GirisYapanCozumleyici implements HandlerMethodArgumentResolver, WebMvcConfigurer {

    private final KullaniciRepository kullaniciRepository;

    public GirisYapanCozumleyici(KullaniciRepository kullaniciRepository) {
        this.kullaniciRepository = kullaniciRepository;
    }

    @Override
    public void addArgumentResolvers(List<HandlerMethodArgumentResolver> cozumleyiciler) {
        cozumleyiciler.add(this);
    }

    @Override
    public boolean supportsParameter(MethodParameter parametre) {
        return Kullanici.class.isAssignableFrom(parametre.getParameterType());
    }

    @Override
    public Object resolveArgument(MethodParameter parametre, ModelAndViewContainer mavc,
                                  NativeWebRequest istek, WebDataBinderFactory binderFactory) {
        Authentication oturum = SecurityContextHolder.getContext().getAuthentication();
        return kullaniciRepository.findByEpostaIgnoreCase(oturum == null ? "" : oturum.getName())
                .filter(Kullanici::isAktif)
                .filter(parametre.getParameterType()::isInstance)
                .orElseThrow(() -> new AccessDeniedException("Bu sayfa için yetkiniz yok."));
    }
}
