-- =====================================================================
-- CepLab - Uzaktan Arduino Laboratuvarı (Remote Lab) Modülü
-- Mevcut CepLab tablolarına (kullanicilar, cihazlar, oduncler,
-- rezervasyonlar, arizalar) DOKUNMADAN eklenen bağımsız tablolar.
-- Bu tablolar UzaktanLabDAO tarafından ilk kullanımda otomatik de oluşturulur.
-- =====================================================================

USE ceplab;

-- Uzaktan erişime açık Arduino / mikrodenetleyici istasyonları
CREATE TABLE IF NOT EXISTS uzaktan_istasyonlar (
    id          INT AUTO_INCREMENT PRIMARY KEY,
    kod         VARCHAR(25)  NOT NULL UNIQUE,
    ad          VARCHAR(120) NOT NULL,
    kart_tipi   VARCHAR(80)  NOT NULL,
    fqbn        VARCHAR(80)  NOT NULL,
    seri_port   VARCHAR(40)  NOT NULL,
    konum       VARCHAR(100),
    kamera_url  VARCHAR(255),
    api_url     VARCHAR(255),
    aciklama    VARCHAR(300),
    aktif       BOOLEAN NOT NULL DEFAULT TRUE
);

-- Zaman dilimli uzaktan rezervasyonlar (süre dolunca otomatik SURE_DOLDU olur)
CREATE TABLE IF NOT EXISTS uzaktan_rezervasyonlar (
    id                INT AUTO_INCREMENT PRIMARY KEY,
    istasyon_id       INT NOT NULL,
    kullanici_id      INT NOT NULL,
    baslangic_zamani  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    bitis_zamani      DATETIME NOT NULL,
    sure_dakika       INT NOT NULL,
    durum             ENUM('AKTIF', 'TAMAMLANDI', 'SURE_DOLDU', 'IPTAL') NOT NULL DEFAULT 'AKTIF',
    FOREIGN KEY (istasyon_id)  REFERENCES uzaktan_istasyonlar(id),
    FOREIGN KEY (kullanici_id) REFERENCES kullanicilar(id)
);

-- Uzaktan kod yükleme geçmişi (arduino-cli derleme ve yükleme kayıtları)
CREATE TABLE IF NOT EXISTS uzaktan_kod_yuklemeleri (
    id              INT AUTO_INCREMENT PRIMARY KEY,
    rezervasyon_id  INT NOT NULL,
    istasyon_id     INT NOT NULL,
    kullanici_id    INT NOT NULL,
    dosya_adi       VARCHAR(120) NOT NULL,
    durum           ENUM('BASARILI', 'HATA') NOT NULL,
    cikti           TEXT,
    yukleme_zamani  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (rezervasyon_id) REFERENCES uzaktan_rezervasyonlar(id),
    FOREIGN KEY (istasyon_id)    REFERENCES uzaktan_istasyonlar(id),
    FOREIGN KEY (kullanici_id)   REFERENCES kullanicilar(id)
);

-- Varsayılan uzaktan Arduino istasyonları (tekrar çalıştırmada çakışmaz)
INSERT IGNORE INTO uzaktan_istasyonlar (kod, ad, kart_tipi, fqbn, seri_port, konum, kamera_url, api_url, aciklama) VALUES
('REM-ARD-01', 'Arduino Uno R3 — Uzaktan Lab İstasyonu 1',
 'Arduino Uno R3', 'arduino:avr:uno', 'COM3', 'Uzaktan Lab Masası 1',
 '', '',
 'USB üzerinden bağlı gerçek Arduino Uno R3 istasyonu (COM portu sunucudan otomatik algılanır).'),
('REM-ARD-02', 'Arduino Uno R3 — Uzaktan Lab İstasyonu 2',
 'Arduino Uno R3', 'arduino:avr:uno', 'COM4', 'Uzaktan Lab Masası 2',
 '', '',
 'USB üzerinden bağlı gerçek Arduino Uno R3 deney istasyonu.'),
('REM-ARD-03', 'Arduino Mega 2560 — Uzaktan Lab İstasyonu 3',
 'Arduino Mega 2560', 'arduino:avr:mega', 'COM5', 'Uzaktan Lab Masası 3',
 '', '',
 'Çoklu pinli gerçek Arduino Mega 2560 istasyonu.'),
('REM-ESP-01', 'ESP32 DevKit — Uzaktan Lab İstasyonu 4',
 'ESP32 Dev Module', 'esp32:esp32:esp32', 'COM6', 'Uzaktan Lab Masası 4',
 '', '',
 'ESP32 tabanlı uzaktan erişim ve seri port istasyonu.');
