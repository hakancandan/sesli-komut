package com.hakan.seslikomut;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.Locale;

public class Ayar {
    static SharedPreferences al(Context c) {
        return c.getSharedPreferences("ayar", Context.MODE_PRIVATE);
    }

    static boolean ingilizce(Context c) {
        return al(c).getString("dil", "tr").equals("en");
    }

    static Locale yerel(Context c) {
        return ingilizce(c) ? Locale.US : new Locale("tr", "TR");
    }

    static final String[] TEMALAR = {"Turkuaz", "Altın", "Kırmızı", "Yeşil", "Mor"};
    private static final int[] RENKLER = {
            0xFF00E5FF, 0xFFFFC233, 0xFFFF4D5E, 0xFF3CFF9E, 0xFFB57BFF};

    static int tema(Context c) {
        return al(c).getInt("tema", 0) % RENKLER.length;
    }

    static int renk(Context c) {
        return RENKLER[tema(c)];
    }

    static String sec(Context c, String tr, String en) {
        return ingilizce(c) ? en : tr;
    }
}
