package ceplab.uzaktanlab.servis;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.NetworkInterface;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * CepLab Uzaktan Arduino Laboratuvarı — Gerçek Donanım HTTP API Sunucusu.
 *
 * - 0.0.0.0:8090 adresini dinler; aynı ağdaki başka bir bilgisayardan (Öğrenci PC) erişilebilir.
 * - Yerel ağ IP adresini (örn. 192.168.x.x) otomatik tespit eder.
 * - arduino-cli board list ile bağlı gerçek Arduino COM portunu ve kart bilgisini otomatik algılar.
 * - Gerçek arduino-cli compile / upload çalıştırır; yükleme öncesinde COM portunu serbest bırakıp
 *   yükleme bitince gerçek Serial Monitor dinleyicisini otomatik olarak yeniden başlatır.
 *
 * Endpoint'ler:
 *   GET  /api/v1/remote-lab/health
 *   GET  /api/v1/remote-lab/ports
 *   POST /api/v1/remote-lab/upload
 *   POST /api/v1/remote-lab/serial/start
 *   POST /api/v1/remote-lab/serial/stop
 *   GET  /api/v1/remote-lab/serial?port=COM5&since=0
 *   POST /api/v1/remote-lab/serial/send
 */
public class ArduinoLabSunucu {

    public record BagliKart(String port, String kartAdi, String fqbn) {
        public String paketle() {
            return port + "|" + kartAdi + "|" + fqbn;
        }
    }

    private static final int VARSAYILAN_PORT = 8090;
    private static final Pattern PORT_SATIR_DESENI = Pattern.compile("^(COM\\d+|/dev/tty\\S+)\\s+(.*)$", Pattern.CASE_INSENSITIVE);
    private static final Pattern FQBN_DESENI = Pattern.compile("\\b([a-zA-Z0-9_-]+:[a-zA-Z0-9_-]+:[a-zA-Z0-9_-]+)\\b");

    private static ArduinoLabSunucu ornek;

    private final GercekSeriPortYoneticisi seriPortYoneticisi = new GercekSeriPortYoneticisi();
    private final Map<String, Object> portYuklemeKilitleri = new ConcurrentHashMap<>();

    private HttpServer sunucu;
    private int port = VARSAYILAN_PORT;
    private boolean calisiyor = false;
    private volatile boolean arduinoCliVar = false;
    private volatile String arduinoCliKomutu = "arduino-cli";
    private volatile String arduinoCliSurum = "arduino-cli bulunamadı";

    private ArduinoLabSunucu() {
        arduinoCliKontrolEt();
        Runtime.getRuntime().addShutdownHook(new Thread(seriPortYoneticisi::tumunuDurdur, "CepLab-Serial-Shutdown"));
    }

    public static synchronized ArduinoLabSunucu baslatVeAl() {
        if (ornek == null) {
            ornek = new ArduinoLabSunucu();
            ornek.baslat();
        }
        return ornek;
    }

    /** Sunucu PC'de (Arduino'nun takılı olduğu bilgisayarda) tek başına başlatmak için giriş noktası. */
    public static void main(String[] args) {
        ArduinoLabSunucu s = baslatVeAl();
        List<BagliKart> kartlar = s.bagliKartlariAlgila();
        System.out.println("============================================================");
        System.out.println("  CepLab Uzaktan Arduino Laboratuvarı — Sunucu Başlatıldı");
        System.out.println("============================================================");
        System.out.println("  Dinlenen Adres : 0.0.0.0:" + s.getPort());
        System.out.println("  Yerel Ağ URL   : " + s.getYerelAgUrl());
        System.out.println("  arduino-cli    : " + s.getArduinoCliSurum());
        if (kartlar.isEmpty()) {
            System.out.println("  Bağlı Kartlar  : Henüz algılanan USB Arduino portu yok.");
        } else {
            for (BagliKart k : kartlar) {
                System.out.println("  Bağlı Kart     : " + k.port() + " -> " + k.kartAdi() + " (" + k.fqbn() + ")");
            }
        }
        System.out.println("------------------------------------------------------------");
        System.out.println("  Öğrenci bilgisayarında API Adresi kutusuna şunu yazın:");
        System.out.println("    " + s.getYerelAgUrl());
        System.out.println("  Not: Windows Güvenlik Duvarı isterse Java için Özel Ağ erişimine izin verin.");
        System.out.println("  Kapatmak için Ctrl+C tuşlarına basın.");
        System.out.println("============================================================");

        try {
            Thread.currentThread().join();
        } catch (InterruptedException ignored) {
            Thread.currentThread().interrupt();
        }
    }

    public synchronized void baslat() {
        if (calisiyor) {
            return;
        }
        for (int p = VARSAYILAN_PORT; p < VARSAYILAN_PORT + 10; p++) {
            try {
                // 0.0.0.0: tüm ağ arayüzlerinden (LAN / Wi-Fi) bağlantı kabul eder
                sunucu = HttpServer.create(new InetSocketAddress("0.0.0.0", p), 0);
                port = p;
                break;
            } catch (IOException ignored) {
                // Port meşgulse bir sonrakini dene
            }
        }
        if (sunucu == null) {
            return;
        }

        sunucu.createContext("/api/v1/remote-lab/health", this::saglikIsle);
        sunucu.createContext("/api/v1/remote-lab/ports", this::portlarIsle);
        sunucu.createContext("/api/v1/remote-lab/upload", this::kodYuklemeIsle);
        sunucu.createContext("/api/v1/remote-lab/serial/start", this::seriBaslatIsle);
        sunucu.createContext("/api/v1/remote-lab/serial/stop", this::seriDurdurIsle);
        sunucu.createContext("/api/v1/remote-lab/serial/send", this::seriGonderIsle);
        sunucu.createContext("/api/v1/remote-lab/serial", this::seriOkuIsle);

        sunucu.setExecutor(Executors.newCachedThreadPool(r -> {
            Thread t = new Thread(r, "CepLab-RemoteLab-API");
            t.setDaemon(true);
            return t;
        }));
        sunucu.start();
        calisiyor = true;
    }

    public int getPort() { return port; }
    public boolean isArduinoCliVar() { return arduinoCliVar; }
    public String getArduinoCliSurum() { return arduinoCliSurum; }

    public String getYerelAgIp() {
        return yerelAgIpTespitEt();
    }

    public String getYerelAgUrl() {
        return "http://" + getYerelAgIp() + ":" + port;
    }

    /** arduino-cli kurulu mu kontrol eder (PATH, CepLab klasörü ve Arduino IDE 2 içindeki kopyayı otomatik arar). */
    public void arduinoCliKontrolEt() {
        List<String> adaylar = new ArrayList<>();
        adaylar.add("arduino-cli");
        adaylar.add(Path.of("arduino-cli.exe").toAbsolutePath().toString());
        adaylar.add(Path.of("tools", "arduino-cli.exe").toAbsolutePath().toString());

        String localAppData = System.getenv("LOCALAPPDATA");
        if (localAppData != null && !localAppData.isBlank()) {
            adaylar.add(Path.of(localAppData, "Programs", "Arduino IDE", "resources", "app", "lib", "backend", "resources", "arduino-cli.exe").toString());
            adaylar.add(Path.of(localAppData, "Programs", "arduino-cli", "arduino-cli.exe").toString());
        }
        adaylar.add("C:\\Program Files\\Arduino IDE\\resources\\app\\lib\\backend\\resources\\arduino-cli.exe");
        adaylar.add("C:\\Program Files\\Arduino CLI\\arduino-cli.exe");

        for (String komut : adaylar) {
            if (!"arduino-cli".equals(komut) && !Files.isRegularFile(Path.of(komut))) {
                continue;
            }
            try {
                Process p = new ProcessBuilder(komut, "version")
                        .redirectErrorStream(true)
                        .start();
                if (p.waitFor(3, TimeUnit.SECONDS) && p.exitValue() == 0) {
                    String out = new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8).trim();
                    arduinoCliVar = true;
                    arduinoCliKomutu = komut;
                    arduinoCliSurum = out.isEmpty() ? "arduino-cli hazır" : out.split("\\R")[0];
                    return;
                }
            } catch (Exception ignored) {
            }
        }
        arduinoCliVar = false;
        arduinoCliKomutu = "arduino-cli";
        arduinoCliSurum = "arduino-cli bulunamadı (Arduino IDE 2 veya arduino-cli kurulmalı)";
    }

    /**
     * Sunucu bilgisayarda USB ile bağlı gerçek Arduino COM portlarını ve kart bilgilerini algılar.
     * Önce `arduino-cli board list` çalıştırır; Windows'ta ek olarak seri port listesini de kontrol eder.
     */
    public List<BagliKart> bagliKartlariAlgila() {
        Map<String, BagliKart> bulunanlar = new LinkedHashMap<>();

        if (arduinoCliVar) {
            try {
                Process p = new ProcessBuilder(arduinoCliKomutu, "board", "list")
                        .redirectErrorStream(true)
                        .start();
                if (p.waitFor(6, TimeUnit.SECONDS)) {
                    String out = new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
                    for (String satir : out.split("\\R")) {
                        String temiz = satir.trim();
                        Matcher m = PORT_SATIR_DESENI.matcher(temiz);
                        if (m.matches()) {
                            String portAdi = m.group(1).toUpperCase();
                            if (portAdi.startsWith("/DEV/")) {
                                portAdi = m.group(1);
                            }
                            String kalan = m.group(2);
                            String fqbn = "arduino:avr:uno";
                            String kartAdi = "Arduino / Seri Kart";

                            Matcher fm = FQBN_DESENI.matcher(kalan);
                            if (fm.find()) {
                                fqbn = fm.group(1);
                                String oncesi = kalan.substring(0, fm.start()).trim();
                                String[] sutunlar = oncesi.split("\\s{2,}");
                                if (sutunlar.length > 0 && !sutunlar[sutunlar.length - 1].isBlank()) {
                                    kartAdi = sutunlar[sutunlar.length - 1].trim();
                                }
                            } else if (kalan.toLowerCase().contains("unknown")) {
                                kartAdi = "Bilinmeyen USB Kart (Örn. CH340 Arduino Uno)";
                            } else {
                                String[] sutunlar = kalan.split("\\s{2,}");
                                if (sutunlar.length >= 3) {
                                    kartAdi = sutunlar[sutunlar.length - 1].trim();
                                }
                            }
                            bulunanlar.put(portAdi, new BagliKart(portAdi, kartAdi, fqbn));
                        }
                    }
                }
            } catch (Exception ignored) {
            }
        }

        // Windows'ta arduino-cli kurulu olmasa veya klon kart görünmese bile sistemdeki COM portlarını tara
        if (bulunanlar.isEmpty() && System.getProperty("os.name", "").toLowerCase().contains("win")) {
            try {
                Process p = new ProcessBuilder("powershell.exe", "-NoProfile", "-Command",
                        "[System.IO.Ports.SerialPort]::GetPortNames() -join \"`n\"")
                        .redirectErrorStream(true)
                        .start();
                if (p.waitFor(4, TimeUnit.SECONDS)) {
                    String out = new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
                    for (String s : out.split("\\R")) {
                        String portAdi = s.trim().toUpperCase();
                        if (portAdi.matches("COM\\d+")) {
                            bulunanlar.putIfAbsent(portAdi,
                                    new BagliKart(portAdi, "USB Seri Port (Arduino)", "arduino:avr:uno"));
                        }
                    }
                }
            } catch (Exception ignored) {
            }
        }

        return new ArrayList<>(bulunanlar.values());
    }

    private void saglikIsle(HttpExchange ex) throws IOException {
        arduinoCliKontrolEt();
        List<BagliKart> kartlar = bagliKartlariAlgila();
        String lanIp = getYerelAgIp();

        Map<String, String> cevap = new LinkedHashMap<>();
        cevap.put("ok", "true");
        cevap.put("bindAddress", "0.0.0.0:" + port);
        cevap.put("port", String.valueOf(port));
        cevap.put("lanIp", lanIp);
        cevap.put("lanUrl", "http://" + lanIp + ":" + port);
        cevap.put("arduinoCli", String.valueOf(arduinoCliVar));
        cevap.put("cliVersion", arduinoCliSurum);
        kartBilgileriniEkle(cevap, kartlar);
        jsonGonder(ex, 200, JsonYardimci.nesneYaz(cevap));
    }

    private void portlarIsle(HttpExchange ex) throws IOException {
        arduinoCliKontrolEt();
        List<BagliKart> kartlar = bagliKartlariAlgila();

        Map<String, String> cevap = new LinkedHashMap<>();
        cevap.put("ok", "true");
        cevap.put("arduinoCli", String.valueOf(arduinoCliVar));
        kartBilgileriniEkle(cevap, kartlar);
        jsonGonder(ex, 200, JsonYardimci.nesneYaz(cevap));
    }

    private void kartBilgileriniEkle(Map<String, String> cevap, List<BagliKart> kartlar) {
        List<String> paketli = new ArrayList<>();
        for (BagliKart k : kartlar) {
            paketli.add(k.paketle());
        }
        cevap.put("portsJson", JsonYardimci.diziYaz(paketli));
        if (!kartlar.isEmpty()) {
            BagliKart ilk = kartlar.get(0);
            cevap.put("detectedPort", ilk.port());
            cevap.put("detectedBoard", ilk.kartAdi());
            cevap.put("detectedFqbn", ilk.fqbn());
        } else {
            cevap.put("detectedPort", "");
            cevap.put("detectedBoard", "");
            cevap.put("detectedFqbn", "arduino:avr:uno");
        }
    }

    private void kodYuklemeIsle(HttpExchange ex) throws IOException {
        if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
            jsonGonder(ex, 405, "{\"ok\":\"false\",\"output\":\"Yalnızca POST desteklenir.\"}");
            return;
        }
        String govde = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        Map<String, String> istek = JsonYardimci.nesneOku(govde);

        String seriPort = istek.getOrDefault("port", "").trim();
        String fqbn = istek.getOrDefault("fqbn", "arduino:avr:uno").trim();
        if (fqbn.isEmpty()) {
            fqbn = "arduino:avr:uno";
        }
        String dosyaAdi = istek.getOrDefault("fileName", "sketch.ino").trim();
        String kod = istek.getOrDefault("code", "");
        boolean sadeceDerle = "true".equalsIgnoreCase(istek.getOrDefault("verifyOnly", "false"));
        int baudRate = parseIntSafe(istek.get("baudRate"), 9600);

        // 1) Sözdizimi ön kontrolü
        String onHata = sketchDogrula(kod);
        if (onHata != null) {
            Map<String, String> cevap = new LinkedHashMap<>();
            cevap.put("ok", "false");
            cevap.put("output", "Derleme Hatası (" + dosyaAdi + "):\n" + onHata);
            jsonGonder(ex, 200, JsonYardimci.nesneYaz(cevap));
            return;
        }

        // 2) Gerçek arduino-cli kontrolü
        arduinoCliKontrolEt();
        if (!arduinoCliVar) {
            Map<String, String> cevap = new LinkedHashMap<>();
            cevap.put("ok", "false");
            cevap.put("output",
                    "HATA: Sunucu bilgisayarda 'arduino-cli' bulunamadı.\n\n"
                  + "Gerçek Arduino kartına derleme ve yükleme yapılabilmesi için:\n"
                  + "1. Sunucu bilgisayara arduino-cli kurun ve PATH ortam değişkenine ekleyin.\n"
                  + "2. Gerekli kart çekirdeğini yükleyin (örn. arduino-cli core install arduino:avr).\n"
                  + "3. Arduino'yu USB ile bağlayıp tekrar 'Sunucuya Bağlan / Test Et' deyin.");
            jsonGonder(ex, 200, JsonYardimci.nesneYaz(cevap));
            return;
        }

        // Port boşsa bağlı ilk portu otomatik seç
        if (!sadeceDerle && seriPort.isEmpty()) {
            List<BagliKart> kartlar = bagliKartlariAlgila();
            if (!kartlar.isEmpty()) {
                seriPort = kartlar.get(0).port();
            }
        }
        if (!sadeceDerle && seriPort.isEmpty()) {
            Map<String, String> cevap = new LinkedHashMap<>();
            cevap.put("ok", "false");
            cevap.put("output", "HATA: Yükleme yapılacak COM portu belirtilmedi ve sunucuda bağlı USB Arduino algılanamadı.");
            jsonGonder(ex, 200, JsonYardimci.nesneYaz(cevap));
            return;
        }

        // Aynı COM portu üzerinde eşzamanlı yükleme çakışmasını önle
        Object kilit = portYuklemeKilitleri.computeIfAbsent(seriPort.isEmpty() ? "COMPILE_ONLY" : seriPort, k -> new Object());
        synchronized (kilit) {
            int eskiSeriBaud = -1;
            if (!sadeceDerle) {
                // ÖNEMLİ: COM portunun meşgul/kilitli hatası vermemesi için seri port dinleyicisini durdur!
                eskiSeriBaud = seriPortYoneticisi.yuklemeIcinDurdur(seriPort);
            }

            CliSonuc cli = gercekArduinoCliCalistir(kod, dosyaAdi, fqbn, seriPort, sadeceDerle);

            // Yükleme tamamlandıysa (veya önceden seri port açıksa) gerçek Serial Monitor'u yeniden başlat
            if (!sadeceDerle) {
                if (cli.basarili) {
                    int yeniBaud = baudRate > 0 ? baudRate : (eskiSeriBaud > 0 ? eskiSeriBaud : 9600);
                    seriPortYoneticisi.sistemMesajiEkle(seriPort, "[YÜKLEME] " + dosyaAdi + " karta yüklendi. Seri port yeniden açılıyor...");
                    seriPortYoneticisi.baslat(seriPort, yeniBaud);
                } else if (eskiSeriBaud > 0) {
                    seriPortYoneticisi.baslat(seriPort, eskiSeriBaud);
                }
            }

            Map<String, String> cevap = new LinkedHashMap<>();
            cevap.put("ok", String.valueOf(cli.basarili));
            cevap.put("port", seriPort);
            cevap.put("fqbn", fqbn);
            cevap.put("output", cli.cikti);
            jsonGonder(ex, 200, JsonYardimci.nesneYaz(cevap));
        }
    }

    private void seriBaslatIsle(HttpExchange ex) throws IOException {
        if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
            jsonGonder(ex, 405, "{\"ok\":\"false\"}");
            return;
        }
        Map<String, String> istek = JsonYardimci.nesneOku(new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
        String seriPort = istek.getOrDefault("port", "").trim();
        int baud = parseIntSafe(istek.get("baudRate"), 9600);
        if (seriPort.isEmpty()) {
            jsonGonder(ex, 400, "{\"ok\":\"false\",\"error\":\"COM port belirtilmedi.\"}");
            return;
        }
        seriPortYoneticisi.baslat(seriPort, baud);
        Map<String, String> cevap = new LinkedHashMap<>();
        cevap.put("ok", "true");
        cevap.put("port", seriPort);
        cevap.put("baudRate", String.valueOf(baud));
        cevap.put("running", String.valueOf(seriPortYoneticisi.calisiyorMu(seriPort)));
        jsonGonder(ex, 200, JsonYardimci.nesneYaz(cevap));
    }

    private void seriDurdurIsle(HttpExchange ex) throws IOException {
        if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
            jsonGonder(ex, 405, "{\"ok\":\"false\"}");
            return;
        }
        Map<String, String> istek = JsonYardimci.nesneOku(new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
        String seriPort = istek.getOrDefault("port", "").trim();
        if (!seriPort.isEmpty()) {
            seriPortYoneticisi.durdur(seriPort);
        }
        jsonGonder(ex, 200, "{\"ok\":\"true\"}");
    }

    private void seriOkuIsle(HttpExchange ex) throws IOException {
        Map<String, String> q = sorguParametreleri(ex.getRequestURI());
        String seriPort = q.getOrDefault("port", "").trim();
        long since = 0;
        try {
            since = Long.parseLong(q.getOrDefault("since", "0"));
        } catch (NumberFormatException ignored) {
        }
        List<GercekSeriPortYoneticisi.SeriSatir> satirlar = seriPortYoneticisi.yeniSatirlar(seriPort, since);
        List<String> metinler = new ArrayList<>(satirlar.size());
        long sonSira = since;
        for (GercekSeriPortYoneticisi.SeriSatir s : satirlar) {
            metinler.add(s.metin());
            sonSira = Math.max(sonSira, s.sira());
        }
        Map<String, String> cevap = new LinkedHashMap<>();
        cevap.put("ok", "true");
        cevap.put("port", seriPort);
        cevap.put("running", String.valueOf(seriPortYoneticisi.calisiyorMu(seriPort)));
        cevap.put("baudRate", String.valueOf(seriPortYoneticisi.aktifBaud(seriPort)));
        cevap.put("lastSeq", String.valueOf(sonSira));
        cevap.put("linesJson", JsonYardimci.diziYaz(metinler));
        jsonGonder(ex, 200, JsonYardimci.nesneYaz(cevap));
    }

    private void seriGonderIsle(HttpExchange ex) throws IOException {
        if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
            jsonGonder(ex, 405, "{\"ok\":\"false\"}");
            return;
        }
        Map<String, String> istek = JsonYardimci.nesneOku(new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
        String seriPort = istek.getOrDefault("port", "").trim();
        String mesaj = istek.getOrDefault("message", "");
        boolean gonderildi = seriPortYoneticisi.gonder(seriPort, mesaj);
        jsonGonder(ex, 200, "{\"ok\":\"" + gonderildi + "\"}");
    }

    private record CliSonuc(boolean basarili, String cikti) {}

    private CliSonuc gercekArduinoCliCalistir(String kod, String dosyaAdi, String fqbn, String seriPort, boolean sadeceDerle) {
        Path geciciKlasor = null;
        try {
            String temelAd = dosyaAdi.replaceAll("[^a-zA-Z0-9_]", "_");
            if (temelAd.endsWith("_ino")) {
                temelAd = temelAd.substring(0, temelAd.length() - 4);
            }
            if (temelAd.isBlank() || Character.isDigit(temelAd.charAt(0))) {
                temelAd = "ceplab_sketch";
            }
            geciciKlasor = Files.createTempDirectory("ceplab_arduino_");
            Path sketchKlasoru = geciciKlasor.resolve(temelAd);
            Files.createDirectories(sketchKlasoru);
            Path inoDosyasi = sketchKlasoru.resolve(temelAd + ".ino");
            Files.writeString(inoDosyasi, kod, StandardCharsets.UTF_8);

            StringBuilder cikti = new StringBuilder();
            cikti.append("$ arduino-cli compile --fqbn ").append(fqbn).append(" ").append(temelAd).append(".ino\n");
            CliSonuc derle = komutCalistir(List.of(arduinoCliKomutu, "compile", "--fqbn", fqbn, sketchKlasoru.toString()));
            cikti.append(derle.cikti).append("\n");
            if (!derle.basarili) {
                cikti.append("\n✗ Derleme başarısız oldu.");
                return new CliSonuc(false, cikti.toString().trim());
            }
            if (sadeceDerle) {
                cikti.append("\n✓ Derleme doğrulaması başarılı.");
                return new CliSonuc(true, cikti.toString().trim());
            }

            cikti.append("\n$ arduino-cli upload -p ").append(seriPort).append(" --fqbn ").append(fqbn).append("\n");
            CliSonuc yukle = komutCalistir(List.of(arduinoCliKomutu, "upload", "-p", seriPort, "--fqbn", fqbn, sketchKlasoru.toString()));
            cikti.append(yukle.cikti);
            if (yukle.basarili) {
                cikti.append("\n\n✓ Kod gerçek Arduino kartına başarıyla yüklendi (").append(seriPort).append(").");
            } else {
                cikti.append("\n\n✗ Karta yükleme başarısız oldu (").append(seriPort).append(").");
            }
            return new CliSonuc(yukle.basarili, cikti.toString().trim());
        } catch (Exception e) {
            return new CliSonuc(false, "arduino-cli çalıştırma hatası: " + e.getMessage());
        } finally {
            if (geciciKlasor != null) {
                klasoruSil(geciciKlasor);
            }
        }
    }

    private CliSonuc komutCalistir(List<String> komut) throws IOException, InterruptedException {
        Process p = new ProcessBuilder(komut).redirectErrorStream(true).start();
        boolean bitti = p.waitFor(60, TimeUnit.SECONDS);
        if (!bitti) {
            p.destroyForcibly();
            return new CliSonuc(false, "İşlem zaman aşımına uğradı (60 sn).");
        }
        String out = new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8).trim();
        return new CliSonuc(p.exitValue() == 0, out);
    }

    /** Bilgisayarın yerel ağ (Wi-Fi / Ethernet) IPv4 adresini bulur (192.168.x.x öncelikli). */
    private static String yerelAgIpTespitEt() {
        String oncelik192 = null;
        String oncelik10 = null;
        String oncelikDiger = null;
        String yedek = "127.0.0.1";
        try {
            Enumeration<NetworkInterface> arayuzler = NetworkInterface.getNetworkInterfaces();
            while (arayuzler.hasMoreElements()) {
                NetworkInterface nif = arayuzler.nextElement();
                if (!nif.isUp() || nif.isLoopback() || nif.isVirtual()) {
                    continue;
                }
                String ad = (nif.getDisplayName() + " " + nif.getName()).toLowerCase();
                boolean sanalArayuz = ad.contains("virtual") || ad.contains("vmware") || ad.contains("vbox")
                        || ad.contains("hyper-v") || ad.contains("vethernet") || ad.contains("wsl")
                        || ad.contains("docker") || ad.contains("tailscale") || ad.contains("hamachi")
                        || ad.contains("bluetooth");

                Enumeration<InetAddress> adresler = nif.getInetAddresses();
                while (adresler.hasMoreElements()) {
                    InetAddress addr = adresler.nextElement();
                    if (addr instanceof Inet4Address && !addr.isLoopbackAddress() && !addr.isLinkLocalAddress()) {
                        String ip = addr.getHostAddress();
                        if (!sanalArayuz && addr.isSiteLocalAddress()) {
                            if (ip.startsWith("192.168.") && oncelik192 == null) {
                                oncelik192 = ip;
                            } else if (ip.startsWith("10.") && oncelik10 == null) {
                                oncelik10 = ip;
                            } else if (oncelikDiger == null) {
                                oncelikDiger = ip;
                            }
                        } else if ("127.0.0.1".equals(yedek)) {
                            yedek = ip;
                        }
                    }
                }
            }
        } catch (Exception ignored) {
        }
        if (oncelik192 != null) return oncelik192;
        if (oncelik10 != null) return oncelik10;
        if (oncelikDiger != null) return oncelikDiger;
        return yedek;
    }

    private static void klasoruSil(Path yol) {
        try (var akis = Files.walk(yol)) {
            akis.sorted((a, b) -> b.compareTo(a)).forEach(p -> {
                try { Files.deleteIfExists(p); } catch (IOException ignored) {}
            });
        } catch (IOException ignored) {
        }
    }

    private static String sketchDogrula(String kod) {
        if (kod == null || kod.isBlank()) {
            return "Kod alanı boş. Lütfen geçerli bir Arduino (.ino) kodu yazın.";
        }
        if (!kod.contains("setup") || !kod.contains("loop")) {
            return "Arduino skeçi 'void setup()' ve 'void loop()' fonksiyonlarını içermelidir.";
        }
        int suslu = 0;
        int parantez = 0;
        boolean tirnak = false;
        boolean satirYorum = false;
        boolean blokYorum = false;
        for (int i = 0; i < kod.length(); i++) {
            char c = kod.charAt(i);
            char sonraki = (i + 1 < kod.length()) ? kod.charAt(i + 1) : '\0';
            if (satirYorum) { if (c == '\n') satirYorum = false; continue; }
            if (blokYorum) { if (c == '*' && sonraki == '/') { blokYorum = false; i++; } continue; }
            if (tirnak) { if (c == '\\') { i++; continue; } if (c == '"') tirnak = false; continue; }
            if (c == '/' && sonraki == '/') { satirYorum = true; i++; continue; }
            if (c == '/' && sonraki == '*') { blokYorum = true; i++; continue; }
            if (c == '"') { tirnak = true; continue; }
            if (c == '{') suslu++;
            else if (c == '}') suslu--;
            else if (c == '(') parantez++;
            else if (c == ')') parantez--;
            if (suslu < 0) return "Fazladan '}' kapatma parantezi tespit edildi.";
            if (parantez < 0) return "Fazladan ')' kapatma parantezi tespit edildi.";
        }
        if (tirnak) return "Kapatılmamış metin tırnağı (\") tespit edildi.";
        if (suslu != 0) return "Eşleşmeyen süslü parantez '{' / '}' tespit edildi (eksik: " + suslu + ").";
        if (parantez != 0) return "Eşleşmeyen parantez '(' / ')' tespit edildi (eksik: " + parantez + ").";
        return null;
    }

    private static int parseIntSafe(String s, int varsayilan) {
        if (s == null || s.isBlank()) return varsayilan;
        try {
            return Integer.parseInt(s.trim());
        } catch (NumberFormatException e) {
            return varsayilan;
        }
    }

    private static Map<String, String> sorguParametreleri(URI uri) {
        Map<String, String> map = new LinkedHashMap<>();
        String query = uri.getRawQuery();
        if (query == null || query.isBlank()) {
            return map;
        }
        for (String parca : query.split("&")) {
            String[] kv = parca.split("=", 2);
            String k = URLDecoder.decode(kv[0], StandardCharsets.UTF_8);
            String v = kv.length > 1 ? URLDecoder.decode(kv[1], StandardCharsets.UTF_8) : "";
            map.put(k, v);
        }
        return map;
    }

    private static void jsonGonder(HttpExchange ex, int status, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        ex.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        ex.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
    }
}
