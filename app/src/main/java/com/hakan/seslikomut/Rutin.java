package com.hakan.seslikomut;

import android.content.Context;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import org.json.JSONObject;

/** Tek cümleyle birkaç iş: tetikleyen söz ve yapılacakların tarifi. */
public class Rutin {
    private static JSONObject oku(Context c) {
        String kayit = Ayar.al(c).getString("rutinler", null);
        try {
            if (kayit != null) return new JSONObject(kayit);
            return new JSONObject()
                    .put("günaydın", "Günaydın de, bugünün tarihini, saati ve pil durumunu söyle.")
                    .put("iyi geceler", "Sesi kapat, feneri kapat, sonra iyi geceler de.")
                    .put("mola zamanı", "Youtube'da sakin müzik aç.");
        } catch (Exception e) {
            return new JSONObject();
        }
    }

    private static void yaz(Context c, JSONObject j) {
        Ayar.al(c).edit().putString("rutinler", j.toString()).apply();
    }

    private static String sade(Context c, String s) {
        Locale y = Ayar.yerel(c);
        return s.toLowerCase(y).replaceAll("[?!,.]", "").trim();
    }

    static List<String> adlar(Context c) {
        List<String> l = new ArrayList<>();
        for (Iterator<String> i = oku(c).keys(); i.hasNext(); ) l.add(i.next());
        return l;
    }

    static String tarif(Context c, String ad) {
        return oku(c).optString(ad);
    }

    /** Söylenen bir rutinse tarifini, değilse null döndürür. */
    static String bul(Context c, String soylenen) {
        String s = sade(c, soylenen);
        for (String ad : adlar(c)) {
            if (sade(c, ad).equals(s)) return tarif(c, ad);
        }
        return null;
    }

    static void ekle(Context c, String ad, String tarif) {
        try {
            yaz(c, oku(c).put(sade(c, ad), tarif));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    static void sil(Context c, String ad) {
        JSONObject j = oku(c);
        j.remove(ad);
        yaz(c, j);
    }
}
