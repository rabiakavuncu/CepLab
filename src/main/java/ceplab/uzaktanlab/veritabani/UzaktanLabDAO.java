package ceplab.uzaktanlab.veritabani;

import ceplab.model.IslemHatasi;
import ceplab.uzaktanlab.model.KodYuklemeKaydi;
import ceplab.uzaktanlab.model.UzaktanIstasyon;
import ceplab.uzaktanlab.model.UzaktanRezervasyon;
import ceplab.veritabani.Veritabani;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Uzaktan Arduino Laboratuvarı veritabanı işlemleri.
 * Mevcut CepLab tablolarına dokunmaz; kendi 3 tablosunu ilk erişimde otomatik oluşturur.
 */
public class UzaktanLabDAO {

    private static volatile boolean tablolarHazir = false;

    /**
     * Uzaktan laboratuvar tablolarını ve varsayılan Arduino istasyonlarını (yoksa) oluşturur.
     * Mevcut veritabanı şemasını değiştirmez, yalnızca yeni tabloları ekler.
     */
    public synchronized void tablolariHazirla() throws SQLException {
        if (tablolarHazir) {
            return;
        }
        try (Connection c = Veritabani.baglan();
             Statement st = c.createStatement()) {

            st.execute("""
                    CREATE TABLE IF NOT EXISTS uzaktan_istasyonlar (
                        id          INT AUTO_INCREMENT PRIMARY KEY,
                        kod         VARCHAR(25)  NOT NULL UNIQUE,
                        ad          VARCHAR(120) NOT NULL,
                        kart_tipi   VARCHAR(80)  NOT NULL,
                        fqbn        VARCHAR(80)  NOT NULL,
                        seri_port   VARCHAR(40)  NOT NULL,
                        konum       VARCHAR(100),
                        kamera_url  VARCHAR(255),
                        api_url     VARCHAR(255),
                        aciklama    VARCHAR(300),
                        aktif       BOOLEAN NOT NULL DEFAULT TRUE
                    )
                    """);

            st.execute("""
                    CREATE TABLE IF NOT EXISTS uzaktan_rezervasyonlar (
                        id                INT AUTO_INCREMENT PRIMARY KEY,
                        istasyon_id       INT NOT NULL,
                        kullanici_id      INT NOT NULL,
                        baslangic_zamani  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
                        bitis_zamani      DATETIME NOT NULL,
                        sure_dakika       INT NOT NULL,
                        durum             ENUM('AKTIF', 'TAMAMLANDI', 'SURE_DOLDU', 'IPTAL') NOT NULL DEFAULT 'AKTIF',
                        FOREIGN KEY (istasyon_id)  REFERENCES uzaktan_istasyonlar(id),
                        FOREIGN KEY (kullanici_id) REFERENCES kullanicilar(id)
                    )
                    """);

            st.execute("""
                    CREATE TABLE IF NOT EXISTS uzaktan_kod_yuklemeleri (
                        id              INT AUTO_INCREMENT PRIMARY KEY,
                        rezervasyon_id  INT NOT NULL,
                        istasyon_id     INT NOT NULL,
                        kullanici_id    INT NOT NULL,
                        dosya_adi       VARCHAR(120) NOT NULL,
                        durum           ENUM('BASARILI', 'HATA') NOT NULL,
                        cikti           TEXT,
                        yukleme_zamani  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
                        FOREIGN KEY (rezervasyon_id) REFERENCES uzaktan_rezervasyonlar(id),
                        FOREIGN KEY (istasyon_id)    REFERENCES uzaktan_istasyonlar(id),
                        FOREIGN KEY (kullanici_id)   REFERENCES kullanicilar(id)
                    )
                    """);

            try (ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM uzaktan_istasyonlar")) {
                rs.next();
                if (rs.getInt(1) == 0) {
                    st.execute("""
                            INSERT IGNORE INTO uzaktan_istasyonlar
                            (kod, ad, kart_tipi, fqbn, seri_port, konum, kamera_url, api_url, aciklama) VALUES
                            ('REM-ARD-01', 'Arduino Uno R3 — Uzaktan Lab İstasyonu 1',
                             'Arduino Uno R3', 'arduino:avr:uno', 'COM3', 'Uzaktan Lab Masası 1',
                             '', '', 'USB üzerinden bağlı gerçek Arduino Uno R3 istasyonu (COM portu sunucudan otomatik algılanır).'),
                            ('REM-ARD-02', 'Arduino Uno R3 — Uzaktan Lab İstasyonu 2',
                             'Arduino Uno R3', 'arduino:avr:uno', 'COM4', 'Uzaktan Lab Masası 2',
                             '', '', 'USB üzerinden bağlı gerçek Arduino Uno R3 deney istasyonu.'),
                            ('REM-ARD-03', 'Arduino Mega 2560 — Uzaktan Lab İstasyonu 3',
                             'Arduino Mega 2560', 'arduino:avr:mega', 'COM5', 'Uzaktan Lab Masası 3',
                             '', '', 'Çoklu pinli gerçek Arduino Mega 2560 istasyonu.'),
                            ('REM-ESP-01', 'ESP32 DevKit — Uzaktan Lab İstasyonu 4',
                             'ESP32 Dev Module', 'esp32:esp32:esp32', 'COM6', 'Uzaktan Lab Masası 4',
                             '', '', 'ESP32 tabanlı uzaktan erişim ve seri port istasyonu.')
                            """);
                }
            }
            tablolarHazir = true;
        }
    }

    /** Süresi dolan tüm aktif rezervasyonları otomatik kapatır ve istasyonları serbest bırakır. */
    public int suresiDolanlariKapat() throws SQLException {
        tablolariHazirla();
        String sql = "UPDATE uzaktan_rezervasyonlar SET durum = 'SURE_DOLDU' "
                   + "WHERE durum = 'AKTIF' AND bitis_zamani <= NOW()";
        try (Connection c = Veritabani.baglan();
             PreparedStatement ps = c.prepareStatement(sql)) {
            return ps.executeUpdate();
        }
    }

    /** Tüm uzaktan Arduino istasyonlarını anlık doluluk bilgileriyle birlikte döndürür. */
    public List<UzaktanIstasyon> istasyonlariGetir() throws SQLException {
        suresiDolanlariKapat();
        String sql = """
                SELECT i.*,
                       r.id AS rez_id,
                       r.kullanici_id AS rez_kullanici_id,
                       k.ad_soyad AS rez_kullanici_adi,
                       r.bitis_zamani AS rez_bitis
                FROM uzaktan_istasyonlar i
                LEFT JOIN uzaktan_rezervasyonlar r
                       ON r.istasyon_id = i.id AND r.durum = 'AKTIF' AND r.bitis_zamani > NOW()
                LEFT JOIN kullanicilar k ON k.id = r.kullanici_id
                ORDER BY i.kod
                """;
        List<UzaktanIstasyon> liste = new ArrayList<>();
        try (Connection c = Veritabani.baglan();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                int rezIdVal = rs.getInt("rez_id");
                Integer rezId = rs.wasNull() ? null : rezIdVal;
                int rezKulVal = rs.getInt("rez_kullanici_id");
                Integer rezKulId = rs.wasNull() ? null : rezKulVal;
                Timestamp bitisTs = rs.getTimestamp("rez_bitis");
                LocalDateTime bitis = bitisTs == null ? null : bitisTs.toLocalDateTime();

                liste.add(new UzaktanIstasyon(
                        rs.getInt("id"),
                        rs.getString("kod"),
                        rs.getString("ad"),
                        rs.getString("kart_tipi"),
                        rs.getString("fqbn"),
                        rs.getString("seri_port"),
                        rs.getString("konum"),
                        rs.getString("kamera_url"),
                        rs.getString("api_url"),
                        rs.getString("aciklama"),
                        rs.getBoolean("aktif"),
                        rezId,
                        rezKulId,
                        rs.getString("rez_kullanici_adi"),
                        bitis
                ));
            }
        }
        return liste;
    }

    /** Kullanıcının halen aktif olan uzaktan laboratuvar rezervasyonunu (varsa) döndürür. */
    public UzaktanRezervasyon kullanicininAktifRezervasyonu(int kullaniciId) throws SQLException {
        suresiDolanlariKapat();
        String sql = """
                SELECT r.*,
                       i.kod AS istasyon_kodu,
                       i.ad AS istasyon_adi,
                       i.kart_tipi,
                       i.fqbn,
                       i.seri_port,
                       i.kamera_url,
                       i.api_url,
                       k.ad_soyad
                FROM uzaktan_rezervasyonlar r
                JOIN uzaktan_istasyonlar i ON i.id = r.istasyon_id
                JOIN kullanicilar k ON k.id = r.kullanici_id
                WHERE r.kullanici_id = ? AND r.durum = 'AKTIF' AND r.bitis_zamani > NOW()
                ORDER BY r.id DESC
                LIMIT 1
                """;
        try (Connection c = Veritabani.baglan();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, kullaniciId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rezervasyonOku(rs);
                }
            }
        }
        return null;
    }

    /**
     * Seçilen istasyonu belirli bir süre (dakika) için kullanıcıya rezerve eder.
     * Transaction + FOR UPDATE kilidi ile eşzamanlı rezervasyon çakışmasını engeller.
     */
    public UzaktanRezervasyon rezerveEt(int istasyonId, int kullaniciId, int sureDakika)
            throws SQLException, IslemHatasi {
        tablolariHazirla();
        if (sureDakika < 1 || sureDakika > 120) {
            throw new IslemHatasi("Rezervasyon süresi 1 ile 120 dakika arasında olmalıdır.");
        }

        Connection c = Veritabani.baglan();
        try {
            c.setAutoCommit(false);

            // Önce süresi dolanları kapat
            try (PreparedStatement ps = c.prepareStatement(
                    "UPDATE uzaktan_rezervasyonlar SET durum = 'SURE_DOLDU' WHERE durum = 'AKTIF' AND bitis_zamani <= NOW()")) {
                ps.executeUpdate();
            }

            // İstasyon satırını kilitle
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT aktif FROM uzaktan_istasyonlar WHERE id = ? FOR UPDATE")) {
                ps.setInt(1, istasyonId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        throw new IslemHatasi("Seçilen uzaktan istasyon bulunamadı.");
                    }
                    if (!rs.getBoolean("aktif")) {
                        throw new IslemHatasi("Bu istasyon şu an bakımda / pasif durumda.");
                    }
                }
            }

            // Kullanıcının başka aktif uzaktan oturumu var mı?
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT COUNT(*) FROM uzaktan_rezervasyonlar WHERE kullanici_id = ? AND durum = 'AKTIF' AND bitis_zamani > NOW()")) {
                ps.setInt(1, kullaniciId);
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    if (rs.getInt(1) > 0) {
                        throw new IslemHatasi("Zaten aktif bir uzaktan laboratuvar rezervasyonunuz bulunuyor. Önce mevcut oturumu sonlandırın.");
                    }
                }
            }

            // İstasyon şu an başka biri tarafından kullanılıyor mu?
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT COUNT(*) FROM uzaktan_rezervasyonlar WHERE istasyon_id = ? AND durum = 'AKTIF' AND bitis_zamani > NOW()")) {
                ps.setInt(1, istasyonId);
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    if (rs.getInt(1) > 0) {
                        throw new IslemHatasi("Bu istasyon şu an başka bir kullanıcı tarafından rezerve edilmiş.");
                    }
                }
            }

            // Yeni zaman dilimli rezervasyonu ekle
            String ekle = "INSERT INTO uzaktan_rezervasyonlar (istasyon_id, kullanici_id, baslangic_zamani, bitis_zamani, sure_dakika, durum) "
                        + "VALUES (?, ?, NOW(), DATE_ADD(NOW(), INTERVAL ? MINUTE), ?, 'AKTIF')";
            try (PreparedStatement ps = c.prepareStatement(ekle)) {
                ps.setInt(1, istasyonId);
                ps.setInt(2, kullaniciId);
                ps.setInt(3, sureDakika);
                ps.setInt(4, sureDakika);
                ps.executeUpdate();
            }

            c.commit();
        } catch (SQLException | IslemHatasi e) {
            c.rollback();
            throw e;
        } finally {
            c.close();
        }

        return kullanicininAktifRezervasyonu(kullaniciId);
    }

    /** Aktif bir rezervasyonu erken sonlandırır veya süresi doldu olarak işaretler. */
    public void oturumuBitir(int rezervasyonId, int kullaniciId, boolean akademisyenMi, String yeniDurum)
            throws SQLException, IslemHatasi {
        tablolariHazirla();
        String sql = akademisyenMi
                ? "UPDATE uzaktan_rezervasyonlar SET durum = ?, bitis_zamani = LEAST(bitis_zamani, NOW()) WHERE id = ? AND durum = 'AKTIF'"
                : "UPDATE uzaktan_rezervasyonlar SET durum = ?, bitis_zamani = LEAST(bitis_zamani, NOW()) WHERE id = ? AND kullanici_id = ? AND durum = 'AKTIF'";
        try (Connection c = Veritabani.baglan();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, yeniDurum);
            ps.setInt(2, rezervasyonId);
            if (!akademisyenMi) {
                ps.setInt(3, kullaniciId);
            }
            if (ps.executeUpdate() == 0 && !"SURE_DOLDU".equals(yeniDurum)) {
                throw new IslemHatasi("Bu oturum zaten sonlanmış veya sonlandırma yetkiniz yok.");
            }
        }
    }

    /**
     * Akademisyen: istasyonu bakıma alır (pasif) ya da tekrar kullanıma açar (aktif).
     * Kural: biri o an istasyonu kullanıyorsa bakıma alınamaz; önce oturum sonlandırılmalıdır.
     */
    public void istasyonAktiflikDegistir(int istasyonId, boolean aktif) throws SQLException, IslemHatasi {
        tablolariHazirla();
        suresiDolanlariKapat();
        try (Connection c = Veritabani.baglan()) {
            if (!aktif) {
                try (PreparedStatement ps = c.prepareStatement(
                        "SELECT COUNT(*) FROM uzaktan_rezervasyonlar WHERE istasyon_id = ? AND durum = 'AKTIF' AND bitis_zamani > NOW()")) {
                    ps.setInt(1, istasyonId);
                    try (ResultSet rs = ps.executeQuery()) {
                        rs.next();
                        if (rs.getInt(1) > 0) {
                            throw new IslemHatasi("Bu istasyonu şu an bir öğrenci kullanıyor. Önce oturumunu sonlandırın.");
                        }
                    }
                }
            }
            try (PreparedStatement ps = c.prepareStatement("UPDATE uzaktan_istasyonlar SET aktif = ? WHERE id = ?")) {
                ps.setBoolean(1, aktif);
                ps.setInt(2, istasyonId);
                ps.executeUpdate();
            }
        }
    }

    /** Bir kod yükleme işlemini geçmiş tablosuna kaydeder. */
    public void yuklemeKaydet(int rezervasyonId, int istasyonId, int kullaniciId,
                              String dosyaAdi, boolean basarili, String cikti) throws SQLException {
        tablolariHazirla();
        String sql = "INSERT INTO uzaktan_kod_yuklemeleri (rezervasyon_id, istasyon_id, kullanici_id, dosya_adi, durum, cikti) "
                   + "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection c = Veritabani.baglan();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, rezervasyonId);
            ps.setInt(2, istasyonId);
            ps.setInt(3, kullaniciId);
            ps.setString(4, dosyaAdi);
            ps.setString(5, basarili ? "BASARILI" : "HATA");
            ps.setString(6, cikti != null && cikti.length() > 4000 ? cikti.substring(0, 4000) : cikti);
            ps.executeUpdate();
        }
    }

    /** Son kod yükleme kayıtlarını döndürür (akademisyen tümünü, öğrenci kendininkileri görür). */
    public List<KodYuklemeKaydi> sonYuklemeleriGetir(int kullaniciId, boolean akademisyenMi) throws SQLException {
        tablolariHazirla();
        String sql = """
                SELECT y.id, i.kod AS istasyon_kodu, k.ad_soyad, y.dosya_adi, y.durum, y.cikti, y.yukleme_zamani
                FROM uzaktan_kod_yuklemeleri y
                JOIN uzaktan_istasyonlar i ON i.id = y.istasyon_id
                JOIN kullanicilar k ON k.id = y.kullanici_id
                """ + (akademisyenMi ? "" : "WHERE y.kullanici_id = ? ")
                + "ORDER BY y.id DESC LIMIT 30";

        List<KodYuklemeKaydi> liste = new ArrayList<>();
        try (Connection c = Veritabani.baglan();
             PreparedStatement ps = c.prepareStatement(sql)) {
            if (!akademisyenMi) {
                ps.setInt(1, kullaniciId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Timestamp ts = rs.getTimestamp("yukleme_zamani");
                    liste.add(new KodYuklemeKaydi(
                            rs.getInt("id"),
                            rs.getString("istasyon_kodu"),
                            rs.getString("ad_soyad"),
                            rs.getString("dosya_adi"),
                            rs.getString("durum"),
                            rs.getString("cikti"),
                            ts == null ? LocalDateTime.now() : ts.toLocalDateTime()
                    ));
                }
            }
        }
        return liste;
    }

    /** Son rezervasyon geçmişini döndürür. */
    public List<UzaktanRezervasyon> sonRezervasyonlariGetir(int kullaniciId, boolean akademisyenMi) throws SQLException {
        suresiDolanlariKapat();
        String sql = """
                SELECT r.*,
                       i.kod AS istasyon_kodu,
                       i.ad AS istasyon_adi,
                       i.kart_tipi,
                       i.fqbn,
                       i.seri_port,
                       i.kamera_url,
                       i.api_url,
                       k.ad_soyad
                FROM uzaktan_rezervasyonlar r
                JOIN uzaktan_istasyonlar i ON i.id = r.istasyon_id
                JOIN kullanicilar k ON k.id = r.kullanici_id
                """ + (akademisyenMi ? "" : "WHERE r.kullanici_id = ? ")
                + "ORDER BY r.id DESC LIMIT 30";
        List<UzaktanRezervasyon> liste = new ArrayList<>();
        try (Connection c = Veritabani.baglan();
             PreparedStatement ps = c.prepareStatement(sql)) {
            if (!akademisyenMi) {
                ps.setInt(1, kullaniciId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    liste.add(rezervasyonOku(rs));
                }
            }
        }
        return liste;
    }

    private UzaktanRezervasyon rezervasyonOku(ResultSet rs) throws SQLException {
        Timestamp basTs = rs.getTimestamp("baslangic_zamani");
        Timestamp bitTs = rs.getTimestamp("bitis_zamani");
        return new UzaktanRezervasyon(
                rs.getInt("id"),
                rs.getInt("istasyon_id"),
                rs.getString("istasyon_kodu"),
                rs.getString("istasyon_adi"),
                rs.getString("kart_tipi"),
                rs.getString("fqbn"),
                rs.getString("seri_port"),
                rs.getString("kamera_url"),
                rs.getString("api_url"),
                rs.getInt("kullanici_id"),
                rs.getString("ad_soyad"),
                basTs == null ? LocalDateTime.now() : basTs.toLocalDateTime(),
                bitTs == null ? LocalDateTime.now() : bitTs.toLocalDateTime(),
                rs.getInt("sure_dakika"),
                rs.getString("durum")
        );
    }
}
