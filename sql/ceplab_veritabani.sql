-- =====================================================================
-- CepLab - Laboratuvar Ödünç ve Rezervasyon Sistemi
-- Veritabanı ve tablolar (MySQL 8)
-- Program ilk açılışta bu dosyayı kendisi çalıştırır.
-- İsterseniz MySQL Workbench'te de elle çalıştırabilirsiniz.
-- =====================================================================

CREATE DATABASE IF NOT EXISTS ceplab CHARACTER SET utf8mb4 COLLATE utf8mb4_turkish_ci;

USE ceplab;

-- Kullanıcılar: hem akademisyenler hem öğrenciler bu tabloda.
-- Öğrencilerin kullanıcı adı öğrenci numarasıdır.
-- Şifreler düz metin değil, SHA-256 özeti (64 karakter) olarak saklanır.
CREATE TABLE IF NOT EXISTS kullanicilar (
    id            INT AUTO_INCREMENT PRIMARY KEY,
    kullanici_adi VARCHAR(50)  NOT NULL UNIQUE,
    sifre_ozeti   CHAR(64)     NOT NULL,
    ad_soyad      VARCHAR(100) NOT NULL,
    rol           ENUM('AKADEMISYEN', 'OGRENCI') NOT NULL,
    bolum         VARCHAR(100),
    eposta        VARCHAR(120),
    aktif         BOOLEAN NOT NULL DEFAULT TRUE
);

-- Cihazlar: her fiziksel cihaz ayrı bir satırdır (ARD-01, ARD-02 ...).
-- tur = TASINABILIR : öğrenci ödünç alıp götürebilir.
-- tur = DEMIRBAS    : laboratuvardan çıkmaz, saatlik rezerve edilir.
CREATE TABLE IF NOT EXISTS cihazlar (
    id        INT AUTO_INCREMENT PRIMARY KEY,
    kod       VARCHAR(20)  NOT NULL UNIQUE,
    ad        VARCHAR(100) NOT NULL,
    kategori  VARCHAR(60)  NOT NULL,
    tur       ENUM('TASINABILIR', 'DEMIRBAS') NOT NULL,
    konum     VARCHAR(80),
    aciklama  VARCHAR(300),
    fotograf  VARCHAR(200),
    durum     ENUM('MUSAIT', 'TALEP_EDILDI', 'ODUNCTE', 'ARIZALI') NOT NULL DEFAULT 'MUSAIT'
);

-- Ödünç kayıtları (taşınabilir cihazlar için).
-- Akış: BEKLIYOR -> ONAYLANDI -> IADE_EDILDI
--       BEKLIYOR -> REDDEDILDI   veya   BEKLIYOR -> IPTAL (öğrenci geri çekti)
CREATE TABLE IF NOT EXISTS oduncler (
    id                INT AUTO_INCREMENT PRIMARY KEY,
    cihaz_id          INT  NOT NULL,
    ogrenci_id        INT  NOT NULL,
    talep_tarihi      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    son_teslim_tarihi DATE NOT NULL,
    iade_tarihi       DATETIME NULL,
    durum             ENUM('BEKLIYOR', 'ONAYLANDI', 'REDDEDILDI', 'IPTAL', 'IADE_EDILDI') NOT NULL DEFAULT 'BEKLIYOR',
    ogrenci_notu      VARCHAR(300),
    akademisyen_notu  VARCHAR(300),
    FOREIGN KEY (cihaz_id)   REFERENCES cihazlar(id),
    FOREIGN KEY (ogrenci_id) REFERENCES kullanicilar(id)
);

-- Laboratuvar rezervasyonları (demirbaş cihazlar için, ders saati bloklarıyla).
CREATE TABLE IF NOT EXISTS rezervasyonlar (
    id            INT AUTO_INCREMENT PRIMARY KEY,
    cihaz_id      INT  NOT NULL,
    ogrenci_id    INT  NOT NULL,
    tarih         DATE NOT NULL,
    saat_araligi  VARCHAR(20) NOT NULL,
    amac          VARCHAR(200),
    durum         ENUM('BEKLIYOR', 'ONAYLANDI', 'REDDEDILDI', 'IPTAL') NOT NULL DEFAULT 'BEKLIYOR',
    olusturma     DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (cihaz_id)   REFERENCES cihazlar(id),
    FOREIGN KEY (ogrenci_id) REFERENCES kullanicilar(id)
);

-- Arıza kayıtları. Arıza açılınca cihaz ARIZALI olur, çözülünce tekrar MUSAIT olur.
CREATE TABLE IF NOT EXISTS arizalar (
    id              INT AUTO_INCREMENT PRIMARY KEY,
    cihaz_id        INT NOT NULL,
    bildiren_id     INT NOT NULL,
    aciklama        VARCHAR(300) NOT NULL,
    durum           ENUM('ACIK', 'COZULDU') NOT NULL DEFAULT 'ACIK',
    bildirim_tarihi DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    cozum_tarihi    DATETIME NULL,
    cozum_notu      VARCHAR(300),
    FOREIGN KEY (cihaz_id)    REFERENCES cihazlar(id),
    FOREIGN KEY (bildiren_id) REFERENCES kullanicilar(id)
);
