package ceplab.arayuz;

import ceplab.model.Kullanici;
import ceplab.veritabani.KullaniciDAO;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import java.awt.*;
import java.sql.SQLException;

/**
 * Giriş ekranı. Solda laboratuvar fotoğrafı, sağda giriş formu.
 * Üstteki iki sekmeyle "Öğrenci" ya da "Akademisyen" girişi seçilir.
 */
public class GirisEkrani extends JFrame {

    private final JToggleButton ogrenciSekmesi = new JToggleButton("Öğrenci Girişi");
    private final JToggleButton akademisyenSekmesi = new JToggleButton("Akademisyen Girişi");
    private final JLabel kullaniciEtiketi = new JLabel();
    private final JTextField kullaniciAdi = Tema.metinKutusu();
    private final JPasswordField sifre = Tema.sifreKutusu();
    private final JLabel hataYazisi = new JLabel(" ");
    private final JLabel dipnot = Tema.aciklama("<html>Şifreni unuttuysan laboratuvar sorumlusu akademisyene başvur.</html>");

    private final KullaniciDAO kullaniciDAO = new KullaniciDAO();

    public GirisEkrani() {
        setTitle("CepLab - Giriş");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1040, 640);
        setMinimumSize(new Dimension(900, 580));
        setLocationRelativeTo(null);

        JPanel ana = new JPanel(new GridLayout(1, 2));
        ana.add(solTaraf());
        ana.add(sagTaraf());
        setContentPane(ana);

        sekmeSec(true);
    }

    /** Sol: fotoğraf + proje adı ve kısa tanıtım. */
    private JPanel solTaraf() {
        ResimPaneli sol = new ResimPaneli("resimler/giris-lab.jpg");
        sol.setLayout(new BorderLayout());
        sol.setBorder(new EmptyBorder(36, 40, 40, 40));

        JLabel logo = new JLabel("<html><span style='color:#FFFFFF'>Cep</span><span style='color:#B9AEFF'>Lab</span></html>");
        logo.setFont(Tema.font(Font.BOLD, 30));
        sol.add(logo, BorderLayout.NORTH);

        JPanel alt = new JPanel();
        alt.setLayout(new BoxLayout(alt, BoxLayout.Y_AXIS));
        alt.setOpaque(false);
        JLabel slogan = new JLabel("<html>Laboratuvar cihazlarını<br>cebinden yönet.</html>");
        slogan.setFont(Tema.font(Font.BOLD, 30));
        slogan.setForeground(Color.WHITE);
        JLabel aciklama = new JLabel("<html>Arduino'dan multimetreye taşınabilir cihazları ödünç al, "
                + "osiloskop ve güç kaynağı gibi demirbaşları ders saatine göre rezerve et.</html>");
        aciklama.setFont(Tema.font(Font.PLAIN, 15));
        aciklama.setForeground(new Color(0xD5D8E8));
        alt.add(slogan);
        alt.add(Box.createVerticalStrut(12));
        alt.add(aciklama);
        sol.add(alt, BorderLayout.SOUTH);
        return sol;
    }

    /** Sağ: rol sekmeleri ve form. */
    private JPanel sagTaraf() {
        JPanel sag = new JPanel(new GridBagLayout());
        sag.setBackground(Tema.BEYAZ);

        JPanel form = new JPanel();
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setOpaque(false);
        form.setPreferredSize(new Dimension(360, 440));

        JLabel hosgeldin = Tema.baslik("Hoş geldin");
        JLabel altYazi = Tema.aciklama("Devam etmek için hesabınla giriş yap.");

        // Sekmeler: ButtonGroup sayesinde aynı anda sadece biri seçili olur.
        ButtonGroup grup = new ButtonGroup();
        grup.add(ogrenciSekmesi);
        grup.add(akademisyenSekmesi);
        JPanel sekmeler = new JPanel(new GridLayout(1, 2));
        sekmeler.setOpaque(false);
        sekmeler.setMaximumSize(new Dimension(360, 44));
        for (JToggleButton sekme : new JToggleButton[]{ogrenciSekmesi, akademisyenSekmesi}) {
            sekme.setFocusPainted(false);
            sekme.setContentAreaFilled(false);
            sekme.setOpaque(false);
            sekme.setFont(Tema.font(Font.BOLD, 14));
            sekme.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            sekmeler.add(sekme);
        }
        ogrenciSekmesi.addActionListener(e -> sekmeSec(true));
        akademisyenSekmesi.addActionListener(e -> sekmeSec(false));

        kullaniciEtiketi.setFont(Tema.font(Font.BOLD, 13));
        kullaniciEtiketi.setForeground(Tema.YAZI);
        JLabel sifreEtiketi = new JLabel("Şifre");
        sifreEtiketi.setFont(Tema.font(Font.BOLD, 13));
        sifreEtiketi.setForeground(Tema.YAZI);

        hataYazisi.setForeground(Tema.KIRMIZI);
        hataYazisi.setFont(Tema.font(Font.PLAIN, 13));

        JButton giris = Tema.anaButon("Giriş Yap");
        giris.setMaximumSize(new Dimension(360, 46));
        giris.addActionListener(e -> girisYap());
        getRootPane().setDefaultButton(giris);   // Enter ile giriş

        dipnot.setFont(Tema.font(Font.PLAIN, 12));

        // Bileşenleri sırayla, aralarında boşluk bırakarak ekliyoruz.
        JComponent[] sirali = {hosgeldin, altYazi, null, sekmeler, null, kullaniciEtiketi, kullaniciAdi,
                null, sifreEtiketi, sifre, hataYazisi, giris, null, dipnot};
        int[] bosluklar = {4, 24, 0, 22, 6, 0, 14, 6, 0, 8, 6, 0, 18, 0};
        for (int i = 0; i < sirali.length; i++) {
            if (sirali[i] != null) {
                sirali[i].setAlignmentX(Component.LEFT_ALIGNMENT);
                if (sirali[i] instanceof JTextField) {
                    sirali[i].setMaximumSize(new Dimension(360, 44));
                }
                form.add(sirali[i]);
            }
            if (bosluklar[i] > 0) {
                form.add(Box.createVerticalStrut(bosluklar[i]));
            }
        }

        sag.add(form);
        return sag;
    }

    /** Seçilen sekmeyi mor alt çizgiyle gösterir, etiket yazısını değiştirir. */
    private void sekmeSec(boolean ogrenci) {
        ogrenciSekmesi.setSelected(ogrenci);
        akademisyenSekmesi.setSelected(!ogrenci);
        sekmeGorunumu(ogrenciSekmesi, ogrenci);
        sekmeGorunumu(akademisyenSekmesi, !ogrenci);
        kullaniciEtiketi.setText(ogrenci ? "Öğrenci Numarası" : "Kullanıcı Adı");
        dipnot.setText(ogrenci ? "<html>Şifreni unuttuysan laboratuvar sorumlusu akademisyene başvur.</html>" : " ");
        hataYazisi.setText(" ");
        kullaniciAdi.requestFocusInWindow();
    }

    private void sekmeGorunumu(JToggleButton sekme, boolean secili) {
        sekme.setForeground(secili ? Tema.MOR : Tema.GRI_YAZI);
        sekme.setBorder(new MatteBorder(0, 0, secili ? 3 : 1, 0, secili ? Tema.MOR : Tema.CIZGI));
    }

    private void girisYap() {
        String ad = kullaniciAdi.getText().trim();
        String sifreYazi = new String(sifre.getPassword());
        if (ad.isEmpty() || sifreYazi.isEmpty()) {
            hataYazisi.setText("Kullanıcı adı ve şifre boş bırakılamaz.");
            return;
        }

        String rol = ogrenciSekmesi.isSelected() ? "OGRENCI" : "AKADEMISYEN";
        try {
            Kullanici k = kullaniciDAO.girisYap(ad, sifreYazi, rol);
            if (k == null) {
                hataYazisi.setText("Bilgiler hatalı ya da yanlış giriş türünü seçtin.");
                sifre.setText("");
                return;
            }
            new AnaPencere(k).setVisible(true);
            dispose();
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Veritabanı hatası:\n" + e.getMessage(), "Hata", JOptionPane.ERROR_MESSAGE);
        }
    }
}
