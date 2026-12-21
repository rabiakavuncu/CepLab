package ceplab.veritabani;

import ceplab.model.Ariza;
import ceplab.model.IslemHatasi;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** arizalar tablosu: arıza bildirme ve çözme. */
public class ArizaDAO {

    public List<Ariza> arizalariGetir(boolean sadeceAcik) throws SQLException {
        String sql = "SELECT a.*, c.kod, c.ad AS cihaz_adi, k.ad_soyad "
                   + "FROM arizalar a "
                   + "JOIN cihazlar c ON c.id = a.cihaz_id "
                   + "JOIN kullanicilar k ON k.id = a.bildiren_id "
                   + (sadeceAcik ? "WHERE a.durum = 'ACIK' " : "")
                   + "ORDER BY a.durum, a.bildirim_tarihi DESC";
        List<Ariza> liste = new ArrayList<>();
        try (Connection c = Veritabani.baglan();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                liste.add(new Ariza(
                        rs.getInt("id"),
                        rs.getString("kod"),
                        rs.getString("cihaz_adi"),
                        rs.getString("ad_soyad"),
                        rs.getString("aciklama"),
                        rs.getString("durum"),
                        rs.getTimestamp("bildirim_tarihi").toLocalDateTime(),
                        rs.getString("cozum_notu")));
            }
        }
        return liste;
    }

    public int acikArizaSayisi() throws SQLException {
        try (Connection c = Veritabani.baglan();
             PreparedStatement ps = c.prepareStatement("SELECT COUNT(*) FROM arizalar WHERE durum = 'ACIK'");
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getInt(1);
        }
    }

    /**
     * Arıza bildirimi (öğrenci ya da akademisyen). Sadece MÜSAİT bir cihaz için açılabilir:
     * öğrencideki cihazın arızası, iade sırasında akademisyen tarafından işaretlenir.
     */
    public void bildir(int cihazId, int bildirenId, String aciklama) throws SQLException, IslemHatasi {
        if (aciklama.isEmpty()) {
            throw new IslemHatasi("Lütfen arızayı kısaca açıkla.");
        }
        Connection c = Veritabani.baglan();
        try {
            c.setAutoCommit(false);

            // Koşullu UPDATE: cihaz gerçekten müsaitse 1 satır değişir, değilse 0.
            try (PreparedStatement ps = c.prepareStatement(
                    "UPDATE cihazlar SET durum = 'ARIZALI' WHERE id = ? AND durum = 'MUSAIT'")) {
                ps.setInt(1, cihazId);
                if (ps.executeUpdate() == 0) {
                    throw new IslemHatasi("Arıza kaydı sadece müsait bir cihaz için açılabilir. "
                            + "Öğrencideki bir cihazın arızası iade sırasında bildirilir.");
                }
            }
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO arizalar (cihaz_id, bildiren_id, aciklama) VALUES (?, ?, ?)")) {
                ps.setInt(1, cihazId);
                ps.setInt(2, bildirenId);
                ps.setString(3, aciklama);
                ps.executeUpdate();
            }

            c.commit();
        } catch (SQLException | IslemHatasi e) {
            c.rollback();
            throw e;
        } finally {
            c.close();
        }
    }

    /** Arıza çözüldü: kayıt kapanır, cihaz tekrar müsait olur. */
    public void coz(int arizaId, String cozumNotu) throws SQLException, IslemHatasi {
        Connection c = Veritabani.baglan();
        try {
            c.setAutoCommit(false);

            int cihazId;
            try (PreparedStatement ps = c.prepareStatement("SELECT cihaz_id, durum FROM arizalar WHERE id = ? FOR UPDATE")) {
                ps.setInt(1, arizaId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next() || !rs.getString("durum").equals("ACIK")) {
                        throw new IslemHatasi("Bu arıza zaten çözülmüş.");
                    }
                    cihazId = rs.getInt("cihaz_id");
                }
            }
            try (PreparedStatement ps = c.prepareStatement(
                    "UPDATE arizalar SET durum = 'COZULDU', cozum_tarihi = NOW(), cozum_notu = ? WHERE id = ?")) {
                ps.setString(1, cozumNotu);
                ps.setInt(2, arizaId);
                ps.executeUpdate();
            }
            try (PreparedStatement ps = c.prepareStatement(
                    "UPDATE cihazlar SET durum = 'MUSAIT' WHERE id = ? AND durum = 'ARIZALI'")) {
                ps.setInt(1, cihazId);
                ps.executeUpdate();
            }

            c.commit();
        } catch (SQLException | IslemHatasi e) {
            c.rollback();
            throw e;
        } finally {
            c.close();
        }
    }
}
