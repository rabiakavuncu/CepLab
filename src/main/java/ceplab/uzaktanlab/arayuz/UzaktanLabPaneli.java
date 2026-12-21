package ceplab.uzaktanlab.arayuz;

import ceplab.arayuz.Tema;
import ceplab.arayuz.TemelPanel;
import ceplab.model.Kullanici;
import ceplab.uzaktanlab.model.KodYuklemeKaydi;
import ceplab.uzaktanlab.model.UzaktanIstasyon;
import ceplab.uzaktanlab.model.UzaktanRezervasyon;
import ceplab.uzaktanlab.servis.ArduinoLabSunucu;
import ceplab.uzaktanlab.servis.UzaktanLabIstemci;
import ceplab.uzaktanlab.veritabani.UzaktanLabDAO;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.HierarchyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * CepLab - Uzaktan Arduino Laboratuvarı (Sadeleştirilmiş Öğrenci Ekranı).
 * 1) İstasyonlar: Süreli rezervasyon (otomatik süre dolumu)
 * 2) Kod & İzleme: Uzak Sunucu IP bağlantısı, .ino kod yükleme, gerçek Serial Monitor & Canlı Kamera
 */
public class UzaktanLabPaneli extends TemelPanel {

    private final UzaktanLabDAO dao = new UzaktanLabDAO();
    private final UzaktanLabIstemci istemci = new UzaktanLabIstemci();
    private final ArduinoLabSunucu yerelSunucu;

    // Üst tek satırlık oturum & geri sayım çubuğu
    private final JLabel oturumEtiketi = new JLabel("Aktif oturum yok");
    private final JLabel geriSayimEtiketi = new JLabel("");
    private final JProgressBar sureCubugu = new JProgressBar(0, 100);
    private final JButton oturumuBitirButonu = Tema.tehlikeButon("Oturumu Bitir");

    // Ana sekmeler (2 sade sekme)
    private final JTabbedPane sekmeler = new JTabbedPane();

    // Sekme 1: İstasyonlar
    private final DefaultTableModel istasyonModeli = Tema.tabloModeli(
            "Kod", "İstasyon", "Kart", "Durum", "Kalan Süre");
    private final JTable istasyonTablosu = Tema.tablo(istasyonModeli);
    private List<UzaktanIstasyon> istasyonListesi = new ArrayList<>();

    private final JComboBox<SureSecenegi> sureSecimi = new JComboBox<>(new SureSecenegi[]{
            new SureSecenegi("30 Dakika", 30),
            new SureSecenegi("15 Dakika", 15),
            new SureSecenegi("45 Dakika", 45),
            new SureSecenegi("60 Dakika", 60),
            new SureSecenegi("2 Dakika (Test)", 2)
    });

    // Sekme 2: Tek satırlık sunucu bağlantısı + Kod + Sağda Serial Monitor / Kamera
    private final JTextField apiUrlKutusu = new JTextField(20);
    private final JButton baglanButonu = Tema.anaButon("Bağlan");
    private final JComboBox<String> portSecimi = new JComboBox<>();
    private final JComboBox<KartSecenegi> kartSecimi = new JComboBox<>(new KartSecenegi[]{
            new KartSecenegi("Arduino Uno", "arduino:avr:uno"),
            new KartSecenegi("Arduino Nano", "arduino:avr:nano"),
            new KartSecenegi("Arduino Mega", "arduino:avr:mega"),
            new KartSecenegi("ESP32", "esp32:esp32:esp32")
    });
    private final JLabel baglantiDurumu = new JLabel("● Bağlı değil");

    private final KodEditoru kodEditoru = new KodEditoru();
    private final JComboBox<String> sablonSecimi = new JComboBox<>();
    private final JButton derleButonu = Tema.ikincilButon("Derle");
    private final JButton kartaYukleButonu = Tema.anaButon("Karta Yükle");
    private final JTextArea derlemeKonsolu = new JTextArea();
    private String aktifDosyaAdi = "ceplab_test.ino";

    private final CanliKameraPaneli kameraPaneli;
    private final SeriPortPaneli seriPortPaneli;

    // Oturum ve zamanlayıcı durumu
    private UzaktanRezervasyon aktifRezervasyon = null;
    private Integer bagliRezervasyonId = null;
    private final Timer geriSayimZamanlayici;
    private boolean pencereKapanmaBaglandi = false;

    public UzaktanLabPaneli(Kullanici kullanici) {
        super(kullanici, "Uzaktan Laboratuvar",
                "Arduino istasyonu rezerve et, ağ üzerinden gerçek karta kod yükle ve canlı izle.");

        this.yerelSunucu = ArduinoLabSunucu.baslatVeAl();
        apiUrlKutusu.setText(yerelSunucu.getYerelAgUrl());
        portSecimi.setEditable(true);

        this.kameraPaneli = new CanliKameraPaneli(istemci);
        this.seriPortPaneli = new SeriPortPaneli(
                istemci,
                () -> UzaktanLabIstemci.temizUrl(apiUrlKutusu.getText()),
                this::seciliComPortuAl);

        // Tek satırlık sade üst oturum şeridi (TemelPanel butonCubugu içinde)
        oturumEtiketi.setFont(Tema.font(Font.BOLD, 13));
        oturumEtiketi.setForeground(Tema.GRI_YAZI);

        geriSayimEtiketi.setFont(KodEditoru.monoFont(15).deriveFont(Font.BOLD));
        geriSayimEtiketi.setForeground(Tema.YESIL);

        sureCubugu.setPreferredSize(new Dimension(110, 10));
        sureCubugu.setBackground(Tema.BEYAZ);
        sureCubugu.setForeground(Tema.YESIL);
        sureCubugu.setBorder(new LineBorder(Tema.CIZGI, 1, true));
        sureCubugu.setVisible(false);

        oturumuBitirButonu.setFont(Tema.font(Font.BOLD, 12));
        oturumuBitirButonu.setBorder(new EmptyBorder(6, 12, 6, 12));
        oturumuBitirButonu.setVisible(false);
        oturumuBitirButonu.addActionListener(e -> aktifOturumuBitir());

        cubugaEkle(oturumEtiketi);
        cubugaEkle(geriSayimEtiketi);
        cubugaEkle(sureCubugu);
        cubugaEkle(oturumuBitirButonu);

        // Ana 2 sekme
        sekmeler.setFont(Tema.font(Font.BOLD, 14));
        sekmeler.addTab("  İstasyonlar  ", istasyonlarSekmesiOlustur());
        sekmeler.addTab("  Kod & Canlı İzleme  ", calismaAlaniSekmesiOlustur());
        icerikKoy(sekmeler);

        geriSayimZamanlayici = new Timer(1000, e -> geriSayimTik());
        geriSayimZamanlayici.start();

        addHierarchyListener(e -> {
            if ((e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0 && !pencereKapanmaBaglandi) {
                Window pencere = SwingUtilities.getWindowAncestor(this);
                if (pencere != null) {
                    pencereKapanmaBaglandi = true;
                    pencere.addWindowListener(new WindowAdapter() {
                        @Override public void windowClosed(WindowEvent ev) { kaynaklariTemizle(); }
                        @Override public void windowClosing(WindowEvent ev) { kaynaklariTemizle(); }
                    });
                }
            }
        });

        sunucuyaBaglan(true);
    }

    private JPanel istasyonlarSekmesiOlustur() {
        JPanel panel = new JPanel(new BorderLayout(0, 12));
        panel.setBackground(Tema.ARKA_PLAN);
        panel.setBorder(new EmptyBorder(12, 4, 4, 4));

        JPanel ustCubuk = new JPanel(new BorderLayout());
        ustCubuk.setOpaque(false);

        JPanel sol = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        sol.setOpaque(false);
        JLabel sureLbl = new JLabel("Süre:");
        sureLbl.setFont(Tema.font(Font.BOLD, 13));
        sureSecimi.setFont(Tema.font(Font.PLAIN, 13));
        JButton rezerveButonu = Tema.anaButon("Rezerve Et");
        rezerveButonu.addActionListener(e -> seciliIstasyonuRezerveEt());

        sol.add(sureLbl);
        sol.add(sureSecimi);
        sol.add(rezerveButonu);

        JPanel sag = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        sag.setOpaque(false);
        JButton gecmisButonu = Tema.ikincilButon("Geçmiş");
        JButton yenileButonu = Tema.ikincilButon("Yenile");
        gecmisButonu.addActionListener(e -> gecmisPenceresiGoster());
        yenileButonu.addActionListener(e -> yenile());
        sag.add(gecmisButonu);
        sag.add(yenileButonu);

        ustCubuk.add(sol, BorderLayout.WEST);
        ustCubuk.add(sag, BorderLayout.EAST);

        istasyonTablosu.setDefaultRenderer(Object.class, new UzaktanDurumHucresi(3));
        Tema.sutunGenislikleri(istasyonTablosu, 110, 320, 180, 180, 100);

        panel.add(ustCubuk, BorderLayout.NORTH);
        panel.add(Tema.kaydirma(istasyonTablosu), BorderLayout.CENTER);
        return panel;
    }

    private JPanel calismaAlaniSekmesiOlustur() {
        JPanel panel = new JPanel(new BorderLayout(0, 10));
        panel.setBackground(Tema.ARKA_PLAN);
        panel.setBorder(new EmptyBorder(10, 4, 4, 4));

        // 1) Üstte ince tek satır Sunucu & Port çubuğu
        panel.add(baglantiCubuguOlustur(), BorderLayout.NORTH);

        // 2) Sol taraf: Arduino Kod Editörü + Derleme Çıktısı
        JPanel solKart = Tema.kart();
        solKart.setBorder(BorderFactory.createCompoundBorder(new LineBorder(Tema.CIZGI, 1, true), new EmptyBorder(10, 10, 10, 10)));
        solKart.setLayout(new BorderLayout(0, 8));
        solKart.setMinimumSize(new Dimension(0, 0));

        JPanel kodAracCubugu = new JPanel(new BorderLayout(6, 0));
        kodAracCubugu.setOpaque(false);

        Map<String, String> sablonlar = KodEditoru.hazirSablonlar();
        for (String ad : sablonlar.keySet()) {
            sablonSecimi.addItem(ad);
        }
        sablonSecimi.setFont(Tema.font(Font.PLAIN, 12));
        sablonSecimi.addActionListener(e -> {
            String secili = (String) sablonSecimi.getSelectedItem();
            if (secili != null && sablonlar.containsKey(secili)) {
                kodEditoru.setKod(sablonlar.get(secili));
            }
        });

        JButton dosyaAc = Tema.ikincilButon(".ino Aç");
        for (JButton b : new JButton[]{dosyaAc, derleButonu, kartaYukleButonu}) {
            b.setFont(Tema.font(Font.BOLD, 12));
            b.setBorder(new EmptyBorder(6, 12, 6, 12));
        }
        dosyaAc.addActionListener(e -> inoDosyasiYukle());
        derleButonu.addActionListener(e -> koduSunucuyaGonder(true));
        kartaYukleButonu.addActionListener(e -> koduSunucuyaGonder(false));

        JPanel kodButonlari = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        kodButonlari.setOpaque(false);
        kodButonlari.add(dosyaAc);
        kodButonlari.add(derleButonu);
        kodButonlari.add(kartaYukleButonu);

        kodAracCubugu.add(sablonSecimi, BorderLayout.CENTER);
        kodAracCubugu.add(kodButonlari, BorderLayout.EAST);

        derlemeKonsolu.setEditable(false);
        derlemeKonsolu.setFont(KodEditoru.monoFont(12));
        derlemeKonsolu.setBackground(new Color(0x101320));
        derlemeKonsolu.setForeground(new Color(0xCBD5E1));
        derlemeKonsolu.setLineWrap(true);
        derlemeKonsolu.setWrapStyleWord(true);
        derlemeKonsolu.setBorder(new EmptyBorder(8, 10, 8, 10));
        derlemeKonsolu.setText("Derleme ve yükleme çıktısı burada görünür.\n");

        JScrollPane ciktiKaydirma = new JScrollPane(derlemeKonsolu);
        ciktiKaydirma.setPreferredSize(new Dimension(380, 95));
        ciktiKaydirma.setMinimumSize(new Dimension(0, 0));
        ciktiKaydirma.setBorder(new LineBorder(new Color(0x28304C)));

        kodEditoru.setMinimumSize(new Dimension(0, 0));
        JSplitPane solBolunmus = new JSplitPane(JSplitPane.VERTICAL_SPLIT, kodEditoru, ciktiKaydirma);
        solBolunmus.setResizeWeight(0.75);
        solBolunmus.setDividerSize(8);
        solBolunmus.setContinuousLayout(true);
        solBolunmus.setOneTouchExpandable(true);
        solBolunmus.setBorder(null);

        solKart.add(kodAracCubugu, BorderLayout.NORTH);
        solKart.add(solBolunmus, BorderLayout.CENTER);

        // 3) Sağ taraf: Ferah 2 sekmeli alan (Serial Monitor | Canlı Kamera)
        JTabbedPane sagSekmeler = new JTabbedPane();
        sagSekmeler.setFont(Tema.font(Font.BOLD, 13));
        sagSekmeler.setMinimumSize(new Dimension(0, 0));
        sagSekmeler.addTab("  Serial Monitor  ", seriPortPaneli);
        sagSekmeler.addTab("  Canlı Kamera  ", kameraPaneli);

        JSplitPane anaBolunmus = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, solKart, sagSekmeler);
        anaBolunmus.setResizeWeight(0.52);
        anaBolunmus.setDividerSize(10);
        anaBolunmus.setContinuousLayout(true);
        anaBolunmus.setOneTouchExpandable(true);
        anaBolunmus.setBorder(null);
        anaBolunmus.setOpaque(false);

        panel.add(anaBolunmus, BorderLayout.CENTER);
        return panel;
    }

    private JPanel baglantiCubuguOlustur() {
        JPanel kart = Tema.kart();
        kart.setBorder(BorderFactory.createCompoundBorder(new LineBorder(Tema.CIZGI, 1, true), new EmptyBorder(8, 12, 8, 12)));
        kart.setLayout(new BorderLayout(10, 0));

        JPanel sol = new JPanel(new FlowLayout(FlowLayout.LEFT, 7, 0));
        sol.setOpaque(false);

        JLabel apiLbl = new JLabel("Sunucu:");
        apiLbl.setFont(Tema.font(Font.BOLD, 12));

        apiUrlKutusu.setFont(KodEditoru.monoFont(12));
        apiUrlKutusu.setToolTipText("Arduino'nun takılı olduğu bilgisayarın adresi (örn. http://192.168.1.42:8090)");
        apiUrlKutusu.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(0xCDD0DE), 1, true), new EmptyBorder(4, 7, 4, 7)));

        baglanButonu.setFont(Tema.font(Font.BOLD, 12));
        baglanButonu.setBorder(new EmptyBorder(5, 12, 5, 12));
        baglanButonu.addActionListener(e -> sunucuyaBaglan(false));
        apiUrlKutusu.addActionListener(e -> sunucuyaBaglan(false));

        JLabel portLbl = new JLabel("Port:");
        portLbl.setFont(Tema.font(Font.BOLD, 12));
        portSecimi.setPreferredSize(new Dimension(88, 26));
        portSecimi.setFont(KodEditoru.monoFont(12));

        kartSecimi.setPreferredSize(new Dimension(118, 26));
        kartSecimi.setFont(Tema.font(Font.PLAIN, 12));

        sol.add(apiLbl);
        sol.add(apiUrlKutusu);
        sol.add(baglanButonu);
        sol.add(portLbl);
        sol.add(portSecimi);
        sol.add(kartSecimi);

        baglantiDurumu.setFont(Tema.font(Font.BOLD, 12));
        baglantiDurumu.setForeground(Tema.GRI_YAZI);

        kart.add(sol, BorderLayout.WEST);
        kart.add(baglantiDurumu, BorderLayout.EAST);
        return kart;
    }

    /** Uzak/yerel Sunucu PC'ye bağlanıp bağlı gerçek COM portunu otomatik çeker. */
    private void sunucuyaBaglan(boolean sessiz) {
        String hedefUrl = UzaktanLabIstemci.temizUrl(apiUrlKutusu.getText());
        apiUrlKutusu.setText(hedefUrl);

        baglanButonu.setEnabled(false);
        baglantiDurumu.setText("● Bağlanıyor...");
        baglantiDurumu.setForeground(Tema.TURUNCU);

        new SwingWorker<UzaktanLabIstemci.SaglikSonucu, Void>() {
            @Override
            protected UzaktanLabIstemci.SaglikSonucu doInBackground() {
                return istemci.saglikKontrol(hedefUrl);
            }

            @Override
            protected void done() {
                baglanButonu.setEnabled(true);
                try {
                    UzaktanLabIstemci.SaglikSonucu s = get();
                    if (!s.bagli()) {
                        baglantiDurumu.setText("● Sunucuya ulaşılamadı");
                        baglantiDurumu.setForeground(Tema.KIRMIZI);
                        if (!sessiz) {
                            uyar("Sunucuya bağlanılamadı (" + hedefUrl + ").\n"
                                    + "Arkadaşının bilgisayarında CepLab veya UzaktanLab-Sunucu-Baslat.cmd açık ve aynı ağda olmalı.");
                        }
                        return;
                    }

                    portSecimi.removeAllItems();
                    for (UzaktanLabIstemci.BagliKartBilgisi k : s.portlar()) {
                        portSecimi.addItem(k.port());
                    }
                    if (!s.algilananPort().isBlank()) {
                        portSecimi.setSelectedItem(s.algilananPort());
                    }
                    kartSeciminiAyarla(s.algilananFqbn());

                    if (!s.arduinoCliVar()) {
                        baglantiDurumu.setText("● Bağlı (arduino-cli yok)");
                        baglantiDurumu.setForeground(Tema.TURUNCU);
                    } else if (!s.algilananPort().isBlank()) {
                        baglantiDurumu.setText("● Bağlı · " + s.algilananPort());
                        baglantiDurumu.setForeground(Tema.YESIL);
                    } else {
                        baglantiDurumu.setText("● Bağlı · Kart takılı değil");
                        baglantiDurumu.setForeground(Tema.TURUNCU);
                    }
                    baglantiDurumu.setToolTipText("Sunucu: " + s.lanUrl() + " | " + s.cliSurum());

                    if (aktifRezervasyon != null && !aktifRezervasyon.suresiDolduMu()) {
                        oturumDurumunuArayuzeYansit();
                        if (!s.algilananPort().isBlank()) {
                            seriPortPaneli.dinlemeyiBaslat();
                        }
                    }
                } catch (Exception ex) {
                    baglantiDurumu.setText("● Bağlantı hatası");
                    baglantiDurumu.setForeground(Tema.KIRMIZI);
                }
            }
        }.execute();
    }

    private void kartSeciminiAyarla(String fqbn) {
        if (fqbn == null || fqbn.isBlank()) return;
        for (int i = 0; i < kartSecimi.getItemCount(); i++) {
            if (kartSecimi.getItemAt(i).fqbn().equalsIgnoreCase(fqbn)) {
                kartSecimi.setSelectedIndex(i);
                return;
            }
        }
    }

    private String seciliComPortuAl() {
        Object o = portSecimi.getEditor().getItem();
        if (o != null && !o.toString().trim().isEmpty()) {
            return o.toString().trim();
        }
        Object secili = portSecimi.getSelectedItem();
        if (secili != null && !secili.toString().trim().isEmpty()) {
            return secili.toString().trim();
        }
        return aktifRezervasyon != null ? aktifRezervasyon.getSeriPort() : "";
    }

    private String seciliFqbnAl() {
        KartSecenegi secili = (KartSecenegi) kartSecimi.getSelectedItem();
        return secili != null ? secili.fqbn() : "arduino:avr:uno";
    }

    @Override
    public void yenile() {
        try {
            dao.suresiDolanlariKapat();
            istasyonListesi = dao.istasyonlariGetir();
            aktifRezervasyon = dao.kullanicininAktifRezervasyonu(kullanici.getId());

            int secili = istasyonTablosu.getSelectedRow();
            istasyonModeli.setRowCount(0);
            for (UzaktanIstasyon s : istasyonListesi) {
                istasyonModeli.addRow(new Object[]{
                        s.getKod(),
                        s.getAd(),
                        s.getKartTipi(),
                        s.durumYazisi(kullanici.getId()),
                        s.kalanSureYazisi()
                });
            }
            if (secili >= 0 && secili < istasyonModeli.getRowCount()) {
                istasyonTablosu.setRowSelectionInterval(secili, secili);
            }

            oturumDurumunuArayuzeYansit();
        } catch (Exception e) {
            hataGoster(e);
        }
    }

    private void oturumDurumunuArayuzeYansit() {
        boolean aktif = aktifRezervasyon != null && !aktifRezervasyon.suresiDolduMu();
        oturumuBitirButonu.setVisible(aktif);
        sureCubugu.setVisible(aktif);
        kartaYukleButonu.setEnabled(aktif);
        derleButonu.setEnabled(aktif);

        if (aktif) {
            oturumEtiketi.setText("● Aktif Oturum: " + aktifRezervasyon.getIstasyonKodu() + "  ·  Kalan:");
            oturumEtiketi.setForeground(Tema.YESIL);
            geriSayimGuncelle();

            if (bagliRezervasyonId == null || !bagliRezervasyonId.equals(aktifRezervasyon.getId())) {
                bagliRezervasyonId = aktifRezervasyon.getId();
                if (portSecimi.getItemCount() == 0 && aktifRezervasyon.getSeriPort() != null && !aktifRezervasyon.getSeriPort().isBlank()) {
                    portSecimi.addItem(aktifRezervasyon.getSeriPort());
                }
                kameraPaneli.erisimiAc(aktifRezervasyon.getKameraUrl());
                seriPortPaneli.erisimiAc();
            }
        } else {
            oturumEtiketi.setText("Aktif oturum yok — başlamak için bir istasyon rezerve edin.");
            oturumEtiketi.setForeground(Tema.GRI_YAZI);
            geriSayimEtiketi.setText("");

            if (bagliRezervasyonId != null) {
                bagliRezervasyonId = null;
                kameraPaneli.kilitle("Canlı kamera için bir istasyon rezerve edin.");
                seriPortPaneli.kilitle();
            }
        }
    }

    private void geriSayimTik() {
        if (aktifRezervasyon == null) {
            return;
        }
        if (aktifRezervasyon.suresiDolduMu()) {
            int bitenId = aktifRezervasyon.getId();
            String istasyonKod = aktifRezervasyon.getIstasyonKodu();
            aktifRezervasyon = null;
            seriPortPaneli.kilitle();
            kameraPaneli.kilitle("Rezervasyon süreniz doldu.");
            try {
                dao.oturumuBitir(bitenId, kullanici.getId(), true, "SURE_DOLDU");
            } catch (Exception ignored) {
            }
            yenile();
            uyar("Rezervasyon süreniz doldu. " + istasyonKod + " otomatik olarak serbest bırakıldı.");
            return;
        }
        geriSayimGuncelle();
        for (int i = 0; i < istasyonListesi.size(); i++) {
            UzaktanIstasyon s = istasyonListesi.get(i);
            if (!s.musaitMi() && i < istasyonModeli.getRowCount()) {
                istasyonModeli.setValueAt(s.kalanSureYazisi(), i, 4);
            }
        }
    }

    private void geriSayimGuncelle() {
        if (aktifRezervasyon == null) return;
        long kalan = aktifRezervasyon.kalanSaniye();
        long toplam = Math.max(1, aktifRezervasyon.getSureDakika() * 60L);
        int yuzde = (int) Math.min(100, Math.max(0, (kalan * 100) / toplam));

        geriSayimEtiketi.setText(aktifRezervasyon.kalanSureYazisi());
        sureCubugu.setValue(yuzde);

        Color renk = kalan <= 60 ? Tema.KIRMIZI : (kalan <= 300 ? Tema.TURUNCU : Tema.YESIL);
        geriSayimEtiketi.setForeground(renk);
        sureCubugu.setForeground(renk);
    }

    private void seciliIstasyonuRezerveEt() {
        int satir = seciliSatir(istasyonTablosu);
        if (satir < 0) return;

        UzaktanIstasyon istasyon = istasyonListesi.get(satir);
        SureSecenegi sure = (SureSecenegi) sureSecimi.getSelectedItem();
        int dakika = sure == null ? 30 : sure.dakika();

        if (!onayAl(istasyon.getKod() + " istasyonunu " + dakika + " dakikalığına rezerve etmek istiyor musunuz?")) {
            return;
        }
        try {
            aktifRezervasyon = dao.rezerveEt(istasyon.getId(), kullanici.getId(), dakika);
            yenile();
            sekmeler.setSelectedIndex(1);
        } catch (Exception e) {
            hataGoster(e);
            yenile();
        }
    }

    private void aktifOturumuBitir() {
        if (aktifRezervasyon == null) return;
        if (!onayAl(aktifRezervasyon.getIstasyonKodu() + " oturumunu sonlandırmak istiyor musunuz?")) {
            return;
        }
        try {
            seriPortPaneli.kilitle();
            kameraPaneli.kilitle("Oturum sonlandırıldı.");
            dao.oturumuBitir(aktifRezervasyon.getId(), kullanici.getId(), false, "TAMAMLANDI");
            aktifRezervasyon = null;
            yenile();
        } catch (Exception e) {
            hataGoster(e);
        }
    }

    private void gecmisPenceresiGoster() {
        try {
            DefaultTableModel rezModel = Tema.tabloModeli("İstasyon", "Başlangıç", "Bitiş", "Süre", "Durum");
            for (UzaktanRezervasyon r : dao.sonRezervasyonlariGetir(kullanici.getId(), false)) {
                rezModel.addRow(new Object[]{r.getIstasyonKodu(), Tema.tarihSaat(r.getBaslangicZamani()),
                        Tema.tarihSaat(r.getBitisZamani()), r.getSureDakika() + " dk", r.durumYazisi()});
            }
            DefaultTableModel yukModel = Tema.tabloModeli("Zaman", "İstasyon", "Dosya", "Sonuç");
            for (KodYuklemeKaydi y : dao.sonYuklemeleriGetir(kullanici.getId(), false)) {
                yukModel.addRow(new Object[]{Tema.tarihSaat(y.getYuklemeZamani()), y.getIstasyonKodu(),
                        y.getDosyaAdi(), y.durumYazisi()});
            }

            JTable t1 = Tema.tablo(rezModel);
            t1.setDefaultRenderer(Object.class, new UzaktanDurumHucresi(4));
            JTable t2 = Tema.tablo(yukModel);
            t2.setDefaultRenderer(Object.class, new UzaktanDurumHucresi(3));

            JTabbedPane tabs = new JTabbedPane();
            tabs.addTab("Rezervasyonlarım", Tema.kaydirma(t1));
            tabs.addTab("Kod Yüklemelerim", Tema.kaydirma(t2));
            tabs.setPreferredSize(new Dimension(640, 340));

            JOptionPane.showMessageDialog(this, tabs, "Uzaktan Laboratuvar Geçmişi", JOptionPane.PLAIN_MESSAGE);
        } catch (Exception e) {
            hataGoster(e);
        }
    }

    private void inoDosyasiYukle() {
        JFileChooser secici = new JFileChooser();
        secici.setDialogTitle("Arduino (.ino) Dosyası Seç");
        secici.setFileFilter(new FileNameExtensionFilter("Arduino Dosyaları (*.ino, *.cpp, *.txt)", "ino", "cpp", "h", "txt"));
        if (secici.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            File f = secici.getSelectedFile();
            try {
                kodEditoru.setKod(Files.readString(f.toPath(), StandardCharsets.UTF_8));
                aktifDosyaAdi = f.getName();
            } catch (Exception e) {
                hataGoster(e);
            }
        }
    }

    private void koduSunucuyaGonder(boolean sadeceDerle) {
        if (aktifRezervasyon == null || aktifRezervasyon.suresiDolduMu()) {
            uyar("Kod yüklemek için önce bir istasyon rezerve edin.");
            yenile();
            return;
        }
        String kod = kodEditoru.getKod();
        if (kod.isBlank()) {
            uyar("Kod alanı boş.");
            return;
        }
        String hedefPort = seciliComPortuAl();
        String hedefFqbn = seciliFqbnAl();
        if (!sadeceDerle && hedefPort.isBlank()) {
            uyar("COM portu seçili değil. Önce 'Bağlan' butonuna basıp portu algılayın.");
            return;
        }

        UzaktanRezervasyon rez = aktifRezervasyon;
        String apiUrl = UzaktanLabIstemci.temizUrl(apiUrlKutusu.getText());
        String dosya = aktifDosyaAdi.endsWith(".ino") ? aktifDosyaAdi : aktifDosyaAdi + ".ino";
        int baudRate = seriPortPaneli.getSeciliBaudRate();

        kartaYukleButonu.setEnabled(false);
        derleButonu.setEnabled(false);
        derlemeKonsolu.setForeground(new Color(0x93C5FD));
        derlemeKonsolu.setText((sadeceDerle ? "Derleniyor..." : "Karta yükleniyor (" + hedefPort + ")...") + "\n");

        new SwingWorker<UzaktanLabIstemci.YuklemeSonucu, Void>() {
            @Override
            protected UzaktanLabIstemci.YuklemeSonucu doInBackground() throws Exception {
                UzaktanLabIstemci.YuklemeSonucu sonuc = istemci.kodYukle(
                        apiUrl, hedefPort, hedefFqbn, dosya, kod, sadeceDerle, baudRate);
                if (!sadeceDerle) {
                    dao.yuklemeKaydet(rez.getId(), rez.getIstasyonId(), kullanici.getId(),
                            dosya, sonuc.basarili(), sonuc.cikti());
                }
                return sonuc;
            }

            @Override
            protected void done() {
                boolean halaAktif = aktifRezervasyon != null && !aktifRezervasyon.suresiDolduMu();
                kartaYukleButonu.setEnabled(halaAktif);
                derleButonu.setEnabled(halaAktif);
                try {
                    UzaktanLabIstemci.YuklemeSonucu sonuc = get();
                    derlemeKonsolu.setForeground(sonuc.basarili() ? new Color(0x86EFAC) : new Color(0xFCA5A5));
                    derlemeKonsolu.setText(sonuc.cikti());
                    derlemeKonsolu.setCaretPosition(0);
                    if (!sadeceDerle && sonuc.basarili()) {
                        String gercekPort = (sonuc.port() != null && !sonuc.port().isBlank()) ? sonuc.port() : hedefPort;
                        seriPortPaneli.yuklemeSonrasiBaglan(gercekPort);
                    }
                } catch (Exception ex) {
                    derlemeKonsolu.setForeground(new Color(0xFCA5A5));
                    derlemeKonsolu.setText("Bağlantı hatası: " + ex.getMessage());
                }
            }
        }.execute();
    }

    private void kaynaklariTemizle() {
        geriSayimZamanlayici.stop();
        kameraPaneli.kapat();
        seriPortPaneli.kapat();
    }

    private record SureSecenegi(String etiket, int dakika) {
        @Override public String toString() { return etiket; }
    }

    private record KartSecenegi(String etiket, String fqbn) {
        @Override public String toString() { return etiket; }
    }

    private static class UzaktanDurumHucresi extends DefaultTableCellRenderer {
        private final int durumSutunu;

        UzaktanDurumHucresi(int durumSutunu) {
            this.durumSutunu = durumSutunu;
        }

        @Override
        public Component getTableCellRendererComponent(JTable tablo, Object deger, boolean secili,
                                                       boolean odak, int satir, int sutun) {
            super.getTableCellRendererComponent(tablo, deger, secili, false, satir, sutun);
            setBorder(new EmptyBorder(0, 10, 0, 8));
            String metin = deger == null ? "" : deger.toString();
            if (sutun == durumSutunu) {
                setFont(Tema.font(Font.BOLD, 13));
                if (metin.startsWith("Müsait") || metin.startsWith("Başarılı") || metin.startsWith("İade Edildi")) {
                    setForeground(Tema.YESIL);
                } else if (metin.startsWith("Aktif")) {
                    setForeground(Tema.MOR);
                } else if (metin.startsWith("Ödünçte")) {
                    setForeground(Tema.MAVI);
                } else if (metin.startsWith("Süre Doldu")) {
                    setForeground(Tema.TURUNCU);
                } else if (metin.startsWith("Hata") || metin.startsWith("Pasif") || metin.startsWith("İptal")) {
                    setForeground(Tema.KIRMIZI);
                } else {
                    setForeground(Tema.YAZI);
                }
            } else {
                setFont(Tema.font(Font.PLAIN, 13));
                setForeground(Tema.YAZI);
            }
            if (!secili) {
                setBackground(satir % 2 == 0 ? Tema.BEYAZ : new Color(0xFAFAFD));
            }
            return this;
        }
    }
}
