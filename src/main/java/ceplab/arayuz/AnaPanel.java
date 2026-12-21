package ceplab.arayuz;

import ceplab.model.CihazDurumu;
import ceplab.model.CihazOzeti;
import ceplab.model.Kullanici;
import ceplab.veritabani.ArizaDAO;
import ceplab.veritabani.CihazDAO;
import ceplab.veritabani.OduncDAO;
import ceplab.veritabani.RezervasyonDAO;

import javax.swing.*;
import java.awt.*;
import java.sql.SQLException;

/** Akademisyenin ana paneli: sayaçlar ve fotoğraflı cihaz türleri. */
public class AnaPanel extends TemelPanel {

    private final JPanel sayaclar = new JPanel(new GridLayout(1, 6, 12, 0));
    private final JPanel kartlar = new JPanel(new GridLayout(0, 3, 16, 16));

    private final CihazDAO cihazDAO = new CihazDAO();
    private final OduncDAO oduncDAO = new OduncDAO();
    private final RezervasyonDAO rezervasyonDAO = new RezervasyonDAO();
    private final ArizaDAO arizaDAO = new ArizaDAO();

    public AnaPanel(Kullanici kullanici) {
        super(kullanici, "Merhaba, " + kullanici.getAdSoyad(), "Laboratuvarın bugünkü durumu.");

        sayaclar.setOpaque(false);
        kartlar.setOpaque(false);

        JPanel orta = new JPanel(new BorderLayout(0, 18));
        orta.setOpaque(false);
        orta.add(sayaclar, BorderLayout.NORTH);

        JPanel turler = new JPanel(new BorderLayout(0, 12));
        turler.setOpaque(false);
        turler.add(Tema.altBaslik("Cihaz Türleri"), BorderLayout.NORTH);
        turler.add(CihazKarti.kartAlani(kartlar), BorderLayout.CENTER);
        orta.add(turler, BorderLayout.CENTER);

        icerikKoy(orta);
    }

    @Override
    public void yenile() {
        try {
            sayaclar.removeAll();
            sayaclar.add(Tema.sayiKarti("Toplam Cihaz", cihazDAO.cihazSayisi(null), Tema.YAZI));
            sayaclar.add(Tema.sayiKarti("Müsait", cihazDAO.cihazSayisi(CihazDurumu.MUSAIT), Tema.YESIL));
            sayaclar.add(Tema.sayiKarti("Öğrencide", cihazDAO.cihazSayisi(CihazDurumu.ODUNCTE), Tema.MAVI));
            sayaclar.add(Tema.sayiKarti("Ödünç Talebi", oduncDAO.bekleyenTalepSayisi(), Tema.TURUNCU));
            sayaclar.add(Tema.sayiKarti("Saat Talebi", rezervasyonDAO.bekleyenSayisi(), Tema.TURUNCU));
            sayaclar.add(Tema.sayiKarti("Açık Arıza", arizaDAO.acikArizaSayisi(), Tema.KIRMIZI));

            kartlar.removeAll();
            for (CihazOzeti ozet : cihazDAO.katalogGetir(null)) {
                kartlar.add(new CihazKarti(ozet));
            }
            revalidate();
            repaint();
        } catch (SQLException e) {
            hataGoster(e);
        }
    }
}
