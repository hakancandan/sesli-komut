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

    static String sec(Context c, String tr, String en) {
        return ingilizce(c) ? en : tr;
    }
}
