package ceplab.model;

/** Öğrenci kullanıcı. Kullanıcı adı aynı zamanda öğrenci numarasıdır. */
public class Ogrenci extends Kullanici {

    public Ogrenci(int id, String ogrenciNo, String adSoyad, String bolum, String eposta, boolean aktif) {
        super(id, ogrenciNo, adSoyad, bolum, eposta, aktif);
    }

    public String getOgrenciNo() {
        return getKullaniciAdi();
    }

    @Override
    public String getRolAdi() {
        return "Öğrenci";
    }

    @Override
    public boolean akademisyenMi() {
        return false;
    }
}
