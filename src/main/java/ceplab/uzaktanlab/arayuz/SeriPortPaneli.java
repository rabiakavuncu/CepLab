package ceplab.uzaktanlab.arayuz;

import ceplab.arayuz.Tema;
import ceplab.uzaktanlab.servis.UzaktanLabIstemci;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.*;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Supplier;

/**
 * Gerçek Arduino seri port (Serial.print / Serial.println) canlı izleme ve TX gönderim paneli.
 * Sunucu bilgisayardaki gerçek COM portuna HTTP API üzerinden bağlanır.
 */
public class SeriPortPaneli extends JPanel {

    private final UzaktanLabIstemci istemci;
    private final Supplier<String> apiUrlSaglayici;
    private final Supplier<String> portSaglayici;

    private final JLabel durumEtiketi = new JLabel("● Kapalı");
    private final JComboBox<Integer> baudSecimi = new JComboBox<>(new Integer[]{9600, 19200, 38400, 57600, 115200});
    private final JCheckBox otomatikKaydir = new JCheckBox("Oto Kaydır", true);
    private final JButton baslatButonu = Tema.anaButon("Dinle");
    private final JButton durdurButonu = Tema.ikincilButon("Durdur");
    private final JButton temizleButonu = Tema.ikincilButon("Temizle");

    private final JTextArea seriKonsol = new JTextArea();
    private final JTextField komutKutusu = new JTextField();
    private final JButton gonderButonu = Tema.anaButon("Gönder");

    private final ExecutorService arkaPlan = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "CepLab-RealSerial-Client");
        t.setDaemon(true);
        return t;
    });
    private final Timer okumaZamanlayicisi;

    private volatile boolean erisimAcik = false;
    private volatile String aktifPort = "";
    private volatile String aktifApiUrl = "";
    private volatile long sonSira = 0;

    public SeriPortPaneli(UzaktanLabIstemci istemci, Supplier<String> apiUrlSaglayici, Supplier<String> portSaglayici) {
        this.istemci = istemci;
        this.apiUrlSaglayici = apiUrlSaglayici;
        this.portSaglayici = portSaglayici;

        setLayout(new BorderLayout(0, 8));
        setBackground(Tema.BEYAZ);
        setBorder(new EmptyBorder(10, 10, 10, 10));

        add(ustCubukOlustur(), BorderLayout.NORTH);
        add(konsolAlaniOlustur(), BorderLayout.CENTER);
        add(gonderCubuguOlustur(), BorderLayout.SOUTH);

        okumaZamanlayicisi = new Timer(450, e -> seriPortuYokla());
        kilitle();
    }

    private JPanel ustCubukOlustur() {
        JPanel ust = new JPanel(new GridLayout(2, 1, 0, 5));
        ust.setOpaque(false);

        JPanel satir1 = new JPanel(new BorderLayout(8, 0));
        satir1.setOpaque(false);
        JLabel baslik = new JLabel("Serial Monitor (Gerçek COM Port)");
        baslik.setFont(Tema.font(Font.BOLD, 13));
        baslik.setForeground(Tema.YAZI);

        durumEtiketi.setFont(Tema.font(Font.BOLD, 12));
        durumEtiketi.setForeground(Tema.GRI_YAZI);
        satir1.add(baslik, BorderLayout.WEST);
        satir1.add(durumEtiketi, BorderLayout.EAST);

        JPanel satir2 = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        satir2.setOpaque(false);

        baudSecimi.setFont(Tema.font(Font.PLAIN, 12));
        baudSecimi.setSelectedItem(9600);
        baudSecimi.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value + " baud", index, isSelected, cellHasFocus);
                return this;
            }
        });
        baudSecimi.addActionListener(e -> {
            if (erisimAcik && okumaZamanlayicisi.isRunning()) {
                dinlemeyiBaslat();
            }
        });

        otomatikKaydir.setOpaque(false);
        otomatikKaydir.setFont(Tema.font(Font.PLAIN, 12));

        for (JButton b : new JButton[]{baslatButonu, durdurButonu, temizleButonu}) {
            b.setFont(Tema.font(Font.BOLD, 12));
            b.setBorder(new EmptyBorder(4, 10, 4, 10));
        }

        baslatButonu.addActionListener(e -> dinlemeyiBaslat());
        durdurButonu.addActionListener(e -> dinlemeyiDurdur(true));
        temizleButonu.addActionListener(e -> seriKonsol.setText(""));

        satir2.add(baudSecimi);
        satir2.add(otomatikKaydir);
        satir2.add(baslatButonu);
        satir2.add(durdurButonu);
        satir2.add(temizleButonu);

        ust.add(satir1);
        ust.add(satir2);
        return ust;
    }

    private JScrollPane konsolAlaniOlustur() {
        seriKonsol.setEditable(false);
        seriKonsol.setFont(KodEditoru.monoFont(12));
        seriKonsol.setBackground(new Color(0x111422));
        seriKonsol.setForeground(new Color(0xA6E3A1));
        seriKonsol.setLineWrap(true);
        seriKonsol.setWrapStyleWord(true);
        seriKonsol.setBorder(new EmptyBorder(8, 10, 8, 10));

        JScrollPane kaydirma = new JScrollPane(seriKonsol);
        kaydirma.setPreferredSize(new Dimension(420, 175));
        kaydirma.setMinimumSize(new Dimension(0, 0));
        kaydirma.setBorder(new LineBorder(new Color(0x28304C)));
        kaydirma.getVerticalScrollBar().setUnitIncrement(16);
        return kaydirma;
    }

    private JPanel gonderCubuguOlustur() {
        JPanel gonderCubugu = new JPanel(new BorderLayout(6, 0));
        gonderCubugu.setOpaque(false);

        komutKutusu.setFont(KodEditoru.monoFont(12));
        komutKutusu.setToolTipText("Gerçek Arduino'ya seri veri gönder (Serial.readStringUntil('\\n'))");
        komutKutusu.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(0xCDD0DE), 1, true),
                new EmptyBorder(6, 8, 6, 8)));

        gonderButonu.setFont(Tema.font(Font.BOLD, 12));
        gonderButonu.setBorder(new EmptyBorder(6, 14, 6, 14));

        Runnable gonder = () -> {
            if (!erisimAcik) return;
            String metin = komutKutusu.getText().trim();
            String port = portSaglayici.get();
            String url = apiUrlSaglayici.get();
            if (metin.isEmpty() || port == null || port.isBlank()) return;
            komutKutusu.setText("");
            arkaPlan.submit(() -> {
                try {
                    istemci.seriPortGonder(url, port, metin);
                } catch (Exception ex) {
                    satirEkle("[HATA] Seri veri gönderilemedi: " + ex.getMessage());
                }
            });
        };
        gonderButonu.addActionListener(e -> gonder.run());
        komutKutusu.addActionListener(e -> gonder.run());

        gonderCubugu.add(komutKutusu, BorderLayout.CENTER);
        gonderCubugu.add(gonderButonu, BorderLayout.EAST);
        return gonderCubugu;
    }

    public int getSeciliBaudRate() {
        Integer b = (Integer) baudSecimi.getSelectedItem();
        return b == null ? 9600 : b;
    }

    /** Aktif rezervasyon açıldığında Serial Monitor kontrollerini etkinleştirir. */
    public void erisimiAc() {
        this.erisimAcik = true;
        bilesenleriAyarla(true);
        String port = portSaglayici.get();
        if (port != null && !port.isBlank()) {
            dinlemeyiBaslat();
        } else {
            seriKonsol.setText("[HAZIR] Sunucuya bağlanıp COM portu algılandığında veya 'Dinle' butonuna basıldığında gerçek seri port çıktıları burada akacaktır.\n");
            durumEtiketi.setText("● Port Bekleniyor");
            durumEtiketi.setForeground(Tema.TURUNCU);
        }
    }

    /** Kod yüklendikten hemen sonra yeni yüklenen sketch'in Serial.println çıktısını canlı izlemeye geçer. */
    public void yuklemeSonrasiBaglan(String port) {
        if (!erisimAcik || port == null || port.isBlank()) {
            return;
        }
        String yeniPort = port.trim();
        String yeniUrl = apiUrlSaglayici.get();
        if (!yeniPort.equals(aktifPort) || !yeniUrl.equals(aktifApiUrl)) {
            sonSira = 0;
        }
        this.aktifPort = yeniPort;
        this.aktifApiUrl = yeniUrl;
        if (!okumaZamanlayicisi.isRunning()) {
            okumaZamanlayicisi.start();
        }
        durumEtiketi.setText("● " + aktifPort + " @ " + getSeciliBaudRate() + " baud");
        durumEtiketi.setForeground(Tema.YESIL);
    }

    /** Sunucu PC'de gerçek COM port dinleyicisini başlatır ve canlı okuma döngüsüne başlar. */
    public void dinlemeyiBaslat() {
        if (!erisimAcik) {
            return;
        }
        String port = portSaglayici.get();
        String url = apiUrlSaglayici.get();
        int baud = getSeciliBaudRate();
        if (port == null || port.isBlank()) {
            satirEkle("[UYARI] Dinlenecek COM portu seçilmedi. Önce 'Sunucuya Bağlan / Test Et' ile portu algılayın.");
            return;
        }

        if (!port.equals(aktifPort) || !url.equals(aktifApiUrl)) {
            sonSira = 0;
        }
        aktifPort = port.trim();
        aktifApiUrl = url;

        durumEtiketi.setText("● Bağlanıyor (" + aktifPort + ")...");
        durumEtiketi.setForeground(Tema.TURUNCU);

        arkaPlan.submit(() -> {
            try {
                istemci.seriPortBaslat(url, aktifPort, baud);
                SwingUtilities.invokeLater(() -> {
                    if (!erisimAcik) return;
                    okumaZamanlayicisi.start();
                    durumEtiketi.setText("● " + aktifPort + " @ " + baud + " baud");
                    durumEtiketi.setForeground(Tema.YESIL);
                });
            } catch (Exception ex) {
                SwingUtilities.invokeLater(() -> {
                    durumEtiketi.setText("● Bağlantı Hatası");
                    durumEtiketi.setForeground(Tema.KIRMIZI);
                });
                satirEkle("[HATA] Seri port dinleyicisi başlatılamadı: " + ex.getMessage());
            }
        });
    }

    /** Sunucu PC'deki COM port dinleyicisini durdurur ve portu serbest bırakır. */
    public void dinlemeyiDurdur(boolean sunucuyaBildir) {
        okumaZamanlayicisi.stop();
        String eskiPort = aktifPort;
        String eskiUrl = aktifApiUrl;
        durumEtiketi.setText("● Kapalı");
        durumEtiketi.setForeground(Tema.GRI_YAZI);
        if (sunucuyaBildir && eskiPort != null && !eskiPort.isBlank() && eskiUrl != null && !eskiUrl.isBlank()) {
            arkaPlan.submit(() -> {
                try {
                    istemci.seriPortDurdur(eskiUrl, eskiPort);
                } catch (Exception ignored) {
                }
            });
        }
    }

    /** Rezervasyon bittiğinde veya süre dolduğunda COM portunu serbest bırakıp paneli kilitler. */
    public void kilitle() {
        this.erisimAcik = false;
        dinlemeyiDurdur(true);
        aktifPort = "";
        sonSira = 0;
        bilesenleriAyarla(false);
        seriKonsol.setText("[BEKLEMEDE] Gerçek Arduino Serial Monitor çıktıları, aktif bir istasyon rezervasyonu yapıldığında açılır.\n");
    }

    public void kapat() {
        dinlemeyiDurdur(true);
        arkaPlan.shutdownNow();
    }

    public void satirEkle(String satir) {
        SwingUtilities.invokeLater(() -> {
            seriKonsol.append(satir + "\n");
            if (otomatikKaydir.isSelected()) {
                seriKonsol.setCaretPosition(seriKonsol.getDocument().getLength());
            }
        });
    }

    private void bilesenleriAyarla(boolean acik) {
        baudSecimi.setEnabled(acik);
        baslatButonu.setEnabled(acik);
        durdurButonu.setEnabled(acik);
        komutKutusu.setEnabled(acik);
        gonderButonu.setEnabled(acik);
    }

    private void seriPortuYokla() {
        if (!erisimAcik || aktifPort == null || aktifPort.isBlank()) {
            return;
        }
        String port = aktifPort;
        String url = aktifApiUrl;
        long sira = sonSira;
        arkaPlan.submit(() -> {
            try {
                UzaktanLabIstemci.SeriSonucu sonuc = istemci.seriPortOku(url, port, sira);
                if (sonuc.sonSira() > sonSira) {
                    sonSira = sonuc.sonSira();
                }
                List<String> satirlar = sonuc.satirlar();
                SwingUtilities.invokeLater(() -> {
                    if (!erisimAcik) return;
                    if (!satirlar.isEmpty()) {
                        for (String s : satirlar) {
                            seriKonsol.append(s + "\n");
                        }
                        if (otomatikKaydir.isSelected()) {
                            seriKonsol.setCaretPosition(seriKonsol.getDocument().getLength());
                        }
                    }
                    if (sonuc.calisiyor()) {
                        durumEtiketi.setText("● " + port + " @ " + sonuc.baudRate() + " baud");
                        durumEtiketi.setForeground(Tema.YESIL);
                    }
                });
            } catch (Exception ignored) {
                // Geçici ağ gecikmesi; sonraki döngüde yeniden dener
            }
        });
    }
}
