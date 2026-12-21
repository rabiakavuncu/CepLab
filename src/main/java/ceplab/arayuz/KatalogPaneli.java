package ceplab.arayuz;

import ceplab.model.Cihaz;
import ceplab.model.CihazOzeti;
import ceplab.model.Kullanici;
import ceplab.veritabani.ArizaDAO;
import ceplab.veritabani.CihazDAO;
import ceplab.veritabani.OduncDAO;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Öğrencinin ana ekranı. İki sekme vardır:
 *  - Taşınabilir cihazlar: "Ödünç İste" ile talep oluşturulur.
 *  - Laboratuvar demirbaşları: "Saat Ayır" ile ders bloğu rezerve edilir, "Arıza Bildir" ile arıza bildirilir.
 */
public class KatalogPaneli extends TemelPanel {

    private final CihazDAO cihazDAO = new CihazDAO();
    private final OduncDAO oduncDAO = new OduncDAO();

    private final JPanel tasinabilirKartlar = new JPanel(new GridLayout(0, 3, 16, 16));
    private final JPanel demirbasKartlar = new JPanel(new GridLayout(0, 3, 16, 16));
    private final JLabel bilgi = Tema.aciklama("");

    public KatalogPaneli(Kullanici kullanici) {
        super(kullanici, "Cihaz Kataloğu", "Taşınabilir cihazları ödünç alabilir, laboratuvardaki demirbaşları saatlik ayırabilirsin.");

        cubugaEkle(bilgi);

        tasinabilirKartlar.setOpaque(false);
        demirbasKartlar.setOpaque(false);
        JTabbedPane sekmeler = new JTabbedPane();
        sekmeler.setFont(Tema.font(Font.BOLD, 14));
        sekmeler.addTab("  Taşınabilir Cihazlar (ödünç al)  ", CihazKarti.kartAlani(tasinabilirKartlar));
        sekmeler.addTab("  Laboratuvar Demirbaşları (saatlik)  ", CihazKarti.kartAlani(demirbasKartlar));
        icerikKoy(sekmeler);
    }

    @Override
    public void yenile() {
        try {
            int aktif = oduncDAO.ogrencininAktifOduncSayisi(kullanici.getId());
            bilgi.setText("Aynı anda en fazla " + OduncDAO.AZAMI_ODUNC + " ödünç talebin/cihazın olabilir. Şu an: " + aktif);

            tasinabilirKartlar.removeAll();
            for (CihazOzeti ozet : cihazDAO.katalogGetir("TASINABILIR")) {
                CihazKarti kart = new CihazKarti(ozet);
                JButton iste = Tema.anaButon(ozet.getMusait() > 0 ? "Ödünç İste" : "Şu an yok");
                iste.setEnabled(ozet.getMusait() > 0);
                iste.addActionListener(e -> oduncIste(ozet));
                kart.butonEkle(iste);
                tasinabilirKartlar.add(kart);
            }

            demirbasKartlar.removeAll();
            for (CihazOzeti ozet : cihazDAO.katalogGetir("DEMIRBAS")) {
                CihazKarti kart = new CihazKarti(ozet);
                JButton saat = Tema.anaButon("Saat Ayır");
                JButton ariza = Tema.tehlikeButon("Arıza Bildir");
                saat.addActionListener(e -> saatAyir(ozet));
                ariza.addActionListener(e -> arizaBildir(ozet));
                kart.butonEkle(saat);
                kart.butonEkle(ariza);
                demirbasKartlar.add(kart);
            }
            revalidate();
            repaint();
        } catch (Exception e) {
            hataGoster(e);
        }
    }

    private void oduncIste(CihazOzeti ozet) {
        JSpinner gun = new JSpinner(new SpinnerNumberModel(7, 1, 14, 1));
        JTextField not = new JTextField();
        JPanel form = new JPanel(new GridLayout(0, 1, 0, 6));
        form.add(new JLabel(ozet.getAd()));
        form.add(new JLabel("Kaç gün kullanacaksın? (1-14)"));
        form.add(gun);
        form.add(new JLabel("Ne için? (ör. ders / proje adı)"));
        form.add(not);

        int secim = JOptionPane.showConfirmDialog(this, form, "Ödünç Talebi", JOptionPane.OK_CANCEL_OPTION);
        if (secim != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            String kod = oduncDAO.talepOlustur(kullanici.getId(), ozet.getAd(), (Integer) gun.getValue(), not.getText().trim());
            bilgiVer("Talebin akademisyene iletildi. Sana ayrılan cihaz: " + kod
                    + "\nOnaylanınca laboratuvardan teslim alabilirsin. Durumu \"Ödünçlerim\" ekranından takip et.");
            yenile();
        } catch (Exception e) {
            hataGoster(e);
        }
    }

    private void saatAyir(CihazOzeti ozet) {
        try {
            List<Cihaz> cihazlar = cihazDAO.ayniIsimdekiCihazlar(ozet.getAd());
            RezervasyonDialog dialog = new RezervasyonDialog(SwingUtilities.getWindowAncestor(this), kullanici, ozet.getAd(), cihazlar);
            dialog.setVisible(true);
            if (dialog.kaydedildiMi()) {
                bilgiVer("Rezervasyon talebin alındı. Akademisyen onaylayınca \"Rezervasyonlarım\" ekranında görünür.");
                yenile();
            }
        } catch (Exception e) {
            hataGoster(e);
        }
    }

    private void arizaBildir(CihazOzeti ozet) {
        try {
            // Sadece şu an çalışır görünen (müsait) cihazlar için arıza bildirilebilir.
            List<Cihaz> musaitler = new ArrayList<>();
            for (Cihaz c : cihazDAO.ayniIsimdekiCihazlar(ozet.getAd())) {
                if (c.musaitMi()) {
                    musaitler.add(c);
                }
            }
            if (musaitler.isEmpty()) {
                uyar("Bu türdeki cihazların hepsi zaten arızalı olarak kayıtlı.");
                return;
            }
            JComboBox<Cihaz> secim = new JComboBox<>(musaitler.toArray(new Cihaz[0]));
            JTextArea aciklama = new JTextArea(4, 30);
            aciklama.setLineWrap(true);
            JPanel form = new JPanel(new BorderLayout(0, 8));
            form.add(secim, BorderLayout.NORTH);
            form.add(new JScrollPane(aciklama), BorderLayout.CENTER);
            form.add(new JLabel("Hangi cihazda, ne sorun var?"), BorderLayout.SOUTH);

            int sonuc = JOptionPane.showConfirmDialog(this, form, "Arıza Bildir - " + ozet.getAd(), JOptionPane.OK_CANCEL_OPTION);
            if (sonuc != JOptionPane.OK_OPTION) {
                return;
            }
            Cihaz c = (Cihaz) secim.getSelectedItem();
            new ArizaDAO().bildir(c.getId(), kullanici.getId(), aciklama.getText().trim());
            bilgiVer("Teşekkürler, " + c.getKod() + " arızalı olarak işaretlendi ve akademisyene bildirildi.");
            yenile();
        } catch (Exception e) {
            hataGoster(e);
        }
    }
}
