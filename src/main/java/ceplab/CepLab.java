package ceplab;

import ceplab.arayuz.BaglantiEkrani;
import ceplab.arayuz.GirisEkrani;
import ceplab.arayuz.Tema;
import ceplab.uzaktanlab.servis.ArduinoLabSunucu;

import javax.swing.SwingUtilities;

/**
 * Programın başlangıç noktası (main metodu).
 * Akış: MySQL bağlantı penceresi -> Giriş ekranı -> Ana pencere (rolüne göre).
 */
public class CepLab {

    public static void main(String[] args) {
        Tema.arayuzAyarla();

        // Uzaktan Arduino sunucusunu arka planda (0.0.0.0:8090) otomatik hazır hale getir.
        Thread sunucuThread = new Thread(ArduinoLabSunucu::baslatVeAl, "CepLab-AutoServer");
        sunucuThread.setDaemon(true);
        sunucuThread.start();

        // Swing ekranları her zaman Swing'in kendi iş parçacığında (EDT) açılmalıdır.
        SwingUtilities.invokeLater(() -> {
            BaglantiEkrani baglanti = new BaglantiEkrani();
            baglanti.setVisible(true);   // modal: kapanana kadar bekler

            if (baglanti.basariliMi()) {
                new GirisEkrani().setVisible(true);
            } else {
                System.exit(0);
            }
        });
    }
}
