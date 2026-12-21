package ceplab.arayuz;

import ceplab.model.Kullanici;
import ceplab.model.Odunc;
import ceplab.veritabani.OduncDAO;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/** Akademisyen: öğrencilerin ödünç taleplerini onaylar / reddeder, cihazları iade alır. */
public class OdunclerPaneli extends TemelPanel {

    private static final String[] FILTRELER = {"Onay bekleyenler", "Öğrencide olanlar", "Tüm kayıtlar"};
    private static final String[] FILTRE_KODLARI = {"BEKLEYEN", "AKTIF", "TUMU"};

    private final AnaPencere pencere;
    private final OduncDAO oduncDAO = new OduncDAO();
    private final JComboBox<String> filtre = new JComboBox<>(FILTRELER);
    private final DefaultTableModel model = Tema.tabloModeli(
            "Öğrenci", "Cihaz", "Kod", "Talep Tarihi", "Son Teslim", "Durum", "Öğrenci Notu", "Akademisyen Notu");
    private final JTable tablo = Tema.tablo(model);
    private List<Odunc> liste = new ArrayList<>();

    public OdunclerPaneli(Kullanici kullanici, AnaPencere pencere) {
        super(kullanici, "Ödünç Talepleri", "Öğrencilerin taşınabilir cihaz talepleri. Onayladığında cihaz öğrenciye geçer.");
        this.pencere = pencere;

        JButton onayla = Tema.anaButon("Onayla");
        JButton reddet = Tema.tehlikeButon("Reddet");
        JButton iade = Tema.ikincilButon("İade Al");
        filtre.setPreferredSize(new Dimension(200, 38));
        cubugaEkle(filtre);
        cubugaEkle(onayla);
        cubugaEkle(reddet);
        cubugaEkle(iade);

        filtre.addActionListener(e -> yenile());
        onayla.addActionListener(e -> onayla());
        reddet.addActionListener(e -> reddet());
        iade.addActionListener(e -> iadeAl());

        DurumHucresi.uygula(tablo, 5);
        Tema.sutunGenislikleri(tablo, 120, 170, 70, 135, 95, 120, 170, 170);
        icerikKoy(Tema.kaydirma(tablo));
    }

    @Override
    public void yenile() {
        try {
            liste = oduncDAO.oduncleriGetir(FILTRE_KODLARI[filtre.getSelectedIndex()]);
            model.setRowCount(0);
            for (Odunc o : liste) {
                model.addRow(new Object[]{o.getOgrenciAdi(), o.getCihazAdi(), o.getCihazKodu(),
                        Tema.tarihSaat(o.getTalepTarihi()), Tema.tarih(o.getSonTeslimTarihi()),
                        o.getDurumYazisi(), o.getOgrenciNotu(), o.getAkademisyenNotu()});
            }
        } catch (Exception e) {
            hataGoster(e);
        }
    }

    private Odunc secili() {
        int satir = seciliSatir(tablo);
        return satir < 0 ? null : liste.get(satir);
    }

    /** İşlemden sonra listeyi ve menüdeki bekleyen sayısını yeniler. */
    private void guncelle() {
        yenile();
        pencere.bekleyenSayilariniGuncelle();
    }

    private void onayla() {
        Odunc o = secili();
        if (o == null) {
            return;
        }
        try {
            oduncDAO.onayla(o.getId());
            bilgiVer(o.getCihazKodu() + " " + o.getOgrenciAdi() + " adlı öğrenciye verildi.\n"
                    + "Son teslim tarihi: " + Tema.tarih(o.getSonTeslimTarihi()));
            guncelle();
        } catch (Exception e) {
            hataGoster(e);
        }
    }

    private void reddet() {
        Odunc o = secili();
        if (o == null) {
            return;
        }
        String sebep = JOptionPane.showInputDialog(this, "Reddetme sebebi (öğrenci görecek):", "Talebi Reddet",
                JOptionPane.QUESTION_MESSAGE);
        if (sebep == null) {
            return;   // vazgeçildi
        }
        try {
            oduncDAO.reddet(o.getId(), sebep.trim());
            guncelle();
        } catch (Exception e) {
            hataGoster(e);
        }
    }

    private void iadeAl() {
        Odunc o = secili();
        if (o == null) {
            return;
        }
        JRadioButton saglam = new JRadioButton("Sağlam teslim edildi", true);
        JRadioButton arizali = new JRadioButton("Arızalı (arıza kaydı açılsın)");
        ButtonGroup grup = new ButtonGroup();
        grup.add(saglam);
        grup.add(arizali);
        JTextField not = new JTextField();

        JPanel form = new JPanel(new GridLayout(0, 1, 0, 6));
        form.add(new JLabel(o.getCihazKodu() + " - " + o.getCihazAdi() + "  (" + o.getOgrenciAdi() + ")"));
        form.add(saglam);
        form.add(arizali);
        form.add(new JLabel("Not (arızalıysa sorunu yazın):"));
        form.add(not);

        int secim = JOptionPane.showConfirmDialog(this, form, "İade Al", JOptionPane.OK_CANCEL_OPTION);
        if (secim != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            oduncDAO.iadeAl(o.getId(), arizali.isSelected(), not.getText().trim(), kullanici.getId());
            guncelle();
        } catch (Exception e) {
            hataGoster(e);
        }
    }
}
