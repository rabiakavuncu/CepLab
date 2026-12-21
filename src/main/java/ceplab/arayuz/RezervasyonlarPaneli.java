package ceplab.arayuz;

import ceplab.model.Kullanici;
import ceplab.model.Rezervasyon;
import ceplab.veritabani.RezervasyonDAO;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/** Akademisyen: demirbaş cihazların saatlik rezervasyon taleplerini yönetir. */
public class RezervasyonlarPaneli extends TemelPanel {

    private static final String[] FILTRELER = {"Onay bekleyenler", "Yaklaşanlar", "Tüm kayıtlar"};
    private static final String[] FILTRE_KODLARI = {"BEKLEYEN", "YAKLASAN", "TUMU"};

    private final AnaPencere pencere;
    private final RezervasyonDAO rezervasyonDAO = new RezervasyonDAO();
    private final JComboBox<String> filtre = new JComboBox<>(FILTRELER);
    private final DefaultTableModel model = Tema.tabloModeli(
            "Tarih", "Saat", "Cihaz", "Kod", "Konum", "Öğrenci", "Amaç", "Durum");
    private final JTable tablo = Tema.tablo(model);
    private List<Rezervasyon> liste = new ArrayList<>();
    private final HaftalikTakvimPaneli takvim;

    public RezervasyonlarPaneli(Kullanici kullanici, AnaPencere pencere) {
        super(kullanici, "Lab Rezervasyonları", "Osiloskop, güç kaynağı gibi demirbaşların ders saati bloklarına göre ayrılması.");
        this.pencere = pencere;

        JButton onayla = Tema.anaButon("Onayla");
        JButton reddet = Tema.tehlikeButon("Reddet");
        filtre.setPreferredSize(new Dimension(200, 38));
        cubugaEkle(filtre);
        cubugaEkle(onayla);
        cubugaEkle(reddet);

        filtre.addActionListener(e -> yenile());
        onayla.addActionListener(e -> islem(true));
        reddet.addActionListener(e -> islem(false));

        DurumHucresi.uygula(tablo, 7);
        Tema.sutunGenislikleri(tablo, 90, 100, 160, 70, 180, 120, 220, 110);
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
            liste = rezervasyonDAO.rezervasyonlariGetir(FILTRE_KODLARI[filtre.getSelectedIndex()]);
            model.setRowCount(0);
            for (Rezervasyon r : liste) {
                model.addRow(new Object[]{Tema.tarih(r.getTarih()), r.getSaatAraligi(), r.getCihazAdi(), r.getCihazKodu(),
                        r.getKonum(), r.getOgrenciAdi(), r.getAmac(), r.getDurumYazisi()});
            }
        } catch (Exception e) {
            hataGoster(e);
        }
    }

    private void islem(boolean onay) {
        int satir = seciliSatir(tablo);
        if (satir < 0) {
            return;
        }
        Rezervasyon r = liste.get(satir);
        try {
            if (onay) {
                rezervasyonDAO.onayla(r.getId());
            } else {
                rezervasyonDAO.reddet(r.getId());
            }
            yenile();
            pencere.bekleyenSayilariniGuncelle();
        } catch (Exception e) {
            hataGoster(e);
        }
    }
}
