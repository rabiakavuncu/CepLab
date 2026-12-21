package ceplab.arayuz;

import ceplab.model.Kullanici;
import ceplab.model.Odunc;
import ceplab.veritabani.OduncDAO;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.util.ArrayList;
import java.util.List;

/** Öğrenci: kendi ödünç talepleri ve elindeki cihazlar. Başka öğrencilerin kayıtlarını göremez. */
public class OduncumPaneli extends TemelPanel {

    private final OduncDAO oduncDAO = new OduncDAO();
    private final DefaultTableModel model = Tema.tabloModeli(
            "Cihaz", "Kod", "Talep Tarihi", "Son Teslim", "Durum", "Akademisyen Notu");
    private final JTable tablo = Tema.tablo(model);
    private List<Odunc> liste = new ArrayList<>();

    public OduncumPaneli(Kullanici kullanici) {
        super(kullanici, "Ödünçlerim", "İade etmek için cihazı laboratuvardaki akademisyene teslim et; sistemde akademisyen kapatır.");

        JButton geriCek = Tema.tehlikeButon("Talebimi Geri Çek");
        cubugaEkle(geriCek);
        geriCek.addActionListener(e -> geriCek());

        DurumHucresi.uygula(tablo, 4);
        Tema.sutunGenislikleri(tablo, 200, 80, 140, 100, 130, 280);
        icerikKoy(Tema.kaydirma(tablo));
    }

    @Override
    public void yenile() {
        try {
            liste = oduncDAO.ogrencininOduncleri(kullanici.getId());
            model.setRowCount(0);
            for (Odunc o : liste) {
                model.addRow(new Object[]{o.getCihazAdi(), o.getCihazKodu(), Tema.tarihSaat(o.getTalepTarihi()),
                        Tema.tarih(o.getSonTeslimTarihi()), o.getDurumYazisi(), o.getAkademisyenNotu()});
            }
        } catch (Exception e) {
            hataGoster(e);
        }
    }

    private void geriCek() {
        int satir = seciliSatir(tablo);
        if (satir < 0) {
            return;
        }
        Odunc o = liste.get(satir);
        if (!onayAl(o.getCihazKodu() + " için talebini geri çekmek istiyor musun?")) {
            return;
        }
        try {
            oduncDAO.talebiGeriCek(o.getId(), kullanici.getId());
            yenile();
        } catch (Exception e) {
            hataGoster(e);
        }
    }
}
