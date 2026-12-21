package ceplab.model;

/**
 * Laboratuvardaki tek bir fiziksel cihaz (örnek: ARD-02 kodlu Arduino).
 * Soyut sınıftır; TasinabilirCihaz ve DemirbasCihaz bu sınıftan türer.
 */
public abstract class Cihaz {

    private int id;
    private String kod;
    private String ad;
    private String kategori;
    private String konum;
    private String aciklama;
    private String fotograf;
    private CihazDurumu durum;

    public Cihaz(int id, String kod, String ad, String kategori, String konum,
                 String aciklama, String fotograf, CihazDurumu durum) {
        this.id = id;
        this.kod = kod;
        this.ad = ad;
        this.kategori = kategori;
        this.konum = konum;
        this.aciklama = aciklama;
        this.fotograf = fotograf;
        this.durum = durum;
    }

    /** Veritabanına yazılan tür adı: TASINABILIR veya DEMIRBAS */
    public abstract String getTur();

    /** Ekranda gösterilen tür adı */
    public abstract String getTurYazisi();

    /** Öğrenci bu cihazı alıp laboratuvar dışına götürebilir mi? */
    public abstract boolean disariCikabilirMi();

    public boolean musaitMi() {
        return durum == CihazDurumu.MUSAIT;
    }

    public int getId() { return id; }
    public String getKod() { return kod; }
    public String getAd() { return ad; }
    public String getKategori() { return kategori; }
    public String getKonum() { return konum; }
    public String getAciklama() { return aciklama; }
    public String getFotograf() { return fotograf; }
    public CihazDurumu getDurum() { return durum; }

    @Override
    public String toString() {
        // Açılır listelerde (JComboBox) bu yazı görünür.
        if (konum == null || konum.isEmpty()) {
            return kod + "  —  " + ad;
        }
        return kod + "  —  " + konum;
    }
}
