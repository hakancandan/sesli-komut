package com.hakan.seslikomut;

import java.util.ArrayList;
import java.util.List;

/** Ana ekrandaki konuşma dökümü ve durum yazısı (yalnızca bellekte tutulur). */
public class Gunluk {
    static final class Satir {
        final boolean benim;
        final String metin;

        Satir(boolean benim, String metin) {
            this.benim = benim;
            this.metin = metin;
        }
    }

    static final List<Satir> satirlar = new ArrayList<>();
    static String durum = "HAZIR";
    static Runnable dinleyen;
    static boolean ekranAcik;
    /** Sıradaki soruya eklenecek fotoğraf (base64 JPEG). */
    static String resim;

    static void resim(String yeni) {
        resim = yeni;
        haber();
    }

    static void ekle(boolean benim, String metin) {
        satirlar.add(new Satir(benim, metin));
        while (satirlar.size() > 30) satirlar.remove(0);
        haber();
    }

    static void durum(String yeni) {
        durum = yeni;
        haber();
    }

    private static void haber() {
        if (dinleyen != null) dinleyen.run();
    }
}
