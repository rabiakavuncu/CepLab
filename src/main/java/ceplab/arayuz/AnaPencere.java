package ceplab.arayuz;

import ceplab.model.IslemHatasi;
import ceplab.model.Kullanici;
import ceplab.uzaktanlab.arayuz.UzaktanIstasyonlarPaneli;
import ceplab.uzaktanlab.arayuz.UzaktanLabPaneli;
import ceplab.veritabani.KullaniciDAO;
import ceplab.veritabani.OduncDAO;
import ceplab.veritabani.RezervasyonDAO;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Girişten sonra açılan ana pencere.
 * Solda menü, sağda içerik vardır. İçerik alanı CardLayout ile yönetilir:
 * menüden bir başlığa basınca ilgili panel öne getirilir ve yenile() çağrılır.
 * Akademisyen ve öğrenci farklı menüler görür.
 */
public class AnaPencere extends JFrame {

    private final Kullanici kullanici;
    private final CardLayout kartDuzeni = new CardLayout();
    private final JPanel icerik = new JPanel(kartDuzeni);
    private final JPanel menu = new JPanel();

    private final List<JButton> menuButonlari = new ArrayList<>();
    private final List<TemelPanel> paneller = new ArrayList<>();
    private final List<String> menuYazilari = new ArrayList<>();

    public AnaPencere(Kullanici kullanici) {
        this.kullanici = kullanici;
        setTitle("CepLab - " + kullanici.getAdSoyad() + " (" + kullanici.getRolAdi() + ")");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1320, 820);
        setMinimumSize(new Dimension(1180, 700));
        setLocationRelativeTo(null);

        setLayout(new BorderLayout());
        add(menuOlustur(), BorderLayout.WEST);
        add(icerik, BorderLayout.CENTER);

        // Role göre ekranlar (polimorfizm: kullanici.akademisyenMi() alt sınıfa göre cevap verir).
        if (kullanici.akademisyenMi()) {
            sayfaEkle("Ana Panel", new AnaPanel(kullanici));
            sayfaEkle("Ödünç Talepleri", new OdunclerPaneli(kullanici, this));
            sayfaEkle("Lab Rezervasyonları", new RezervasyonlarPaneli(kullanici, this));
            sayfaEkle("Cihazlar", new CihazlarPaneli(kullanici));
            sayfaEkle("Öğrenciler", new OgrencilerPaneli(kullanici));
            sayfaEkle("Arızalar", new ArizalarPaneli(kullanici));
            sayfaEkle("Uzaktan Laboratuvar", new UzaktanIstasyonlarPaneli(kullanici));
        } else {
            sayfaEkle("Cihaz Kataloğu", new KatalogPaneli(kullanici));
            sayfaEkle("Ödünçlerim", new OduncumPaneli(kullanici));
            sayfaEkle("Rezervasyonlarım", new RezervasyonumPaneli(kullanici));
            sayfaEkle("Uzaktan Laboratuvar", new UzaktanLabPaneli(kullanici));
        }

        menuAltKismi();
        sayfaGoster(0);
    }

    private JPanel menuOlustur() {
        menu.setLayout(new BoxLayout(menu, BoxLayout.Y_AXIS));
        menu.setBackground(Tema.LACIVERT);
        menu.setBorder(new EmptyBorder(26, 16, 20, 16));
        menu.setPreferredSize(new Dimension(240, 0));

        JLabel logo = new JLabel("<html><span style='color:#FFFFFF'>Cep</span><span style='color:#B9AEFF'>Lab</span></html>");
        logo.setFont(Tema.font(Font.BOLD, 26));
        JLabel ad = new JLabel(kullanici.getAdSoyad());
        ad.setFont(Tema.font(Font.BOLD, 13));
        ad.setForeground(Color.WHITE);
        JLabel rol = new JLabel(kullanici.getRolAdi());
        rol.setFont(Tema.font(Font.PLAIN, 12));
        rol.setForeground(new Color(0xA9AECB));

        for (JComponent c : new JComponent[]{logo, ad, rol}) {
            c.setAlignmentX(Component.LEFT_ALIGNMENT);
            c.setBorder(new EmptyBorder(0, 8, 0, 0));
        }
        menu.add(logo);
        menu.add(Box.createVerticalStrut(14));
        menu.add(ad);
        menu.add(rol);
        menu.add(Box.createVerticalStrut(26));
        return menu;
    }

    private void sayfaEkle(String baslik, TemelPanel panel) {
        int sira = paneller.size();
        paneller.add(panel);
        menuYazilari.add(baslik);
        icerik.add(panel, String.valueOf(sira));

        JButton buton = menuButonu(baslik);
        buton.addActionListener(e -> sayfaGoster(sira));
        menuButonlari.add(buton);
        menu.add(buton);
        menu.add(Box.createVerticalStrut(4));
    }

    private JButton menuButonu(String yazi) {
        JButton b = new JButton(yazi);
        b.setAlignmentX(Component.LEFT_ALIGNMENT);
        b.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        b.setHorizontalAlignment(SwingConstants.LEFT);
        b.setFont(Tema.font(Font.PLAIN, 15));
        b.setForeground(new Color(0xDADDF0));
        b.setBackground(Tema.LACIVERT);
        b.setBorder(new EmptyBorder(10, 14, 10, 14));
        b.setFocusPainted(false);
        b.setContentAreaFilled(false);
        b.setOpaque(true);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    /** Menünün en altı: şifre değiştir ve çıkış. */
    private void menuAltKismi() {
        menu.add(Box.createVerticalGlue());
        JButton sifre = menuButonu("Şifremi Değiştir");
        JButton cikis = menuButonu("Çıkış Yap");
        sifre.addActionListener(e -> sifreDegistir());
        cikis.addActionListener(e -> {
            dispose();
            new GirisEkrani().setVisible(true);
        });
        menu.add(sifre);
        menu.add(cikis);
    }

    /** İstenen paneli öne getirir, menüde işaretler ve verilerini yeniler. */
    public void sayfaGoster(int sira) {
        for (int i = 0; i < menuButonlari.size(); i++) {
            JButton b = menuButonlari.get(i);
            b.setBackground(i == sira ? Tema.MOR : Tema.LACIVERT);
            b.setForeground(i == sira ? Color.WHITE : new Color(0xDADDF0));
            b.setFont(Tema.font(i == sira ? Font.BOLD : Font.PLAIN, 15));
        }
        kartDuzeni.show(icerik, String.valueOf(sira));
        paneller.get(sira).yenile();
        bekleyenSayilariniGuncelle();
    }

    /** Akademisyen menüsünde bekleyen talep sayısını başlığın yanına yazar: "Ödünç Talepleri (2)". */
    public void bekleyenSayilariniGuncelle() {
        if (!kullanici.akademisyenMi()) {
            return;
        }
        try {
            int odunc = new OduncDAO().bekleyenTalepSayisi();
            int rezervasyon = new RezervasyonDAO().bekleyenSayisi();
            menuButonlari.get(1).setText(menuYazilari.get(1) + (odunc > 0 ? "  (" + odunc + ")" : ""));
            menuButonlari.get(2).setText(menuYazilari.get(2) + (rezervasyon > 0 ? "  (" + rezervasyon + ")" : ""));
        } catch (SQLException e) {
            // Sayaç güncellenemezse menü eski haliyle kalır.
        }
    }

    private void sifreDegistir() {
        JPasswordField eski = new JPasswordField();
        JPasswordField yeni = new JPasswordField();
        JPasswordField tekrar = new JPasswordField();
        JPanel form = new JPanel(new GridLayout(0, 1, 0, 6));
        form.add(new JLabel("Mevcut şifre"));
        form.add(eski);
        form.add(new JLabel("Yeni şifre (en az 6 karakter)"));
        form.add(yeni);
        form.add(new JLabel("Yeni şifre (tekrar)"));
        form.add(tekrar);

        int secim = JOptionPane.showConfirmDialog(this, form, "Şifremi Değiştir", JOptionPane.OK_CANCEL_OPTION);
        if (secim != JOptionPane.OK_OPTION) {
            return;
        }
        String yeniSifre = new String(yeni.getPassword());
        if (!yeniSifre.equals(new String(tekrar.getPassword()))) {
            JOptionPane.showMessageDialog(this, "Yeni şifreler birbirini tutmuyor.", "Uyarı", JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            new KullaniciDAO().sifreDegistir(kullanici.getId(), new String(eski.getPassword()), yeniSifre);
            JOptionPane.showMessageDialog(this, "Şifren değiştirildi.");
        } catch (IslemHatasi e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Uyarı", JOptionPane.WARNING_MESSAGE);
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Veritabanı hatası:\n" + e.getMessage(), "Hata", JOptionPane.ERROR_MESSAGE);
        }
    }
}
