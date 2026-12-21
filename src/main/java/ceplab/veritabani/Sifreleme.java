package ceplab.veritabani;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * Şifreleri veritabanına düz metin olarak yazmamak için SHA-256 özeti alırız.
 * Aynı şifre her zaman aynı 64 karakterlik özeti verir; özetten şifre geri bulunamaz.
 * Girişte, yazılan şifrenin özeti ile veritabanındaki özet karşılaştırılır.
 */
public class Sifreleme {

    public static String ozet(String sifre) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] baytlar = md.digest(sifre.getBytes(StandardCharsets.UTF_8));

            // Baytları onaltılık (hex) yazıya çeviriyoruz: örnek "4e76..."
            StringBuilder sonuc = new StringBuilder();
            for (byte b : baytlar) {
                sonuc.append(String.format("%02x", b));
            }
            return sonuc.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 bulunamadı", e);
        }
    }
}
