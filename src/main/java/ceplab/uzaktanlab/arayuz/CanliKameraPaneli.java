package ceplab.uzaktanlab.arayuz;

import ceplab.arayuz.Tema;
import ceplab.uzaktanlab.servis.UzaktanLabIstemci;

import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.BufferedInputStream;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * Fiziksel Arduino masasını canlı izlemek için harici kamera / IP Webcam akış paneli.
 * - MJPEG video akışlarını (IP Webcam /video, DroidCam /video, ESP32-CAM /stream)
 *   ve tek kare HTTP snapshot URL'lerini (shot.jpg, capture) destekler.
 * - Bağlantı yoksa sahte çizim/simülasyon göstermez; sade bir "Kamera bağlantısı bekleniyor" ekranı sunar.
 */
public class CanliKameraPaneli extends JPanel {

    private final UzaktanLabIstemci istemci;
    private final JLabel durumEtiketi = new JLabel("● Bekleniyor");
    private final JTextField urlKutusu = new JTextField();
    private final JButton baglanButonu = Tema.anaButon("Bağlan");
    private final JButton kesButonu = Tema.ikincilButon("Kes");
    private final GoruntuTuvali tuval = new GoruntuTuvali();

    private volatile boolean erisimAcik = false;
    private volatile boolean akisCalisiyor = false;
    private Thread akisThread;

    public CanliKameraPaneli(UzaktanLabIstemci istemci) {
        this.istemci = istemci;
        setLayout(new BorderLayout(0, 8));
        setBackground(Tema.BEYAZ);
        setBorder(new EmptyBorder(10, 10, 10, 10));

        JPanel ust = new JPanel(new BorderLayout(8, 0));
        ust.setOpaque(false);
        JLabel baslik = new JLabel("Canlı Kamera (IP Webcam / Video Stream)");
        baslik.setFont(Tema.font(Font.BOLD, 14));
        baslik.setForeground(Tema.YAZI);

        durumEtiketi.setFont(Tema.font(Font.BOLD, 12));
        durumEtiketi.setForeground(Tema.GRI_YAZI);

        ust.add(baslik, BorderLayout.WEST);
        ust.add(durumEtiketi, BorderLayout.EAST);

        JPanel urlCubugu = new JPanel(new BorderLayout(6, 0));
        urlCubugu.setOpaque(false);
        JLabel urlEtiket = new JLabel("Kamera URL:");
        urlEtiket.setFont(Tema.font(Font.PLAIN, 12));
        urlEtiket.setForeground(Tema.GRI_YAZI);

        urlKutusu.setFont(Tema.font(Font.PLAIN, 12));
        urlKutusu.setToolTipText("Örn: http://192.168.1.50:8080/video veya http://192.168.1.50:8080/shot.jpg");
        urlKutusu.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(0xCDD0DE), 1, true),
                new EmptyBorder(4, 8, 4, 8)));

        baglanButonu.setFont(Tema.font(Font.BOLD, 12));
        baglanButonu.setBorder(new EmptyBorder(5, 12, 5, 12));
        kesButonu.setFont(Tema.font(Font.BOLD, 12));
        kesButonu.setBorder(new EmptyBorder(5, 10, 5, 10));

        JPanel sagButonlar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        sagButonlar.setOpaque(false);
        sagButonlar.add(baglanButonu);
        sagButonlar.add(kesButonu);

        urlCubugu.add(urlEtiket, BorderLayout.WEST);
        urlCubugu.add(urlKutusu, BorderLayout.CENTER);
        urlCubugu.add(sagButonlar, BorderLayout.EAST);

        baglanButonu.addActionListener(e -> baglanTiklandi());
        urlKutusu.addActionListener(e -> baglanTiklandi());
        kesButonu.addActionListener(e -> {
            akisiDurdur();
            tuval.setKare(null);
            tuval.setDurumMesaji("Kamera bağlantısı bekleniyor",
                    "IP kamera / telefon kamera URL'si (örn. http://192.168.1.50:8080/video) girip Bağlan'a basın.");
            durumEtiketi.setText("● Bağlı Değil");
            durumEtiketi.setForeground(Tema.GRI_YAZI);
        });

        add(ust, BorderLayout.NORTH);
        add(tuval, BorderLayout.CENTER);
        add(urlCubugu, BorderLayout.SOUTH);

        kilitle("Canlı kamera bağlantısı için önce bir Arduino istasyonu rezerve edin.");
    }

    /** Rezervasyon aktif olunca kamera URL girişini açar (varsa kayıtlı URL'yi gösterir). */
    public void erisimiAc(String kayitliUrl) {
        this.erisimAcik = true;
        urlKutusu.setEnabled(true);
        baglanButonu.setEnabled(true);
        kesButonu.setEnabled(true);
        if (kayitliUrl != null && !kayitliUrl.isBlank()
                && !kayitliUrl.contains("/api/v1/remote-lab/camera")
                && urlKutusu.getText().trim().isEmpty()) {
            urlKutusu.setText(kayitliUrl.trim());
        }
        if (!akisCalisiyor) {
            tuval.setDurumMesaji("Kamera bağlantısı bekleniyor",
                    "IP Webcam / DroidCam URL'si (örn. http://192.168.1.50:8080/video) girip Bağlan'a basın.");
            durumEtiketi.setText("● Bekleniyor");
            durumEtiketi.setForeground(Tema.GRI_YAZI);
        }
    }

    /** Rezervasyon bittiğinde kamera akışını kapatır ve alanı kilitler. */
    public void kilitle(String altMesaj) {
        this.erisimAcik = false;
        akisiDurdur();
        urlKutusu.setEnabled(false);
        baglanButonu.setEnabled(false);
        kesButonu.setEnabled(false);
        tuval.setKare(null);
        tuval.setDurumMesaji("Kamera bağlantısı bekleniyor", altMesaj);
        durumEtiketi.setText("● Bekleniyor");
        durumEtiketi.setForeground(Tema.GRI_YAZI);
    }

    public void kapat() {
        akisiDurdur();
    }

    private void baglanTiklandi() {
        if (!erisimAcik) {
            return;
        }
        String url = urlKutusu.getText().trim();
        if (url.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Lütfen harici kamera / IP Webcam adresini girin.\nÖrnek: http://192.168.1.50:8080/video veya /shot.jpg",
                    "Kamera URL Gerekli", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            url = "http://" + url;
            urlKutusu.setText(url);
        }
        akisiBaslat(url);
    }

    private void akisiBaslat(String urlMetni) {
        akisiDurdur();
        akisCalisiyor = true;
        durumEtiketi.setText("● Bağlanıyor...");
        durumEtiketi.setForeground(Tema.TURUNCU);
        tuval.setDurumMesaji("Kameraya bağlanılıyor...", urlMetni);

        akisThread = new Thread(() -> {
            try {
                HttpURLConnection baglanti = (HttpURLConnection) new URL(urlMetni).openConnection();
                baglanti.setConnectTimeout(4000);
                baglanti.setReadTimeout(6000);
                baglanti.connect();

                String contentType = baglanti.getContentType();
                if (contentType != null && contentType.toLowerCase().contains("multipart")) {
                    // Canlı MJPEG video akışı (IP Webcam /video, DroidCam, ESP32-CAM)
                    mjpegOku(baglanti.getInputStream());
                } else {
                    baglanti.disconnect();
                    // Tek kare snapshot URL'si (shot.jpg, capture.png vb.)
                    snapshotDongusu(urlMetni);
                }
            } catch (Exception e) {
                if (akisCalisiyor) {
                    SwingUtilities.invokeLater(() -> {
                        durumEtiketi.setText("● Bağlanılamadı");
                        durumEtiketi.setForeground(Tema.KIRMIZI);
                        tuval.setKare(null);
                        tuval.setDurumMesaji("Kamera bağlantısı bekleniyor",
                                "Bağlanılamadı (" + e.getMessage() + ")");
                    });
                }
            } finally {
                akisCalisiyor = false;
            }
        }, "CepLab-Kamera-Stream");
        akisThread.setDaemon(true);
        akisThread.start();
    }

    /** MJPEG akışındaki JPEG karelerini (FF D8 ... FF D9) gerçek zamanlı olarak ayıklayıp ekrana basar. */
    private void mjpegOku(InputStream rawIn) throws Exception {
        try (BufferedInputStream in = new BufferedInputStream(rawIn, 32768)) {
            ByteArrayOutputStream jpeg = new ByteArrayOutputStream(65536);
            boolean kareIcinde = false;
            int onceki = -1;
            int b;
            while (akisCalisiyor && erisimAcik && (b = in.read()) != -1) {
                if (!kareIcinde) {
                    if (onceki == 0xFF && b == 0xD8) {
                        kareIcinde = true;
                        jpeg.reset();
                        jpeg.write(0xFF);
                        jpeg.write(0xD8);
                    }
                } else {
                    jpeg.write(b);
                    if (onceki == 0xFF && b == 0xD9) {
                        kareIcinde = false;
                        byte[] data = jpeg.toByteArray();
                        BufferedImage img = ImageIO.read(new ByteArrayInputStream(data));
                        if (img != null) {
                            kareGoster(img);
                        }
                    }
                }
                onceki = b;
            }
        }
    }

    private void snapshotDongusu(String urlMetni) {
        while (akisCalisiyor && erisimAcik) {
            try {
                BufferedImage img = istemci.kameraKaresiAl(urlMetni);
                if (img != null) {
                    kareGoster(img);
                } else {
                    SwingUtilities.invokeLater(() -> {
                        if (akisCalisiyor) {
                            durumEtiketi.setText("● Görüntü Alınamadı");
                            durumEtiketi.setForeground(Tema.KIRMIZI);
                        }
                    });
                }
                Thread.sleep(250);
            } catch (InterruptedException ie) {
                Thread.currentThread().interrupt();
                break;
            } catch (Exception e) {
                SwingUtilities.invokeLater(() -> {
                    if (akisCalisiyor) {
                        durumEtiketi.setText("● Akış Hatası");
                        durumEtiketi.setForeground(Tema.KIRMIZI);
                    }
                });
                try {
                    Thread.sleep(1000);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }
    }

    private void kareGoster(BufferedImage img) {
        SwingUtilities.invokeLater(() -> {
            if (!akisCalisiyor || !erisimAcik) {
                return;
            }
            tuval.setKare(img);
            durumEtiketi.setText("● CANLI");
            durumEtiketi.setForeground(Tema.YESIL);
        });
    }

    private void akisiDurdur() {
        akisCalisiyor = false;
        if (akisThread != null) {
            akisThread.interrupt();
            akisThread = null;
        }
    }

    private static class GoruntuTuvali extends JPanel {
        private BufferedImage kare;
        private String anaMesaj = "Kamera bağlantısı bekleniyor";
        private String altMesaj = "";

        GoruntuTuvali() {
            setBackground(new Color(0x111524));
            setPreferredSize(new Dimension(420, 140));
            setMinimumSize(new Dimension(0, 0));
        }

        void setKare(BufferedImage img) {
            this.kare = img;
            repaint();
        }

        void setDurumMesaji(String ana, String alt) {
            this.anaMesaj = ana;
            this.altMesaj = alt == null ? "" : alt;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();

            if (kare != null) {
                double oran = Math.min((double) w / kare.getWidth(), (double) h / kare.getHeight());
                int cw = (int) Math.round(kare.getWidth() * oran);
                int ch = (int) Math.round(kare.getHeight() * oran);
                int x = (w - cw) / 2;
                int y = (h - ch) / 2;
                g2.drawImage(kare, x, y, cw, ch, null);
            } else {
                g2.setColor(new Color(0x181D31));
                g2.fillRoundRect(14, 14, Math.max(0, w - 28), Math.max(0, h - 28), 12, 12);
                g2.setColor(new Color(0x2F3757));
                g2.drawRoundRect(14, 14, Math.max(0, w - 28), Math.max(0, h - 28), 12, 12);

                g2.setColor(new Color(0xCBD5E1));
                g2.setFont(Tema.font(Font.BOLD, 14));
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(anaMesaj, (w - fm.stringWidth(anaMesaj)) / 2, h / 2 - 6);

                if (!altMesaj.isEmpty()) {
                    g2.setFont(Tema.font(Font.PLAIN, 12));
                    g2.setColor(new Color(0x7E87A8));
                    FontMetrics fm2 = g2.getFontMetrics();
                    String goster = altMesaj;
                    if (fm2.stringWidth(goster) > w - 48 && goster.length() > 20) {
                        goster = goster.substring(0, Math.min(goster.length(), 68)) + "...";
                    }
                    g2.drawString(goster, (w - fm2.stringWidth(goster)) / 2, h / 2 + 18);
                }
            }
            g2.dispose();
        }
    }
}
