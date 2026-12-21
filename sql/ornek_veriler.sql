-- =====================================================================
-- CepLab - Örnek (demo) veriler
-- Program, kullanicilar tablosu boşsa bu dosyayı bir kez çalıştırır.
-- Şifreler SHA-256 özeti olarak yazılmıştır (düz şifre burada yoktur).
-- Tarihler CURDATE() / NOW() ile verildiği için demo her gün güncel görünür.
-- =====================================================================

USE ceplab;

-- ---------- Kullanıcılar ----------
INSERT INTO kullanicilar (kullanici_adi, sifre_ozeti, ad_soyad, rol, bolum, eposta) VALUES
('akademisyen', '4e765a925561eaa681b649704713881cbee7ce248bf4dd64f303fe671675e0b4', 'Doç. Dr. Ümit Şentürk', 'AKADEMISYEN', 'Bilgisayar Mühendisliği', 'murat.yildiz@universite.edu.tr'),
('20260001', 'ffc725775bb5581edde981a2d2b67e777683d0e30fc52863af625b0134b084c2', 'Ayşe Demir',    'OGRENCI', 'Bilgisayar Mühendisliği',     'ayse.demir@ogr.universite.edu.tr'),
('20260002', 'ffc725775bb5581edde981a2d2b67e777683d0e30fc52863af625b0134b084c2', 'Mehmet Kaya',   'OGRENCI', 'Bilgisayar Mühendisliği',     'mehmet.kaya@ogr.universite.edu.tr'),
('20260003', 'ffc725775bb5581edde981a2d2b67e777683d0e30fc52863af625b0134b084c2', 'Zeynep Arslan', 'OGRENCI', 'Elektrik-Elektronik Müh.',    'zeynep.arslan@ogr.universite.edu.tr'),
('20260004', 'ffc725775bb5581edde981a2d2b67e777683d0e30fc52863af625b0134b084c2', 'Emre Çelik',    'OGRENCI', 'Mekatronik Mühendisliği',     'emre.celik@ogr.universite.edu.tr'),
('20260005', 'ffc725775bb5581edde981a2d2b67e777683d0e30fc52863af625b0134b084c2', 'Elif Şahin',    'OGRENCI', 'Elektrik-Elektronik Müh.',    'elif.sahin@ogr.universite.edu.tr');

-- ---------- Taşınabilir cihazlar (öğrenci ödünç alabilir) ----------
INSERT INTO cihazlar (kod, ad, kategori, tur, konum, aciklama, fotograf) VALUES
('ARD-01', 'Arduino Uno R3', 'Geliştirme Kartı', 'TASINABILIR', 'Dolap A', 'USB kablosu ile birlikte verilir.', 'resimler/arduino-uno.jpg'),
('ARD-02', 'Arduino Uno R3', 'Geliştirme Kartı', 'TASINABILIR', 'Dolap A', 'USB kablosu ile birlikte verilir.', 'resimler/arduino-uno.jpg'),
('ARD-03', 'Arduino Uno R3', 'Geliştirme Kartı', 'TASINABILIR', 'Dolap A', 'USB kablosu ile birlikte verilir.', 'resimler/arduino-uno.jpg'),
('ARD-04', 'Arduino Uno R3', 'Geliştirme Kartı', 'TASINABILIR', 'Dolap A', 'USB kablosu ile birlikte verilir.', 'resimler/arduino-uno.jpg'),
('ARD-05', 'Arduino Uno R3', 'Geliştirme Kartı', 'TASINABILIR', 'Dolap A', 'USB kablosu ile birlikte verilir.', 'resimler/arduino-uno.jpg'),
('MEGA-01', 'Arduino Mega 2560', 'Geliştirme Kartı', 'TASINABILIR', 'Dolap A', '54 dijital pinli, büyük projeler için.', 'resimler/arduino-mega.jpg'),
('MEGA-02', 'Arduino Mega 2560', 'Geliştirme Kartı', 'TASINABILIR', 'Dolap A', '54 dijital pinli, büyük projeler için.', 'resimler/arduino-mega.jpg'),
('MEGA-03', 'Arduino Mega 2560', 'Geliştirme Kartı', 'TASINABILIR', 'Dolap A', '54 dijital pinli, büyük projeler için.', 'resimler/arduino-mega.jpg'),
('ESP-01', 'ESP32 Geliştirme Kartı', 'IoT / Kablosuz', 'TASINABILIR', 'Dolap A', 'Wi-Fi ve Bluetooth destekli.', 'resimler/esp32.jpg'),
('ESP-02', 'ESP32 Geliştirme Kartı', 'IoT / Kablosuz', 'TASINABILIR', 'Dolap A', 'Wi-Fi ve Bluetooth destekli.', 'resimler/esp32.jpg'),
('ESP-03', 'ESP32 Geliştirme Kartı', 'IoT / Kablosuz', 'TASINABILIR', 'Dolap A', 'Wi-Fi ve Bluetooth destekli.', 'resimler/esp32.jpg'),
('ESP-04', 'ESP32 Geliştirme Kartı', 'IoT / Kablosuz', 'TASINABILIR', 'Dolap A', 'Wi-Fi ve Bluetooth destekli.', 'resimler/esp32.jpg'),
('RPI-01', 'Raspberry Pi 4 Model B', 'Tek Kartlı Bilgisayar', 'TASINABILIR', 'Dolap B', '4 GB RAM, güç adaptörü ve SD kart dahil.', 'resimler/raspberry-pi-4.jpg'),
('RPI-02', 'Raspberry Pi 4 Model B', 'Tek Kartlı Bilgisayar', 'TASINABILIR', 'Dolap B', '4 GB RAM, güç adaptörü ve SD kart dahil.', 'resimler/raspberry-pi-4.jpg'),
('RPI-03', 'Raspberry Pi 4 Model B', 'Tek Kartlı Bilgisayar', 'TASINABILIR', 'Dolap B', '4 GB RAM, güç adaptörü ve SD kart dahil.', 'resimler/raspberry-pi-4.jpg'),
('PICO-01', 'Raspberry Pi Pico', 'Mikrodenetleyici', 'TASINABILIR', 'Dolap B', 'RP2040 işlemcili, pinleri lehimli.', 'resimler/raspberry-pi-pico.jpg'),
('PICO-02', 'Raspberry Pi Pico', 'Mikrodenetleyici', 'TASINABILIR', 'Dolap B', 'RP2040 işlemcili, pinleri lehimli.', 'resimler/raspberry-pi-pico.jpg'),
('PICO-03', 'Raspberry Pi Pico', 'Mikrodenetleyici', 'TASINABILIR', 'Dolap B', 'RP2040 işlemcili, pinleri lehimli.', 'resimler/raspberry-pi-pico.jpg'),
('PICO-04', 'Raspberry Pi Pico', 'Mikrodenetleyici', 'TASINABILIR', 'Dolap B', 'RP2040 işlemcili, pinleri lehimli.', 'resimler/raspberry-pi-pico.jpg'),
('MM-01', 'Dijital Multimetre', 'Ölçüm Cihazı', 'TASINABILIR', 'Dolap C', 'Gerilim, akım ve direnç ölçümü. Problarıyla verilir.', 'resimler/multimetre.jpg'),
('MM-02', 'Dijital Multimetre', 'Ölçüm Cihazı', 'TASINABILIR', 'Dolap C', 'Gerilim, akım ve direnç ölçümü. Problarıyla verilir.', 'resimler/multimetre.jpg'),
('MM-03', 'Dijital Multimetre', 'Ölçüm Cihazı', 'TASINABILIR', 'Dolap C', 'Gerilim, akım ve direnç ölçümü. Problarıyla verilir.', 'resimler/multimetre.jpg'),
('MM-04', 'Dijital Multimetre', 'Ölçüm Cihazı', 'TASINABILIR', 'Dolap C', 'Gerilim, akım ve direnç ölçümü. Problarıyla verilir.', 'resimler/multimetre.jpg'),
('MM-05', 'Dijital Multimetre', 'Ölçüm Cihazı', 'TASINABILIR', 'Dolap C', 'Gerilim, akım ve direnç ölçümü. Problarıyla verilir.', 'resimler/multimetre.jpg'),
('BB-01', 'Breadboard (830 delik)', 'Devre Elemanı', 'TASINABILIR', 'Dolap C', 'Jumper kablo seti ile birlikte verilir.', 'resimler/breadboard.jpg'),
('BB-02', 'Breadboard (830 delik)', 'Devre Elemanı', 'TASINABILIR', 'Dolap C', 'Jumper kablo seti ile birlikte verilir.', 'resimler/breadboard.jpg'),
('BB-03', 'Breadboard (830 delik)', 'Devre Elemanı', 'TASINABILIR', 'Dolap C', 'Jumper kablo seti ile birlikte verilir.', 'resimler/breadboard.jpg'),
('BB-04', 'Breadboard (830 delik)', 'Devre Elemanı', 'TASINABILIR', 'Dolap C', 'Jumper kablo seti ile birlikte verilir.', 'resimler/breadboard.jpg'),
('BB-05', 'Breadboard (830 delik)', 'Devre Elemanı', 'TASINABILIR', 'Dolap C', 'Jumper kablo seti ile birlikte verilir.', 'resimler/breadboard.jpg'),
('BB-06', 'Breadboard (830 delik)', 'Devre Elemanı', 'TASINABILIR', 'Dolap C', 'Jumper kablo seti ile birlikte verilir.', 'resimler/breadboard.jpg'),
('BB-07', 'Breadboard (830 delik)', 'Devre Elemanı', 'TASINABILIR', 'Dolap C', 'Jumper kablo seti ile birlikte verilir.', 'resimler/breadboard.jpg'),
('BB-08', 'Breadboard (830 delik)', 'Devre Elemanı', 'TASINABILIR', 'Dolap C', 'Jumper kablo seti ile birlikte verilir.', 'resimler/breadboard.jpg'),
('PK-01', 'PICkit 4 Programlayıcı', 'Programlayıcı', 'TASINABILIR', 'Dolap B', 'PIC mikrodenetleyicileri programlamak için.', 'resimler/pickit.jpg'),
('PK-02', 'PICkit 4 Programlayıcı', 'Programlayıcı', 'TASINABILIR', 'Dolap B', 'PIC mikrodenetleyicileri programlamak için.', 'resimler/pickit.jpg'),
('SRV-01', 'SG90 Servo Motor', 'Motor / Aktüatör', 'TASINABILIR', 'Dolap D', '180 derece mikro servo.', 'resimler/servo.jpg'),
('SRV-02', 'SG90 Servo Motor', 'Motor / Aktüatör', 'TASINABILIR', 'Dolap D', '180 derece mikro servo.', 'resimler/servo.jpg'),
('SRV-03', 'SG90 Servo Motor', 'Motor / Aktüatör', 'TASINABILIR', 'Dolap D', '180 derece mikro servo.', 'resimler/servo.jpg'),
('SRV-04', 'SG90 Servo Motor', 'Motor / Aktüatör', 'TASINABILIR', 'Dolap D', '180 derece mikro servo.', 'resimler/servo.jpg'),
('SRV-05', 'SG90 Servo Motor', 'Motor / Aktüatör', 'TASINABILIR', 'Dolap D', '180 derece mikro servo.', 'resimler/servo.jpg'),
('SRV-06', 'SG90 Servo Motor', 'Motor / Aktüatör', 'TASINABILIR', 'Dolap D', '180 derece mikro servo.', 'resimler/servo.jpg'),
('US-01', 'HC-SR04 Ultrasonik Sensör', 'Sensör', 'TASINABILIR', 'Dolap D', '2 cm - 4 m arası mesafe ölçer.', 'resimler/ultrasonik-sensor.jpg'),
('US-02', 'HC-SR04 Ultrasonik Sensör', 'Sensör', 'TASINABILIR', 'Dolap D', '2 cm - 4 m arası mesafe ölçer.', 'resimler/ultrasonik-sensor.jpg'),
('US-03', 'HC-SR04 Ultrasonik Sensör', 'Sensör', 'TASINABILIR', 'Dolap D', '2 cm - 4 m arası mesafe ölçer.', 'resimler/ultrasonik-sensor.jpg'),
('US-04', 'HC-SR04 Ultrasonik Sensör', 'Sensör', 'TASINABILIR', 'Dolap D', '2 cm - 4 m arası mesafe ölçer.', 'resimler/ultrasonik-sensor.jpg'),
('US-05', 'HC-SR04 Ultrasonik Sensör', 'Sensör', 'TASINABILIR', 'Dolap D', '2 cm - 4 m arası mesafe ölçer.', 'resimler/ultrasonik-sensor.jpg'),
('US-06', 'HC-SR04 Ultrasonik Sensör', 'Sensör', 'TASINABILIR', 'Dolap D', '2 cm - 4 m arası mesafe ölçer.', 'resimler/ultrasonik-sensor.jpg'),
('NANO-01', 'Arduino Nano', 'Geliştirme Kartı', 'TASINABILIR', 'Dolap A', 'Breadboard üzerine takılabilen küçük Arduino. Mini USB kablosuyla verilir.', 'resimler/arduino-nano.jpg'),
('NANO-02', 'Arduino Nano', 'Geliştirme Kartı', 'TASINABILIR', 'Dolap A', 'Breadboard üzerine takılabilen küçük Arduino. Mini USB kablosuyla verilir.', 'resimler/arduino-nano.jpg'),
('NANO-03', 'Arduino Nano', 'Geliştirme Kartı', 'TASINABILIR', 'Dolap A', 'Breadboard üzerine takılabilen küçük Arduino. Mini USB kablosuyla verilir.', 'resimler/arduino-nano.jpg'),
('NANO-04', 'Arduino Nano', 'Geliştirme Kartı', 'TASINABILIR', 'Dolap A', 'Breadboard üzerine takılabilen küçük Arduino. Mini USB kablosuyla verilir.', 'resimler/arduino-nano.jpg'),
('NMCU-01', 'ESP8266 NodeMCU', 'IoT / Kablosuz', 'TASINABILIR', 'Dolap A', 'Dahili Wi-Fi. Arduino IDE ile programlanır.', 'resimler/nodemcu.jpg'),
('NMCU-02', 'ESP8266 NodeMCU', 'IoT / Kablosuz', 'TASINABILIR', 'Dolap A', 'Dahili Wi-Fi. Arduino IDE ile programlanır.', 'resimler/nodemcu.jpg'),
('NMCU-03', 'ESP8266 NodeMCU', 'IoT / Kablosuz', 'TASINABILIR', 'Dolap A', 'Dahili Wi-Fi. Arduino IDE ile programlanır.', 'resimler/nodemcu.jpg'),
('NMCU-04', 'ESP8266 NodeMCU', 'IoT / Kablosuz', 'TASINABILIR', 'Dolap A', 'Dahili Wi-Fi. Arduino IDE ile programlanır.', 'resimler/nodemcu.jpg'),
('DHT-01', 'DHT11 Sıcaklık-Nem Sensörü', 'Sensör', 'TASINABILIR', 'Dolap D', '0-50 °C sıcaklık ve %20-90 nem ölçer.', 'resimler/dht11.jpg'),
('DHT-02', 'DHT11 Sıcaklık-Nem Sensörü', 'Sensör', 'TASINABILIR', 'Dolap D', '0-50 °C sıcaklık ve %20-90 nem ölçer.', 'resimler/dht11.jpg'),
('DHT-03', 'DHT11 Sıcaklık-Nem Sensörü', 'Sensör', 'TASINABILIR', 'Dolap D', '0-50 °C sıcaklık ve %20-90 nem ölçer.', 'resimler/dht11.jpg'),
('DHT-04', 'DHT11 Sıcaklık-Nem Sensörü', 'Sensör', 'TASINABILIR', 'Dolap D', '0-50 °C sıcaklık ve %20-90 nem ölçer.', 'resimler/dht11.jpg'),
('DHT-05', 'DHT11 Sıcaklık-Nem Sensörü', 'Sensör', 'TASINABILIR', 'Dolap D', '0-50 °C sıcaklık ve %20-90 nem ölçer.', 'resimler/dht11.jpg'),
('MPU-01', 'MPU-6050 İvme ve Jiroskop', 'Sensör', 'TASINABILIR', 'Dolap D', '3 eksen ivme + 3 eksen jiroskop, I2C ile bağlanır.', 'resimler/mpu6050.jpg'),
('MPU-02', 'MPU-6050 İvme ve Jiroskop', 'Sensör', 'TASINABILIR', 'Dolap D', '3 eksen ivme + 3 eksen jiroskop, I2C ile bağlanır.', 'resimler/mpu6050.jpg'),
('MPU-03', 'MPU-6050 İvme ve Jiroskop', 'Sensör', 'TASINABILIR', 'Dolap D', '3 eksen ivme + 3 eksen jiroskop, I2C ile bağlanır.', 'resimler/mpu6050.jpg'),
('MPU-04', 'MPU-6050 İvme ve Jiroskop', 'Sensör', 'TASINABILIR', 'Dolap D', '3 eksen ivme + 3 eksen jiroskop, I2C ile bağlanır.', 'resimler/mpu6050.jpg'),
('RFID-01', 'RC522 RFID Kiti', 'Sensör', 'TASINABILIR', 'Dolap D', 'Okuyucu kart, 1 adet beyaz kart ve 1 anahtarlık etiketle verilir.', 'resimler/rfid-rc522.jpg'),
('RFID-02', 'RC522 RFID Kiti', 'Sensör', 'TASINABILIR', 'Dolap D', 'Okuyucu kart, 1 adet beyaz kart ve 1 anahtarlık etiketle verilir.', 'resimler/rfid-rc522.jpg'),
('RFID-03', 'RC522 RFID Kiti', 'Sensör', 'TASINABILIR', 'Dolap D', 'Okuyucu kart, 1 adet beyaz kart ve 1 anahtarlık etiketle verilir.', 'resimler/rfid-rc522.jpg'),
('LCD-01', '16x2 LCD Ekran', 'Ekran / Gösterge', 'TASINABILIR', 'Dolap C', 'I2C dönüştürücü takılı, 4 kabloyla bağlanır.', 'resimler/lcd-16x2.jpg'),
('LCD-02', '16x2 LCD Ekran', 'Ekran / Gösterge', 'TASINABILIR', 'Dolap C', 'I2C dönüştürücü takılı, 4 kabloyla bağlanır.', 'resimler/lcd-16x2.jpg'),
('LCD-03', '16x2 LCD Ekran', 'Ekran / Gösterge', 'TASINABILIR', 'Dolap C', 'I2C dönüştürücü takılı, 4 kabloyla bağlanır.', 'resimler/lcd-16x2.jpg'),
('LCD-04', '16x2 LCD Ekran', 'Ekran / Gösterge', 'TASINABILIR', 'Dolap C', 'I2C dönüştürücü takılı, 4 kabloyla bağlanır.', 'resimler/lcd-16x2.jpg'),
('ROLE-01', '5V Röle Modülü (1 kanal)', 'Modül', 'TASINABILIR', 'Dolap C', 'En fazla 250 V / 10 A anahtarlar. Şebeke gerilimi için hocaya danışın.', 'resimler/role-modulu.jpg'),
('ROLE-02', '5V Röle Modülü (1 kanal)', 'Modül', 'TASINABILIR', 'Dolap C', 'En fazla 250 V / 10 A anahtarlar. Şebeke gerilimi için hocaya danışın.', 'resimler/role-modulu.jpg'),
('ROLE-03', '5V Röle Modülü (1 kanal)', 'Modül', 'TASINABILIR', 'Dolap C', 'En fazla 250 V / 10 A anahtarlar. Şebeke gerilimi için hocaya danışın.', 'resimler/role-modulu.jpg'),
('ROLE-04', '5V Röle Modülü (1 kanal)', 'Modül', 'TASINABILIR', 'Dolap C', 'En fazla 250 V / 10 A anahtarlar. Şebeke gerilimi için hocaya danışın.', 'resimler/role-modulu.jpg'),
('STEP-01', '28BYJ-48 Step Motor + ULN2003', 'Motor / Aktüatör', 'TASINABILIR', 'Dolap D', 'Sürücü kartıyla birlikte verilir, 5 V ile çalışır.', 'resimler/step-motor.jpg'),
('STEP-02', '28BYJ-48 Step Motor + ULN2003', 'Motor / Aktüatör', 'TASINABILIR', 'Dolap D', 'Sürücü kartıyla birlikte verilir, 5 V ile çalışır.', 'resimler/step-motor.jpg'),
('STEP-03', '28BYJ-48 Step Motor + ULN2003', 'Motor / Aktüatör', 'TASINABILIR', 'Dolap D', 'Sürücü kartıyla birlikte verilir, 5 V ile çalışır.', 'resimler/step-motor.jpg'),
('LA-01', 'USB Lojik Analizör (8 kanal)', 'Ölçüm Cihazı', 'TASINABILIR', 'Dolap C', '24 MHz, 8 kanal. PulseView programıyla kullanılır.', 'resimler/lojik-analizor.jpg'),
('LA-02', 'USB Lojik Analizör (8 kanal)', 'Ölçüm Cihazı', 'TASINABILIR', 'Dolap C', '24 MHz, 8 kanal. PulseView programıyla kullanılır.', 'resimler/lojik-analizor.jpg');

-- ---------- Demirbaşlar (laboratuvardan çıkmaz, saatlik rezerve edilir) ----------
INSERT INTO cihazlar (kod, ad, kategori, tur, konum, aciklama, fotograf) VALUES
('OSC-01', 'Dijital Osiloskop', 'Ölçüm Cihazı', 'DEMIRBAS', 'Elektronik Lab - Masa 1', '4 kanal, 50 MHz. Problar masadadır.', 'resimler/osiloskop.jpg'),
('OSC-02', 'Dijital Osiloskop', 'Ölçüm Cihazı', 'DEMIRBAS', 'Elektronik Lab - Masa 2', '4 kanal, 50 MHz. Problar masadadır.', 'resimler/osiloskop.jpg'),
('OSC-03', 'Dijital Osiloskop', 'Ölçüm Cihazı', 'DEMIRBAS', 'Elektronik Lab - Masa 3', '4 kanal, 50 MHz. Problar masadadır.', 'resimler/osiloskop.jpg'),
('OSC-04', 'Dijital Osiloskop', 'Ölçüm Cihazı', 'DEMIRBAS', 'Elektronik Lab - Masa 4', '4 kanal, 50 MHz. Problar masadadır.', 'resimler/osiloskop.jpg'),
('PSU-01', 'Ayarlı DC Güç Kaynağı', 'Güç Kaynağı', 'DEMIRBAS', 'Elektronik Lab - Masa 1', '0-30 V, 0-5 A ayarlı.', 'resimler/guc-kaynagi.jpg'),
('PSU-02', 'Ayarlı DC Güç Kaynağı', 'Güç Kaynağı', 'DEMIRBAS', 'Elektronik Lab - Masa 2', '0-30 V, 0-5 A ayarlı.', 'resimler/guc-kaynagi.jpg'),
('PSU-03', 'Ayarlı DC Güç Kaynağı', 'Güç Kaynağı', 'DEMIRBAS', 'Elektronik Lab - Masa 3', '0-30 V, 0-5 A ayarlı.', 'resimler/guc-kaynagi.jpg'),
('PSU-04', 'Ayarlı DC Güç Kaynağı', 'Güç Kaynağı', 'DEMIRBAS', 'Elektronik Lab - Masa 4', '0-30 V, 0-5 A ayarlı.', 'resimler/guc-kaynagi.jpg'),
('SIG-01', 'Sinyal Jeneratörü', 'Sinyal Kaynağı', 'DEMIRBAS', 'Elektronik Lab - Masa 5', 'Sinüs, kare ve üçgen dalga üretir.', 'resimler/sinyal-jeneratoru.jpg'),
('SIG-02', 'Sinyal Jeneratörü', 'Sinyal Kaynağı', 'DEMIRBAS', 'Elektronik Lab - Masa 6', 'Sinüs, kare ve üçgen dalga üretir.', 'resimler/sinyal-jeneratoru.jpg'),
('LHM-01', 'Lehim İstasyonu', 'Atölye Ekipmanı', 'DEMIRBAS', 'Lehim Köşesi', 'Sıcaklık ayarlı. Havalandırma açıkken kullanın.', 'resimler/lehim-istasyonu.jpg'),
('LHM-02', 'Lehim İstasyonu', 'Atölye Ekipmanı', 'DEMIRBAS', 'Lehim Köşesi', 'Sıcaklık ayarlı. Havalandırma açıkken kullanın.', 'resimler/lehim-istasyonu.jpg'),
('LHM-03', 'Lehim İstasyonu', 'Atölye Ekipmanı', 'DEMIRBAS', 'Lehim Köşesi', 'Sıcaklık ayarlı. Havalandırma açıkken kullanın.', 'resimler/lehim-istasyonu.jpg'),
('3DP-01', '3D Yazıcı (Prusa i3)', 'Prototip Ekipmanı', 'DEMIRBAS', 'Prototip Odası', 'PLA filament ile baskı. Uzun baskılar için iki blok ayırın.', 'resimler/yazici-3d.jpg'),
('SHI-01', 'Sıcak Hava İstasyonu', 'Atölye Ekipmanı', 'DEMIRBAS', 'Lehim Köşesi', 'SMD sökme ve lehimleme için. Kullanımdan sonra soğuma modunu bekleyin.', 'resimler/sicak-hava.jpg'),
('SHI-02', 'Sıcak Hava İstasyonu', 'Atölye Ekipmanı', 'DEMIRBAS', 'Lehim Köşesi', 'SMD sökme ve lehimleme için. Kullanımdan sonra soğuma modunu bekleyin.', 'resimler/sicak-hava.jpg'),
('MIK-01', 'Stereo Mikroskop', 'Atölye Ekipmanı', 'DEMIRBAS', 'Lehim Köşesi', 'Lehim kontrolü ve küçük SMD parçalar için büyüteç.', 'resimler/stereo-mikroskop.jpg'),
('MIK-02', 'Stereo Mikroskop', 'Atölye Ekipmanı', 'DEMIRBAS', 'Prototip Odası', 'Lehim kontrolü ve küçük SMD parçalar için büyüteç.', 'resimler/stereo-mikroskop.jpg'),
('DMM-01', 'Masaüstü Dijital Multimetre', 'Ölçüm Cihazı', 'DEMIRBAS', 'Elektronik Lab - Masa 5', '6,5 haneli hassas ölçüm. Problar masadadır.', 'resimler/masa-multimetre.jpg'),
('DMM-02', 'Masaüstü Dijital Multimetre', 'Ölçüm Cihazı', 'DEMIRBAS', 'Elektronik Lab - Masa 6', '6,5 haneli hassas ölçüm. Problar masadadır.', 'resimler/masa-multimetre.jpg'),
('DMM-03', 'Masaüstü Dijital Multimetre', 'Ölçüm Cihazı', 'DEMIRBAS', 'Elektronik Lab - Masa 7', '6,5 haneli hassas ölçüm. Problar masadadır.', 'resimler/masa-multimetre.jpg');

-- ---------- Örnek ödünç kayıtları ----------
INSERT INTO oduncler (cihaz_id, ogrenci_id, talep_tarihi, son_teslim_tarihi, iade_tarihi, durum, ogrenci_notu, akademisyen_notu) VALUES
((SELECT id FROM cihazlar WHERE kod = 'ARD-02'), (SELECT id FROM kullanicilar WHERE kullanici_adi = '20260001'),
  NOW() - INTERVAL 2 HOUR, CURDATE() + INTERVAL 7 DAY, NULL, 'BEKLIYOR', 'Gömülü sistemler ödevi için.', NULL),
((SELECT id FROM cihazlar WHERE kod = 'ESP-01'), (SELECT id FROM kullanicilar WHERE kullanici_adi = '20260002'),
  NOW() - INTERVAL 1 HOUR, CURDATE() + INTERVAL 5 DAY, NULL, 'BEKLIYOR', 'Akıllı ev projesi.', NULL),
((SELECT id FROM cihazlar WHERE kod = 'MM-01'), (SELECT id FROM kullanicilar WHERE kullanici_adi = '20260001'),
  NOW() - INTERVAL 3 DAY, CURDATE() + INTERVAL 4 DAY, NULL, 'ONAYLANDI', 'Devre analizi ödevi.', NULL),
((SELECT id FROM cihazlar WHERE kod = 'RPI-01'), (SELECT id FROM kullanicilar WHERE kullanici_adi = '20260003'),
  NOW() - INTERVAL 10 DAY, CURDATE() - INTERVAL 2 DAY, NULL, 'ONAYLANDI', 'Bitirme projesi.', NULL),
((SELECT id FROM cihazlar WHERE kod = 'SRV-01'), (SELECT id FROM kullanicilar WHERE kullanici_adi = '20260004'),
  NOW() - INTERVAL 2 DAY, CURDATE() + INTERVAL 5 DAY, NULL, 'ONAYLANDI', 'Robot kol denemesi.', NULL),
((SELECT id FROM cihazlar WHERE kod = 'ARD-01'), (SELECT id FROM kullanicilar WHERE kullanici_adi = '20260002'),
  NOW() - INTERVAL 20 DAY, CURDATE() - INTERVAL 13 DAY, NOW() - INTERVAL 14 DAY, 'IADE_EDILDI', 'Sensör dersi.', 'Sağlam teslim alındı.'),
((SELECT id FROM cihazlar WHERE kod = 'BB-01'), (SELECT id FROM kullanicilar WHERE kullanici_adi = '20260005'),
  NOW() - INTERVAL 5 DAY, CURDATE() + INTERVAL 2 DAY, NULL, 'REDDEDILDI', 'Proje için.', 'Breadboard derste masada mevcut, oradan kullanabilirsin.'),
((SELECT id FROM cihazlar WHERE kod = 'DHT-01'), (SELECT id FROM kullanicilar WHERE kullanici_adi = '20260003'),
  NOW() - INTERVAL 30 MINUTE, CURDATE() + INTERVAL 7 DAY, NULL, 'BEKLIYOR', 'Sera otomasyonu ödevi.', NULL),
((SELECT id FROM cihazlar WHERE kod = 'NANO-01'), (SELECT id FROM kullanicilar WHERE kullanici_adi = '20260004'),
  NOW() - INTERVAL 1 DAY, CURDATE() + INTERVAL 6 DAY, NULL, 'ONAYLANDI', 'Çizgi izleyen robot.', NULL);

UPDATE cihazlar SET durum = 'TALEP_EDILDI' WHERE kod IN ('ARD-02', 'ESP-01', 'DHT-01');
UPDATE cihazlar SET durum = 'ODUNCTE' WHERE kod IN ('MM-01', 'RPI-01', 'SRV-01', 'NANO-01');

-- ---------- Örnek laboratuvar rezervasyonları ----------
INSERT INTO rezervasyonlar (cihaz_id, ogrenci_id, tarih, saat_araligi, amac, durum) VALUES
((SELECT id FROM cihazlar WHERE kod = 'OSC-01'), (SELECT id FROM kullanicilar WHERE kullanici_adi = '20260001'),
  CURDATE() + INTERVAL 1 DAY, '09:00-11:00', 'RC devresinde dolma-boşalma ölçümü', 'ONAYLANDI'),
((SELECT id FROM cihazlar WHERE kod = 'OSC-02'), (SELECT id FROM kullanicilar WHERE kullanici_adi = '20260002'),
  CURDATE() + INTERVAL 1 DAY, '13:00-15:00', 'PWM sinyalini gözlemleme', 'BEKLIYOR'),
((SELECT id FROM cihazlar WHERE kod = 'PSU-01'), (SELECT id FROM kullanicilar WHERE kullanici_adi = '20260003'),
  CURDATE() + INTERVAL 2 DAY, '11:00-13:00', 'Bitirme projesi güç testleri', 'BEKLIYOR'),
((SELECT id FROM cihazlar WHERE kod = '3DP-01'), (SELECT id FROM kullanicilar WHERE kullanici_adi = '20260004'),
  CURDATE() + INTERVAL 3 DAY, '15:00-17:00', 'Robot kol parçası baskısı', 'ONAYLANDI'),
((SELECT id FROM cihazlar WHERE kod = 'LHM-01'), (SELECT id FROM kullanicilar WHERE kullanici_adi = '20260005'),
  CURDATE() - INTERVAL 2 DAY, '11:00-13:00', 'Sensör kartına pin lehimleme', 'ONAYLANDI'),
((SELECT id FROM cihazlar WHERE kod = 'OSC-01'), (SELECT id FROM kullanicilar WHERE kullanici_adi = '20260002'),
  CURDATE() + INTERVAL 1 DAY, '15:00-17:00', 'Op-amp yükselteç kazanç ölçümü', 'ONAYLANDI'),
((SELECT id FROM cihazlar WHERE kod = 'MIK-01'), (SELECT id FROM kullanicilar WHERE kullanici_adi = '20260004'),
  CURDATE() + INTERVAL 2 DAY, '09:00-11:00', 'SMD direnç lehim kontrolü', 'BEKLIYOR'),
((SELECT id FROM cihazlar WHERE kod = 'DMM-01'), (SELECT id FROM kullanicilar WHERE kullanici_adi = '20260005'),
  CURDATE(), '13:00-15:00', 'Direnç toleransı ölçümü', 'ONAYLANDI');

-- ---------- Örnek arıza kayıtları ----------
INSERT INTO arizalar (cihaz_id, bildiren_id, aciklama, durum, bildirim_tarihi, cozum_tarihi, cozum_notu) VALUES
((SELECT id FROM cihazlar WHERE kod = 'SIG-02'), (SELECT id FROM kullanicilar WHERE kullanici_adi = '20260005'),
  'Kanal 2 çıkışından sinyal gelmiyor.', 'ACIK', NOW() - INTERVAL 1 DAY, NULL, NULL),
((SELECT id FROM cihazlar WHERE kod = 'US-06'), (SELECT id FROM kullanicilar WHERE kullanici_adi = 'akademisyen'),
  'Echo pini kırık, ölçüm yapmıyor.', 'ACIK', NOW() - INTERVAL 3 DAY, NULL, NULL),
((SELECT id FROM cihazlar WHERE kod = 'MM-05'), (SELECT id FROM kullanicilar WHERE kullanici_adi = 'akademisyen'),
  'Akım ölçmüyor.', 'COZULDU', NOW() - INTERVAL 6 DAY, NOW() - INTERVAL 3 DAY, 'Sigortası değiştirildi.');

UPDATE cihazlar SET durum = 'ARIZALI' WHERE kod IN ('SIG-02', 'US-06');
