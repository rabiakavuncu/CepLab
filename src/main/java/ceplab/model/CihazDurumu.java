package ceplab.model;

/**
 * Bir cihazın alabileceği durumlar. Veritabanındaki "durum" sütunu ile aynı isimlerdedir.
 * Her durumun ekranda gösterilecek Türkçe bir yazısı vardır.
 */
public enum CihazDurumu {
    MUSAIT("Müsait"),
    TALEP_EDILDI("Talep Edildi"),
    ODUNCTE("Ödünçte"),
    ARIZALI("Arızalı");

    private final String yazi;

    CihazDurumu(String yazi) {
        this.yazi = yazi;
    }

    public String getYazi() {
        return yazi;
    }
}
