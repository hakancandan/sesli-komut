package com.hakan.seslikomut;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.graphics.PixelFormat;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.view.Gravity;
import android.view.WindowManager;
import android.widget.Toast;
import java.util.ArrayList;
import org.vosk.Model;
import org.vosk.Recognizer;
import org.vosk.android.RecognitionListener;
import org.vosk.android.SpeechService;
import org.vosk.android.StorageService;

/**
 * İki durum: isim bekleme (Vosk) ve sohbet (Android ses tanıma).
 * Sohbette 5 saniye konuşma olmazsa isim beklemeye döner.
 */
public class DinlemeServisi extends Service implements RecognitionListener {
    private static final long SESSIZLIK = 5000;

    private final Handler ana = new Handler(Looper.getMainLooper());
    private Model model;
    private Recognizer rec;
    private SpeechService ses;
    private SpeechRecognizer tanima;
    private ReaktorView reaktor;
    private boolean sohbet;
    private int tur;

    @Override
    public void onCreate() {
        super.onCreate();
        getSystemService(NotificationManager.class).createNotificationChannel(
                new NotificationChannel("dinleme", "Dinleme",
                        NotificationManager.IMPORTANCE_LOW));
        PendingIntent kapat = PendingIntent.getService(this, 0,
                new Intent(this, DinlemeServisi.class).setAction("kapat"),
                PendingIntent.FLAG_IMMUTABLE);
        Notification n = new Notification.Builder(this, "dinleme")
                .setContentTitle("Sesli Komut dinliyor")
                .setSmallIcon(android.R.drawable.ic_btn_speak_now)
                .addAction(new Notification.Action.Builder(null, "Kapat", kapat).build())
                .build();
        if (Build.VERSION.SDK_INT >= 30) {
            startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE);
        } else {
            startForeground(1, n);
        }
        StorageService.unpack(this, "model-tr", "model",
                m -> {
                    model = m;
                    if (!sohbet) isimBekle();
                },
                e -> mesaj("Ses modeli yüklenemedi: " + e.getMessage()));
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String is = intent == null ? "" : String.valueOf(intent.getAction());
        if (is.equals("kapat")) {
            stopSelf();
        } else if (is.equals("konus")) {
            sohbetBaslat();
        }
        return START_NOT_STICKY;
    }

    private void isimBekle() {
        sohbet = false;
        tur++;
        Komut.iptal();
        Zeka.iptal();
        tanimaKapat();
        panelGizle();
        if (model == null || ses != null) return;
        try {
            rec = new Recognizer(model, 16000.0f);
            ses = new SpeechService(rec, 16000.0f);
            ses.startListening(this);
        } catch (Exception e) {
            mesaj("Mikrofon açılamadı");
        }
    }

    private void voskKapat() {
        if (ses != null) {
            ses.stop();
            ses.shutdown();
            ses = null;
        }
        if (rec != null) {
            rec.close();
            rec = null;
        }
    }

    private void sohbetBaslat() {
        if (sohbet) return;
        sohbet = true;
        voskKapat();
        panelGoster();
        soyle(Ayar.sec(this, "Buyur ", "Yes ") + Ses.hitap(this));
    }

    /** Önce konuşur, bitince dinler; kendi sesini komut sanmaz. */
    private void soyle(String metin) {
        int bu = ++tur;
        tanimaKapat();
        if (reaktor != null) reaktor.guc(2.5f);
        Ses.soyle(this, metin, () -> {
            if (bu == tur && sohbet) dinle();
        });
    }

    private void dinle() {
        tanimaKapat();
        if (reaktor != null) reaktor.guc(1f);
        int bu = ++tur;
        Runnable zamanAsimi = () -> {
            if (bu == tur) isimBekle();
        };
        tanima = SpeechRecognizer.createSpeechRecognizer(this);
        tanima.setRecognitionListener(new android.speech.RecognitionListener() {
            @Override public void onBeginningOfSpeech() {
                ana.removeCallbacks(zamanAsimi);
                if (reaktor != null) reaktor.guc(4f);
            }
            @Override public void onResults(Bundle b) {
                if (bu != tur) return;
                ana.removeCallbacks(zamanAsimi);
                ArrayList<String> s =
                        b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                if (s == null || s.isEmpty()) {
                    isimBekle();
                    return;
                }
                String komut = s.get(0).toLowerCase(Ayar.yerel(DinlemeServisi.this)).trim();
                if (komut.matches("kapat|tamam bu kadar|dinlemeyi bırak|stop|that is all")) {
                    isimBekle();
                    return;
                }
                String istek = s.get(0);
                String rutin = Komut.onayBekliyor() ? null
                        : Rutin.bul(DinlemeServisi.this, istek);
                if (rutin != null && !Zeka.acik(DinlemeServisi.this)) {
                    soyle("Rutinler için yapay zeka anahtarı gerekli");
                    return;
                }
                if (rutin != null) {
                    istek = "Şu rutinin tüm adımlarını sırayla yap, hepsi bitmeden bitir "
                            + "true yapma, sonunda bitti ile söyle: " + rutin;
                }
                String cevap = rutin != null ? null
                        : Komut.calistir(DinlemeServisi.this, istek);
                if (cevap != null) {
                    soyle(cevap);
                    return;
                }
                tanimaKapat();
                if (reaktor != null) reaktor.guc(5f);
                int benim = ++tur;
                Zeka.baslat(DinlemeServisi.this, istek, soz -> {
                    if (benim == tur && sohbet) soyle(soz);
                });
            }
            @Override public void onError(int hata) {
                if (bu != tur) return;
                ana.removeCallbacks(zamanAsimi);
                isimBekle();
            }
            @Override public void onReadyForSpeech(Bundle b) { }
            @Override public void onRmsChanged(float v) { }
            @Override public void onBufferReceived(byte[] b) { }
            @Override public void onEndOfSpeech() { }
            @Override public void onPartialResults(Bundle b) { }
            @Override public void onEvent(int t, Bundle b) { }
        });
        Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE,
                Ayar.sec(this, "tr-TR", "en-US"));
        tanima.startListening(i);
        ana.postDelayed(zamanAsimi, SESSIZLIK);
    }

    private void tanimaKapat() {
        if (tanima != null) {
            tanima.destroy();
            tanima = null;
        }
    }

    private void panelGoster() {
        if (reaktor != null) return;
        int boy = (int) (140 * getResources().getDisplayMetrics().density);
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(boy, boy,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
        lp.y = boy / 2;
        lp.alpha = .8f;
        reaktor = new ReaktorView(this);
        try {
            getSystemService(WindowManager.class).addView(reaktor, lp);
        } catch (Exception e) {
            reaktor = null;
        }
    }

    private void panelGizle() {
        if (reaktor == null) return;
        getSystemService(WindowManager.class).removeView(reaktor);
        reaktor = null;
    }

    private void kontrol(String duyulan) {
        if (ses != null && Isim.uyandiMi(this, duyulan)) sohbetBaslat();
    }

    @Override public void onPartialResult(String s) { kontrol(s); }
    @Override public void onResult(String s) { kontrol(s); }
    @Override public void onFinalResult(String s) { }
    @Override public void onTimeout() { }
    @Override public void onError(Exception e) { mesaj("Dinleme hatası"); }

    private void mesaj(String m) {
        Toast.makeText(this, m, Toast.LENGTH_LONG).show();
    }

    @Override
    public void onDestroy() {
        tur++;
        sohbet = false;
        Komut.iptal();
        Zeka.iptal();
        voskKapat();
        tanimaKapat();
        panelGizle();
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
