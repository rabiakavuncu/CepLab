package ceplab.arayuz;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.*;

/**
 * Tablolardaki hücreleri çizen sınıf. "Durum" sütunundaki yazıyı renkli ve kalın gösterir,
 * diğer sütunlara biraz iç boşluk verir.
 */
public class DurumHucresi extends DefaultTableCellRenderer {

    private final int durumSutunu;

    public DurumHucresi(int durumSutunu) {
        this.durumSutunu = durumSutunu;
    }

    @Override
    public Component getTableCellRendererComponent(JTable tablo, Object deger, boolean secili,
                                                   boolean odak, int satir, int sutun) {
        super.getTableCellRendererComponent(tablo, deger, secili, false, satir, sutun);
        setBorder(new EmptyBorder(0, 12, 0, 8));
        if (sutun == durumSutunu) {
            setFont(Tema.font(Font.BOLD, 13));
            setForeground(Tema.durumRengi(deger == null ? null : deger.toString()));
        } else {
            setFont(Tema.font(Font.PLAIN, 14));
            setForeground(Tema.YAZI);
        }
        if (!secili) {
            setBackground(satir % 2 == 0 ? Tema.BEYAZ : new Color(0xFAFAFD));
        }
        return this;
    }

    /** Tablonun tüm sütunlarına bu çiziciyi bağlar. */
    public static void uygula(JTable tablo, int durumSutunu) {
        DurumHucresi cizici = new DurumHucresi(durumSutunu);
        for (int i = 0; i < tablo.getColumnCount(); i++) {
            tablo.getColumnModel().getColumn(i).setCellRenderer(cizici);
        }
    }
}
