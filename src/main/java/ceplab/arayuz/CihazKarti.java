package ceplab.arayuz;

import ceplab.model.CihazOzeti;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.*;

/** Fotoğraflı cihaz kartı: resim, ad, kategori, "3 / 5 müsait" etiketi ve isteğe bağlı butonlar. */
public class CihazKarti extends JPanel {

    public static final int RESIM_GENISLIK = 240;
    public static final int RESIM_YUKSEKLIK = 160;

    private final JPanel butonlar;

    public CihazKarti(CihazOzeti ozet) {
        setLayout(new BorderLayout(0, 10));
        setBackground(Tema.BEYAZ);
        setBorder(BorderFactory.createCompoundBorder(new LineBorder(Tema.CIZGI, 1, true), new EmptyBorder(12, 12, 12, 12)));

        // Fotoğraf
        JLabel resim = new JLabel();
        resim.setHorizontalAlignment(SwingConstants.CENTER);
        resim.setPreferredSize(new Dimension(RESIM_GENISLIK, RESIM_YUKSEKLIK));
        ImageIcon ikon = Tema.resim(ozet.getFotograf(), RESIM_GENISLIK, RESIM_YUKSEKLIK);
        if (ikon != null) {
            resim.setIcon(ikon);
        } else {
            resim.setText("Fotoğraf yok");
            resim.setForeground(Tema.GRI_YAZI);
            resim.setOpaque(true);
            resim.setBackground(Tema.ARKA_PLAN);
        }
        add(resim, BorderLayout.NORTH);

        // Yazılar
        JPanel yazilar = new JPanel();
        yazilar.setLayout(new BoxLayout(yazilar, BoxLayout.Y_AXIS));
        yazilar.setOpaque(false);

        JLabel ad = new JLabel(ozet.getAd());
        ad.setFont(Tema.font(Font.BOLD, 16));
        ad.setForeground(Tema.YAZI);
        yazilar.add(ad);
        yazilar.add(Box.createVerticalStrut(2));

        String turYazisi = ozet.demirbasMi() ? "Demirbaş" : "Taşınabilir";
        yazilar.add(Tema.aciklama(ozet.getKategori() + "  ·  " + turYazisi));
        yazilar.add(Box.createVerticalStrut(8));

        JLabel rozet = new JLabel(ozet.getMusait() + " / " + ozet.getToplam() + " müsait");
        rozet.setFont(Tema.font(Font.BOLD, 13));
        rozet.setOpaque(true);
        rozet.setBorder(new EmptyBorder(3, 8, 3, 8));
        if (ozet.getMusait() > 0) {
            rozet.setBackground(new Color(0xE3F4EB));
            rozet.setForeground(Tema.YESIL);
        } else {
            rozet.setBackground(new Color(0xFBE9E6));
            rozet.setForeground(Tema.KIRMIZI);
        }
        yazilar.add(rozet);
        add(yazilar, BorderLayout.CENTER);

        butonlar = new JPanel(new GridLayout(1, 0, 8, 0));
        butonlar.setOpaque(false);
        add(butonlar, BorderLayout.SOUTH);
    }

    public void butonEkle(JButton buton) {
        butonlar.add(buton);
    }

    /** Kartları 3'erli satırlar halinde dizen, kaydırılabilir bir alan oluşturur. */
    public static JScrollPane kartAlani(JPanel kartlar) {
        JPanel dis = new JPanel(new BorderLayout());
        dis.setBackground(Tema.ARKA_PLAN);
        dis.add(kartlar, BorderLayout.NORTH);   // kartlar yukarı yaslansın, uzamasın
        JScrollPane kaydirma = new JScrollPane(dis);
        kaydirma.setBorder(null);
        kaydirma.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        kaydirma.getVerticalScrollBar().setUnitIncrement(16);
        return kaydirma;
    }
}
