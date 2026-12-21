package ceplab.arayuz;

import ceplab.model.Cihaz;
import ceplab.model.Kullanici;
import ceplab.veritabani.ArizaDAO;
import ceplab.veritabani.CihazDAO;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/** Akademisyen: tüm cihazların listesi; ekleme, düzenleme, silme, arıza kaydı açma. */
public class CihazlarPaneli extends TemelPanel {

    private static final String[] TURLER = {"Tüm türler", "Taşınabilir", "Demirbaş"};

    private final CihazDAO cihazDAO = new CihazDAO();
    private final JTextField arama = Tema.metinKutusu();
    private final JComboBox<String> turFiltresi = new JComboBox<>(TURLER);
    private final DefaultTableModel model = Tema.tabloModeli("Kod", "Cihaz", "Kategori", "Tür", "Konum", "Durum");
    private final JTable tablo = Tema.tablo(model);
    private List<Cihaz> liste = new ArrayList<>();

    public CihazlarPaneli(Kullanici kullanici) {
        super(kullanici, "Cihazlar", "Laboratuvardaki her fiziksel cihaz ayrı kodla tutulur (ARD-01, ARD-02...).");

        arama.setColumns(14);
        arama.setToolTipText("Kod, ad ya da kategori ile ara");
        turFiltresi.setPreferredSize(new Dimension(150, 38));
        JButton ara = Tema.ikincilButon("Ara");
        JButton yeni = Tema.anaButon("+ Yeni Cihaz");
        JButton duzenle = Tema.ikincilButon("Düzenle");
        JButton sil = Tema.tehlikeButon("Sil");
        JButton ariza = Tema.tehlikeButon("Arıza Kaydı Aç");

        cubugaEkle(arama);
        cubugaEkle(turFiltresi);
        cubugaEkle(ara);
        cubugaEkle(yeni);
        cubugaEkle(duzenle);
        cubugaEkle(sil);
        cubugaEkle(ariza);

        ara.addActionListener(e -> yenile());
        arama.addActionListener(e -> yenile());   // Enter ile ara
        turFiltresi.addActionListener(e -> yenile());
        yeni.addActionListener(e -> formAc(null));
        duzenle.addActionListener(e -> {
            int satir = seciliSatir(tablo);
            if (satir >= 0) {
                formAc(liste.get(satir));
            }
        });
        sil.addActionListener(e -> sil());
        ariza.addActionListener(e -> arizaAc());

        DurumHucresi.uygula(tablo, 5);
        Tema.sutunGenislikleri(tablo, 80, 220, 150, 100, 190, 110);
        icerikKoy(Tema.kaydirma(tablo));
    }

    @Override
    public void yenile() {
        String tur = null;
        if (turFiltresi.getSelectedIndex() == 1) {
            tur = "TASINABILIR";
        } else if (turFiltresi.getSelectedIndex() == 2) {
            tur = "DEMIRBAS";
        }
        try {
            liste = cihazDAO.cihazlariGetir(arama.getText().trim(), tur);
            model.setRowCount(0);
            for (Cihaz c : liste) {
                model.addRow(new Object[]{c.getKod(), c.getAd(), c.getKategori(), c.getTurYazisi(),
                        c.getKonum(), c.getDurum().getYazi()});
            }
        } catch (Exception e) {
            hataGoster(e);
        }
    }

    private void formAc(Cihaz cihaz) {
        CihazFormu form = new CihazFormu(SwingUtilities.getWindowAncestor(this), cihaz);
        form.setVisible(true);   // pencere kapanana kadar burada bekler (modal)
        if (form.kaydedildiMi()) {
            yenile();
        }
    }

    private void sil() {
        int satir = seciliSatir(tablo);
        if (satir < 0) {
            return;
        }
        Cihaz c = liste.get(satir);
        if (!onayAl(c.getKod() + " (" + c.getAd() + ") silinsin mi?")) {
            return;
        }
        try {
            cihazDAO.sil(c.getId());
            yenile();
        } catch (Exception e) {
            hataGoster(e);
        }
    }

    private void arizaAc() {
        int satir = seciliSatir(tablo);
        if (satir < 0) {
            return;
        }
        Cihaz c = liste.get(satir);
        String aciklama = JOptionPane.showInputDialog(this, "Arızayı açıklayın:", "Arıza Kaydı - " + c.getKod(),
                JOptionPane.QUESTION_MESSAGE);
        if (aciklama == null) {
            return;
        }
        try {
            new ArizaDAO().bildir(c.getId(), kullanici.getId(), aciklama.trim());
            yenile();
        } catch (Exception e) {
            hataGoster(e);
        }
    }
}
