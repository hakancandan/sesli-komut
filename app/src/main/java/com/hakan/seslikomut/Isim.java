package com.hakan.seslikomut;

import android.content.Context;
import java.util.Locale;

public class Isim {
    private static final Locale TR = new Locale("tr", "TR");

    static String oku(Context c) {
        return c.getSharedPreferences("ayar", Context.MODE_PRIVATE)
                .getString("isim", "athena, atina, atena");
    }

    static void yaz(Context c, String isim) {
        c.getSharedPreferences("ayar", Context.MODE_PRIVATE)
                .edit().putString("isim", isim).apply();
    }

    static boolean uyandiMi(Context c, String duyulan) {
        for (String ad : (oku(c) + ",asistan").split(",")) {
            String a = ad.trim().toLowerCase(TR);
            if (a.length() >= 3 && duyulan.contains(a)) return true;
        }
        return false;
    }
}
