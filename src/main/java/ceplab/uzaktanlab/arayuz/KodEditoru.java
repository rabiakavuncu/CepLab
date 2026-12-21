package ceplab.uzaktanlab.arayuz;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Satır numaralı, koyu temalı Arduino (.ino) kod editörü ve gerçek donanım test şablonları.
 */
public class KodEditoru extends JPanel {

    private static final Color KOD_ZEMIN = new Color(0x161A2C);
    private static final Color SATIR_ZEMIN = new Color(0x111423);
    private static final Color KOD_YAZI = new Color(0xE6EAF5);
    private static final Color SATIR_YAZI = new Color(0x6D7596);

    private final JTextArea kodAlani = new JTextArea();
    private final JTextArea satirNumaralari = new JTextArea("1");

    public KodEditoru() {
        setLayout(new BorderLayout());
        setBackground(KOD_ZEMIN);

        Font mono = monoFont(13);

        kodAlani.setFont(mono);
        kodAlani.setBackground(KOD_ZEMIN);
        kodAlani.setForeground(KOD_YAZI);
        kodAlani.setCaretColor(new Color(0xA78BFA));
        kodAlani.setSelectionColor(new Color(0x3B3375));
        kodAlani.setSelectedTextColor(Color.WHITE);
        kodAlani.setTabSize(2);
        kodAlani.setBorder(new EmptyBorder(10, 12, 10, 12));

        satirNumaralari.setFont(mono);
        satirNumaralari.setBackground(SATIR_ZEMIN);
        satirNumaralari.setForeground(SATIR_YAZI);
        satirNumaralari.setEditable(false);
        satirNumaralari.setFocusable(false);
        satirNumaralari.setBorder(new EmptyBorder(10, 10, 10, 10));

        kodAlani.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { satirNumaralariniGuncelle(); }
            @Override public void removeUpdate(DocumentEvent e) { satirNumaralariniGuncelle(); }
            @Override public void changedUpdate(DocumentEvent e) { satirNumaralariniGuncelle(); }
        });

        JScrollPane kaydirma = new JScrollPane(kodAlani);
        kaydirma.setRowHeaderView(satirNumaralari);
        kaydirma.setBorder(BorderFactory.createLineBorder(new Color(0x2A304D)));
        kaydirma.getViewport().setBackground(KOD_ZEMIN);
        kaydirma.getVerticalScrollBar().setUnitIncrement(16);

        add(kaydirma, BorderLayout.CENTER);
        setKod(hazirSablonlar().values().iterator().next());
    }

    public String getKod() {
        return kodAlani.getText();
    }

    public void setKod(String kod) {
        kodAlani.setText(kod == null ? "" : kod);
        kodAlani.setCaretPosition(0);
        satirNumaralariniGuncelle();
        SwingUtilities.invokeLater(() -> kodAlani.setCaretPosition(0));
    }

    private void satirNumaralariniGuncelle() {
        int satirSayisi = Math.max(1, kodAlani.getLineCount());
        StringBuilder sb = new StringBuilder();
        for (int i = 1; i <= satirSayisi; i++) {
            sb.append(i);
            if (i < satirSayisi) {
                sb.append('\n');
            }
        }
        satirNumaralari.setText(sb.toString());
    }

    public static Font monoFont(int boyut) {
        String[] adaylar = {"Cascadia Code", "Consolas", "JetBrains Mono", "Monospaced"};
        String[] yuklu = GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames();
        for (String aday : adaylar) {
            for (String ad : yuklu) {
                if (ad.equalsIgnoreCase(aday)) {
                    return new Font(ad, Font.PLAIN, boyut);
                }
            }
        }
        return new Font(Font.MONOSPACED, Font.PLAIN, boyut);
    }

    /** Gerçek Arduino kartında harici devre gerekmeden hemen test edilebilecek .ino şablonları. */
    public static Map<String, String> hazirSablonlar() {
        Map<String, String> map = new LinkedHashMap<>();

        map.put("LED Blink + Serial", """
                // Dahili LED (LED_BUILTIN) ve Serial Monitor Testi
                unsigned long sayac = 0;

                void setup() {
                  pinMode(LED_BUILTIN, OUTPUT);
                  Serial.begin(9600);
                  while (!Serial) { ; }
                  Serial.println("CepLab Uzaktan Arduino hazir!");
                }

                void loop() {
                  sayac++;
                  digitalWrite(LED_BUILTIN, HIGH);
                  Serial.print("Adim #");
                  Serial.print(sayac);
                  Serial.println(" -> LED: ACIK");
                  delay(1000);

                  digitalWrite(LED_BUILTIN, LOW);
                  Serial.print("Adim #");
                  Serial.print(sayac);
                  Serial.println(" -> LED: KAPALI");
                  delay(1000);
                }
                """);

        map.put("Serial Komut (ON / OFF)", """
                // Serial Monitor'den ON veya OFF yazarak LED'i kontrol et
                void setup() {
                  pinMode(LED_BUILTIN, OUTPUT);
                  Serial.begin(9600);
                  Serial.println("Hazir: ON veya OFF gonderin.");
                }

                void loop() {
                  if (Serial.available() > 0) {
                    String komut = Serial.readStringUntil('\\n');
                    komut.trim();
                    komut.toUpperCase();
                    if (komut == "ON") {
                      digitalWrite(LED_BUILTIN, HIGH);
                      Serial.println("OK -> LED ACILDI");
                    } else if (komut == "OFF") {
                      digitalWrite(LED_BUILTIN, LOW);
                      Serial.println("OK -> LED KAPATILDI");
                    }
                  }
                }
                """);

        map.put("Analog A0 Okuma", """
                // A0 pininden gerilim okuyup Serial Monitor'e yazdirir
                void setup() {
                  Serial.begin(9600);
                  Serial.println("A0 Analog Okuma baslatildi.");
                }

                void loop() {
                  int ham = analogRead(A0);
                  float volt = ham * (5.0 / 1023.0);
                  Serial.print("A0: ");
                  Serial.print(ham);
                  Serial.print(" (");
                  Serial.print(volt, 2);
                  Serial.println(" V)");
                  delay(500);
                }
                """);

        return map;
    }
}
