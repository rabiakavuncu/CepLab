package ceplab.arayuz;

import ceplab.model.Ariza;
import ceplab.model.Kullanici;
import ceplab.veritabani.ArizaDAO;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/** Akademisyen: arıza kayıtlarını görür, onarılan cihazı "çözüldü" yapar. */
public class ArizalarPaneli extends TemelPanel {

    private final ArizaDAO arizaDAO = new ArizaDAO();
    private final JCheckBox sadeceAcik = new JCheckBox("Sadece açık arızalar", true);
    private final DefaultTableModel model = Tema.tabloModeli(
            "Cihaz", "Kod", "Bildiren", "Açıklama", "Bildirim", "Durum", "Çözüm Notu");
    private final JTable tablo = Tema.tablo(model);
    private List<Ariza> liste = new ArrayList<>();

    public ArizalarPaneli(Kullanici kullanici) {
        super(kullanici, "Arızalar", "Arızalı cihazlar ödünç verilemez ve rezerve edilemez. Onarılınca çözüldü yapın.");

        JButton coz = Tema.anaButon("Çözüldü Olarak İşaretle");
        sadeceAcik.setOpaque(false);
        sadeceAcik.setFont(Tema.font(Font.PLAIN, 14));
        cubugaEkle(coz);
        cubugaEkle(sadeceAcik);

        sadeceAcik.addActionListener(e -> yenile());
        coz.addActionListener(e -> coz());

        DurumHucresi.uygula(tablo, 5);
        Tema.sutunGenislikleri(tablo, 160, 70, 150, 280, 135, 80, 180);
        icerikKoy(Tema.kaydirma(tablo));
    }

    @Override
    public void yenile() {
        try {
            liste = arizaDAO.arizalariGetir(sadeceAcik.isSelected());
            model.setRowCount(0);
            for (Ariza a : liste) {
                model.addRow(new Object[]{a.getCihazAdi(), a.getCihazKodu(), a.getBildiren(), a.getAciklama(),
                        Tema.tarihSaat(a.getBildirimTarihi()), a.getDurumYazisi(), a.getCozumNotu()});
            }
        } catch (Exception e) {
            hataGoster(e);
        }
    }

    private void coz() {
        int satir = seciliSatir(tablo);
        if (satir < 0) {
            return;
        }
        Ariza a = liste.get(satir);
        String not = JOptionPane.showInputDialog(this, "Ne yapıldı? (ör. sigortası değiştirildi)",
                "Arıza Çözüldü - " + a.getCihazKodu(), JOptionPane.QUESTION_MESSAGE);
        if (not == null) {
            return;
        }
        try {
            arizaDAO.coz(a.getId(), not.trim());
            bilgiVer(a.getCihazKodu() + " tekrar müsait.");
            yenile();
        } catch (Exception e) {
            hataGoster(e);
        }
    }
}
