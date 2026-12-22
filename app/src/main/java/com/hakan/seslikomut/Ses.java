package com.hakan.seslikomut;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import java.util.Locale;

public class Ses {
    private static final Handler ana = new Handler(Looper.getMainLooper());
    private static TextToSpeech tts;
    private static boolean hazir;
    private static String bekleyen;
    private static Runnable sonraki;

    static String hitap(Context c) {
        return c.getSharedPreferences("ayar", Context.MODE_PRIVATE)
                .getString("hitap", "Efendim");
    }

    static void hitapYaz(Context c, String hitap) {
        c.getSharedPreferences("ayar", Context.MODE_PRIVATE)
                .edit().putString("hitap", hitap).apply();
    }

    static void soyle(Context c, String metin, Runnable sonra) {
        bekleyen = metin;
        sonraki = sonra;
        if (tts == null) {
            tts = new TextToSpeech(c.getApplicationContext(), durum -> {
                if (durum != TextToSpeech.SUCCESS) {
                    tts = null;
                    bitti();
                    return;
                }
                tts.setLanguage(new Locale("tr", "TR"));
                tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
                    @Override public void onStart(String id) { }
                    @Override public void onDone(String id) { bitti(); }
                    @Override public void onError(String id) { bitti(); }
                });
                hazir = true;
                konus();
            });
        } else if (hazir) {
            konus();
        }
    }

    private static void konus() {
        tts.speak(bekleyen, TextToSpeech.QUEUE_FLUSH, null, "s");
    }

    private static void bitti() {
        ana.post(() -> {
            Runnable r = sonraki;
            sonraki = null;
            if (r != null) r.run();
        });
    }
}
