package com.hakan.seslikomut;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Telefon açılınca hatırlatır; mikrofon arka plandan kendiliğinden açılamaz. */
public class BaslatmaAlici extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent i) {
        if (!Intent.ACTION_BOOT_COMPLETED.equals(i.getAction())) return;
        NotificationManager m = c.getSystemService(NotificationManager.class);
        m.createNotificationChannel(new NotificationChannel("acilis", "Açılış",
                NotificationManager.IMPORTANCE_DEFAULT));
        PendingIntent ac = PendingIntent.getActivity(c, 0,
                new Intent(c, MainActivity.class), PendingIntent.FLAG_IMMUTABLE);
        m.notify(2, new Notification.Builder(c, "acilis")
                .setContentTitle("Athena uyuyor")
                .setContentText("Dinlemeyi başlatmak için dokun")
                .setSmallIcon(android.R.drawable.ic_btn_speak_now)
                .setContentIntent(ac)
                .setAutoCancel(true)
                .build());
    }
}
