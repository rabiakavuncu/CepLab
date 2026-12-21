package ceplab.model;

/**
 * Aynı isimdeki cihazların özeti. Katalogda her cihaz ayrı değil,
 * tür tür gösterilir: "Arduino Uno R3 — 5 adetten 3'ü müsait".
 */
public class CihazOzeti {

    private String ad;
    private String kategori;
    private String tur;
    private String fotograf;
    private int toplam;
    private int musait;

    public CihazOzeti(String ad, String kategori, String tur, String fotograf, int toplam, int musait) {
        this.ad = ad;
        this.kategori = kategori;
        this.tur = tur;
        this.fotograf = fotograf;
        this.toplam = toplam;
        this.musait = musait;
    }

    public boolean demirbasMi() {
        return "DEMIRBAS".equals(tur);
    }

    public String getAd() { return ad; }
    public String getKategori() { return kategori; }
    public String getTur() { return tur; }
    public String getFotograf() { return fotograf; }
    public int getToplam() { return toplam; }
    public int getMusait() { return musait; }
}
