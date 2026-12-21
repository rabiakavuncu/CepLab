package ceplab.model;

/** Laboratuvardan sorumlu akademisyen. Talepleri onaylar, cihazları yönetir. */
public class Akademisyen extends Kullanici {

    public Akademisyen(int id, String kullaniciAdi, String adSoyad, String bolum, String eposta, boolean aktif) {
        super(id, kullaniciAdi, adSoyad, bolum, eposta, aktif);
    }

    @Override
    public String getRolAdi() {
        return "Akademisyen";
    }

    @Override
    public boolean akademisyenMi() {
        return true;
    }
}
