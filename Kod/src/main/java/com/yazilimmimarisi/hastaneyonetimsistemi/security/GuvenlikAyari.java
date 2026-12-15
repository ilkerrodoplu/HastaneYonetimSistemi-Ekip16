package com.yazilimmimarisi.hastaneyonetimsistemi.security;

import com.yazilimmimarisi.hastaneyonetimsistemi.repository.KullaniciRepository;
import com.yazilimmimarisi.hastaneyonetimsistemi.service.SifreServisi;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.CredentialsExpiredException;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.session.SessionRegistryImpl;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;
import org.springframework.security.web.session.HttpSessionEventPublisher;

/**
 * Giriş e-posta + şifreyle, yetki URL önekine göre rolden verilir. Süper admin ADMIN rolünü de taşır.
 * Geçici şifreli hesap oturum açamaz: doğru geçici şifre şifre değiştirme ekranına yönlendirir
 * (tasarım: "ilk girişte şifre değiştirilmeden ilerlenemez").
 */
@Configuration
@ConditionalOnWebApplication // web'siz context'te (VeritabaniBaglantisiTest) HttpSecurity yoktur
public class GuvenlikAyari {

    /**
     * Betik ve stil yalnızca kendi dosyalarımızdan çalışır; satır içi script/onclick/style kullanılmaz.
     * img data: Bootstrap'ın CSS içindeki ikonları ve favicon.
     */
    private static final String ICERIK_POLITIKASI = "default-src 'self'; script-src 'self'; "
            + "style-src 'self'; img-src 'self' data:; font-src 'self'; object-src 'none'; "
            + "base-uri 'self'; form-action 'self'; frame-ancestors 'none'";

    @Bean
    SessionRegistry sessionRegistry() {
        return new SessionRegistryImpl();
    }

    @Bean
    HttpSessionEventPublisher httpSessionEventPublisher() {
        return new HttpSessionEventPublisher();
    }

    @Bean
    SecurityFilterChain guvenlik(HttpSecurity http, SifreServisi sifreServisi,
                                 KullaniciRepository kullaniciRepository, GirisKorumasi girisKorumasi,
                                 SessionRegistry sessionRegistry) throws Exception {
        http.authorizeHttpRequests(y -> y
                        .requestMatchers("/giris", "/kayit", "/sifremi-unuttum", "/sifre-degistir", "/error").permitAll()
                        // static/ altındaki dosyalar: giriş sayfası da bunları kullanır
                        .requestMatchers("/css/**", "/js/**", "/vendor/**").permitAll()
                        .requestMatchers("/hasta/**").hasRole("HASTA")
                        .requestMatchers("/doktor/**").hasRole("DOKTOR")
                        .requestMatchers("/personel/**").hasRole("PERSONEL")
                        .requestMatchers("/admin/adminler/**").hasRole("SUPER_ADMIN")
                        .requestMatchers("/admin/**").hasRole("ADMIN")
                        .anyRequest().authenticated())
                .formLogin(f -> f
                        .loginPage("/giris")
                        .usernameParameter("eposta")
                        .passwordParameter("sifre")
                        .defaultSuccessUrl("/", true)
                        .failureHandler(girisHatasi(sifreServisi))
                        .permitAll())
                .logout(c -> c.logoutUrl("/cikis").logoutSuccessUrl("/giris?cikis"))
                .sessionManagement(s -> s
                        .maximumSessions(-1)
                        .sessionRegistry(sessionRegistry)
                        .expiredUrl("/giris?hata"))
                .addFilterBefore(new IpGirisFiltresi(girisKorumasi), UsernamePasswordAuthenticationFilter.class)
                .addFilterAfter(new AktifKullaniciFiltresi(kullaniciRepository), UsernamePasswordAuthenticationFilter.class)
                .headers(b -> b
                        .contentSecurityPolicy(p -> p.policyDirectives(ICERIK_POLITIKASI))
                        .referrerPolicy(r -> r.policy(ReferrerPolicyHeaderWriter.ReferrerPolicy.STRICT_ORIGIN_WHEN_CROSS_ORIGIN)));
        return http.build();
    }

    /**
     * Spring, CredentialsExpiredException'ı yalnızca şifre doğruysa fırlatır; diğer tüm hatalar
     * (yanlış şifre, olmayan, pasif veya kilitli hesap) aynı genel mesaja gider.
     */
    private static AuthenticationFailureHandler girisHatasi(SifreServisi sifreServisi) {
        return (istek, yanit, hata) -> {
            String hedef = "/giris?hata";
            if (hata instanceof CredentialsExpiredException) {
                hedef = sifreServisi.geciciSifreSuresiDoldu(istek.getParameter("eposta"))
                        ? "/giris?suresiDoldu" : "/sifre-degistir?gecici";
            }
            yanit.sendRedirect(istek.getContextPath() + hedef);
        };
    }
}
