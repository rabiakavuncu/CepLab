package ceplab.arayuz;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import java.awt.*;
import java.io.File;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Bütün ekranların ortak renkleri, yazı tipleri ve sık kullanılan bileşenleri.
 * Her şey "static" olduğu için Tema.anaButon("Kaydet") gibi doğrudan çağrılır.
 */
public class Tema {

    // ---------- Renkler ----------
    public static final Color LACIVERT      = new Color(0x1E2236);
    public static final Color LACIVERT_ACIK = new Color(0x2C3252);
    public static final Color MOR           = new Color(0x5B47C8);
    public static final Color MOR_ACIK      = new Color(0xECE9FB);
    public static final Color ARKA_PLAN     = new Color(0xF4F5FA);
    public static final Color BEYAZ         = Color.WHITE;
    public static final Color YAZI          = new Color(0x1F2333);
    public static final Color GRI_YAZI      = new Color(0x6B7085);
    public static final Color CIZGI         = new Color(0xE2E4EE);
    public static final Color YESIL         = new Color(0x1E8E5A);
    public static final Color TURUNCU       = new Color(0xD9822B);
    public static final Color KIRMIZI       = new Color(0xC8402F);
    public static final Color MAVI          = new Color(0x3A6FD8);

    public static final String YAZI_TIPI = yaziTipiSec();

    private static final DateTimeFormatter TARIH = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    private static final DateTimeFormatter TARIH_SAAT = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");
    private static final DateTimeFormatter TARIH_GUN = DateTimeFormatter.ofPattern("dd.MM.yyyy  EEEE", new Locale("tr"));

    /** Aynı resmi tekrar tekrar diskten okumamak için hafızada tutuyoruz. */
    private static final Map<String, ImageIcon> RESIMLER = new HashMap<>();

    /** Windows'ta Segoe UI varsa onu, yoksa Java'nın varsayılan yazı tipini kullan. */
    private static String yaziTipiSec() {
        String[] yuklu = GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames();
        for (String ad : yuklu) {
            if (ad.equals("Segoe UI")) {
                return "Segoe UI";
            }
        }
        return "SansSerif";
    }

    /** Program açılırken bir kez çağrılır: Swing'in varsayılan görünümünü ayarlar. */
    public static void arayuzAyarla() {
        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception e) {
            // Varsayılan görünümle devam edilir.
        }
        Font normal = font(Font.PLAIN, 14);
        String[] anahtarlar = {"Label.font", "Button.font", "TextField.font", "PasswordField.font", "TextArea.font",
                "ComboBox.font", "Table.font", "TableHeader.font", "TabbedPane.font", "OptionPane.messageFont",
                "OptionPane.buttonFont", "CheckBox.font", "RadioButton.font", "Spinner.font", "List.font",
                "ToggleButton.font", "ToolTip.font"};
        for (String anahtar : anahtarlar) {
            UIManager.put(anahtar, normal);
        }
        UIManager.put("Panel.background", ARKA_PLAN);
        UIManager.put("OptionPane.background", BEYAZ);
        UIManager.put("TabbedPane.selected", BEYAZ);
        UIManager.put("TabbedPane.contentAreaColor", ARKA_PLAN);
        UIManager.put("Button.select", MOR_ACIK);
        // Onay pencerelerinin butonları Türkçe olsun.
        UIManager.put("OptionPane.yesButtonText", "Evet");
        UIManager.put("OptionPane.noButtonText", "Hayır");
        UIManager.put("OptionPane.okButtonText", "Tamam");
        UIManager.put("OptionPane.cancelButtonText", "İptal");
        UIManager.put("ComboBox.background", BEYAZ);
        UIManager.put("ComboBox.selectionBackground", MOR_ACIK);
        UIManager.put("ComboBox.selectionForeground", YAZI);
    }

    public static Font font(int stil, int boyut) {
        return new Font(YAZI_TIPI, stil, boyut);
    }

    // ---------- Yazılar ----------
    public static JLabel baslik(String yazi) {
        JLabel l = new JLabel(yazi);
        l.setFont(font(Font.BOLD, 26));
        l.setForeground(YAZI);
        return l;
    }

    public static JLabel altBaslik(String yazi) {
        JLabel l = new JLabel(yazi);
        l.setFont(font(Font.BOLD, 18));
        l.setForeground(YAZI);
        return l;
    }

    public static JLabel aciklama(String yazi) {
        JLabel l = new JLabel(yazi);
        l.setFont(font(Font.PLAIN, 14));
        l.setForeground(GRI_YAZI);
        return l;
    }

    // ---------- Butonlar ----------
    public static JButton anaButon(String yazi) {
        return new YuvarlakButon(yazi, MOR, BEYAZ);
    }

    public static JButton ikincilButon(String yazi) {
        return new YuvarlakButon(yazi, MOR_ACIK, MOR);
    }

    public static JButton tehlikeButon(String yazi) {
        return new YuvarlakButon(yazi, new Color(0xFBE9E6), KIRMIZI);
    }

    // ---------- Form elemanları ----------
    public static JTextField metinKutusu() {
        JTextField t = new JTextField(18);
        kutuStili(t);
        return t;
    }

    public static JPasswordField sifreKutusu() {
        JPasswordField t = new JPasswordField(18);
        kutuStili(t);
        return t;
    }

    public static void kutuStili(JComponent kutu) {
        kutu.setFont(font(Font.PLAIN, 15));
        kutu.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(0xCDD0DE), 1, true),
                new EmptyBorder(8, 10, 8, 10)));
    }

    // ---------- Kart (beyaz kutu) ----------
    public static JPanel kart() {
        JPanel p = new JPanel();
        p.setBackground(BEYAZ);
        p.setBorder(BorderFactory.createCompoundBorder(new LineBorder(CIZGI, 1, true), new EmptyBorder(14, 16, 14, 16)));
        return p;
    }

    /** Ana paneldeki "Müsait: 38" gibi sayı kutucuğu. */
    public static JPanel sayiKarti(String baslik, int sayi, Color renk) {
        JPanel p = kart();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        JLabel deger = new JLabel(String.valueOf(sayi));
        deger.setFont(font(Font.BOLD, 30));
        deger.setForeground(renk);
        JLabel yazi = aciklama(baslik);
        p.add(deger);
        p.add(yazi);
        return p;
    }

    // ---------- Tablo ----------
    /** Hücreleri düzenlenemeyen (sadece okunur) bir tablo modeli. */
    public static DefaultTableModel tabloModeli(String... sutunlar) {
        return new DefaultTableModel(sutunlar, 0) {
            @Override
            public boolean isCellEditable(int satir, int sutun) {
                return false;
            }
        };
    }

    public static JTable tablo(DefaultTableModel model) {
        JTable t = new JTable(model);
        t.setRowHeight(34);
        t.setFont(font(Font.PLAIN, 14));
        t.setShowVerticalLines(false);
        t.setGridColor(CIZGI);
        t.setSelectionBackground(MOR_ACIK);
        t.setSelectionForeground(YAZI);
        t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        t.setIntercellSpacing(new Dimension(0, 1));
        t.setFillsViewportHeight(true);
        t.setBackground(BEYAZ);
        JTableHeader baslik = t.getTableHeader();
        baslik.setFont(font(Font.BOLD, 13));
        baslik.setBackground(new Color(0xF0F1F7));
        baslik.setForeground(GRI_YAZI);
        baslik.setPreferredSize(new Dimension(0, 36));
        baslik.setReorderingAllowed(false);
        return t;
    }

    /** Sütunların göreli genişliklerini ayarlar (tablo genişledikçe bu oranlarla paylaşılır). */
    public static void sutunGenislikleri(JTable tablo, int... genislikler) {
        for (int i = 0; i < genislikler.length; i++) {
            tablo.getColumnModel().getColumn(i).setPreferredWidth(genislikler[i]);
        }
    }

    public static JScrollPane kaydirma(Component icerik) {
        JScrollPane s = new JScrollPane(icerik);
        s.setBorder(new LineBorder(CIZGI, 1));
        s.getViewport().setBackground(BEYAZ);
        s.getVerticalScrollBar().setUnitIncrement(16);
        return s;
    }

    /** Durum yazısına göre renk: müsait yeşil, bekleyen turuncu, arızalı kırmızı... */
    public static Color durumRengi(String durumYazisi) {
        if (durumYazisi == null) {
            return YAZI;
        }
        if (durumYazisi.startsWith("Müsait") || durumYazisi.startsWith("Onaylandı") || durumYazisi.startsWith("Aktif")
                || durumYazisi.startsWith("Çözüldü") || durumYazisi.startsWith("İade Edildi")) {
            return YESIL;
        }
        if (durumYazisi.startsWith("Onay Bekliyor") || durumYazisi.startsWith("Talep")) {
            return TURUNCU;
        }
        if (durumYazisi.startsWith("Arızalı") || durumYazisi.startsWith("Gecikti") || durumYazisi.startsWith("Açık")
                || durumYazisi.startsWith("Reddedildi") || durumYazisi.startsWith("Pasif")) {
            return KIRMIZI;
        }
        if (durumYazisi.startsWith("Başarılı")) {
            return YESIL;
        }
        if (durumYazisi.startsWith("Hata")) {
            return KIRMIZI;
        }
        if (durumYazisi.startsWith("Bakımda")) {
            return TURUNCU;
        }
        if (durumYazisi.startsWith("Ödünçte") || durumYazisi.startsWith("Öğrencide") || durumYazisi.startsWith("Kullanımda")) {
            return MAVI;
        }
        return GRI_YAZI;
    }

    // ---------- Resimler ----------
    /**
     * Cihaz fotoğrafını istenen boyutta gösterecek ikonu verir. Dosya yoksa null döner.
     * Resim, gösterilecek boyutun 2 katı çözünürlükte saklanır; böylece Windows'ta
     * ekran ölçeği %125 / %150 olan bilgisayarlarda fotoğraf bulanık görünmez.
     */
    public static ImageIcon resim(String yol, int genislik, int yukseklik) {
        if (yol == null || yol.isEmpty() || !new File(yol).exists()) {
            return null;
        }
        String anahtar = yol + "@" + genislik + "x" + yukseklik;
        if (!RESIMLER.containsKey(anahtar)) {
            Image orijinal = new ImageIcon(yol).getImage();
            Image buyuk = orijinal.getScaledInstance(genislik * 2, yukseklik * 2, Image.SCALE_SMOOTH);
            RESIMLER.put(anahtar, new KeskinResim(buyuk, genislik, yukseklik));
        }
        return RESIMLER.get(anahtar);
    }

    /** Büyük resmi tutup ekrana küçük boyutta, yumuşatarak çizen ikon. */
    private static class KeskinResim extends ImageIcon {
        private final int genislik;
        private final int yukseklik;

        KeskinResim(Image resim, int genislik, int yukseklik) {
            super(resim);
            this.genislik = genislik;
            this.yukseklik = yukseklik;
        }

        @Override
        public int getIconWidth() {
            return genislik;
        }

        @Override
        public int getIconHeight() {
            return yukseklik;
        }

        @Override
        public synchronized void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g2.drawImage(getImage(), x, y, genislik, yukseklik, c);
            g2.dispose();
        }
    }

    /** Fotoğraf değişince eski küçültülmüş kopyaları unut. */
    public static void resimleriUnut() {
        RESIMLER.clear();
    }

    // ---------- Tarih biçimleri ----------
    public static String tarih(LocalDate t) {
        return t == null ? "" : t.format(TARIH);
    }

    public static String tarihSaat(LocalDateTime t) {
        return t == null ? "" : t.format(TARIH_SAAT);
    }

    public static String tarihVeGun(LocalDate t) {
        return t.format(TARIH_GUN);
    }
}
