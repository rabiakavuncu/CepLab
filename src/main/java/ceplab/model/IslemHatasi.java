package ceplab.model;

/**
 * Kurala aykırı bir işlem yapılmak istendiğinde fırlatılan kendi istisna sınıfımız.
 * Örnek: "Bu cihaz şu an müsait değil." Arayüz bu mesajı kullanıcıya gösterir.
 */
public class IslemHatasi extends Exception {

    public IslemHatasi(String mesaj) {
        super(mesaj);
    }
}
