package com.hakan.seslikomut;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.IBinder;
import android.widget.Toast;
import org.vosk.Model;
import org.vosk.Recognizer;
import org.vosk.android.RecognitionListener;
import org.vosk.android.SpeechService;
import org.vosk.android.StorageService;

public class DinlemeServisi extends Service implements RecognitionListener {
    private Model model;
    private Recognizer rec;
    private SpeechService ses;
    private boolean bekle;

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
                    basla();
                },
                e -> mesaj("Ses modeli yüklenemedi: " + e.getMessage()));
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String is = intent == null ? "" : String.valueOf(intent.getAction());
        if (is.equals("kapat")) {
            bekle = true;
            durdur();
            stopSelf();
        } else if (is.equals("dur")) {
            bekle = true;
            durdur();
        } else if (is.equals("devam")) {
            bekle = false;
            basla();
        }
        return START_NOT_STICKY;
    }

    private void basla() {
        if (model == null || bekle || ses != null) return;
        try {
            rec = new Recognizer(model, 16000.0f);
            ses = new SpeechService(rec, 16000.0f);
            ses.startListening(this);
        } catch (Exception e) {
            mesaj("Mikrofon açılamadı");
        }
    }

    private void durdur() {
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

    private void kontrol(String duyulan) {
        if (ses == null) return;
        if (duyulan.contains("jarvis") || duyulan.contains("carvis")
                || duyulan.contains("asistan")) {
            bekle = true;
            durdur();
            startActivity(new Intent(this, MainActivity.class).addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
        }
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
        durdur();
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
