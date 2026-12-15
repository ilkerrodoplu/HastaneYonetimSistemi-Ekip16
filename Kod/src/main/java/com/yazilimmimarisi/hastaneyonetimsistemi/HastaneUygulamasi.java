package com.yazilimmimarisi.hastaneyonetimsistemi;

import com.yazilimmimarisi.hastaneyonetimsistemi.config.VeritabaniBaglantisi;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import javax.sql.DataSource;

@SpringBootApplication
public class HastaneUygulamasi {

    public static void main(String[] args) {
        SpringApplication.run(HastaneUygulamasi.class, args);
    }

    /**
     * JPA dahil tüm uygulama, Singleton'ın tek bağlantı kaynağını kullanır.
     * Havuzu Spring kapatmaz (destroyMethod boş): sahibi Singleton'dır, JVM kapanırken kendisi kapatır.
     */
    @Bean(destroyMethod = "")
    public DataSource dataSource() {
        return VeritabaniBaglantisi.getInstance().getDataSource();
    }

    /** Şifreler ve geçici şifreler yalnızca BCrypt hash olarak saklanır. */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
