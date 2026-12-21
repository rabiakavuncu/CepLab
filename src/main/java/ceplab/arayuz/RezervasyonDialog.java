package ceplab.arayuz;

import ceplab.model.Cihaz;
import ceplab.model.IslemHatasi;
import ceplab.model.Kullanici;
import ceplab.model.Rezervasyon;
import ceplab.veritabani.RezervasyonDAO;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

/**
 * Demirbaş cihaz için saat ayırma penceresi.
 * Cihaz ve gün seçildikçe o günün dolu saatleri veritabanından okunur, saat listesinde "(dolu)" yazar.
 */
public class RezervasyonDialog extends JDialog {

    private final Kullanici kullanici;
    private final RezervasyonDAO rezervasyonDAO = new RezervasyonDAO();

    private final JComboBox<Cihaz> cihazSecimi;
    private final JComboBox<String> gunSecimi = new JComboBox<>();
    private final JComboBox<String> saatSecimi = new JComboBox<>();
    private final JTextField amac = Tema.metinKutusu();
    private final LocalDate[] gunler = new LocalDate[RezervasyonDAO.EN_FAZLA_GUN + 1];
    private boolean kaydedildi = false;

    public RezervasyonDialog(Window sahip, Kullanici kullanici, String cihazAdi, List<Cihaz> cihazlar) {
        super(sahip, "Saat Ayır - " + cihazAdi, ModalityType.APPLICATION_MODAL);
        this.kullanici = kullanici;

        // Arızalı cihazlar listeye konmaz.
        cihazSecimi = new JComboBox<>();
        for (Cihaz c : cihazlar) {
            if (c.musaitMi()) {
                cihazSecimi.addItem(c);
            }
        }

        // Bugünden itibaren 14 gün.
        for (int i = 0; i < gunler.length; i++) {
            gunler[i] = LocalDate.now().plusDays(i);
            gunSecimi.addItem(Tema.tarihVeGun(gunler[i]));
        }

        JPanel ana = new JPanel(new BorderLayout(0, 16));
        ana.setBackground(Tema.BEYAZ);
        ana.setBorder(new EmptyBorder(22, 24, 20, 24));

        JPanel form = new JPanel(new GridLayout(0, 2, 10, 10));
        form.setOpaque(false);
        form.add(new JLabel("Cihaz / masa"));
        form.add(cihazSecimi);
        form.add(new JLabel("Gün"));
        form.add(gunSecimi);
        form.add(new JLabel("Saat (ders bloğu)"));
        form.add(saatSecimi);
        form.add(new JLabel("Kullanım amacı *"));
        form.add(amac);
        ana.add(Tema.aciklama("Demirbaşlar laboratuvardan çıkmaz; seçtiğin saatte ilgili masada kullanırsın."), BorderLayout.NORTH);
        ana.add(form, BorderLayout.CENTER);

        JButton kaydet = Tema.anaButon("Talep Gönder");
        JButton vazgec = Tema.ikincilButon("Vazgeç");
        kaydet.addActionListener(e -> kaydet());
        vazgec.addActionListener(e -> dispose());
        JPanel alt = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        alt.setOpaque(false);
        alt.add(vazgec);
        alt.add(kaydet);
        ana.add(alt, BorderLayout.SOUTH);

        // Cihaz ya da gün değişince saat listesi yeniden hazırlanır.
        cihazSecimi.addActionListener(e -> saatleriDoldur());
        gunSecimi.addActionListener(e -> saatleriDoldur());
        saatleriDoldur();

        setContentPane(ana);
        pack();
        setLocationRelativeTo(sahip);
    }

    private void saatleriDoldur() {
        saatSecimi.removeAllItems();
        Cihaz cihaz = (Cihaz) cihazSecimi.getSelectedItem();
        if (cihaz == null) {
            return;
        }
        try {
            List<String> dolu = rezervasyonDAO.doluSaatler(cihaz.getId(), gunler[gunSecimi.getSelectedIndex()]);
            for (String saat : Rezervasyon.SAAT_ARALIKLARI) {
                saatSecimi.addItem(dolu.contains(saat) ? saat + "  (dolu)" : saat);
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Veritabanı hatası:\n" + e.getMessage());
        }
    }

    private void kaydet() {
        Cihaz cihaz = (Cihaz) cihazSecimi.getSelectedItem();
        if (cihaz == null) {
            JOptionPane.showMessageDialog(this, "Bu türde şu an kullanılabilir cihaz yok.");
            return;
        }
        String saat = (String) saatSecimi.getSelectedItem();
        if (saat.endsWith("(dolu)")) {
            JOptionPane.showMessageDialog(this, "Bu saat dolu, başka bir saat seç.", "Uyarı", JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            rezervasyonDAO.olustur(kullanici.getId(), cihaz.getId(), gunler[gunSecimi.getSelectedIndex()],
                    saat, amac.getText().trim());
            kaydedildi = true;
            dispose();
        } catch (IslemHatasi e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Uyarı", JOptionPane.WARNING_MESSAGE);
            saatleriDoldur();
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Veritabanı hatası:\n" + e.getMessage(), "Hata", JOptionPane.ERROR_MESSAGE);
        }
    }

    public boolean kaydedildiMi() {
        return kaydedildi;
    }
}
