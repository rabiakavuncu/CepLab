package ceplab.veritabani;

import ceplab.model.IslemHatasi;
import ceplab.model.Rezervasyon;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/** rezervasyonlar tablosu: demirbaş cihazların saatlik (ders bloğu) rezervasyonu. */
public class RezervasyonDAO {

    /** En fazla kaç gün sonrası için rezervasyon yapılabilir. */
    public static final int EN_FAZLA_GUN = 14;

    private static final String LISTE_SORGUSU =
            "SELECT r.*, c.kod, c.ad AS cihaz_adi, c.konum, k.ad_soyad "
          + "FROM rezervasyonlar r "
          + "JOIN cihazlar c ON c.id = r.cihaz_id "
          + "JOIN kullanicilar k ON k.id = r.ogrenci_id ";

    private Rezervasyon satirdanOku(ResultSet rs) throws SQLException {
        return new Rezervasyon(
                rs.getInt("id"),
                rs.getString("kod"),
                rs.getString("cihaz_adi"),
                rs.getString("konum"),
                rs.getInt("ogrenci_id"),
                rs.getString("ad_soyad"),
                rs.getDate("tarih").toLocalDate(),
                rs.getString("saat_araligi"),
                rs.getString("amac"),
                rs.getString("durum"));
    }

    private List<Rezervasyon> listeGetir(String sql, Integer parametre) throws SQLException {
        List<Rezervasyon> liste = new ArrayList<>();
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

    /** Akademisyen ekranı. filtre: "BEKLEYEN", "YAKLASAN" (bugün ve sonrası) ya da "TUMU". */
    public List<Rezervasyon> rezervasyonlariGetir(String filtre) throws SQLException {
        String kosul = "";
        if (filtre.equals("BEKLEYEN")) {
            kosul = "WHERE r.durum = 'BEKLIYOR' ";
        } else if (filtre.equals("YAKLASAN")) {
            kosul = "WHERE r.tarih >= CURDATE() AND r.durum IN ('BEKLIYOR', 'ONAYLANDI') ";
        }
        return listeGetir(LISTE_SORGUSU + kosul + "ORDER BY r.tarih, r.saat_araligi", null);
    }

    public List<Rezervasyon> ogrencininRezervasyonlari(int ogrenciId) throws SQLException {
        return listeGetir(LISTE_SORGUSU + "WHERE r.ogrenci_id = ? ORDER BY r.tarih DESC, r.saat_araligi", ogrenciId);
    }

    /**
     * Haftalık takvim için: pazartesiden başlayan 7 günün bekleyen ve onaylı rezervasyonları.
     * cihazId null ise bütün demirbaşlar, değilse sadece o cihaz.
     */
    public List<Rezervasyon> haftaninRezervasyonlari(LocalDate pazartesi, Integer cihazId) throws SQLException {
        String sql = LISTE_SORGUSU
                + "WHERE r.tarih BETWEEN ? AND ? AND r.durum IN ('BEKLIYOR', 'ONAYLANDI') "
                + (cihazId == null ? "" : "AND r.cihaz_id = ? ")
                + "ORDER BY r.tarih, r.saat_araligi, c.kod";
        List<Rezervasyon> liste = new ArrayList<>();
        try (Connection c = Veritabani.baglan();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(pazartesi));
            ps.setDate(2, Date.valueOf(pazartesi.plusDays(6)));
            if (cihazId != null) {
                ps.setInt(3, cihazId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    liste.add(satirdanOku(rs));
                }
            }
        }
        return liste;
    }

    public int bekleyenSayisi() throws SQLException {
        try (Connection c = Veritabani.baglan();
             PreparedStatement ps = c.prepareStatement("SELECT COUNT(*) FROM rezervasyonlar WHERE durum = 'BEKLIYOR'");
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getInt(1);
        }
    }

    /** Bir cihazın o gün hangi saatlerinin dolu olduğunu verir (bekleyen + onaylı rezervasyonlar). */
    public List<String> doluSaatler(int cihazId, LocalDate tarih) throws SQLException {
        List<String> dolu = new ArrayList<>();
        String sql = "SELECT saat_araligi FROM rezervasyonlar "
                   + "WHERE cihaz_id = ? AND tarih = ? AND durum IN ('BEKLIYOR', 'ONAYLANDI')";
        try (Connection c = Veritabani.baglan();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, cihazId);
            ps.setDate(2, Date.valueOf(tarih));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    dolu.add(rs.getString(1));
                }
            }
        }
        return dolu;
    }

    /** Öğrenci rezervasyon talebi oluşturur. Kurallar burada kontrol edilir. */
    public void olustur(int ogrenciId, int cihazId, LocalDate tarih, String saatAraligi, String amac)
            throws SQLException, IslemHatasi {
        LocalDate bugun = LocalDate.now();
        if (tarih.isBefore(bugun) || tarih.isAfter(bugun.plusDays(EN_FAZLA_GUN))) {
            throw new IslemHatasi("Rezervasyon bugünden itibaren en fazla " + EN_FAZLA_GUN + " gün sonrası için yapılabilir.");
        }
        // Bugün için, başlangıç saati geçmiş bir blok seçilemez. "13:00-15:00" yazısının ilk 5 harfi = 13:00
        LocalTime baslangic = LocalTime.parse(saatAraligi.substring(0, 5));
        if (tarih.equals(bugun) && !LocalTime.now().isBefore(baslangic)) {
            throw new IslemHatasi("Bu saat bugün için geçti. İleri bir saat ya da gün seç.");
        }
        if (amac.isEmpty()) {
            throw new IslemHatasi("Lütfen kullanım amacını yaz (ör. hangi deney / ders).");
        }

        Connection c = Veritabani.baglan();
        try {
            c.setAutoCommit(false);

            // Cihaz satırını kilitliyoruz (FOR UPDATE): aynı anda iki kişi aynı saati alamasın.
            try (PreparedStatement ps = c.prepareStatement("SELECT tur, durum FROM cihazlar WHERE id = ? FOR UPDATE")) {
                ps.setInt(1, cihazId);
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    if (!rs.getString("tur").equals("DEMIRBAS")) {
                        throw new IslemHatasi("Saatlik rezervasyon sadece demirbaş cihazlar için yapılır.");
                    }
                    if (rs.getString("durum").equals("ARIZALI")) {
                        throw new IslemHatasi("Bu cihaz şu an arızalı, başka bir cihaz seç.");
                    }
                }
            }

            String cakismaSql = "SELECT COUNT(*) FROM rezervasyonlar WHERE cihaz_id = ? AND tarih = ? "
                              + "AND saat_araligi = ? AND durum IN ('BEKLIYOR', 'ONAYLANDI')";
            try (PreparedStatement ps = c.prepareStatement(cakismaSql)) {
                ps.setInt(1, cihazId);
                ps.setDate(2, Date.valueOf(tarih));
                ps.setString(3, saatAraligi);
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    if (rs.getInt(1) > 0) {
                        throw new IslemHatasi("Bu cihaz o saatte dolu. Başka bir saat ya da cihaz seç.");
                    }
                }
            }

            String ekle = "INSERT INTO rezervasyonlar (cihaz_id, ogrenci_id, tarih, saat_araligi, amac) VALUES (?, ?, ?, ?, ?)";
            try (PreparedStatement ps = c.prepareStatement(ekle)) {
                ps.setInt(1, cihazId);
                ps.setInt(2, ogrenciId);
                ps.setDate(3, Date.valueOf(tarih));
                ps.setString(4, saatAraligi);
                ps.setString(5, amac);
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

    public void onayla(int id) throws SQLException, IslemHatasi {
        durumDegistir(id, "ONAYLANDI", "WHERE id = ? AND durum = 'BEKLIYOR'");
    }

    public void reddet(int id) throws SQLException, IslemHatasi {
        durumDegistir(id, "REDDEDILDI", "WHERE id = ? AND durum = 'BEKLIYOR'");
    }

    /** Öğrenci kendi rezervasyonunu (henüz günü geçmediyse) iptal eder. */
    public void iptalEt(int id, int ogrenciId) throws SQLException, IslemHatasi {
        String sql = "UPDATE rezervasyonlar SET durum = 'IPTAL' WHERE id = ? AND ogrenci_id = ? "
                   + "AND durum IN ('BEKLIYOR', 'ONAYLANDI') AND tarih >= CURDATE()";
        try (Connection c = Veritabani.baglan();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.setInt(2, ogrenciId);
            if (ps.executeUpdate() == 0) {
                throw new IslemHatasi("Bu rezervasyon iptal edilemez (geçmiş tarihli ya da zaten kapanmış).");
            }
        }
    }

    private void durumDegistir(int id, String yeniDurum, String kosul) throws SQLException, IslemHatasi {
        try (Connection c = Veritabani.baglan();
             PreparedStatement ps = c.prepareStatement("UPDATE rezervasyonlar SET durum = ? " + kosul)) {
            ps.setString(1, yeniDurum);
            ps.setInt(2, id);
            if (ps.executeUpdate() == 0) {
                throw new IslemHatasi("Bu rezervasyon artık onay beklemiyor.");
            }
        }
    }
}
