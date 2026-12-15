package com.yazilimmimarisi.hastaneyonetimsistemi.config;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Singleton: uygulamanın tek veritabanı bağlantı kaynağı.
 * <p>
 * SQLite tek yazıcıdır ve {@code PRAGMA foreign_keys} bağlantı başına açılır. Birden fazla kaynak
 * oluşsaydı eşzamanlı yazmalar "database is locked" hatası verebilir, ayarı unutulmuş bir bağlantı
 * yabancı anahtarları denetlemeden yazabilirdi. Tek örnek bu iki sorunu önler.
 */
public final class VeritabaniBaglantisi {

    private static VeritabaniBaglantisi instance;

    private final HikariDataSource dataSource;

    private VeritabaniBaglantisi() {
        HikariConfig ayar = new HikariConfig();
        ayar.setJdbcUrl(System.getProperty("hastane.db.url", "jdbc:sqlite:hastane.db"));
        ayar.setMaximumPoolSize(1);
        ayar.addDataSourceProperty("foreign_keys", "true"); // PRAGMA foreign_keys = ON
        dataSource = new HikariDataSource(ayar);
        eskiSemaysaDur();
        // Spring context kapansa da havuz yaşar; aynı JVM'de yeniden başlayan context onu kullanır.
        Runtime.getRuntime().addShutdownHook(new Thread(dataSource::close));
    }

    public static synchronized VeritabaniBaglantisi getInstance() {
        if (instance == null) {
            instance = new VeritabaniBaglantisi();
        }
        return instance;
    }

    /**
     * schema.sql var olan tabloları değiştirmez, Hibernate de farkı yakalamaz: tarihleri başka biçimde tutan eski bir
     * dosyayla uygulama açılır ama hiçbir tarih okunmazdı. Yeni şema, randevu tablosundaki datetime() denetiminden tanınır.
     */
    private void eskiSemaysaDur() {
        try (Connection b = dataSource.getConnection(); Statement st = b.createStatement();
             ResultSet rs = st.executeQuery("SELECT 1 FROM sqlite_master "
                     + "WHERE name = 'randevu' AND sql NOT LIKE '%datetime(baslangic)%'")) {
            if (!rs.next()) {
                return;
            }
        } catch (SQLException e) {
            dataSource.close();
            throw new IllegalStateException("Veritabanı açılamadı.", e);
        }
        dataSource.close();
        throw new IllegalStateException("Veritabanı dosyası eski tarih biçiminde. Uygulamayı durdurun, hastane.db "
                + "dosyasını silin (ya da adını değiştirin) ve yeniden başlatın; dosya yeni şemayla oluşturulur.");
    }

    public DataSource getDataSource() {
        return dataSource;
    }
}
