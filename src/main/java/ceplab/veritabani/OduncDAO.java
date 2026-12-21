package ceplab.veritabani;

import ceplab.model.IslemHatasi;
import ceplab.model.Odunc;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** oduncler tablosu: taşınabilir cihazların ödünç talebi, onayı ve iadesi. */
public class OduncDAO {

    /** Bir öğrencinin aynı anda en fazla kaç bekleyen/aktif ödüncü olabilir. */
    public static final int AZAMI_ODUNC = 3;

    private static final String LISTE_SORGUSU =
            "SELECT o.*, c.kod, c.ad AS cihaz_adi, k.ad_soyad "
          + "FROM oduncler o "
          + "JOIN cihazlar c ON c.id = o.cihaz_id "
          + "JOIN kullanicilar k ON k.id = o.ogrenci_id ";

    private Odunc satirdanOku(ResultSet rs) throws SQLException {
        Timestamp iade = rs.getTimestamp("iade_tarihi");
        return new Odunc(
                rs.getInt("id"),
                rs.getString("kod"),
                rs.getString("cihaz_adi"),
                rs.getString("ad_soyad"),
                rs.getTimestamp("talep_tarihi").toLocalDateTime(),
                rs.getDate("son_teslim_tarihi").toLocalDate(),
                iade == null ? null : iade.toLocalDateTime(),
                rs.getString("durum"),
                rs.getString("ogrenci_notu"),
                rs.getString("akademisyen_notu"));
    }

    private List<Odunc> listeGetir(String sql, Integer parametre) throws SQLException {
        List<Odunc> liste = new ArrayList<>();
        try (Connection c = Veritabani.baglan();
             PreparedStatement ps = c.prepareStatement(sql)) {
            if (parametre != null) {
                ps.setInt(1, parametre);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    liste.add(satirdanOku(rs));
                }
            }
        }
        return liste;
    }

    /** Akademisyen ekranı. filtre: "BEKLEYEN", "AKTIF" ya da "TUMU". */
    public List<Odunc> oduncleriGetir(String filtre) throws SQLException {
        String kosul = "";
        if (filtre.equals("BEKLEYEN")) {
            kosul = "WHERE o.durum = 'BEKLIYOR' ";
        } else if (filtre.equals("AKTIF")) {
            kosul = "WHERE o.durum = 'ONAYLANDI' ";
        }
        return listeGetir(LISTE_SORGUSU + kosul + "ORDER BY o.talep_tarihi DESC", null);
    }

    /** Öğrenci ekranı: sadece giriş yapan öğrencinin kayıtları. */
    public List<Odunc> ogrencininOduncleri(int ogrenciId) throws SQLException {
        return listeGetir(LISTE_SORGUSU + "WHERE o.ogrenci_id = ? ORDER BY o.talep_tarihi DESC", ogrenciId);
    }

    private int sayi(String sql, Integer parametre) throws SQLException {
        try (Connection c = Veritabani.baglan();
             PreparedStatement ps = c.prepareStatement(sql)) {
            if (parametre != null) {
                ps.setInt(1, parametre);
            }
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    public int bekleyenTalepSayisi() throws SQLException {
        return sayi("SELECT COUNT(*) FROM oduncler WHERE durum = 'BEKLIYOR'", null);
    }

    public int ogrencininAktifOduncSayisi(int ogrenciId) throws SQLException {
        return sayi("SELECT COUNT(*) FROM oduncler WHERE ogrenci_id = ? AND durum IN ('BEKLIYOR', 'ONAYLANDI')", ogrenciId);
    }

    /**
     * Öğrenci ödünç talebi oluşturur. cihazAdi ile istenen türden müsait bir cihaz seçilir.
     * İki tabloyu birlikte değiştirdiğimiz için TRANSACTION kullanırız:
     * ya ikisi birden kaydedilir (commit) ya da hiçbiri (rollback).
     * Dönüş değeri: öğrenciye ayrılan cihazın kodu (ör. "ARD-03").
     */
    public String talepOlustur(int ogrenciId, String cihazAdi, int gunSayisi, String not)
            throws SQLException, IslemHatasi {
        if (gunSayisi < 1 || gunSayisi > 14) {
            throw new IslemHatasi("Ödünç süresi 1 ile 14 gün arasında olmalı.");
        }
        if (ogrencininAktifOduncSayisi(ogrenciId) >= AZAMI_ODUNC) {
            throw new IslemHatasi("Aynı anda en fazla " + AZAMI_ODUNC + " ödünç talebin / cihazın olabilir. "
                    + "Önce elindeki bir cihazı iade et.");
        }

        Connection c = Veritabani.baglan();
        try {
            c.setAutoCommit(false);   // transaction başlıyor

            // 1) Bu isimde müsait, taşınabilir bir cihaz bul.
            int cihazId;
            String kod;
            String bul = "SELECT id, kod FROM cihazlar WHERE ad = ? AND tur = 'TASINABILIR' AND durum = 'MUSAIT' "
                       + "ORDER BY kod LIMIT 1 FOR UPDATE";
            try (PreparedStatement ps = c.prepareStatement(bul)) {
                ps.setString(1, cihazAdi);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        throw new IslemHatasi("Şu an müsait " + cihazAdi + " kalmadı.");
                    }
                    cihazId = rs.getInt("id");
                    kod = rs.getString("kod");
                }
            }

            // 2) Cihazı "talep edildi" yap ki başka öğrenci aynı cihazı alamasın.
            try (PreparedStatement ps = c.prepareStatement("UPDATE cihazlar SET durum = 'TALEP_EDILDI' WHERE id = ?")) {
                ps.setInt(1, cihazId);
                ps.executeUpdate();
            }

            // 3) Ödünç kaydını ekle.
            String ekle = "INSERT INTO oduncler (cihaz_id, ogrenci_id, son_teslim_tarihi, ogrenci_notu) VALUES (?, ?, ?, ?)";
            try (PreparedStatement ps = c.prepareStatement(ekle)) {
                ps.setInt(1, cihazId);
                ps.setInt(2, ogrenciId);
                ps.setDate(3, Date.valueOf(LocalDate.now().plusDays(gunSayisi)));
                ps.setString(4, not);
                ps.executeUpdate();
            }

            c.commit();               // her şey yolunda: kaydet
            return kod;
        } catch (SQLException | IslemHatasi e) {
            c.rollback();             // hata: yapılanları geri al
            throw e;
        } finally {
            c.close();
        }
    }

    /** Öğrenci, henüz onaylanmamış talebini geri çeker. */
    public void talebiGeriCek(int oduncId, int ogrenciId) throws SQLException, IslemHatasi {
        durumDegistir(oduncId, ogrenciId, "IPTAL", null, "MUSAIT");
    }

    /** Akademisyen talebi onaylar: cihaz öğrenciye teslim edilir. */
    public void onayla(int oduncId) throws SQLException, IslemHatasi {
        durumDegistir(oduncId, 0, "ONAYLANDI", null, "ODUNCTE");
    }

    /** Akademisyen talebi reddeder: cihaz tekrar müsait olur. */
    public void reddet(int oduncId, String sebep) throws SQLException, IslemHatasi {
        durumDegistir(oduncId, 0, "REDDEDILDI", sebep, "MUSAIT");
    }

    /**
     * Bekleyen bir talebin durumunu değiştirir ve cihazın durumunu da günceller (transaction).
     * ogrenciId > 0 ise sadece o öğrencinin kendi talebi değiştirilebilir.
     */
    private void durumDegistir(int oduncId, int ogrenciId, String yeniDurum, String not, String cihazinYeniDurumu)
            throws SQLException, IslemHatasi {
        Connection c = Veritabani.baglan();
        try {
            c.setAutoCommit(false);

            int cihazId;
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT cihaz_id, ogrenci_id, durum FROM oduncler WHERE id = ? FOR UPDATE")) {
                ps.setInt(1, oduncId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next() || !rs.getString("durum").equals("BEKLIYOR")) {
                        throw new IslemHatasi("Bu talep artık onay beklemiyor.");
                    }
                    if (ogrenciId > 0 && rs.getInt("ogrenci_id") != ogrenciId) {
                        throw new IslemHatasi("Sadece kendi talebini geri çekebilirsin.");
                    }
                    cihazId = rs.getInt("cihaz_id");
                }
            }

            try (PreparedStatement ps = c.prepareStatement(
                    "UPDATE oduncler SET durum = ?, akademisyen_notu = ? WHERE id = ?")) {
                ps.setString(1, yeniDurum);
                ps.setString(2, not);
                ps.setInt(3, oduncId);
                ps.executeUpdate();
            }
            try (PreparedStatement ps = c.prepareStatement("UPDATE cihazlar SET durum = ? WHERE id = ?")) {
                ps.setString(1, cihazinYeniDurumu);
                ps.setInt(2, cihazId);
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

    /**
     * Akademisyen cihazı geri teslim alır.
     * Sağlamsa cihaz MUSAIT olur; arızalıysa ARIZALI olur ve otomatik arıza kaydı açılır.
     */
    public void iadeAl(int oduncId, boolean arizali, String not, int akademisyenId) throws SQLException, IslemHatasi {
        Connection c = Veritabani.baglan();
        try {
            c.setAutoCommit(false);

            int cihazId;
            try (PreparedStatement ps = c.prepareStatement("SELECT cihaz_id, durum FROM oduncler WHERE id = ? FOR UPDATE")) {
                ps.setInt(1, oduncId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next() || !rs.getString("durum").equals("ONAYLANDI")) {
                        throw new IslemHatasi("Sadece öğrencide olan bir cihaz iade alınabilir.");
                    }
                    cihazId = rs.getInt("cihaz_id");
                }
            }

            try (PreparedStatement ps = c.prepareStatement(
                    "UPDATE oduncler SET durum = 'IADE_EDILDI', iade_tarihi = ?, akademisyen_notu = ? WHERE id = ?")) {
                ps.setTimestamp(1, Timestamp.valueOf(LocalDateTime.now()));
                ps.setString(2, not);
                ps.setInt(3, oduncId);
                ps.executeUpdate();
            }
            try (PreparedStatement ps = c.prepareStatement("UPDATE cihazlar SET durum = ? WHERE id = ?")) {
                ps.setString(1, arizali ? "ARIZALI" : "MUSAIT");
                ps.setInt(2, cihazId);
                ps.executeUpdate();
            }
            if (arizali) {
                try (PreparedStatement ps = c.prepareStatement(
                        "INSERT INTO arizalar (cihaz_id, bildiren_id, aciklama) VALUES (?, ?, ?)")) {
                    ps.setInt(1, cihazId);
                    ps.setInt(2, akademisyenId);
                    ps.setString(3, not.isEmpty() ? "İade sırasında arızalı olduğu görüldü." : not);
                    ps.executeUpdate();
                }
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
