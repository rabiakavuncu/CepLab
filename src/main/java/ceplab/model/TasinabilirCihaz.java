package ceplab.model;

/** Öğrencinin ödünç alıp götürebildiği cihaz (Arduino, multimetre, sensör...). */
public class TasinabilirCihaz extends Cihaz {

    public TasinabilirCihaz(int id, String kod, String ad, String kategori, String konum,
                            String aciklama, String fotograf, CihazDurumu durum) {
        super(id, kod, ad, kategori, konum, aciklama, fotograf, durum);
    }

    @Override
    public String getTur() {
        return "TASINABILIR";
    }

    @Override
    public String getTurYazisi() {
        return "Taşınabilir";
    }

    @Override
    public boolean disariCikabilirMi() {
        return true;
    }
}
