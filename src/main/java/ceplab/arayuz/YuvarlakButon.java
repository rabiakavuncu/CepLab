package ceplab.arayuz;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/**
 * Köşeleri yuvarlatılmış, düz renkli buton.
 * JButton'dan kalıtım alır ve paintComponent metodunu ezerek (override) kendimiz çizeriz.
 */
public class YuvarlakButon extends JButton {

    private final Color zemin;
    private final Color yaziRengi;

    public YuvarlakButon(String yazi, Color zemin, Color yaziRengi) {
        super(yazi);
        this.zemin = zemin;
        this.yaziRengi = yaziRengi;
        setForeground(yaziRengi);
        setFont(Tema.font(Font.BOLD, 14));
        setContentAreaFilled(false);   // Swing'in kendi arka planını çizmesin
        setBorderPainted(false);
        setFocusPainted(false);
        setBorder(new EmptyBorder(9, 18, 9, 18));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        Color renk = zemin;
        if (!isEnabled()) {
            renk = new Color(0xE4E5EC);
        } else if (getModel().isPressed()) {
            renk = zemin.darker();
        } else if (getModel().isRollover()) {
            renk = karistir(zemin, Color.BLACK, 0.08);
        }
        g2.setColor(renk);
        g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
        g2.dispose();

        setForeground(isEnabled() ? yaziRengi : Tema.GRI_YAZI);
        super.paintComponent(g);   // yazıyı Swing çizsin
    }

    /** İki rengi verilen oranda karıştırır (fare üstündeyken biraz koyulaştırmak için). */
    private static Color karistir(Color a, Color b, double oran) {
        int r = (int) (a.getRed() * (1 - oran) + b.getRed() * oran);
        int gr = (int) (a.getGreen() * (1 - oran) + b.getGreen() * oran);
        int bl = (int) (a.getBlue() * (1 - oran) + b.getBlue() * oran);
        return new Color(r, gr, bl);
    }
}
