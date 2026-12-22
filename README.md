# CepLab — Laboratuvar Ödünç ve Rezervasyon Sistemi

Java Nesne Tabanlı Programlama dersi dönem projesi. **Java Swing** masaüstü uygulaması, veriler **MySQL**'de tutulur, bağlantı **JDBC** ile yapılır.

Laboratuvardaki cihazlar iki türe ayrılır:

| | Taşınabilir | Demirbaş |
|---|---|---|
| Örnek | Arduino Uno/Nano/Mega, ESP32, NodeMCU, Raspberry Pi, sensörler (DHT11, MPU-6050, RFID, ultrasonik), LCD, röle, servo/step motor, multimetre, lojik analizör | Osiloskop, DC güç kaynağı, sinyal jeneratörü, masaüstü multimetre, lehim ve sıcak hava istasyonu, stereo mikroskop, 3D yazıcı |
| Öğrenci ne yapar? | **Ödünç ister**, akademisyen onaylayınca alıp götürür | **Saat ayırır** (ders bloğu), labdaki masada kullanır |
| Kural | Aynı anda en fazla 3 ödünç, en fazla 14 gün | 14 gün içine, dolu saate rezervasyon yapılamaz |

![Giriş ekranı](docs/ekranlar/01_giris.png)
![Akademisyen ana paneli](docs/ekranlar/10_ana_panel.png)
![Öğrenci kataloğu](docs/ekranlar/20_katalog.png)

## Çalıştırma   (Windows)

Gerekenler: **Java 17+** ve çalışan bir **MySQL 8** sunucusu (Workbench ile kurulan yeterli).

1. ZIP'i bir klasöre çıkarın.
2. **`CepLab-Baslat.cmd`** dosyasına çift tıklayın.
3. Açılan pencereye MySQL bilgilerinizi girin (genelde `localhost`, `3306`, `root` ve kendi MySQL şifreniz) ve **Bağlan**'a basın.
4. İlk açılışta program `ceplab` veritabanını, tabloları ve örnek verileri **kendisi oluşturur**.
5. Giriş ekranında **Öğrenci Girişi** ya da **Akademisyen Girişi** sekmesini seçip giriş yapın.

"Bu bilgisayarda hatırla" işaretlenirse MySQL bilgileri `baglanti.properties` dosyasına kaydedilir; bu dosyayı kimseyle paylaşmayın.

### IDE ile açma
- **IntelliJ IDEA:** File → Open → bu klasördeki `pom.xml`. `ceplab.CepLab` sınıfındaki `main` metodunu çalıştırın.
- **Eclipse:** File → Import → *Existing Projects into Workspace* → bu klasör. `CepLab.java` → Run As → Java Application.
- Çalışma klasörü proje klasörü olmalıdır (program `sql/` ve `resimler/` klasörlerini oradan okur).

## Klasör yapısı

```
CepLab/
├── CepLab-Baslat.cmd        Windows başlatıcısı
├── CepLab.jar               Derlenmiş program
├── lib/                     MySQL JDBC sürücüsü (mysql-connector-j)
├── sql/
│   ├── ceplab_veritabani.sql   Veritabanı ve 5 tablo
│   └── ornek_veriler.sql       Demo kullanıcılar, 100 cihaz (27 çeşit), örnek kayıtlar
├── resimler/                Gerçek cihaz fotoğrafları + KAYNAKLAR.txt (lisanslar)
├── docs/ekranlar/           Ekran görüntüleri
└── src/main/java/ceplab/
    ├── CepLab.java          main metodu
    ├── model/               Kullanici, Ogrenci, Akademisyen, Cihaz, TasinabilirCihaz,
    │                        DemirbasCihaz, CihazDurumu (enum), Odunc, Rezervasyon, Ariza...
    ├── veritabani/          Veritabani (bağlantı), Sifreleme, *DAO sınıfları (SQL sorguları)
    └── arayuz/              Swing ekranları (GirisEkrani, AnaPencere, paneller, Tema...)
```

## Ekranlar

**Akademisyen:** Ana Panel · Ödünç Talepleri · Lab Rezervasyonları (Liste + Haftalık Takvim) · Cihazlar · Öğrenciler · Arızalar · Uzaktan Laboratuvar (istasyon takibi, bakıma alma, oturum sonlandırma)
**Öğrenci:** Cihaz Kataloğu (Ödünç İste / Saat Ayır / Arıza Bildir) · Ödünçlerim · Rezervasyonlarım (Liste + Haftalık Takvim) · Uzaktan Laboratuvar

**Haftalık takvim:** Demirbaşların haftalık doluluğu 4 ders bloğu × 7 gün tablo olarak görünür. Öğrenci boş bir hücreye çift tıklayarak o saati ayırabilir; başka öğrencilerin rezervasyonlarında isim yerine sadece "Dolu" yazar.
Her iki rol de sol alttan şifresini değiştirebilir.

## Sık karşılaşılan hatalar
- **Communications link failure:** MySQL servisi kapalı ya da port yanlış.
- **Access denied for user 'root':** MySQL şifresi yanlış.
- **sql\ceplab_veritabani.sql bulunamadı:** Programı proje klasöründen başlatın.
- **Fotoğraflar görünmüyor:** `resimler` klasörü programın yanında olmalı.
- **Yeni eklenen cihazlar listede yok:** Örnek veriler sadece veritabanı ilk kurulurken yüklenir. Eski bir `ceplab` veritabanı varsa MySQL Workbench'te `DROP DATABASE ceplab;` çalıştırıp programı yeniden açın (eski kayıtlar silinir).

## Fotoğraflar
Cihaz fotoğrafları gerçek ürün fotoğraflarıdır (Wikimedia Commons, Arduino, Raspberry Pi ve Espressif dokümantasyonu). Hepsi serbest lisanslıdır; kaynaklar `resimler/KAYNAKLAR.txt` dosyasındadır.
