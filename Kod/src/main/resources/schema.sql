-- Sema burada yonetilir; Hibernate yalnizca dogrular (ddl-auto=validate).
-- Neden: Hibernate'in SQLite lehcesi yabanci anahtar olusturmaz (SQLite ALTER TABLE ADD CONSTRAINT desteklemez).
-- Her acilista calisir, bu yuzden IF NOT EXISTS. Tip adlari BUYUK harfle: sqlite-jdbc Turkce yerel ayarda
-- "integer"i "İNTEGER" yapip tanimiyor. Entity'ye alan eklenirse buraya da eklenmeli
-- (mevcut veritabaninda ALTER TABLE ... ADD COLUMN ya da hastane.db silinip yeniden olusturulur).
-- Tarihler SQL'in kendi turleridir: DATE 2026-12-13, TIME 09:00:00, TIMESTAMP 2026-12-13 09:00:00 (util/TarihBicimi).
-- CHECK degisikligi IF NOT EXISTS yuzunden mevcut tabloya islenmez: hastane.db silinmeli.

CREATE TABLE IF NOT EXISTS kullanici (
    id                 INTEGER PRIMARY KEY,
    ad                 VARCHAR(100) NOT NULL,
    soyad              VARCHAR(100) NOT NULL,
    eposta             VARCHAR(150) NOT NULL UNIQUE,
    telefon            VARCHAR(20),
    sifre_hash         VARCHAR(255),
    sifre_gecici_mi    BOOLEAN      NOT NULL DEFAULT 0,
    gecici_sifre_bitis TIMESTAMP,
    dogrulama_kodu     VARCHAR(255),
    kod_bitis          TIMESTAMP,
    hatali_deneme      INTEGER      NOT NULL DEFAULT 0,
    aktif              BOOLEAN      NOT NULL DEFAULT 1,
    olusturulma_tarihi TIMESTAMP NOT NULL
);

CREATE TABLE IF NOT EXISTS brans (
    id                INTEGER PRIMARY KEY,
    ad                VARCHAR(100) NOT NULL UNIQUE,
    randevu_suresi_dk INTEGER      NOT NULL CHECK (randevu_suresi_dk > 0),
    aktif             BOOLEAN      NOT NULL DEFAULT 1
);

CREATE TABLE IF NOT EXISTS poliklinik (
    id       INTEGER PRIMARY KEY,
    brans_id INTEGER       NOT NULL REFERENCES brans (id),
    ad       VARCHAR(100) NOT NULL UNIQUE,
    konum    VARCHAR(150),
    aktif    BOOLEAN      NOT NULL DEFAULT 1
);

CREATE TABLE IF NOT EXISTS hasta (
    id           INTEGER PRIMARY KEY REFERENCES kullanici (id),
    hasta_no     VARCHAR(50) NOT NULL UNIQUE,
    tc_kimlik_no VARCHAR(11) NOT NULL UNIQUE,
    dogum_tarihi DATE,
    cinsiyet     VARCHAR(20),
    adres        TEXT
);

CREATE TABLE IF NOT EXISTS doktor (
    id            INTEGER PRIMARY KEY REFERENCES kullanici (id),
    sicil_no      VARCHAR(50) NOT NULL UNIQUE,
    unvan         VARCHAR(50) NOT NULL CHECK (unvan IN ('PROF_DR', 'DOC_DR', 'DR_OGR_UYESI', 'OP_DR', 'UZM_DR')),
    poliklinik_id INTEGER      NOT NULL REFERENCES poliklinik (id)
);

CREATE TABLE IF NOT EXISTS personel (
    id       INTEGER PRIMARY KEY REFERENCES kullanici (id),
    sicil_no VARCHAR(50) NOT NULL UNIQUE
);

CREATE TABLE IF NOT EXISTS admin (
    id         INTEGER PRIMARY KEY REFERENCES kullanici (id),
    admin_tipi VARCHAR(10) NOT NULL CHECK (admin_tipi IN ('ADMIN', 'SUPER'))
);

CREATE TABLE IF NOT EXISTS calisma_saati (
    id              INTEGER PRIMARY KEY,
    doktor_id       INTEGER  NOT NULL REFERENCES doktor (id),
    gun             VARCHAR(15) CHECK (gun IN ('PAZARTESI', 'SALI', 'CARSAMBA', 'PERSEMBE', 'CUMA', 'CUMARTESI', 'PAZAR')),
    tarih           DATE,
    baslangic_saati TIME NOT NULL,
    bitis_saati     TIME NOT NULL,
    CHECK ((gun IS NULL) <> (tarih IS NULL)),
    CHECK (bitis_saati > baslangic_saati)
);

CREATE TABLE IF NOT EXISTS izin (
    id             INTEGER PRIMARY KEY,
    doktor_id      INTEGER      NOT NULL REFERENCES doktor (id),
    baslangic      TIMESTAMP NOT NULL,
    bitis          TIMESTAMP NOT NULL,
    aciklama       TEXT,
    durum          VARCHAR(15) NOT NULL CHECK (durum IN ('BEKLIYOR', 'ONAYLANDI', 'REDDEDILDI')),
    karar_veren_id INTEGER REFERENCES admin (id),
    talep_tarihi   TIMESTAMP NOT NULL,
    karar_tarihi   TIMESTAMP,
    CHECK (baslangic IS datetime(baslangic) AND bitis IS datetime(bitis)),
    CHECK (bitis > baslangic)
);

CREATE TABLE IF NOT EXISTS randevu (
    id                 INTEGER PRIMARY KEY,
    hasta_id           INTEGER      NOT NULL REFERENCES hasta (id),
    doktor_id          INTEGER      NOT NULL REFERENCES doktor (id),
    baslangic          TIMESTAMP NOT NULL,
    bitis              TIMESTAMP NOT NULL,
    durum              VARCHAR(20) NOT NULL CHECK (durum IN
        ('ONAY_BEKLIYOR', 'PLANLANDI', 'GELDI', 'TAMAMLANDI', 'REDDEDILDI', 'IPTAL_EDILDI', 'GELMEDI')),
    kanal              VARCHAR(10) NOT NULL CHECK (kanal IN ('ONLINE', 'BANKO')),
    hasta_notu         VARCHAR(500),
    olusturan_id       INTEGER      NOT NULL REFERENCES kullanici (id),
    iptal_kaynagi      VARCHAR(10) CHECK (iptal_kaynagi IN ('HASTA', 'DOKTOR', 'ADMIN', 'SISTEM')),
    iptal_eden_id      INTEGER REFERENCES kullanici (id),
    iptal_nedeni       TEXT,
    olusturulma_tarihi TIMESTAMP NOT NULL,
    guncellenme_tarihi TIMESTAMP,
    CHECK (baslangic IS datetime(baslangic) AND bitis IS datetime(bitis)),
    CHECK (bitis > baslangic),
    -- Iptal alanlari yalnizca iptal edilmis randevuda dolu.
    CHECK (durum = 'IPTAL_EDILDI' OR (iptal_kaynagi IS NULL AND iptal_eden_id IS NULL AND iptal_nedeni IS NULL))
);

-- Ayni doktora ayni baslangicta iki aktif randevu olamaz (iptal ve red edilenler haric).
CREATE UNIQUE INDEX IF NOT EXISTS ux_randevu_doktor_baslangic
    ON randevu (doktor_id, baslangic)
    WHERE durum NOT IN ('IPTAL_EDILDI', 'REDDEDILDI');

CREATE TABLE IF NOT EXISTS muayene_notu (
    id                 INTEGER PRIMARY KEY,
    randevu_id         INTEGER    NOT NULL UNIQUE REFERENCES randevu (id),
    not_metni          TEXT      NOT NULL,
    olusturulma_tarihi TIMESTAMP NOT NULL,
    guncellenme_tarihi TIMESTAMP
);

CREATE TABLE IF NOT EXISTS bildirim (
    id                 INTEGER PRIMARY KEY,
    kullanici_id       INTEGER      NOT NULL REFERENCES kullanici (id),
    randevu_id         INTEGER REFERENCES randevu (id),
    kanal              VARCHAR(10) NOT NULL CHECK (kanal IN ('EPOSTA', 'UYGULAMA')),
    mesaj              TEXT        NOT NULL,
    gonderim_durumu    VARCHAR(30) NOT NULL CHECK (gonderim_durumu IN ('BEKLIYOR', 'GONDERILDI', 'HATA')),
    okundu_mu          BOOLEAN     NOT NULL DEFAULT 0,
    olusturulma_tarihi TIMESTAMP NOT NULL
);

-- kayit_id bilerek yabanci anahtar degil.
CREATE TABLE IF NOT EXISTS islem_kaydi (
    id         INTEGER PRIMARY KEY,
    yapan_id   INTEGER REFERENCES kullanici (id),
    islem_turu VARCHAR(50) NOT NULL,
    tablo_adi  VARCHAR(50) NOT NULL,
    kayit_id   INTEGER,
    eski_deger TEXT,
    yeni_deger TEXT,
    gerekce    TEXT,
    tarih      TIMESTAMP NOT NULL
);

-- Giris ve hesap aramasi buyuk/kucuk harf ayirmaz (upper(eposta)); tablodaki UNIQUE ayirir.
CREATE UNIQUE INDEX IF NOT EXISTS ux_kullanici_eposta ON kullanici (upper(eposta));

-- Listeler, bos saat hesabi ve bildirim sayisi. ux_randevu_doktor_baslangic iptalleri icermedigi icin takvimde kullanilamaz.
CREATE INDEX IF NOT EXISTS ix_randevu_doktor ON randevu (doktor_id, baslangic);
CREATE INDEX IF NOT EXISTS ix_randevu_hasta ON randevu (hasta_id, baslangic);
CREATE INDEX IF NOT EXISTS ix_randevu_durum ON randevu (durum, baslangic);
CREATE INDEX IF NOT EXISTS ix_randevu_baslangic ON randevu (baslangic);
CREATE INDEX IF NOT EXISTS ix_calisma_saati_doktor ON calisma_saati (doktor_id);
CREATE INDEX IF NOT EXISTS ix_izin_doktor ON izin (doktor_id, baslangic);
CREATE INDEX IF NOT EXISTS ix_bildirim_kullanici ON bildirim (kullanici_id, kanal);
