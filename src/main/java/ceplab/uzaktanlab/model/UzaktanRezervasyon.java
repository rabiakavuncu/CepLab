package ceplab.uzaktanlab.model;

import java.time.Duration;
import java.time.LocalDateTime;

/**
 * Bir kullanıcının uzaktan Arduino istasyonu için yaptığı zaman dilimli rezervasyon kaydı.
 */
public class UzaktanRezervasyon {

    private final int id;
    private final int istasyonId;
    private final String istasyonKodu;
    private final String istasyonAdi;
    private final String kartTipi;
    private final String fqbn;
    private final String seriPort;
    private final String kameraUrl;
    private final String apiUrl;
    private final int kullaniciId;
    private final String kullaniciAdi;
    private final LocalDateTime baslangicZamani;
    private final LocalDateTime bitisZamani;
    private final int sureDakika;
    private final String durum;

    public UzaktanRezervasyon(int id, int istasyonId, String istasyonKodu, String istasyonAdi,
                              String kartTipi, String fqbn, String seriPort, String kameraUrl, String apiUrl,
                              int kullaniciId, String kullaniciAdi, LocalDateTime baslangicZamani,
                              LocalDateTime bitisZamani, int sureDakika, String durum) {
        this.id = id;
        this.istasyonId = istasyonId;
        this.istasyonKodu = istasyonKodu;
        this.istasyonAdi = istasyonAdi;
        this.kartTipi = kartTipi;
        this.fqbn = fqbn;
        this.seriPort = seriPort;
        this.kameraUrl = kameraUrl;
        this.apiUrl = apiUrl;
        this.kullaniciId = kullaniciId;
        this.kullaniciAdi = kullaniciAdi;
        this.baslangicZamani = baslangicZamani;
        this.bitisZamani = bitisZamani;
        this.sureDakika = sureDakika;
        this.durum = durum;
    }

    public int getId() { return id; }
    public int getIstasyonId() { return istasyonId; }
    public String getIstasyonKodu() { return istasyonKodu; }
    public String getIstasyonAdi() { return istasyonAdi; }
    public String getKartTipi() { return kartTipi; }
    public String getFqbn() { return fqbn; }
    public String getSeriPort() { return seriPort; }
    public String getKameraUrl() { return kameraUrl; }
    public String getApiUrl() { return apiUrl; }
    public int getKullaniciId() { return kullaniciId; }
    public String getKullaniciAdi() { return kullaniciAdi; }
    public LocalDateTime getBaslangicZamani() { return baslangicZamani; }
    public LocalDateTime getBitisZamani() { return bitisZamani; }
    public int getSureDakika() { return sureDakika; }
    public String getDurum() { return durum; }

    public long kalanSaniye() {
        if (!"AKTIF".equals(durum) || bitisZamani == null) {
            return 0;
        }
        long s = Duration.between(LocalDateTime.now(), bitisZamani).getSeconds();
        return Math.max(0, s);
    }

    public boolean suresiDolduMu() {
        return !"AKTIF".equals(durum) || (bitisZamani != null && !LocalDateTime.now().isBefore(bitisZamani));
    }

    public String kalanSureYazisi() {
        long s = kalanSaniye();
        return String.format("%02d:%02d", s / 60, s % 60);
    }

    public String durumYazisi() {
        return switch (durum) {
            case "AKTIF" -> "Aktif";
            case "TAMAMLANDI" -> "İade Edildi";
            case "SURE_DOLDU" -> "Süre Doldu";
            case "IPTAL" -> "İptal";
            default -> durum;
        };
    }
}
