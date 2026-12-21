package ceplab.uzaktanlab.servis;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Uzaktan Arduino Laboratuvarı HTTP API istemcisi.
 * Öğrenci PC'den Sunucu PC'deki (örn. http://192.168.x.x:8090) gerçek arduino-cli
 * ve gerçek COM port servislerine standart HTTP/JSON istekleri gönderir.
 */
public class UzaktanLabIstemci {

    public record BagliKartBilgisi(String port, String kartAdi, String fqbn) {
        @Override
        public String toString() {
            return port + " — " + kartAdi;
        }
    }

    public record SaglikSonucu(
            boolean bagli,
            boolean arduinoCliVar,
            String cliSurum,
            String lanUrl,
            String bindAddress,
            String algilananPort,
            String algilananKart,
            String algilananFqbn,
            List<BagliKartBilgisi> portlar,
            String hataMesaji) {}

    public record YuklemeSonucu(boolean basarili, String port, String fqbn, String cikti) {}

    public record SeriSonucu(boolean calisiyor, int baudRate, long sonSira, List<String> satirlar) {}

    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(4))
            .build();

    /** Sunucu PC'ye sağlık kontrolü atar, LAN IP'sini ve USB'den bağlı gerçek Arduino COM portlarını çeker. */
    public SaglikSonucu saglikKontrol(String tabanUrl) {
        try {
            HttpRequest req = HttpRequest.newBuilder(URI.create(temizUrl(tabanUrl) + "/api/v1/remote-lab/health"))
                    .timeout(Duration.ofSeconds(6))
                    .GET()
                    .build();
            HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (res.statusCode() != 200) {
                return new SaglikSonucu(false, false, "", "", "", "", "", "arduino:avr:uno",
                        List.of(), "HTTP " + res.statusCode());
            }
            Map<String, String> m = JsonYardimci.nesneOku(res.body());
            boolean cli = "true".equalsIgnoreCase(m.get("arduinoCli"));
            List<BagliKartBilgisi> portlar = portlariCoz(m.get("portsJson"));
            return new SaglikSonucu(
                    true,
                    cli,
                    m.getOrDefault("cliVersion", ""),
                    m.getOrDefault("lanUrl", temizUrl(tabanUrl)),
                    m.getOrDefault("bindAddress", ""),
                    m.getOrDefault("detectedPort", ""),
                    m.getOrDefault("detectedBoard", ""),
                    m.getOrDefault("detectedFqbn", "arduino:avr:uno"),
                    portlar,
                    ""
            );
        } catch (Exception e) {
            return new SaglikSonucu(false, false, "", "", "", "", "", "arduino:avr:uno",
                    List.of(), e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage());
        }
    }

    /** Arduino (.ino) kodunu Sunucu PC'ye gönderip gerçek arduino-cli ile derler / karta yükler. */
    public YuklemeSonucu kodYukle(String tabanUrl, String seriPort, String fqbn,
                                  String dosyaAdi, String kod, boolean sadeceDerle, int baudRate)
            throws IOException, InterruptedException {
        Map<String, String> govde = new LinkedHashMap<>();
        govde.put("port", seriPort == null ? "" : seriPort.trim());
        govde.put("fqbn", fqbn == null ? "arduino:avr:uno" : fqbn.trim());
        govde.put("fileName", dosyaAdi);
        govde.put("code", kod);
        govde.put("verifyOnly", String.valueOf(sadeceDerle));
        govde.put("baudRate", String.valueOf(baudRate));

        HttpRequest req = HttpRequest.newBuilder(URI.create(temizUrl(tabanUrl) + "/api/v1/remote-lab/upload"))
                .timeout(Duration.ofSeconds(75))
                .header("Content-Type", "application/json; charset=UTF-8")
                .POST(HttpRequest.BodyPublishers.ofString(JsonYardimci.nesneYaz(govde), StandardCharsets.UTF_8))
                .build();

        HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        Map<String, String> m = JsonYardimci.nesneOku(res.body());
        boolean ok = res.statusCode() == 200 && "true".equalsIgnoreCase(m.get("ok"));
        return new YuklemeSonucu(
                ok,
                m.getOrDefault("port", seriPort),
                m.getOrDefault("fqbn", fqbn),
                m.getOrDefault("output", res.body())
        );
    }

    /** Sunucu PC'de belirtilen COM portunda gerçek seri port dinleyicisini başlatır. */
    public void seriPortBaslat(String tabanUrl, String seriPort, int baudRate)
            throws IOException, InterruptedException {
        if (seriPort == null || seriPort.isBlank()) {
            return;
        }
        Map<String, String> govde = new LinkedHashMap<>();
        govde.put("port", seriPort.trim());
        govde.put("baudRate", String.valueOf(baudRate));

        HttpRequest req = HttpRequest.newBuilder(URI.create(temizUrl(tabanUrl) + "/api/v1/remote-lab/serial/start"))
                .timeout(Duration.ofSeconds(4))
                .header("Content-Type", "application/json; charset=UTF-8")
                .POST(HttpRequest.BodyPublishers.ofString(JsonYardimci.nesneYaz(govde), StandardCharsets.UTF_8))
                .build();
        http.send(req, HttpResponse.BodyHandlers.discarding());
    }

    /** Sunucu PC'deki COM port dinleyicisini kapatır ve portu serbest bırakır. */
    public void seriPortDurdur(String tabanUrl, String seriPort)
            throws IOException, InterruptedException {
        if (seriPort == null || seriPort.isBlank()) {
            return;
        }
        Map<String, String> govde = new LinkedHashMap<>();
        govde.put("port", seriPort.trim());

        HttpRequest req = HttpRequest.newBuilder(URI.create(temizUrl(tabanUrl) + "/api/v1/remote-lab/serial/stop"))
                .timeout(Duration.ofSeconds(4))
                .header("Content-Type", "application/json; charset=UTF-8")
                .POST(HttpRequest.BodyPublishers.ofString(JsonYardimci.nesneYaz(govde), StandardCharsets.UTF_8))
                .build();
        http.send(req, HttpResponse.BodyHandlers.discarding());
    }

    /** Sunucu PC'deki gerçek Arduino'dan gelen yeni Serial Monitor satırlarını okur. */
    public SeriSonucu seriPortOku(String tabanUrl, String seriPort, long sonSira)
            throws IOException, InterruptedException {
        if (seriPort == null || seriPort.isBlank()) {
            return new SeriSonucu(false, 9600, sonSira, List.of());
        }
        String portEnc = URLEncoder.encode(seriPort.trim(), StandardCharsets.UTF_8);
        String url = temizUrl(tabanUrl) + "/api/v1/remote-lab/serial?port=" + portEnc + "&since=" + sonSira;
        HttpRequest req = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(3))
                .GET()
                .build();
        HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        Map<String, String> m = JsonYardimci.nesneOku(res.body());
        long yeniSira = sonSira;
        try {
            yeniSira = Long.parseLong(m.getOrDefault("lastSeq", String.valueOf(sonSira)));
        } catch (NumberFormatException ignored) {
        }
        int baud = 9600;
        try {
            baud = Integer.parseInt(m.getOrDefault("baudRate", "9600"));
        } catch (NumberFormatException ignored) {
        }
        boolean calisiyor = "true".equalsIgnoreCase(m.get("running"));
        List<String> satirlar = JsonYardimci.diziOku(m.get("linesJson"));
        return new SeriSonucu(calisiyor, baud, yeniSira, satirlar);
    }

    /** Gerçek Arduino'nun seri portuna metin (TX) gönderir. */
    public void seriPortGonder(String tabanUrl, String seriPort, String mesaj)
            throws IOException, InterruptedException {
        if (seriPort == null || seriPort.isBlank()) {
            return;
        }
        Map<String, String> govde = new LinkedHashMap<>();
        govde.put("port", seriPort.trim());
        govde.put("message", mesaj);

        HttpRequest req = HttpRequest.newBuilder(URI.create(temizUrl(tabanUrl) + "/api/v1/remote-lab/serial/send"))
                .timeout(Duration.ofSeconds(3))
                .header("Content-Type", "application/json; charset=UTF-8")
                .POST(HttpRequest.BodyPublishers.ofString(JsonYardimci.nesneYaz(govde), StandardCharsets.UTF_8))
                .build();
        http.send(req, HttpResponse.BodyHandlers.discarding());
    }

    /** Harici IP kamera snapshot URL'inden (örn. http://192.168.x.x:8080/shot.jpg) tek kare okur. */
    public BufferedImage kameraKaresiAl(String kameraUrl) throws IOException, InterruptedException {
        HttpRequest req = HttpRequest.newBuilder(URI.create(kameraUrl))
                .timeout(Duration.ofSeconds(3))
                .GET()
                .build();
        HttpResponse<byte[]> res = http.send(req, HttpResponse.BodyHandlers.ofByteArray());
        if (res.statusCode() != 200 || res.body() == null || res.body().length == 0) {
            return null;
        }
        return ImageIO.read(new ByteArrayInputStream(res.body()));
    }

    private static List<BagliKartBilgisi> portlariCoz(String portsJson) {
        List<BagliKartBilgisi> liste = new ArrayList<>();
        for (String oge : JsonYardimci.diziOku(portsJson)) {
            String[] p = oge.split("\\|", -1);
            if (p.length >= 1 && !p[0].isBlank()) {
                String port = p[0].trim();
                String kart = p.length >= 2 && !p[1].isBlank() ? p[1].trim() : "USB Seri Port";
                String fqbn = p.length >= 3 && !p[2].isBlank() ? p[2].trim() : "arduino:avr:uno";
                liste.add(new BagliKartBilgisi(port, kart, fqbn));
            }
        }
        return liste;
    }

    public static String temizUrl(String url) {
        if (url == null || url.isBlank()) {
            return "http://127.0.0.1:8090";
        }
        String u = url.trim();
        if (!u.startsWith("http://") && !u.startsWith("https://")) {
            u = "http://" + u;
        }
        while (u.endsWith("/")) {
            u = u.substring(0, u.length() - 1);
        }
        return u;
    }
}
