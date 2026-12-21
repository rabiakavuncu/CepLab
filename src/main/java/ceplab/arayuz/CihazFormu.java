package ceplab.arayuz;

import ceplab.model.Cihaz;
import ceplab.model.IslemHatasi;
import ceplab.veritabani.CihazDAO;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.sql.SQLException;

/** Yeni cihaz ekleme / mevcut cihazı düzenleme penceresi. cihaz == null ise yeni kayıttır. */
public class CihazFormu extends JDialog {

    private final Cihaz cihaz;
    private final CihazDAO cihazDAO = new CihazDAO();

    private final JTextField kod = Tema.metinKutusu();
    private final JTextField ad = Tema.metinKutusu();
    private final JComboBox<String> kategori = new JComboBox<>();
    private final JComboBox<String> tur = new JComboBox<>(new String[]{"Taşınabilir", "Demirbaş"});
    private final JTextField konum = Tema.metinKutusu();
    private final JTextField aciklama = Tema.metinKutusu();
    private final JLabel onizleme = new JLabel("Fotoğraf yok", SwingConstants.CENTER);
    private String fotografYolu = "";
    private boolean kaydedildi = false;

    public CihazFormu(Window sahip, Cihaz cihaz) {
        super(sahip, cihaz == null ? "Yeni Cihaz" : "Cihazı Düzenle - " + cihaz.getKod(), ModalityType.APPLICATION_MODAL);
        this.cihaz = cihaz;

        JPanel ana = new JPanel(new BorderLayout(20, 16));
        ana.setBackground(Tema.BEYAZ);
        ana.setBorder(new EmptyBorder(22, 24, 20, 24));

        // Kategori kutusu düzenlenebilir: listeden seçilebilir ya da yeni kategori yazılabilir.
        kategori.setEditable(true);
        try {
            for (String k : cihazDAO.kategoriler()) {
                kategori.addItem(k);
            }
        } catch (SQLException e) {
            // Liste gelmezse kullanıcı elle yazar.
        }

        JPanel form = new JPanel(new GridLayout(0, 2, 10, 10));
        form.setOpaque(false);
        form.add(new JLabel("Cihaz kodu *"));
        form.add(kod);
        form.add(new JLabel("Cihaz adı *"));
        form.add(ad);
        form.add(new JLabel("Kategori *"));
        form.add(kategori);
        form.add(new JLabel("Tür"));
        form.add(tur);
        form.add(new JLabel("Konum (dolap / masa)"));
        form.add(konum);
        form.add(new JLabel("Açıklama"));
        form.add(aciklama);
        ana.add(form, BorderLayout.CENTER);

        // Sağ taraf: fotoğraf önizleme
        JPanel foto = new JPanel(new BorderLayout(0, 8));
        foto.setOpaque(false);
        onizleme.setPreferredSize(new Dimension(240, 160));
        onizleme.setBorder(new LineBorder(Tema.CIZGI));
        onizleme.setForeground(Tema.GRI_YAZI);
        JButton fotoSec = Tema.ikincilButon("Fotoğraf Seç");
        fotoSec.addActionListener(e -> fotografSec());
        foto.add(onizleme, BorderLayout.CENTER);
        foto.add(fotoSec, BorderLayout.SOUTH);
        ana.add(foto, BorderLayout.EAST);

        JButton kaydet = Tema.anaButon("Kaydet");
        JButton vazgec = Tema.ikincilButon("Vazgeç");
        kaydet.addActionListener(e -> kaydet());
        vazgec.addActionListener(e -> dispose());
        JPanel alt = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        alt.setOpaque(false);
        alt.add(vazgec);
        alt.add(kaydet);
        ana.add(alt, BorderLayout.SOUTH);

        if (cihaz != null) {
            alanlariDoldur();
        }
        setContentPane(ana);
        pack();
        setLocationRelativeTo(sahip);
    }

    private void alanlariDoldur() {
        kod.setText(cihaz.getKod());
        ad.setText(cihaz.getAd());
        kategori.setSelectedItem(cihaz.getKategori());
        tur.setSelectedIndex(cihaz.disariCikabilirMi() ? 0 : 1);
        konum.setText(cihaz.getKonum());
        aciklama.setText(cihaz.getAciklama());
        fotografYolu = cihaz.getFotograf() == null ? "" : cihaz.getFotograf();
        onizlemeGuncelle();
    }

    private void onizlemeGuncelle() {
        ImageIcon ikon = Tema.resim(fotografYolu, 240, 160);
        onizleme.setIcon(ikon);
        onizleme.setText(ikon == null ? "Fotoğraf yok" : "");
    }

    /** Seçilen fotoğrafı proje içindeki resimler/ klasörüne kopyalar; veritabanına sadece yolu yazılır. */
    private void fotografSec() {
        JFileChooser secici = new JFileChooser();
        secici.setFileFilter(new FileNameExtensionFilter("Resim dosyaları (jpg, png)", "jpg", "jpeg", "png"));
        if (secici.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File kaynak = secici.getSelectedFile();
        try {
            Files.createDirectories(Path.of("resimler"));
            Path hedef = Path.of("resimler", kaynak.getName());
            Files.copy(kaynak.toPath(), hedef, StandardCopyOption.REPLACE_EXISTING);
            fotografYolu = "resimler/" + kaynak.getName();
            Tema.resimleriUnut();
            onizlemeGuncelle();
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Fotoğraf kopyalanamadı: " + e.getMessage());
        }
    }

    private void kaydet() {
        String kodYazi = kod.getText().trim().toUpperCase();
        String adYazi = ad.getText().trim();
        Object kategoriSecim = kategori.getSelectedItem();
        String kategoriYazi = kategoriSecim == null ? "" : kategoriSecim.toString().trim();
        if (kodYazi.isEmpty() || adYazi.isEmpty() || kategoriYazi.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Kod, ad ve kategori boş bırakılamaz.", "Uyarı", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String turKodu = tur.getSelectedIndex() == 0 ? "TASINABILIR" : "DEMIRBAS";

        try {
            if (cihaz == null) {
                cihazDAO.ekle(kodYazi, adYazi, kategoriYazi, turKodu, konum.getText().trim(),
                        aciklama.getText().trim(), fotografYolu);
            } else {
                cihazDAO.guncelle(cihaz.getId(), kodYazi, adYazi, kategoriYazi, turKodu, konum.getText().trim(),
                        aciklama.getText().trim(), fotografYolu);
            }
            kaydedildi = true;
            dispose();
        } catch (IslemHatasi e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Uyarı", JOptionPane.WARNING_MESSAGE);
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Veritabanı hatası:\n" + e.getMessage(), "Hata", JOptionPane.ERROR_MESSAGE);
        }
    }

    public boolean kaydedildiMi() {
        return kaydedildi;
    }
}
