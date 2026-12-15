package com.yazilimmimarisi.hastaneyonetimsistemi.security;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;

import java.util.Objects;

/**
 * Aktif HTTP oturumlarını yönetir: hesap pasife alındığında veya şifre değiştiğinde
 * ilgili kullanıcının oturumlarını anında geçersiz kılar. Web'siz bağlamlarda sessizce geçer.
 */
@Component
public class OturumYoneticisi {

    private final ObjectProvider<SessionRegistry> sessionRegistryProvider;

    public OturumYoneticisi(ObjectProvider<SessionRegistry> sessionRegistryProvider) {
        this.sessionRegistryProvider = sessionRegistryProvider;
    }

    /** Kullanıcının tüm aktif oturumlarını sonlandırır (hesap pasife alma, kodla şifre sıfırlama). */
    public void oturumlariKapat(String eposta) {
        digerOturumlariKapat(eposta, null);
    }

    /** Kullanıcının mevcut oturumu dışındaki tüm oturumlarını sonlandırır (oturum açıkken şifre değiştirme). */
    public void digerOturumlariKapat(String eposta, String haricOturumId) {
        SessionRegistry registry = sessionRegistryProvider.getIfAvailable();
        if (registry == null || eposta == null || eposta.isBlank()) {
            return;
        }
        String hedef = eposta.trim();
        for (Object principal : registry.getAllPrincipals()) {
            if (eslesirMi(principal, hedef)) {
                for (SessionInformation bilgi : registry.getAllSessions(principal, false)) {
                    if (!Objects.equals(bilgi.getSessionId(), haricOturumId)) {
                        bilgi.expireNow();
                    }
                }
            }
        }
    }

    private static boolean eslesirMi(Object principal, String eposta) {
        if (principal instanceof UserDetails u) {
            return u.getUsername().equalsIgnoreCase(eposta);
        }
        return principal instanceof String s && s.equalsIgnoreCase(eposta);
    }
}
