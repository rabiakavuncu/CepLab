package ceplab.uzaktanlab.servis;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Harici kütüphane gerektirmeyen (saf Java 17) hafif JSON oluşturucu ve ayrıştırıcı.
 * Arduino .ino kaynak kodları gibi çok satırlı metinleri kayıpsız taşır.
 */
public final class JsonYardimci {

    private JsonYardimci() {}

    public static String kacis(String s) {
        if (s == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(s.length() + 16);
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\b' -> sb.append("\\b");
                case '\f' -> sb.append("\\f");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
                }
            }
        }
        return sb.toString();
    }

    public static String nesneYaz(Map<String, String> alanlar) {
        StringBuilder sb = new StringBuilder("{");
        boolean ilk = true;
        for (Map.Entry<String, String> e : alanlar.entrySet()) {
            if (!ilk) {
                sb.append(',');
            }
            ilk = false;
            sb.append('"').append(kacis(e.getKey())).append("\":\"")
              .append(kacis(e.getValue() == null ? "" : e.getValue())).append('"');
        }
        sb.append('}');
        return sb.toString();
    }

    /** Basit tek seviyeli JSON nesnesini anahtar -> metin haritasına çevirir. */
    public static Map<String, String> nesneOku(String json) {
        Map<String, String> sonuc = new LinkedHashMap<>();
        if (json == null) {
            return sonuc;
        }
        int n = json.length();
        int i = 0;
        while (i < n && json.charAt(i) != '{') {
            i++;
        }
        if (i >= n) {
            return sonuc;
        }
        i++; // '{'

        while (i < n) {
            i = boslukAtla(json, i);
            if (i >= n || json.charAt(i) == '}') {
                break;
            }
            if (json.charAt(i) == ',') {
                i++;
                continue;
            }
            if (json.charAt(i) != '"') {
                break;
            }
            int[] idx = {i};
            String anahtar = metinOku(json, idx);
            i = boslukAtla(json, idx[0]);
            if (i >= n || json.charAt(i) != ':') {
                break;
            }
            i = boslukAtla(json, i + 1);
            if (i >= n) {
                break;
            }

            String deger;
            if (json.charAt(i) == '"') {
                idx[0] = i;
                deger = metinOku(json, idx);
                i = idx[0];
            } else {
                int bas = i;
                while (i < n && json.charAt(i) != ',' && json.charAt(i) != '}') {
                    i++;
                }
                deger = json.substring(bas, i).trim();
                if ("null".equals(deger)) {
                    deger = "";
                }
            }
            sonuc.put(anahtar, deger);
        }
        return sonuc;
    }

    /** Satır dizisini tek bir özel JSON alanı içinde güvenli aktarır (Serial Monitor için). */
    public static String diziYaz(List<String> elemanlar) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < elemanlar.size(); i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append('"').append(kacis(elemanlar.get(i))).append('"');
        }
        sb.append(']');
        return sb.toString();
    }

    public static List<String> diziOku(String json) {
        List<String> liste = new ArrayList<>();
        if (json == null) {
            return liste;
        }
        int n = json.length();
        int i = 0;
        while (i < n && json.charAt(i) != '[') {
            i++;
        }
        if (i >= n) {
            return liste;
        }
        i++;
        while (i < n) {
            i = boslukAtla(json, i);
            if (i >= n || json.charAt(i) == ']') {
                break;
            }
            if (json.charAt(i) == ',') {
                i++;
                continue;
            }
            if (json.charAt(i) == '"') {
                int[] idx = {i};
                liste.add(metinOku(json, idx));
                i = idx[0];
            } else {
                break;
            }
        }
        return liste;
    }

    private static int boslukAtla(String s, int i) {
        while (i < s.length() && Character.isWhitespace(s.charAt(i))) {
            i++;
        }
        return i;
    }

    private static String metinOku(String s, int[] pos) {
        int i = pos[0] + 1; // açılış '"' atla
        StringBuilder sb = new StringBuilder();
        while (i < s.length()) {
            char c = s.charAt(i++);
            if (c == '"') {
                break;
            }
            if (c == '\\' && i < s.length()) {
                char esc = s.charAt(i++);
                switch (esc) {
                    case '"' -> sb.append('"');
                    case '\\' -> sb.append('\\');
                    case '/' -> sb.append('/');
                    case 'b' -> sb.append('\b');
                    case 'f' -> sb.append('\f');
                    case 'n' -> sb.append('\n');
                    case 'r' -> sb.append('\r');
                    case 't' -> sb.append('\t');
                    case 'u' -> {
                        if (i + 4 <= s.length()) {
                            String hex = s.substring(i, i + 4);
                            sb.append((char) Integer.parseInt(hex, 16));
                            i += 4;
                        }
                    }
                    default -> sb.append(esc);
                }
            } else {
                sb.append(c);
            }
        }
        pos[0] = i;
        return sb.toString();
    }
}
