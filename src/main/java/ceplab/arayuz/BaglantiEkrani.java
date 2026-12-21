package ceplab.arayuz;

import ceplab.veritabani.Veritabani;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.Properties;

/**
 * Program açılınca çıkan MySQL bağlantı penceresi.
 * Her bilgisayarda MySQL şifresi farklı olduğu için şifreyi koda yazmak yerine buradan soruyoruz.
 * "Hatırla" işaretlenirse bilgiler baglanti.properties dosyasına kaydedilir, bir dahaki açılışta dolu gelir.
 */
public class BaglantiEkrani extends JDialog {

    private static final String AYAR_DOSYASI = "baglanti.properties";

    private final JTextField sunucu = Tema.metinKutusu();
    private final JTextField port = Tema.metinKutusu();
    private final JTextField kullanici = Tema.metinKutusu();
    private final JPasswordField sifre = Tema.sifreKutusu();
    private final JCheckBox hatirla = new JCheckBox("Bu bilgisayarda hatırla");
    private boolean basarili = false;

    public BaglantiEkrani() {
        setTitle("CepLab - MySQL Bağlantısı");
        setModal(true);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        JPanel ana = new JPanel(new BorderLayout(0, 18));
        ana.setBackground(Tema.BEYAZ);
        ana.setBorder(new EmptyBorder(24, 28, 24, 28));

        JPanel ust = new JPanel(new GridLayout(2, 1, 0, 4));
        ust.setOpaque(false);
        ust.add(Tema.altBaslik("MySQL sunucusuna bağlan"));
        ust.add(Tema.aciklama("Workbench'te kullandığınız bilgileri girin."));
        ana.add(ust, BorderLayout.NORTH);

        JPanel form = new JPanel(new GridLayout(0, 2, 12, 10));
        form.setOpaque(false);
        form.add(new JLabel("Sunucu"));
        form.add(sunucu);
        form.add(new JLabel("Port"));
        form.add(port);
        form.add(new JLabel("Kullanıcı"));
        form.add(kullanici);
        form.add(new JLabel("Şifre"));
        form.add(sifre);
        hatirla.setOpaque(false);
        form.add(new JLabel());
        form.add(hatirla);
        ana.add(form, BorderLayout.CENTER);

        JButton baglan = Tema.anaButon("Bağlan");
        JButton kapat = Tema.ikincilButon("Kapat");
        JPanel alt = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        alt.setOpaque(false);
        alt.add(kapat);
        alt.add(baglan);
        ana.add(alt, BorderLayout.SOUTH);

        baglan.addActionListener(e -> baglan());
        kapat.addActionListener(e -> dispose());
        getRootPane().setDefaultButton(baglan);   // Enter tuşu = Bağlan

        ayarlariOku();
        setContentPane(ana);
        pack();
        setResizable(false);
        setLocationRelativeTo(null);
    }

    private void ayarlariOku() {
        Properties ayarlar = new Properties();
        try (FileReader okuyucu = new FileReader(AYAR_DOSYASI)) {
            ayarlar.load(okuyucu);
            hatirla.setSelected(true);
        } catch (IOException e) {
            // Dosya yoksa varsayılan değerlerle devam.
        }
        sunucu.setText(ayarlar.getProperty("sunucu", "localhost"));
        port.setText(ayarlar.getProperty("port", "3306"));
        kullanici.setText(ayarlar.getProperty("kullanici", "root"));
        sifre.setText(ayarlar.getProperty("sifre", ""));
    }

    private void ayarlariKaydet() {
        Properties ayarlar = new Properties();
        ayarlar.setProperty("sunucu", sunucu.getText().trim());
        ayarlar.setProperty("port", port.getText().trim());
        ayarlar.setProperty("kullanici", kullanici.getText().trim());
        ayarlar.setProperty("sifre", new String(sifre.getPassword()));
        try (FileWriter yazici = new FileWriter(AYAR_DOSYASI)) {
            ayarlar.store(yazici, "CepLab MySQL baglanti bilgileri");
        } catch (IOException e) {
            // Kaydedilemese de program çalışmaya devam eder.
        }
    }

    private void baglan() {
        int portNo;
        try {
            portNo = Integer.parseInt(port.getText().trim());
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "Port bir sayı olmalı (genelde 3306).");
            return;
        }

        Veritabani.ayarla(sunucu.getText().trim(), portNo, kullanici.getText().trim(), new String(sifre.getPassword()));
        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        try {
            // Bu bilgisayarda projenin eski bir sürümünden kalma "ceplab" veritabanı varsa sor.
            if (Veritabani.eskiSurumVeritabaniVarMi()) {
                int cevap = JOptionPane.showConfirmDialog(this,
                        "Bu bilgisayarda CepLab'ın ESKİ bir sürümünden kalma 'ceplab' veritabanı bulundu.\n"
                      + "Tabloları bu sürümle uyumlu değil, bu yüzden program kurulamıyor.\n\n"
                      + "Eski veritabanı silinip yeniden kurulsun mu?\n"
                      + "(Eski sürümdeki kayıtlar silinir. Bu sürümün örnek verileri yüklenir.)",
                        "Eski veritabanı bulundu", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
                if (cevap != JOptionPane.YES_OPTION) {
                    return;
                }
                Veritabani.veritabaniniSil();
            }
            Veritabani.kurulumYap();   // veritabanı/tablolar yoksa oluşturur
            if (hatirla.isSelected()) {
                ayarlariKaydet();
            } else {
                new java.io.File(AYAR_DOSYASI).delete();
            }
            basarili = true;
            dispose();
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this,
                    "MySQL'e bağlanılamadı.\n\n"
                  + "• MySQL servisinin çalıştığından emin olun.\n"
                  + "• Kullanıcı adı / şifre / port doğru mu?\n"
                  + "• Programı proje klasöründen başlatın (sql klasörü yanında olmalı).\n\n"
                  + "Ayrıntı: " + e.getMessage(),
                    "Bağlantı hatası", JOptionPane.ERROR_MESSAGE);
        } finally {
            setCursor(Cursor.getDefaultCursor());
        }
    }

    public boolean basariliMi() {
        return basarili;
    }
}
