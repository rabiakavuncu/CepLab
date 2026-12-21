package ceplab.uzaktanlab.servis;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

/**
 * Sunucu bilgisayardaki gerçek fiziksel COM portunu (Arduino Serial.print / Serial.println)
 * dinleyen ve yazan yönetici.
 * - Harici native kütüphane gerektirmez (Windows'ta .NET System.IO.Ports.SerialPort,
 *   diğer sistemlerde arduino-cli monitor kullanır).
 * - Kod yüklemesi (arduino-cli upload) başlamadan önce COM portunu temizce serbest bırakır,
 *   yükleme bitince otomatik olarak yeniden başlatır.
 */
public class GercekSeriPortYoneticisi {

    public record SeriSatir(long sira, String metin) {}

    private static final DateTimeFormatter SAAT_FMT = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final String DURDUR_KOMUTU = "__CEPLAB_STOP__";

    private final Map<String, PortOturumu> oturumlar = new ConcurrentHashMap<>();

    private static class PortOturumu {
        final String port;
        final Object kilit = new Object();
        final Deque<SeriSatir> tampon = new ArrayDeque<>();
        long sayac = 0;
        volatile boolean calisiyor = false;
        volatile int baudRate = 9600;
        Process islem;
        BufferedWriter yazici;
        Thread okuyucuThread;

        PortOturumu(String port) {
            this.port = port;
        }

        void satirEkle(String metin) {
            synchronized (tampon) {
                sayac++;
                String zamanli = "[" + LocalTime.now().format(SAAT_FMT) + "] " + metin;
                tampon.addLast(new SeriSatir(sayac, zamanli));
                while (tampon.size() > 500) {
                    tampon.removeFirst();
                }
            }
        }
    }

    private PortOturumu oturumAl(String port) {
        String anahtar = normalizePort(port);
        return oturumlar.computeIfAbsent(anahtar, PortOturumu::new);
    }

    /** Belirtilen COM portunda gerçek seri port dinleyicisini başlatır (veya baud rate değiştirir). */
    public void baslat(String port, int baudRate) {
        String p = normalizePort(port);
        if (p.isEmpty()) {
            return;
        }
        int gecerliBaud = baudRate > 0 ? baudRate : 9600;
        PortOturumu oturum = oturumAl(p);

        synchronized (oturum.kilit) {
            if (oturum.calisiyor && oturum.baudRate == gecerliBaud && oturum.islem != null && oturum.islem.isAlive()) {
                return;
            }
            icDurdur(oturum, false);
            oturum.baudRate = gecerliBaud;

            try {
                ProcessBuilder pb = okuyucuSureciOlustur(p, gecerliBaud);
                pb.redirectErrorStream(true);
                Process proc = pb.start();
                oturum.islem = proc;
                oturum.yazici = new BufferedWriter(new OutputStreamWriter(proc.getOutputStream(), StandardCharsets.UTF_8));
                oturum.calisiyor = true;

                Thread t = new Thread(() -> ciktiOku(oturum, proc), "CepLab-Serial-" + p);
                t.setDaemon(true);
                oturum.okuyucuThread = t;
                t.start();
            } catch (Exception e) {
                oturum.calisiyor = false;
                oturum.satirEkle("[SERI PORT HATA] " + p + " açılamadı: " + e.getMessage());
            }
        }
    }

    /**
     * Kod yükleme öncesi COM portunu geçici olarak kapatır ve Windows port kilidinin
     * tamamen serbest kalmasını bekler. Önceden açıksa eski baud rate'i, kapalıysa -1 döner.
     */
    public int yuklemeIcinDurdur(String port) {
        String p = normalizePort(port);
        if (p.isEmpty()) {
            return -1;
        }
        PortOturumu oturum = oturumlar.get(p);
        if (oturum == null) {
            return -1;
        }
        synchronized (oturum.kilit) {
            boolean aktifti = oturum.calisiyor || (oturum.islem != null && oturum.islem.isAlive());
            int eskiBaud = oturum.baudRate;
            if (aktifti) {
                oturum.satirEkle("[SERI PORT] Kod yüklemesi için " + p + " geçici olarak serbest bırakılıyor...");
                icDurdur(oturum, true);
                return eskiBaud;
            }
            return -1;
        }
    }

    /** Belirtilen COM portunun dinleyicisini tamamen kapatır. */
    public void durdur(String port) {
        String p = normalizePort(port);
        if (p.isEmpty()) {
            return;
        }
        PortOturumu oturum = oturumlar.get(p);
        if (oturum == null) {
            return;
        }
        synchronized (oturum.kilit) {
            if (oturum.calisiyor || (oturum.islem != null && oturum.islem.isAlive())) {
                icDurdur(oturum, false);
                oturum.satirEkle("[SERI PORT] " + p + " bağlantısı kapatıldı.");
            }
        }
    }

    /** Aktif tüm COM portlarını kapatır (sunucu kapanırken). */
    public void tumunuDurdur() {
        for (String p : new ArrayList<>(oturumlar.keySet())) {
            durdur(p);
        }
    }

    /** Fiziksel Arduino'ya seri port üzerinden veri (TX) gönderir. */
    public boolean gonder(String port, String mesaj) {
        String p = normalizePort(port);
        if (p.isEmpty() || mesaj == null) {
            return false;
        }
        PortOturumu oturum = oturumlar.get(p);
        if (oturum == null) {
            return false;
        }
        synchronized (oturum.kilit) {
            if (!oturum.calisiyor || oturum.yazici == null || oturum.islem == null || !oturum.islem.isAlive()) {
                oturum.satirEkle("[SERI PORT UYARI] Veri gönderilemedi — " + p + " bağlı değil.");
                return false;
            }
            try {
                oturum.yazici.write(mesaj);
                oturum.yazici.newLine();
                oturum.yazici.flush();
                oturum.satirEkle(">> TX: " + mesaj);
                return true;
            } catch (IOException e) {
                oturum.satirEkle("[SERI PORT HATA] TX gönderilemedi: " + e.getMessage());
                return false;
            }
        }
    }

    public List<SeriSatir> yeniSatirlar(String port, long sonSira) {
        String p = normalizePort(port);
        if (p.isEmpty()) {
            return List.of();
        }
        PortOturumu oturum = oturumlar.get(p);
        if (oturum == null) {
            return List.of();
        }
        List<SeriSatir> sonuc = new ArrayList<>();
        synchronized (oturum.tampon) {
            for (SeriSatir s : oturum.tampon) {
                if (s.sira() > sonSira) {
                    sonuc.add(s);
                }
            }
        }
        return sonuc;
    }

    public boolean calisiyorMu(String port) {
        PortOturumu o = oturumlar.get(normalizePort(port));
        return o != null && o.calisiyor && o.islem != null && o.islem.isAlive();
    }

    public int aktifBaud(String port) {
        PortOturumu o = oturumlar.get(normalizePort(port));
        return o == null ? 9600 : o.baudRate;
    }

    public void sistemMesajiEkle(String port, String mesaj) {
        String p = normalizePort(port);
        if (!p.isEmpty()) {
            oturumAl(p).satirEkle(mesaj);
        }
    }

    private void icDurdur(PortOturumu oturum, boolean yuklemeBeklemesi) {
        oturum.calisiyor = false;
        if (oturum.yazici != null) {
            try {
                oturum.yazici.write(DURDUR_KOMUTU);
                oturum.yazici.newLine();
                oturum.yazici.flush();
            } catch (IOException ignored) {
            }
            try {
                oturum.yazici.close();
            } catch (IOException ignored) {
            }
            oturum.yazici = null;
        }
        if (oturum.islem != null) {
            try {
                if (!oturum.islem.waitFor(900, TimeUnit.MILLISECONDS)) {
                    oturum.islem.destroyForcibly();
                    oturum.islem.waitFor(500, TimeUnit.MILLISECONDS);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            oturum.islem = null;
        }
        if (yuklemeBeklemesi) {
            // Windows'un USB-Seri port tutamacını tamamen serbest bırakması için kısa bekleme
            try {
                Thread.sleep(450);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    private void ciktiOku(PortOturumu oturum, Process proc) {
        try (BufferedReader br = new BufferedReader(new InputStreamReader(proc.getInputStream(), StandardCharsets.UTF_8))) {
            String satir;
            while ((satir = br.readLine()) != null) {
                if (satir.equals("__CEPLAB_SERIAL_READY__")) {
                    oturum.satirEkle("[SERI PORT] " + oturum.port + " @ " + oturum.baudRate + " baud bağlandı.");
                } else if (satir.startsWith("__CEPLAB_SERIAL_ERR__:")) {
                    oturum.satirEkle("[SERI PORT HATA] " + satir.substring("__CEPLAB_SERIAL_ERR__:".length()).trim());
                } else if (!satir.isEmpty()) {
                    oturum.satirEkle(satir);
                }
            }
        } catch (IOException ignored) {
            // Port kasıtlı olarak kapatıldı
        } finally {
            synchronized (oturum.kilit) {
                if (oturum.islem == proc) {
                    oturum.calisiyor = false;
                }
            }
        }
    }

    private ProcessBuilder okuyucuSureciOlustur(String port, int baudRate) {
        boolean windows = System.getProperty("os.name", "").toLowerCase().contains("win");
        if (windows) {
            String guvenliPort = port.replace("'", "");
            String psScript = ""
                    + "[Console]::OutputEncoding = [System.Text.Encoding]::UTF8\n"
                    + "[Console]::InputEncoding  = [System.Text.Encoding]::UTF8\n"
                    + "$sp = New-Object System.IO.Ports.SerialPort '" + guvenliPort + "', " + baudRate + ", 'None', 8, 'One'\n"
                    + "$sp.Encoding = [System.Text.Encoding]::UTF8\n"
                    + "$sp.DtrEnable = $true\n"
                    + "$sp.RtsEnable = $true\n"
                    + "$sp.ReadTimeout = 150\n"
                    + "$sp.WriteTimeout = 500\n"
                    + "try {\n"
                    + "  $sp.Open()\n"
                    + "  [Console]::WriteLine('__CEPLAB_SERIAL_READY__')\n"
                    + "  [Console]::Out.Flush()\n"
                    + "  $buf = ''\n"
                    + "  $lastData = [Environment]::TickCount\n"
                    + "  $txTask = [Console]::In.ReadLineAsync()\n"
                    + "  while ($sp.IsOpen) {\n"
                    + "    if ($txTask.IsCompleted) {\n"
                    + "      $tx = $txTask.Result\n"
                    + "      if ($null -eq $tx -or $tx -eq '" + DURDUR_KOMUTU + "') { break }\n"
                    + "      try { $sp.WriteLine($tx) } catch {}\n"
                    + "      $txTask = [Console]::In.ReadLineAsync()\n"
                    + "    }\n"
                    + "    if ($sp.BytesToRead -gt 0) {\n"
                    + "      $chunk = $sp.ReadExisting()\n"
                    + "      if ($chunk) {\n"
                    + "        $buf += $chunk\n"
                    + "        $lastData = [Environment]::TickCount\n"
                    + "        while ($buf.Contains(\"`n\")) {\n"
                    + "          $idx = $buf.IndexOf(\"`n\")\n"
                    + "          $line = $buf.Substring(0, $idx).TrimEnd(\"`r\")\n"
                    + "          $buf = $buf.Substring($idx + 1)\n"
                    + "          [Console]::WriteLine($line)\n"
                    + "          [Console]::Out.Flush()\n"
                    + "        }\n"
                    + "      }\n"
                    + "    } else {\n"
                    + "      if ($buf.Length -gt 0 -and ([Environment]::TickCount - $lastData) -gt 400) {\n"
                    + "        [Console]::WriteLine($buf.TrimEnd(\"`r\"))\n"
                    + "        [Console]::Out.Flush()\n"
                    + "        $buf = ''\n"
                    + "      }\n"
                    + "      Start-Sleep -Milliseconds 35\n"
                    + "    }\n"
                    + "  }\n"
                    + "} catch {\n"
                    + "  [Console]::WriteLine('__CEPLAB_SERIAL_ERR__:' + $_.Exception.Message)\n"
                    + "  [Console]::Out.Flush()\n"
                    + "} finally {\n"
                    + "  try { if ($sp -and $sp.IsOpen) { $sp.Close() } } catch {}\n"
                    + "  try { if ($sp) { $sp.Dispose() } } catch {}\n"
                    + "}\n";

            String encoded = Base64.getEncoder().encodeToString(psScript.getBytes(StandardCharsets.UTF_16LE));
            return new ProcessBuilder("powershell.exe", "-NoProfile", "-NonInteractive", "-EncodedCommand", encoded);
        }
        return new ProcessBuilder("arduino-cli", "monitor", "-p", port, "--config", "baudrate=" + baudRate);
    }

    private static String normalizePort(String port) {
        return port == null ? "" : port.trim();
    }
}
