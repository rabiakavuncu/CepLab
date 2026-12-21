package ceplab.arayuz;

import javax.swing.*;
import java.awt.*;

/**
 * Arka planına fotoğraf çizen panel (giriş ekranının sol tarafı).
 * paintComponent'i ezerek: önce resmi paneli dolduracak şekilde çizer,
 * sonra üstüne yukarıdan aşağı koyulaşan bir renk geçişi (GradientPaint) ekler ki yazılar okunsun.
 */
public class ResimPaneli extends JPanel {

    private final Image resim;

    public ResimPaneli(String resimYolu) {
        this.resim = new ImageIcon(resimYolu).getImage();
        setOpaque(true);
        setBackground(Tema.LACIVERT);
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

        int g0 = getWidth();
        int y0 = getHeight();
        int rg = resim.getWidth(this);
        int ry = resim.getHeight(this);
        if (rg > 0 && ry > 0) {
            // Resmi oranını bozmadan, paneli tamamen kaplayacak kadar büyüt ve ortala.
            double oran = Math.max((double) g0 / rg, (double) y0 / ry);
            int w = (int) (rg * oran);
            int h = (int) (ry * oran);
            g2.drawImage(resim, (g0 - w) / 2, (y0 - h) / 2, w, h, this);
        }

        // Üstte yarı saydam, altta koyu lacivert renk geçişi.
        GradientPaint gecis = new GradientPaint(0, 0, new Color(30, 34, 54, 90), 0, y0, new Color(30, 34, 54, 245));
        g2.setPaint(gecis);
        g2.fillRect(0, 0, g0, y0);
        g2.dispose();
    }
}
