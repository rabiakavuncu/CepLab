package ceplab.arayuz;

import ceplab.model.IslemHatasi;
import ceplab.model.Kullanici;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.sql.SQLException;

/**
 * Bütün içerik ekranlarının (Ana Panel, Cihazlar, Ödünç Talepleri...) ortak üst sınıfı.
 * Başlık alanını, buton çubuğunu ve hata mesajı gösterme işini burada bir kez yazdık;
 * alt sınıflar sadece kendi içeriklerini ve yenile() metodunu yazar.
 */
public abstract class TemelPanel extends JPanel implements Yenilenebilir {

    protected final Kullanici kullanici;
    protected final JPanel butonCubugu;

    public TemelPanel(Kullanici kullanici, String baslik, String aciklama) {
        this.kullanici = kullanici;
        setLayout(new BorderLayout(0, 16));
        setBackground(Tema.ARKA_PLAN);
        setBorder(new EmptyBorder(28, 32, 28, 32));

        JPanel ust = new JPanel(new BorderLayout(0, 14));
        ust.setOpaque(false);

        JPanel yazilar = new JPanel(new GridLayout(2, 1, 0, 4));
        yazilar.setOpaque(false);
        yazilar.add(Tema.baslik(baslik));
        yazilar.add(Tema.aciklama(aciklama));
        ust.add(yazilar, BorderLayout.NORTH);

        butonCubugu = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        butonCubugu.setOpaque(false);
        ust.add(butonCubugu, BorderLayout.SOUTH);

        add(ust, BorderLayout.NORTH);
    }

    /** Buton çubuğuna aralıklı şekilde eleman ekler. */
    protected void cubugaEkle(JComponent eleman) {
        if (butonCubugu.getComponentCount() > 0) {
            butonCubugu.add(Box.createHorizontalStrut(10));
        }
        butonCubugu.add(eleman);
    }

    /** Ekranın ortasına içerik koyar. */
    protected void icerikKoy(Component icerik) {
        add(icerik, BorderLayout.CENTER);
    }

    // ---------- Mesaj pencereleri ----------
    protected void bilgiVer(String mesaj) {
        JOptionPane.showMessageDialog(this, mesaj, "Bilgi", JOptionPane.INFORMATION_MESSAGE);
    }

    protected void uyar(String mesaj) {
        JOptionPane.showMessageDialog(this, mesaj, "Uyarı", JOptionPane.WARNING_MESSAGE);
    }

    protected boolean onayAl(String soru) {
        return JOptionPane.showConfirmDialog(this, soru, "Onay", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION;
    }

    /** Kural hatasıysa uyarı, veritabanı hatasıysa hata mesajı gösterir. */
    protected void hataGoster(Exception e) {
        if (e instanceof IslemHatasi) {
            uyar(e.getMessage());
        } else if (e instanceof SQLException) {
            JOptionPane.showMessageDialog(this, "Veritabanı hatası:\n" + e.getMessage(), "Hata", JOptionPane.ERROR_MESSAGE);
        } else {
            JOptionPane.showMessageDialog(this, "Beklenmeyen hata:\n" + e, "Hata", JOptionPane.ERROR_MESSAGE);
        }
    }

    /** Tablodan seçili satırın numarasını verir; seçim yoksa uyarır ve -1 döner. */
    protected int seciliSatir(JTable tablo) {
        int satir = tablo.getSelectedRow();
        if (satir < 0) {
            uyar("Lütfen önce listeden bir satır seçin.");
        }
        return satir;
    }

    /** Ana pencere bu panele her geçildiğinde yenile() çağrılır. */
    @Override
    public abstract void yenile();
}
