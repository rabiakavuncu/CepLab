package ceplab.arayuz;

import ceplab.model.Kullanici;
import ceplab.model.Ogrenci;
import ceplab.veritabani.KullaniciDAO;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/** Akademisyen: öğrenci hesaplarını ekler, düzenler, aktif/pasif yapar. */
public class OgrencilerPaneli extends TemelPanel {

    private final KullaniciDAO kullaniciDAO = new KullaniciDAO();
    private final DefaultTableModel model = Tema.tabloModeli("Öğrenci No", "Ad Soyad", "Bölüm", "E-posta", "Hesap");
    private final JTable tablo = Tema.tablo(model);
    private List<Ogrenci> liste = new ArrayList<>();

    public OgrencilerPaneli(Kullanici kullanici) {
        super(kullanici, "Öğrenciler", "Öğrenci hesaplarını akademisyen açar ve ilk şifreyi verir. Öğrenci numarası kullanıcı adıdır.");

        JButton yeni = Tema.anaButon("+ Yeni Öğrenci");
        JButton duzenle = Tema.ikincilButon("Düzenle / Şifre Ver");
        JButton aktiflik = Tema.ikincilButon("Aktif / Pasif Yap");
        cubugaEkle(yeni);
        cubugaEkle(duzenle);
        cubugaEkle(aktiflik);

        yeni.addActionListener(e -> form(null));
        duzenle.addActionListener(e -> {
            int satir = seciliSatir(tablo);
            if (satir >= 0) {
                form(liste.get(satir));
            }
        });
        aktiflik.addActionListener(e -> aktiflikDegistir());

        DurumHucresi.uygula(tablo, 4);
        Tema.sutunGenislikleri(tablo, 110, 180, 200, 260, 80);
        icerikKoy(Tema.kaydirma(tablo));
    }

    @Override
    public void yenile() {
        try {
            liste = kullaniciDAO.ogrencileriGetir();
            model.setRowCount(0);
            for (Ogrenci o : liste) {
                model.addRow(new Object[]{o.getOgrenciNo(), o.getAdSoyad(), o.getBolum(), o.getEposta(),
                        o.isAktif() ? "Aktif" : "Pasif"});
            }
        } catch (Exception e) {
            hataGoster(e);
        }
    }

    /** ogrenci == null ise yeni kayıt, değilse düzenleme. */
    private void form(Ogrenci ogrenci) {
        JTextField no = new JTextField();
        JTextField adSoyad = new JTextField();
        JTextField bolum = new JTextField();
        JTextField eposta = new JTextField();
        JPasswordField sifre = new JPasswordField();
        if (ogrenci != null) {
            no.setText(ogrenci.getOgrenciNo());
            adSoyad.setText(ogrenci.getAdSoyad());
            bolum.setText(ogrenci.getBolum());
            eposta.setText(ogrenci.getEposta());
        }

        JPanel panel = new JPanel(new GridLayout(0, 2, 10, 8));
        panel.add(new JLabel("Öğrenci numarası *"));
        panel.add(no);
        panel.add(new JLabel("Ad soyad *"));
        panel.add(adSoyad);
        panel.add(new JLabel("Bölüm"));
        panel.add(bolum);
        panel.add(new JLabel("E-posta"));
        panel.add(eposta);
        panel.add(new JLabel(ogrenci == null ? "İlk şifre * (en az 6)" : "Yeni şifre (boşsa değişmez)"));
        panel.add(sifre);
        panel.setPreferredSize(new Dimension(520, 200));

        String baslik = ogrenci == null ? "Yeni Öğrenci" : "Öğrenciyi Düzenle";
        if (JOptionPane.showConfirmDialog(this, panel, baslik, JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) {
            return;
        }

        String sifreYazi = new String(sifre.getPassword());
        if (no.getText().trim().isEmpty() || adSoyad.getText().trim().isEmpty()) {
            uyar("Öğrenci numarası ve ad soyad boş olamaz.");
            return;
        }
        if ((ogrenci == null || !sifreYazi.isEmpty()) && sifreYazi.length() < 6) {
            uyar("Şifre en az 6 karakter olmalı.");
            return;
        }
        try {
            if (ogrenci == null) {
                kullaniciDAO.ogrenciEkle(no.getText().trim(), adSoyad.getText().trim(), bolum.getText().trim(),
                        eposta.getText().trim(), sifreYazi);
            } else {
                kullaniciDAO.ogrenciGuncelle(ogrenci.getId(), no.getText().trim(), adSoyad.getText().trim(),
                        bolum.getText().trim(), eposta.getText().trim(), sifreYazi);
            }
            yenile();
        } catch (Exception e) {
            hataGoster(e);
        }
    }

    private void aktiflikDegistir() {
        int satir = seciliSatir(tablo);
        if (satir < 0) {
            return;
        }
        Ogrenci o = liste.get(satir);
        String soru = o.isAktif()
                ? o.getAdSoyad() + " pasif yapılsın mı? (Giriş yapamaz, geçmiş kayıtları silinmez.)"
                : o.getAdSoyad() + " tekrar aktif yapılsın mı?";
        if (!onayAl(soru)) {
            return;
        }
        try {
            kullaniciDAO.aktiflikDegistir(o.getId(), !o.isAktif());
            yenile();
        } catch (Exception e) {
            hataGoster(e);
        }
    }
}
