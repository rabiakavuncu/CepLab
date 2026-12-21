package ceplab.uzaktanlab.arayuz;

import ceplab.arayuz.DurumHucresi;
import ceplab.arayuz.Tema;
import ceplab.arayuz.TemelPanel;
import ceplab.model.Kullanici;
import ceplab.uzaktanlab.model.KodYuklemeKaydi;
import ceplab.uzaktanlab.model.UzaktanIstasyon;
import ceplab.uzaktanlab.model.UzaktanRezervasyon;
import ceplab.uzaktanlab.veritabani.UzaktanLabDAO;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Akademisyenin Uzaktan Laboratuvar ekranı (sadece izleme ve bakım):
 *  - İstasyonların anlık durumu: kim kullanıyor, kalan süre.
 *  - İstasyonu bakıma alma / tekrar açma, bir öğrencinin oturumunu sonlandırma.
 *  - Bütün öğrencilerin kod yükleme ve oturum geçmişi.
 * İstasyon ekleme, port ayarı gibi işler SQL dosyasından yapılır; bu ekran bilerek sade tutuldu.
 */
public class UzaktanIstasyonlarPaneli extends TemelPanel {

    private final UzaktanLabDAO dao = new UzaktanLabDAO();

    private final DefaultTableModel istasyonModeli = Tema.tabloModeli(
            "Kod", "İstasyon", "Kart", "Port", "Durum", "Kullanan Öğrenci", "Kalan Süre");
    private final JTable istasyonTablosu = Tema.tablo(istasyonModeli);
    private List<UzaktanIstasyon> istasyonlar = new ArrayList<>();

    private final DefaultTableModel yuklemeModeli = Tema.tabloModeli(
            "Zaman", "Öğrenci", "İstasyon", "Dosya", "Sonuç");
    private final JTable yuklemeTablosu = Tema.tablo(yuklemeModeli);
    private List<KodYuklemeKaydi> yuklemeler = new ArrayList<>();

    private final DefaultTableModel oturumModeli = Tema.tabloModeli(
            "Başlangıç", "Bitiş", "Öğrenci", "İstasyon", "Süre", "Durum");
    private final JTable oturumTablosu = Tema.tablo(oturumModeli);

    /** Kalan süreler canlı görünsün diye, ekran açıkken 5 saniyede bir yenilenir. */
    private final Timer otomatikYenileme = new Timer(5000, e -> {
        if (isShowing()) {
            istasyonlariYenile();
        }
    });

    public UzaktanIstasyonlarPaneli(Kullanici kullanici) {
        super(kullanici, "Uzaktan Laboratuvar",
                "Uzaktan Arduino istasyonlarını izleyin, bakıma alın ve öğrencilerin karta ne yüklediğini görün.");

        JButton bakim = Tema.ikincilButon("Bakıma Al / Aktif Et");
        JButton sonlandir = Tema.tehlikeButon("Oturumu Sonlandır");
        JButton ciktiGoster = Tema.ikincilButon("Yükleme Çıktısını Gör");
        JButton yenile = Tema.ikincilButon("Yenile");
        cubugaEkle(bakim);
        cubugaEkle(sonlandir);
        cubugaEkle(ciktiGoster);
        cubugaEkle(yenile);

        bakim.addActionListener(e -> bakimDegistir());
        sonlandir.addActionListener(e -> oturumuSonlandir());
        ciktiGoster.addActionListener(e -> ciktiGoster());
        yenile.addActionListener(e -> yenile());

        DurumHucresi.uygula(istasyonTablosu, 4);
        DurumHucresi.uygula(yuklemeTablosu, 4);
        DurumHucresi.uygula(oturumTablosu, 5);
        Tema.sutunGenislikleri(istasyonTablosu, 125, 330, 150, 65, 100, 150, 90);
        Tema.sutunGenislikleri(yuklemeTablosu, 140, 170, 100, 220, 90);

        JTabbedPane sekmeler = new JTabbedPane();
        sekmeler.setFont(Tema.font(Font.BOLD, 14));
        sekmeler.addTab("  İstasyonlar  ", Tema.kaydirma(istasyonTablosu));
        sekmeler.addTab("  Kod Yüklemeleri  ", Tema.kaydirma(yuklemeTablosu));
        sekmeler.addTab("  Oturum Geçmişi  ", Tema.kaydirma(oturumTablosu));
        icerikKoy(sekmeler);

        otomatikYenileme.start();
    }

    @Override
    public void yenile() {
        istasyonlariYenile();
        try {
            yuklemeler = dao.sonYuklemeleriGetir(kullanici.getId(), true);   // true: tüm öğrenciler
            yuklemeModeli.setRowCount(0);
            for (KodYuklemeKaydi y : yuklemeler) {
                yuklemeModeli.addRow(new Object[]{Tema.tarihSaat(y.getYuklemeZamani()), y.getKullaniciAdi(),
                        y.getIstasyonKodu(), y.getDosyaAdi(), y.durumYazisi()});
            }

            oturumModeli.setRowCount(0);
            for (UzaktanRezervasyon r : dao.sonRezervasyonlariGetir(kullanici.getId(), true)) {
                oturumModeli.addRow(new Object[]{Tema.tarihSaat(r.getBaslangicZamani()), Tema.tarihSaat(r.getBitisZamani()),
                        r.getKullaniciAdi(), r.getIstasyonKodu(), r.getSureDakika() + " dk", r.durumYazisi()});
            }
        } catch (Exception e) {
            hataGoster(e);
        }
    }

    /** Sadece istasyon tablosunu yeniler (zamanlayıcı da bunu çağırır). Seçili satır korunur. */
    private void istasyonlariYenile() {
        int secili = istasyonTablosu.getSelectedRow();
        try {
            istasyonlar = dao.istasyonlariGetir();
            istasyonModeli.setRowCount(0);
            for (UzaktanIstasyon i : istasyonlar) {
                String durum;
                if (!i.isAktif()) {
                    durum = "Bakımda";
                } else if (i.musaitMi()) {
                    durum = "Müsait";
                } else {
                    durum = "Kullanımda";
                }
                istasyonModeli.addRow(new Object[]{i.getKod(), i.getAd(), i.getKartTipi(), i.getSeriPort(), durum,
                        i.musaitMi() ? "" : i.getAktifKullaniciAdi(), i.kalanSureYazisi()});
            }
            if (secili >= 0 && secili < istasyonModeli.getRowCount()) {
                istasyonTablosu.setRowSelectionInterval(secili, secili);
            }
        } catch (Exception e) {
            otomatikYenileme.stop();   // hata mesajı her 5 saniyede bir tekrar çıkmasın
            hataGoster(e);
        }
    }

    private UzaktanIstasyon seciliIstasyon() {
        int satir = seciliSatir(istasyonTablosu);
        return satir < 0 ? null : istasyonlar.get(satir);
    }

    private void bakimDegistir() {
        UzaktanIstasyon i = seciliIstasyon();
        if (i == null) {
            return;
        }
        boolean yeniDurum = !i.isAktif();
        String soru = yeniDurum
                ? i.getKod() + " tekrar kullanıma açılsın mı?"
                : i.getKod() + " bakıma alınsın mı? (Öğrenciler bu istasyonu rezerve edemez.)";
        if (!onayAl(soru)) {
            return;
        }
        try {
            dao.istasyonAktiflikDegistir(i.getId(), yeniDurum);
            istasyonlariYenile();
        } catch (Exception e) {
            hataGoster(e);
        }
    }

    private void oturumuSonlandir() {
        UzaktanIstasyon i = seciliIstasyon();
        if (i == null) {
            return;
        }
        if (i.getAktifRezervasyonId() == null) {
            uyar(i.getKod() + " şu an kimse tarafından kullanılmıyor.");
            return;
        }
        if (!onayAl(i.getAktifKullaniciAdi() + " adlı öğrencinin " + i.getKod() + " oturumu sonlandırılsın mı?")) {
            return;
        }
        try {
            // akademisyenMi = true: başkasının oturumunu da kapatabilir
            dao.oturumuBitir(i.getAktifRezervasyonId(), kullanici.getId(), true, "IPTAL");
            yenile();
        } catch (Exception e) {
            hataGoster(e);
        }
    }

    /** Kod Yüklemeleri sekmesinde seçili kaydın derleyici çıktısını gösterir. */
    private void ciktiGoster() {
        int satir = yuklemeTablosu.getSelectedRow();
        if (satir < 0) {
            uyar("\"Kod Yüklemeleri\" sekmesinden bir kayıt seçin.");
            return;
        }
        KodYuklemeKaydi y = yuklemeler.get(satir);
        JTextArea alan = new JTextArea(y.getCikti() == null ? "(çıktı yok)" : y.getCikti(), 18, 70);
        alan.setEditable(false);
        alan.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        JOptionPane.showMessageDialog(this, new JScrollPane(alan),
                y.getKullaniciAdi() + " — " + y.getDosyaAdi() + " (" + y.durumYazisi() + ")", JOptionPane.PLAIN_MESSAGE);
    }
}
