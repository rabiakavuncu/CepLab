package ceplab.model;

/**
 * Sisteme giriş yapan herkesin ortak özellikleri.
 * Soyut (abstract) sınıftır: doğrudan "new Kullanici()" yapılamaz,
 * Ogrenci ya da Akademisyen nesnesi oluşturulur (kalıtım).
 */
public abstract class Kullanici {

    private int id;
    private String kullaniciAdi;
    private String adSoyad;
    private String bolum;
    private String eposta;
    private boolean aktif;

    public Kullanici(int id, String kullaniciAdi, String adSoyad, String bolum, String eposta, boolean aktif) {
        this.id = id;
        this.kullaniciAdi = kullaniciAdi;
        this.adSoyad = adSoyad;
        this.bolum = bolum;
        this.eposta = eposta;
        this.aktif = aktif;
    }

    // Alt sınıflar bu metotları kendine göre doldurur (polimorfizm).
    public abstract String getRolAdi();

    public abstract boolean akademisyenMi();

    public int getId() { return id; }
    public String getKullaniciAdi() { return kullaniciAdi; }
    public String getAdSoyad() { return adSoyad; }
    public String getBolum() { return bolum; }
    public String getEposta() { return eposta; }
    public boolean isAktif() { return aktif; }

    @Override
    public String toString() {
        return adSoyad;
    }
}
