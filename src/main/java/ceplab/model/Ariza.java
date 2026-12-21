package ceplab.model;

import java.time.LocalDateTime;

/** Bir cihaz için açılan arıza kaydı. */
public class Ariza {

    private int id;
    private String cihazKodu;
    private String cihazAdi;
    private String bildiren;
    private String aciklama;
    private String durum;
    private LocalDateTime bildirimTarihi;
    private String cozumNotu;

    public Ariza(int id, String cihazKodu, String cihazAdi, String bildiren, String aciklama,
                 String durum, LocalDateTime bildirimTarihi, String cozumNotu) {
        this.id = id;
        this.cihazKodu = cihazKodu;
        this.cihazAdi = cihazAdi;
        this.bildiren = bildiren;
        this.aciklama = aciklama;
        this.durum = durum;
        this.bildirimTarihi = bildirimTarihi;
        this.cozumNotu = cozumNotu;
    }

    public String getDurumYazisi() {
        return "ACIK".equals(durum) ? "Açık" : "Çözüldü";
    }

    public int getId() { return id; }
    public String getCihazKodu() { return cihazKodu; }
    public String getCihazAdi() { return cihazAdi; }
    public String getBildiren() { return bildiren; }
    public String getAciklama() { return aciklama; }
    public String getDurum() { return durum; }
    public LocalDateTime getBildirimTarihi() { return bildirimTarihi; }
    public String getCozumNotu() { return cozumNotu; }
}
