package ceplab.arayuz;

import ceplab.model.Kullanici;
import ceplab.model.Rezervasyon;
import ceplab.veritabani.RezervasyonDAO;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/** Öğrenci: kendi laboratuvar rezervasyonları. */
public class RezervasyonumPaneli extends TemelPanel {

    private final RezervasyonDAO rezervasyonDAO = new RezervasyonDAO();
    private final DefaultTableModel model = Tema.tabloModeli("Tarih", "Saat", "Cihaz", "Kod", "Konum", "Amaç", "Durum");
    private final JTable tablo = Tema.tablo(model);
    private List<Rezervasyon> liste = new ArrayList<>();
    private final HaftalikTakvimPaneli takvim;

    public RezervasyonumPaneli(Kullanici kullanici) {
        super(kullanici, "Rezervasyonlarım", "Demirbaş cihazlar için ayırdığın ders saatleri. Gelemeyeceksen iptal et ki başkası kullansın.");

        JButton iptal = Tema.tehlikeButon("Rezervasyonu İptal Et");
        cubugaEkle(iptal);
        iptal.addActionListener(e -> iptalEt());

        DurumHucresi.uygula(tablo, 6);
        Tema.sutunGenislikleri(tablo, 90, 100, 170, 70, 190, 230, 110);
        // İki sekme: liste görünümü ve haftalık takvim. Takvimdeyken listeye ait butonlar gizlenir.
        takvim = new HaftalikTakvimPaneli(kullanici);
        JTabbedPane sekmeler = new JTabbedPane();
        sekmeler.setFont(Tema.font(Font.BOLD, 14));
        sekmeler.addTab("  Liste  ", Tema.kaydirma(tablo));
        sekmeler.addTab("  Haftalık Takvim  ", takvim);
        sekmeler.addChangeListener(e -> butonCubugu.setVisible(sekmeler.getSelectedIndex() == 0));
        icerikKoy(sekmeler);
    }

    @Override
    public void yenile() {
        takvim.yenile();
        try {
            liste = rezervasyonDAO.ogrencininRezervasyonlari(kullanici.getId());
            model.setRowCount(0);
            for (Rezervasyon r : liste) {
                model.addRow(new Object[]{Tema.tarih(r.getTarih()), r.getSaatAraligi(), r.getCihazAdi(),
                        r.getCihazKodu(), r.getKonum(), r.getAmac(), r.getDurumYazisi()});
            }
        } catch (Exception e) {
            hataGoster(e);
        }
    }

    private void iptalEt() {
        int satir = seciliSatir(tablo);
        if (satir < 0) {
            return;
        }
        Rezervasyon r = liste.get(satir);
        if (!onayAl(Tema.tarih(r.getTarih()) + " " + r.getSaatAraligi() + " rezervasyonun iptal edilsin mi?")) {
            return;
        }
        try {
            rezervasyonDAO.iptalEt(r.getId(), kullanici.getId());
            yenile();
        } catch (Exception e) {
            hataGoster(e);
        }
    }
}
