package ceplab.uzaktanlab.model;

import java.time.LocalDateTime;

/**
 * Uzaktan Arduino istasyonuna yapılan bir kod derleme/yükleme işleminin kaydı.
 */
public class KodYuklemeKaydi {

    private final int id;
    private final String istasyonKodu;
    private final String kullaniciAdi;
    private final String dosyaAdi;
    private final String durum;
    private final String cikti;
    private final LocalDateTime yuklemeZamani;

    public KodYuklemeKaydi(int id, String istasyonKodu, String kullaniciAdi, String dosyaAdi,
                           String durum, String cikti, LocalDateTime yuklemeZamani) {
        this.id = id;
        this.istasyonKodu = istasyonKodu;
        this.kullaniciAdi = kullaniciAdi;
        this.dosyaAdi = dosyaAdi;
        this.durum = durum;
        this.cikti = cikti;
        this.yuklemeZamani = yuklemeZamani;
    }

    public int getId() { return id; }
    public String getIstasyonKodu() { return istasyonKodu; }
    public String getKullaniciAdi() { return kullaniciAdi; }
    public String getDosyaAdi() { return dosyaAdi; }
    public String getDurum() { return durum; }
    public String getCikti() { return cikti; }
    public LocalDateTime getYuklemeZamani() { return yuklemeZamani; }

    public String durumYazisi() {
        return "BASARILI".equals(durum) ? "Başarılı" : "Hata";
    }
}
