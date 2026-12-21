package ceplab.veritabani;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * MySQL bağlantısını yöneten sınıf.
 * Program açılırken bağlantı bilgileri (port, kullanıcı, şifre) bir kez ayarlanır,
 * sonra her DAO sınıfı Veritabani.baglan() ile yeni bir bağlantı alır.
 */
public class Veritabani {

    private static final String VERITABANI_ADI = "ceplab";
    private static final String EK_AYARLAR =
            "?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Europe/Istanbul&characterEncoding=UTF-8";

    private static String sunucuAdresi;   // örnek: jdbc:mysql://localhost:3306/
    private static String kullanici;
    private static String sifre;

    public static void ayarla(String sunucu, int port, String kullaniciAdi, String mysqlSifresi) {
        sunucuAdresi = "jdbc:mysql://" + sunucu + ":" + port + "/";
        kullanici = kullaniciAdi;
        sifre = mysqlSifresi;
    }

    /** ceplab veritabanına yeni bir bağlantı açar. Kullanan kod try-with-resources ile kapatır. */
    public static Connection baglan() throws SQLException {
        return DriverManager.getConnection(sunucuAdresi + VERITABANI_ADI + EK_AYARLAR, kullanici, sifre);
    }

    /**
     * İlk açılış kurulumu:
     * 1) sql/ceplab_veritabani.sql dosyasını çalıştırır (veritabanı ve tablolar yoksa oluşur).
     * 2) Kullanıcı tablosu boşsa sql/ornek_veriler.sql dosyasıyla demo verileri ekler.
     */
    public static void kurulumYap() throws SQLException, IOException {
        // Henüz veritabanı olmayabileceği için önce sadece MySQL sunucusuna bağlanıyoruz.
        try (Connection baglanti = DriverManager.getConnection(sunucuAdresi + EK_AYARLAR, kullanici, sifre)) {
            sqlDosyasiCalistir(baglanti, "sql/ceplab_veritabani.sql");

            if (kullaniciTablosuBosMu(baglanti)) {
                sqlDosyasiCalistir(baglanti, "sql/ornek_veriler.sql");
            }
        }
    }

    /**
     * Projenin eski bir sürümü de "ceplab" adlı veritabanını kullanıyordu ama tabloları farklıydı.
     * O veritabanı duruyorsa yeni tablolar ona bağlanamaz (yabancı anahtar tipleri uyuşmaz).
     * Eski sürümü tanımanın yolu: kullanicilar tablosu var ama bizim "sifre_ozeti" sütunumuz yok.
     */
    public static boolean eskiSurumVeritabaniVarMi() throws SQLException {
        String sql = "SELECT "
                + "(SELECT COUNT(*) FROM information_schema.TABLES "
                + "  WHERE TABLE_SCHEMA = ? AND TABLE_NAME = 'kullanicilar') AS tablo, "
                + "(SELECT COUNT(*) FROM information_schema.COLUMNS "
                + "  WHERE TABLE_SCHEMA = ? AND TABLE_NAME = 'kullanicilar' AND COLUMN_NAME = 'sifre_ozeti') AS sutun";
        try (Connection baglanti = DriverManager.getConnection(sunucuAdresi + EK_AYARLAR, kullanici, sifre);
             PreparedStatement ps = baglanti.prepareStatement(sql)) {
            ps.setString(1, VERITABANI_ADI);
            ps.setString(2, VERITABANI_ADI);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt("tablo") == 1 && rs.getInt("sutun") == 0;
            }
        }
    }

    /** ceplab veritabanını tamamen siler (sadece kullanıcı onay verirse çağrılır). */
    public static void veritabaniniSil() throws SQLException {
        try (Connection baglanti = DriverManager.getConnection(sunucuAdresi + EK_AYARLAR, kullanici, sifre);
             Statement st = baglanti.createStatement()) {
            st.execute("DROP DATABASE IF EXISTS " + VERITABANI_ADI);
        }
    }

    private static boolean kullaniciTablosuBosMu(Connection baglanti) throws SQLException {
        try (Statement st = baglanti.createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM kullanicilar")) {
            rs.next();
            return rs.getInt(1) == 0;
        }
    }

    /** Bir .sql dosyasını okur, ';' işaretlerinden bölerek her komutu sırayla çalıştırır. */
    private static void sqlDosyasiCalistir(Connection baglanti, String dosyaYolu) throws IOException, SQLException {
        String icerik = Files.readString(Path.of(dosyaYolu), StandardCharsets.UTF_8);

        // "--" ile başlayan yorum satırlarını atıyoruz.
        StringBuilder temiz = new StringBuilder();
        for (String satir : icerik.split("\n")) {
            if (!satir.trim().startsWith("--")) {
                temiz.append(satir).append("\n");
            }
        }

        try (Statement st = baglanti.createStatement()) {
            for (String komut : temiz.toString().split(";")) {
                if (!komut.trim().isEmpty()) {
                    st.execute(komut);
                }
            }
        }
    }
}
