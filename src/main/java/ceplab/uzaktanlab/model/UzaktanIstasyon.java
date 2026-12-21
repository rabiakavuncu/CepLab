package ceplab.uzaktanlab.model;

import java.time.Duration;
import java.time.LocalDateTime;

/**
 * Uzaktan erişime açık tek bir Arduino laboratuvar istasyonu ve anlık doluluk bilgisi.
 */
public class UzaktanIstasyon {

    private final int id;
    private final String kod;
    private final String ad;
    private final String kartTipi;
    private final String fqbn;
    private final String seriPort;
    private final String konum;
    private final String kameraUrl;
    private final String apiUrl;
    private final String aciklama;
    private final boolean aktif;

    // Anlık aktif rezervasyon bilgileri (istasyon müsaitse null / 0 olur)
    private final Integer aktifRezervasyonId;
    private final Integer aktifKullaniciId;
    private final String aktifKullaniciAdi;
    private final LocalDateTime bitisZamani;

    public UzaktanIstasyon(int id, String kod, String ad, String kartTipi, String fqbn, String seriPort,
                           String konum, String kameraUrl, String apiUrl, String aciklama, boolean aktif,
                           Integer aktifRezervasyonId, Integer aktifKullaniciId, String aktifKullaniciAdi,
                           LocalDateTime bitisZamani) {
        this.id = id;
        this.kod = kod;
        this.ad = ad;
        this.kartTipi = kartTipi;
        this.fqbn = fqbn;
        this.seriPort = seriPort;
        this.konum = konum;
        this.kameraUrl = kameraUrl;
        this.apiUrl = apiUrl;
        this.aciklama = aciklama;
        this.aktif = aktif;
        this.aktifRezervasyonId = aktifRezervasyonId;
        this.aktifKullaniciId = aktifKullaniciId;
        this.aktifKullaniciAdi = aktifKullaniciAdi;
        this.bitisZamani = bitisZamani;
    }

    public int getId() { return id; }
    public String getKod() { return kod; }
    public String getAd() { return ad; }
    public String getKartTipi() { return kartTipi; }
    public String getFqbn() { return fqbn; }
    public String getSeriPort() { return seriPort; }
    public String getKonum() { return konum; }
    public String getKameraUrl() { return kameraUrl; }
    public String getApiUrl() { return apiUrl; }
    public String getAciklama() { return aciklama; }
    public boolean isAktif() { return aktif; }

    public Integer getAktifRezervasyonId() { return aktifRezervasyonId; }
    public Integer getAktifKullaniciId() { return aktifKullaniciId; }
    public String getAktifKullaniciAdi() { return aktifKullaniciAdi; }
    public LocalDateTime getBitisZamani() { return bitisZamani; }

    public boolean musaitMi() {
        return aktif && aktifRezervasyonId == null;
    }

    public boolean kullaniciyaAitMi(int kullaniciId) {
        return aktifKullaniciId != null && aktifKullaniciId == kullaniciId;
    }

    public long kalanSaniye() {
        if (bitisZamani == null) {
            return 0;
        }
        long saniye = Duration.between(LocalDateTime.now(), bitisZamani).getSeconds();
        return Math.max(0, saniye);
    }

    public String kalanSureYazisi() {
        if (musaitMi()) {
            return "-";
        }
        long s = kalanSaniye();
        long dk = s / 60;
        long sn = s % 60;
        return String.format("%02d:%02d", dk, sn);
    }

    public String durumYazisi(int mevcutKullaniciId) {
        if (!aktif) {
            return "Pasif";
        }
        if (musaitMi()) {
            return "Müsait";
        }
        if (kullaniciyaAitMi(mevcutKullaniciId)) {
            return "Aktif (Sizin)";
        }
        return "Ödünçte (" + aktifKullaniciAdi + ")";
    }
}
