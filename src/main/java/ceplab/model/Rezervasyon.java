package ceplab.model;

import java.time.LocalDate;

/** Bir demirbaş cihazın belirli bir gün ve saat bloğu için ayrılması. */
public class Rezervasyon {

    /** Laboratuvarın ders saati blokları. Rezervasyon bu bloklardan biri için yapılır. */
    public static final String[] SAAT_ARALIKLARI = {
        "09:00-11:00", "11:00-13:00", "13:00-15:00", "15:00-17:00"
    };

    private int id;
    private String cihazKodu;
    private String cihazAdi;
    private String konum;
    private int ogrenciId;
    private String ogrenciAdi;
    private LocalDate tarih;
    private String saatAraligi;
    private String amac;
    private String durum;

    public Rezervasyon(int id, String cihazKodu, String cihazAdi, String konum, int ogrenciId, String ogrenciAdi,
                       LocalDate tarih, String saatAraligi, String amac, String durum) {
        this.id = id;
        this.cihazKodu = cihazKodu;
        this.cihazAdi = cihazAdi;
        this.konum = konum;
        this.ogrenciId = ogrenciId;
        this.ogrenciAdi = ogrenciAdi;
        this.tarih = tarih;
        this.saatAraligi = saatAraligi;
        this.amac = amac;
        this.durum = durum;
    }

    public String getDurumYazisi() {
        switch (durum) {
            case "BEKLIYOR":   return "Onay Bekliyor";
            case "ONAYLANDI":  return tarih.isBefore(LocalDate.now()) ? "Tamamlandı" : "Onaylandı";
            case "REDDEDILDI": return "Reddedildi";
            case "IPTAL":      return "İptal Edildi";
            default:           return durum;
        }
    }

    public int getId() { return id; }
    public String getCihazKodu() { return cihazKodu; }
    public String getCihazAdi() { return cihazAdi; }
    public String getKonum() { return konum; }
    public int getOgrenciId() { return ogrenciId; }
    public String getOgrenciAdi() { return ogrenciAdi; }
    public LocalDate getTarih() { return tarih; }
    public String getSaatAraligi() { return saatAraligi; }
    public String getAmac() { return amac; }
    public String getDurum() { return durum; }
}
