package ceplab.model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

/** Taşınabilir bir cihazın bir öğrenciye ödünç verilmesi kaydı. */
public class Odunc {

    private int id;
    private String cihazKodu;
    private String cihazAdi;
    private String ogrenciAdi;
    private LocalDateTime talepTarihi;
    private LocalDate sonTeslimTarihi;
    private LocalDateTime iadeTarihi;
    private String durum;
    private String ogrenciNotu;
    private String akademisyenNotu;

    public Odunc(int id, String cihazKodu, String cihazAdi, String ogrenciAdi,
                 LocalDateTime talepTarihi, LocalDate sonTeslimTarihi, LocalDateTime iadeTarihi,
                 String durum, String ogrenciNotu, String akademisyenNotu) {
        this.id = id;
        this.cihazKodu = cihazKodu;
        this.cihazAdi = cihazAdi;
        this.ogrenciAdi = ogrenciAdi;
        this.talepTarihi = talepTarihi;
        this.sonTeslimTarihi = sonTeslimTarihi;
        this.iadeTarihi = iadeTarihi;
        this.durum = durum;
        this.ogrenciNotu = ogrenciNotu;
        this.akademisyenNotu = akademisyenNotu;
    }

    /** Cihaz öğrencideyse ve teslim tarihi geçtiyse kaç gün geciktiğini verir. */
    public long gecikmeGunu() {
        if (!"ONAYLANDI".equals(durum)) {
            return 0;
        }
        long gun = ChronoUnit.DAYS.between(sonTeslimTarihi, LocalDate.now());
        return Math.max(gun, 0);
    }

    /** Tabloda gösterilen durum yazısı. */
    public String getDurumYazisi() {
        switch (durum) {
            case "BEKLIYOR":    return "Onay Bekliyor";
            case "ONAYLANDI":   return gecikmeGunu() > 0 ? "Gecikti (" + gecikmeGunu() + " gün)" : "Öğrencide";
            case "REDDEDILDI":  return "Reddedildi";
            case "IPTAL":       return "İptal Edildi";
            case "IADE_EDILDI": return "İade Edildi";
            default:            return durum;
        }
    }

    public int getId() { return id; }
    public String getCihazKodu() { return cihazKodu; }
    public String getCihazAdi() { return cihazAdi; }
    public String getOgrenciAdi() { return ogrenciAdi; }
    public LocalDateTime getTalepTarihi() { return talepTarihi; }
    public LocalDate getSonTeslimTarihi() { return sonTeslimTarihi; }
    public LocalDateTime getIadeTarihi() { return iadeTarihi; }
    public String getDurum() { return durum; }
    public String getOgrenciNotu() { return ogrenciNotu; }
    public String getAkademisyenNotu() { return akademisyenNotu; }
}
