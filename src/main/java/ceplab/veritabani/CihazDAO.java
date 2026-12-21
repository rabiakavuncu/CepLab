package ceplab.veritabani;

import ceplab.model.Cihaz;
import ceplab.model.CihazDurumu;
import ceplab.model.CihazOzeti;
import ceplab.model.DemirbasCihaz;
import ceplab.model.IslemHatasi;
import ceplab.model.TasinabilirCihaz;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.ArrayList;
import java.util.List;

/** cihazlar tablosu ile ilgili SQL işlemleri. */
public class CihazDAO {

    /** Satırdaki "tur" değerine göre doğru alt sınıfın nesnesini oluşturur. */
    private Cihaz satirdanOku(ResultSet rs) throws SQLException {
        int id = rs.getInt("id");
        String kod = rs.getString("kod");
        String ad = rs.getString("ad");
        String kategori = rs.getString("kategori");
        String konum = rs.getString("konum");
        String aciklama = rs.getString("aciklama");
        String fotograf = rs.getString("fotograf");
        CihazDurumu durum = CihazDurumu.valueOf(rs.getString("durum"));

        if ("DEMIRBAS".equals(rs.getString("tur"))) {
            return new DemirbasCihaz(id, kod, ad, kategori, konum, aciklama, fotograf, durum);
        }
        return new TasinabilirCihaz(id, kod, ad, kategori, konum, aciklama, fotograf, durum);
    }

    /**
     * Cihaz listesi. arama: kod/ad/kategori içinde aranır.
     * tur: null ise hepsi, değilse "TASINABILIR" ya da "DEMIRBAS".
     */
    public List<Cihaz> cihazlariGetir(String arama, String tur) throws SQLException {
        String sql = "SELECT * FROM cihazlar WHERE (kod LIKE ? OR ad LIKE ? OR kategori LIKE ?)";
        if (tur != null) {
            sql += " AND tur = ?";
        }
        sql += " ORDER BY tur DESC, ad, kod";

        List<Cihaz> liste = new ArrayList<>();
        try (Connection c = Veritabani.baglan();
             PreparedStatement ps = c.prepareStatement(sql)) {
            String desen = "%" + arama + "%";
            ps.setString(1, desen);
            ps.setString(2, desen);
            ps.setString(3, desen);
            if (tur != null) {
                ps.setString(4, tur);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    liste.add(satirdanOku(rs));
                }
            }
        }
        return liste;
    }

    /** Aynı isimdeki tüm cihazlar (ör. bütün osiloskoplar). Rezervasyon ekranında kullanılır. */
    public List<Cihaz> ayniIsimdekiCihazlar(String ad) throws SQLException {
        List<Cihaz> liste = new ArrayList<>();
        try (Connection c = Veritabani.baglan();
             PreparedStatement ps = c.prepareStatement("SELECT * FROM cihazlar WHERE ad = ? ORDER BY kod")) {
            ps.setString(1, ad);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    liste.add(satirdanOku(rs));
                }
            }
        }
        return liste;
    }

    /**
     * Katalog için cihazları isimlerine göre gruplar (GROUP BY).
     * SUM(durum = 'MUSAIT') ifadesi, müsait olanları sayar (doğruysa 1, yanlışsa 0 eklenir).
     */
    public List<CihazOzeti> katalogGetir(String tur) throws SQLException {
        String sql = "SELECT ad, kategori, tur, MIN(fotograf) AS fotograf, COUNT(*) AS toplam, "
                   + "SUM(durum = 'MUSAIT') AS musait "
                   + "FROM cihazlar WHERE tur LIKE ? GROUP BY ad, kategori, tur ORDER BY tur DESC, ad";
        List<CihazOzeti> liste = new ArrayList<>();
        try (Connection c = Veritabani.baglan();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, tur == null ? "%" : tur);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    liste.add(new CihazOzeti(rs.getString("ad"), rs.getString("kategori"), rs.getString("tur"),
                            rs.getString("fotograf"), rs.getInt("toplam"), rs.getInt("musait")));
                }
            }
        }
        return liste;
    }

    /** Ana paneldeki sayaçlar için. durum null ise tüm cihazları sayar. */
    public int cihazSayisi(CihazDurumu durum) throws SQLException {
        String sql = durum == null ? "SELECT COUNT(*) FROM cihazlar" : "SELECT COUNT(*) FROM cihazlar WHERE durum = ?";
        try (Connection c = Veritabani.baglan();
             PreparedStatement ps = c.prepareStatement(sql)) {
            if (durum != null) {
                ps.setString(1, durum.name());
            }
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    public List<String> kategoriler() throws SQLException {
        List<String> liste = new ArrayList<>();
        try (Connection c = Veritabani.baglan();
             PreparedStatement ps = c.prepareStatement("SELECT DISTINCT kategori FROM cihazlar ORDER BY kategori");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                liste.add(rs.getString(1));
            }
        }
        return liste;
    }

    public void ekle(String kod, String ad, String kategori, String tur, String konum, String aciklama, String fotograf)
            throws SQLException, IslemHatasi {
        String sql = "INSERT INTO cihazlar (kod, ad, kategori, tur, konum, aciklama, fotograf) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection c = Veritabani.baglan();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, kod);
            ps.setString(2, ad);
            ps.setString(3, kategori);
            ps.setString(4, tur);
            ps.setString(5, konum);
            ps.setString(6, aciklama);
            ps.setString(7, fotograf);
            ps.executeUpdate();
        } catch (SQLIntegrityConstraintViolationException e) {
            throw new IslemHatasi("'" + kod + "' kodlu bir cihaz zaten var. Farklı bir kod girin.");
        }
    }

    public void guncelle(int id, String kod, String ad, String kategori, String tur, String konum,
                         String aciklama, String fotograf) throws SQLException, IslemHatasi {
        // Kural: öğrencideki ya da talep edilmiş bir cihazın türü değiştirilemez.
        try (Connection c = Veritabani.baglan()) {
            try (PreparedStatement ps = c.prepareStatement("SELECT tur, durum FROM cihazlar WHERE id = ?")) {
                ps.setInt(1, id);
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    boolean turDegisiyor = !rs.getString("tur").equals(tur);
                    String durum = rs.getString("durum");
                    if (turDegisiyor && (durum.equals("ODUNCTE") || durum.equals("TALEP_EDILDI"))) {
                        throw new IslemHatasi("Bu cihaz şu an bir öğrencide ya da talep edilmiş. Türünü değiştirmek için önce iade alın.");
                    }
                }
            }
            String sql = "UPDATE cihazlar SET kod = ?, ad = ?, kategori = ?, tur = ?, konum = ?, aciklama = ?, fotograf = ? WHERE id = ?";
            try (PreparedStatement ps = c.prepareStatement(sql)) {
                ps.setString(1, kod);
                ps.setString(2, ad);
                ps.setString(3, kategori);
                ps.setString(4, tur);
                ps.setString(5, konum);
                ps.setString(6, aciklama);
                ps.setString(7, fotograf);
                ps.setInt(8, id);
                ps.executeUpdate();
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            throw new IslemHatasi("'" + kod + "' kodlu başka bir cihaz var. Farklı bir kod girin.");
        }
    }

    public void sil(int id) throws SQLException, IslemHatasi {
        try (Connection c = Veritabani.baglan();
             PreparedStatement ps = c.prepareStatement("DELETE FROM cihazlar WHERE id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLIntegrityConstraintViolationException e) {
            // FOREIGN KEY: ödünç/rezervasyon/arıza geçmişi olan cihaz silinemez.
            throw new IslemHatasi("Bu cihazın geçmiş kayıtları (ödünç, rezervasyon veya arıza) olduğu için silinemez.");
        }
    }
}
