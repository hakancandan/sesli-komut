package com.hakan.seslikomut;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.speech.tts.Voice;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

public class Ses {
    private static final Handler ana = new Handler(Looper.getMainLooper());
    private static TextToSpeech tts;
    private static boolean hazir;
    private static Runnable bekleyen;
    private static Runnable sonraki;
    private static int sira;

    static String hitap(Context c) {
        return Ayar.al(c).getString("hitap", "Efendim");
    }

    static void hitapYaz(Context c, String hitap) {
        Ayar.al(c).edit().putString("hitap", hitap).apply();
    }

    static void hazirla(Context c, Runnable r) {
        if (hazir) {
            r.run();
            return;
        }
        bekleyen = r;
        if (tts != null) return;
        tts = new TextToSpeech(c.getApplicationContext(), durum -> ana.post(() -> {
            if (durum != TextToSpeech.SUCCESS) {
                tts = null;
                bitti(String.valueOf(sira));
                return;
            }
            tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
                @Override public void onStart(String id) { }
                @Override public void onDone(String id) { bitti(id); }
                @Override public void onError(String id) { bitti(id); }
            });
            hazir = true;
            Runnable b = bekleyen;
            bekleyen = null;
            if (b != null) b.run();
        }));
    }

    static List<String> sesler(Context c) {
        List<String> adlar = new ArrayList<>();
        if (!hazir) return adlar;
        Set<Voice> hepsi = tts.getVoices();
        if (hepsi == null) return adlar;
        for (Voice v : hepsi) {
            if (v.getLocale().getLanguage().equals(Ayar.yerel(c).getLanguage())) {
                adlar.add(v.getName());
            }
        }
        Collections.sort(adlar);
        return adlar;
    }

    static void soyle(Context c, String metin, Runnable sonra) {
        sonraki = sonra;
        String id = String.valueOf(++sira);
        hazirla(c, () -> {
            tts.setLanguage(Ayar.yerel(c));
            String secili = Ayar.al(c).getString("ses", "");
            Set<Voice> hepsi = tts.getVoices();
            if (hepsi != null) {
                for (Voice v : hepsi) {
                    if (v.getName().equals(secili) && v.getLocale().getLanguage()
                            .equals(Ayar.yerel(c).getLanguage())) {
                        tts.setVoice(v);
                    }
                }
            }
            tts.setSpeechRate(Ayar.al(c).getInt("hiz", 100) / 100f);
            tts.setPitch(Ayar.al(c).getInt("ton", 100) / 100f);
            tts.speak(metin, TextToSpeech.QUEUE_FLUSH, null, id);
        });
    }

    private static void bitti(String id) {
        ana.post(() -> {
            if (!id.equals(String.valueOf(sira))) return;
            Runnable r = sonraki;
            sonraki = null;
            if (r != null) r.run();
        });
    }
}
