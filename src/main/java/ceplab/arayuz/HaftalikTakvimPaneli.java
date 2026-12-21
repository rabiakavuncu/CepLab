package ceplab.arayuz;

import ceplab.model.Cihaz;
import ceplab.model.IslemHatasi;
import ceplab.model.Kullanici;
import ceplab.model.Rezervasyon;
import ceplab.veritabani.CihazDAO;
import ceplab.veritabani.RezervasyonDAO;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.sql.SQLException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Demirbaş rezervasyonlarının haftalık takvim görünümü.
 * Satırlar ders saati blokları, sütunlar haftanın 7 günüdür.
 * Hem akademisyen (Lab Rezervasyonları) hem öğrenci (Rezervasyonlarım) ekranında kullanılır:
 *  - Akademisyen her hücrede öğrencilerin adını görür.
 *  - Öğrenci başkalarının adını görmez, sadece "Dolu" yazar; kendi rezervasyonu yeşil görünür.
 *  - Öğrenci bir cihaz seçip boş bir hücreye çift tıklarsa o saat için rezervasyon talebi oluşturur.
 */
public class HaftalikTakvimPaneli extends JPanel implements Yenilenebilir {

    private static final String TUM_CIHAZLAR = "Tüm demirbaşlar";
    private static final DateTimeFormatter GUN_BASLIGI = DateTimeFormatter.ofPattern("EEE dd.MM", new Locale("tr"));

    // Hücre renkleri
    private static final Color BOS = Color.WHITE;
    private static final Color GECMIS = new Color(0xF3F4F8);
    private static final Color ONAYLI = new Color(0xECE9FB);
    private static final Color BEKLEYEN = new Color(0xFDF1E3);
    private static final Color SIZIN = new Color(0xE3F4EB);

    /** Tablonun bir hücresinde gösterilen bilgi: yazı + arka plan rengi + o hücredeki rezervasyonlar. */
    private static class Hucre {
        final String yazi;
        final Color renk;
        final List<Rezervasyon> rezervasyonlar;

        Hucre(String yazi, Color renk, List<Rezervasyon> rezervasyonlar) {
            this.yazi = yazi;
            this.renk = renk;
            this.rezervasyonlar = rezervasyonlar;
        }

        @Override
        public String toString() {
            return yazi;
        }
    }

    private final Kullanici kullanici;
    private final RezervasyonDAO rezervasyonDAO = new RezervasyonDAO();
    private final CihazDAO cihazDAO = new CihazDAO();

    private LocalDate pazartesi = LocalDate.now().with(DayOfWeek.MONDAY);
    private final JComboBox<Object> cihazSecimi = new JComboBox<>();
    private final JLabel haftaYazisi = new JLabel();
    private final DefaultTableModel model = Tema.tabloModeli("Saat", "", "", "", "", "", "", "");
    private final JTable tablo = Tema.tablo(model);
    private boolean listeDolduruluyor = false;

    public HaftalikTakvimPaneli(Kullanici kullanici) {
        this.kullanici = kullanici;
        setLayout(new BorderLayout(0, 12));
        setBackground(Tema.ARKA_PLAN);
        setBorder(new EmptyBorder(12, 0, 0, 0));

        // Üst çubuk: cihaz seçimi ve hafta değiştirme butonları
        JPanel ust = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        ust.setOpaque(false);
        JButton onceki = Tema.ikincilButon("◀ Önceki");
        JButton buHafta = Tema.ikincilButon("Bu Hafta");
        JButton sonraki = Tema.ikincilButon("Sonraki ▶");
        haftaYazisi.setFont(Tema.font(Font.BOLD, 15));
        haftaYazisi.setForeground(Tema.YAZI);
        cihazSecimi.setPreferredSize(new Dimension(300, 36));
        ust.add(new JLabel("Cihaz:"));
        ust.add(cihazSecimi);
        ust.add(Box.createHorizontalStrut(12));
        ust.add(onceki);
        ust.add(buHafta);
        ust.add(sonraki);
        ust.add(Box.createHorizontalStrut(12));
        ust.add(haftaYazisi);
        add(ust, BorderLayout.NORTH);

        onceki.addActionListener(e -> haftaDegistir(-1));
        sonraki.addActionListener(e -> haftaDegistir(1));
        buHafta.addActionListener(e -> {
            pazartesi = LocalDate.now().with(DayOfWeek.MONDAY);
            tabloyuDoldur();
        });
        cihazSecimi.addActionListener(e -> {
            if (!listeDolduruluyor) {
                tabloyuDoldur();
            }
        });

        // Tablo: hücreler 3 satır yazı alacak kadar yüksek
        tablo.setRowHeight(110);
        tablo.setCellSelectionEnabled(true);
        tablo.getColumnModel().getColumn(0).setPreferredWidth(100);
        TakvimHucresiCizici cizici = new TakvimHucresiCizici();
        for (int i = 0; i < tablo.getColumnCount(); i++) {
            tablo.getColumnModel().getColumn(i).setCellRenderer(cizici);
        }
        tablo.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    hucreyeCiftTiklandi(tablo.rowAtPoint(e.getPoint()), tablo.columnAtPoint(e.getPoint()));
                }
            }
        });
        add(Tema.kaydirma(tablo), BorderLayout.CENTER);
        add(aciklamaSatiri(), BorderLayout.SOUTH);
    }

    /** Alttaki renk açıklaması. */
    private JPanel aciklamaSatiri() {
        JPanel alt = new JPanel(new FlowLayout(FlowLayout.LEFT, 14, 0));
        alt.setOpaque(false);
        alt.add(renkKutusu(ONAYLI, "Onaylı"));
        alt.add(renkKutusu(BEKLEYEN, "Onay bekliyor"));
        if (!kullanici.akademisyenMi()) {
            alt.add(renkKutusu(SIZIN, "Sizin rezervasyonunuz"));
        }
        alt.add(renkKutusu(GECMIS, "Geçmiş saat"));
        String ipucu = kullanici.akademisyenMi()
                ? "Ayrıntı için dolu bir hücreye çift tıklayın."
                : "Saat ayırmak için bir cihaz seçip boş bir hücreye çift tıklayın.";
        alt.add(Tema.aciklama(ipucu));
        return alt;
    }

    private JLabel renkKutusu(Color renk, String yazi) {
        JLabel l = new JLabel(yazi);
        l.setOpaque(true);
        l.setBackground(renk);
        l.setForeground(Tema.YAZI);
        l.setFont(Tema.font(Font.PLAIN, 12));
        l.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Tema.CIZGI), new EmptyBorder(3, 8, 3, 8)));
        return l;
    }

    private void haftaDegistir(int kacHafta) {
        pazartesi = pazartesi.plusWeeks(kacHafta);
        tabloyuDoldur();
    }

    /** Panel her açıldığında cihaz listesini ve tabloyu yeniler. */
    @Override
    public void yenile() {
        Object secili = cihazSecimi.getSelectedItem();
        listeDolduruluyor = true;
        cihazSecimi.removeAllItems();
        cihazSecimi.addItem(TUM_CIHAZLAR);
        try {
            for (Cihaz c : cihazDAO.cihazlariGetir("", "DEMIRBAS")) {
                cihazSecimi.addItem(c);
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Veritabanı hatası:\n" + e.getMessage());
        }
        // Daha önce seçili olan cihazı (varsa) tekrar seç
        for (int i = 0; i < cihazSecimi.getItemCount(); i++) {
            Object o = cihazSecimi.getItemAt(i);
            if (secili instanceof Cihaz && o instanceof Cihaz && ((Cihaz) o).getId() == ((Cihaz) secili).getId()) {
                cihazSecimi.setSelectedIndex(i);
            }
        }
        listeDolduruluyor = false;
        tabloyuDoldur();
    }

    /** Seçili cihaz; "Tüm demirbaşlar" seçiliyse null. */
    private Cihaz seciliCihaz() {
        Object o = cihazSecimi.getSelectedItem();
        return o instanceof Cihaz ? (Cihaz) o : null;
    }

    private LocalDate sutunTarihi(int sutun) {
        return pazartesi.plusDays(sutun - 1);   // 0. sütun "Saat", 1. sütun pazartesi
    }

    private boolean gecmisMi(LocalDate tarih, String saatAraligi) {
        LocalTime baslangic = LocalTime.parse(saatAraligi.substring(0, 5));
        return tarih.isBefore(LocalDate.now())
                || (tarih.equals(LocalDate.now()) && !LocalTime.now().isBefore(baslangic));
    }

    /** Haftanın rezervasyonlarını veritabanından okuyup 4 x 7 tabloyu doldurur. */
    private void tabloyuDoldur() {
        LocalDate pazar = pazartesi.plusDays(6);
        haftaYazisi.setText(Tema.tarih(pazartesi) + " – " + Tema.tarih(pazar));
        for (int gun = 1; gun <= 7; gun++) {
            String baslik = sutunTarihi(gun).format(GUN_BASLIGI);
            tablo.getColumnModel().getColumn(gun).setHeaderValue(baslik);
        }
        tablo.getTableHeader().repaint();

        Cihaz cihaz = seciliCihaz();
        List<Rezervasyon> hafta;
        try {
            hafta = rezervasyonDAO.haftaninRezervasyonlari(pazartesi, cihaz == null ? null : cihaz.getId());
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Veritabanı hatası:\n" + e.getMessage());
            return;
        }

        model.setRowCount(0);
        for (String saat : Rezervasyon.SAAT_ARALIKLARI) {
            Object[] satir = new Object[8];
            satir[0] = saat;
            for (int gun = 1; gun <= 7; gun++) {
                LocalDate tarih = sutunTarihi(gun);
                List<Rezervasyon> buHucre = new ArrayList<>();
                for (Rezervasyon r : hafta) {
                    if (r.getTarih().equals(tarih) && r.getSaatAraligi().equals(saat)) {
                        buHucre.add(r);
                    }
                }
                satir[gun] = hucreOlustur(buHucre, gecmisMi(tarih, saat), cihaz == null);
            }
            model.addRow(satir);
        }
    }

    /** Bir hücrede ne yazacağını ve hangi renkte olacağını belirler. */
    private Hucre hucreOlustur(List<Rezervasyon> liste, boolean gecmis, boolean tumCihazlar) {
        if (liste.isEmpty()) {
            return new Hucre("", gecmis ? GECMIS : BOS, liste);
        }

        // Renk: kendi rezervasyonu varsa yeşil, hepsi onay bekliyorsa turuncu, yoksa mor.
        boolean benimVar = false;
        boolean onayliVar = false;
        for (Rezervasyon r : liste) {
            if (!kullanici.akademisyenMi() && r.getOgrenciId() == kullanici.getId()) {
                benimVar = true;
            }
            if (r.getDurum().equals("ONAYLANDI")) {
                onayliVar = true;
            }
        }
        Color renk = benimVar ? SIZIN : (onayliVar ? ONAYLI : BEKLEYEN);

        StringBuilder yazi = new StringBuilder("<html>");
        if (tumCihazlar && liste.size() > 1) {
            // Bütün cihazlar görünümünde aynı saatte birden çok rezervasyon: sayı ve ilk iki cihaz kodu
            yazi.append("<b>").append(liste.size()).append(" rezervasyon</b><br>");
            for (int i = 0; i < liste.size() && i < 2; i++) {
                yazi.append(liste.get(i).getCihazKodu()).append(" ");
            }
            if (liste.size() > 2) {
                yazi.append("…");
            }
        } else {
            // Tek rezervasyon: kim kullanıyor, (tüm cihazlar görünümündeyse) hangi cihaz ve durumu
            Rezervasyon r = liste.get(0);
            if (kullanici.akademisyenMi()) {
                yazi.append("<b>").append(r.getOgrenciAdi()).append("</b><br>");
            } else if (r.getOgrenciId() == kullanici.getId()) {
                yazi.append("<b>Sizin</b><br>");
            } else {
                yazi.append("<b>Dolu</b><br>");
            }
            if (tumCihazlar) {
                yazi.append(r.getCihazKodu()).append(" · ");
            }
            yazi.append(r.getDurumYazisi());
        }
        yazi.append("</html>");
        return new Hucre(yazi.toString(), gecmis ? GECMIS : renk, liste);
    }

    private void hucreyeCiftTiklandi(int satir, int sutun) {
        if (satir < 0 || sutun < 1) {
            return;
        }
        Hucre hucre = (Hucre) model.getValueAt(satir, sutun);
        String saat = Rezervasyon.SAAT_ARALIKLARI[satir];
        LocalDate tarih = sutunTarihi(sutun);

        if (!hucre.rezervasyonlar.isEmpty()) {
            ayrintiGoster(hucre.rezervasyonlar, tarih, saat);
        } else if (!kullanici.akademisyenMi()) {
            saatAyir(tarih, saat);
        }
    }

    /** Dolu hücrenin ayrıntısı. Öğrenci başkalarının adını görmez. */
    private void ayrintiGoster(List<Rezervasyon> liste, LocalDate tarih, String saat) {
        StringBuilder mesaj = new StringBuilder(Tema.tarih(tarih) + "  " + saat + "\n\n");
        for (Rezervasyon r : liste) {
            String kim;
            if (kullanici.akademisyenMi()) {
                kim = r.getOgrenciAdi();
            } else {
                kim = r.getOgrenciId() == kullanici.getId() ? "Siz" : "Başka bir öğrenci";
            }
            mesaj.append(r.getCihazKodu()).append(" (").append(r.getKonum()).append(")  —  ")
                 .append(kim).append("  —  ").append(r.getDurumYazisi()).append("\n");
            if (kullanici.akademisyenMi() && r.getAmac() != null) {
                mesaj.append("     Amaç: ").append(r.getAmac()).append("\n");
            }
        }
        JOptionPane.showMessageDialog(this, mesaj.toString(), "Rezervasyon Ayrıntısı", JOptionPane.INFORMATION_MESSAGE);
    }

    /** Öğrenci boş hücreye çift tıkladığında: seçili cihaz için o saate rezervasyon talebi. */
    private void saatAyir(LocalDate tarih, String saat) {
        Cihaz cihaz = seciliCihaz();
        if (cihaz == null) {
            JOptionPane.showMessageDialog(this, "Saat ayırmak için önce yukarıdan bir cihaz seçin.");
            return;
        }
        if (!cihaz.musaitMi()) {
            JOptionPane.showMessageDialog(this, cihaz.getKod() + " şu an arızalı, rezerve edilemez.");
            return;
        }
        String amac = JOptionPane.showInputDialog(this,
                cihaz.getKod() + " (" + cihaz.getKonum() + ")\n" + Tema.tarih(tarih) + "  " + saat
                        + "\n\nKullanım amacı (ör. hangi deney / ders):",
                "Saat Ayır", JOptionPane.QUESTION_MESSAGE);
        if (amac == null) {
            return;   // vazgeçildi
        }
        try {
            rezervasyonDAO.olustur(kullanici.getId(), cihaz.getId(), tarih, saat, amac.trim());
            JOptionPane.showMessageDialog(this, "Rezervasyon talebin alındı. Akademisyen onaylayınca mor görünecek.");
            tabloyuDoldur();
        } catch (IslemHatasi e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Uyarı", JOptionPane.WARNING_MESSAGE);
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Veritabanı hatası:\n" + e.getMessage(), "Hata", JOptionPane.ERROR_MESSAGE);
        }
    }

    /** Hücreleri kendi rengiyle, saat sütununu kalın çizer. */
    private static class TakvimHucresiCizici extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable tablo, Object deger, boolean secili,
                                                       boolean odak, int satir, int sutun) {
            super.getTableCellRendererComponent(tablo, deger, false, false, satir, sutun);
            setVerticalAlignment(SwingConstants.TOP);
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 1, Tema.CIZGI), new EmptyBorder(8, 10, 8, 8)));
            setForeground(Tema.YAZI);
            if (sutun == 0) {
                setFont(Tema.font(Font.BOLD, 13));
                setBackground(new Color(0xF0F1F7));
            } else {
                setFont(Tema.font(Font.PLAIN, 13));
                setBackground(deger instanceof Hucre ? ((Hucre) deger).renk : Color.WHITE);
            }
            return this;
        }
    }
}
