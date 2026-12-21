package ceplab.model;

/** Laboratuvardan çıkmayan cihaz (osiloskop, güç kaynağı...). Saatlik rezerve edilir. */
public class DemirbasCihaz extends Cihaz {

    public DemirbasCihaz(int id, String kod, String ad, String kategori, String konum,
                         String aciklama, String fotograf, CihazDurumu durum) {
        super(id, kod, ad, kategori, konum, aciklama, fotograf, durum);
    }

    @Override
    public String getTur() {
        return "DEMIRBAS";
    }

    @Override
    public String getTurYazisi() {
        return "Demirbaş";
    }

    @Override
    public boolean disariCikabilirMi() {
        return false;
    }
}
