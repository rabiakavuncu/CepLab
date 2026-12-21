package ceplab.veritabani;

import ceplab.model.Akademisyen;
import ceplab.model.IslemHatasi;
import ceplab.model.Kullanici;
import ceplab.model.Ogrenci;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.ArrayList;
import java.util.List;

/** kullanicilar tablosu ile ilgili tüm SQL işlemleri (DAO = Data Access Object). */
public class KullaniciDAO {

    /** Satırdaki "rol" değerine göre Ogrenci ya da Akademisyen nesnesi oluşturur. */
    private Kullanici satirdanOku(ResultSet rs) throws SQLException {
        int id = rs.getInt("id");
        String kullaniciAdi = rs.getString("kullanici_adi");
        String adSoyad = rs.getString("ad_soyad");
        String bolum = rs.getString("bolum");
        String eposta = rs.getString("eposta");
        boolean aktif = rs.getBoolean("aktif");

        if ("AKADEMISYEN".equals(rs.getString("rol"))) {
            return new Akademisyen(id, kullaniciAdi, adSoyad, bolum, eposta, aktif);
        }
        return new Ogrenci(id, kullaniciAdi, adSoyad, bolum, eposta, aktif);
    }

    /**
     * Giriş kontrolü. Bilgiler doğruysa kullanıcıyı, yanlışsa null döndürür.
     * rol: "OGRENCI" ya da "AKADEMISYEN" (giriş ekranında seçilen sekme).
     */
    public Kullanici girisYap(String kullaniciAdi, String sifre, String rol) throws SQLException {
        String sql = "SELECT * FROM kullanicilar WHERE kullanici_adi = ? AND sifre_ozeti = ? AND rol = ? AND aktif = TRUE";
        try (Connection c = Veritabani.baglan();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, kullaniciAdi);
            ps.setString(2, Sifreleme.ozet(sifre));
            ps.setString(3, rol);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return satirdanOku(rs);
                }
                return null;
            }
        }
    }

    public List<Ogrenci> ogrencileriGetir() throws SQLException {
        List<Ogrenci> liste = new ArrayList<>();
        String sql = "SELECT * FROM kullanicilar WHERE rol = 'OGRENCI' ORDER BY kullanici_adi";
        try (Connection c = Veritabani.baglan();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                liste.add((Ogrenci) satirdanOku(rs));
            }
        }
        return liste;
    }

    public void ogrenciEkle(String ogrenciNo, String adSoyad, String bolum, String eposta, String sifre)
            throws SQLException, IslemHatasi {
        String sql = "INSERT INTO kullanicilar (kullanici_adi, sifre_ozeti, ad_soyad, rol, bolum, eposta) "
                   + "VALUES (?, ?, ?, 'OGRENCI', ?, ?)";
        try (Connection c = Veritabani.baglan();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, ogrenciNo);
            ps.setString(2, Sifreleme.ozet(sifre));
            ps.setString(3, adSoyad);
            ps.setString(4, bolum);
            ps.setString(5, eposta);
            ps.executeUpdate();
        } catch (SQLIntegrityConstraintViolationException e) {
            // kullanici_adi sütunu UNIQUE olduğu için aynı numara ikinci kez eklenemez.
            throw new IslemHatasi("Bu öğrenci numarası zaten kayıtlı.");
        }
    }

    /** Öğrenci bilgilerini günceller. yeniSifre boşsa şifreye dokunulmaz. */
    public void ogrenciGuncelle(int id, String ogrenciNo, String adSoyad, String bolum, String eposta, String yeniSifre)
            throws SQLException, IslemHatasi {
        try (Connection c = Veritabani.baglan()) {
            String sql = "UPDATE kullanicilar SET kullanici_adi = ?, ad_soyad = ?, bolum = ?, eposta = ? WHERE id = ?";
            try (PreparedStatement ps = c.prepareStatement(sql)) {
                ps.setString(1, ogrenciNo);
                ps.setString(2, adSoyad);
                ps.setString(3, bolum);
                ps.setString(4, eposta);
                ps.setInt(5, id);
                ps.executeUpdate();
            }
            if (yeniSifre != null && !yeniSifre.isEmpty()) {
                try (PreparedStatement ps = c.prepareStatement("UPDATE kullanicilar SET sifre_ozeti = ? WHERE id = ?")) {
                    ps.setString(1, Sifreleme.ozet(yeniSifre));
                    ps.setInt(2, id);
                    ps.executeUpdate();
                }
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            throw new IslemHatasi("Bu öğrenci numarası başka bir öğrencide kayıtlı.");
        }
    }

    /** Öğrenciyi silmek yerine pasif yaparız; böylece eski ödünç kayıtları bozulmaz. */
    public void aktiflikDegistir(int id, boolean aktif) throws SQLException {
        try (Connection c = Veritabani.baglan();
             PreparedStatement ps = c.prepareStatement("UPDATE kullanicilar SET aktif = ? WHERE id = ?")) {
            ps.setBoolean(1, aktif);
            ps.setInt(2, id);
            ps.executeUpdate();
        }
    }

    public void sifreDegistir(int id, String eskiSifre, String yeniSifre) throws SQLException, IslemHatasi {
        if (yeniSifre.length() < 6) {
            throw new IslemHatasi("Yeni şifre en az 6 karakter olmalı.");
        }
        String sql = "UPDATE kullanicilar SET sifre_ozeti = ? WHERE id = ? AND sifre_ozeti = ?";
        try (Connection c = Veritabani.baglan();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, Sifreleme.ozet(yeniSifre));
            ps.setInt(2, id);
            ps.setString(3, Sifreleme.ozet(eskiSifre));
            int degisen = ps.executeUpdate();
            if (degisen == 0) {
                throw new IslemHatasi("Mevcut şifren yanlış.");
            }
        }
    }
}
