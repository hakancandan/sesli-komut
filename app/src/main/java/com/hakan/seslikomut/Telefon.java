package com.hakan.seslikomut;

import android.content.Context;
import android.content.Intent;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.media.AudioManager;
import android.provider.AlarmClock;
import android.provider.Settings;

/** Ayar sayfaları, ses, fener, alarm ve zamanlayıcı. */
public class Telefon {
    static boolean yap(Context c, String eylem, String deger) {
        try {
            if (eylem.equals("ses")) {
                int yon = deger.equals("artir") ? AudioManager.ADJUST_RAISE
                        : deger.equals("azalt") ? AudioManager.ADJUST_LOWER
                        : deger.equals("kapat") ? AudioManager.ADJUST_MUTE
                        : AudioManager.ADJUST_UNMUTE;
                c.getSystemService(AudioManager.class).adjustStreamVolume(
                        AudioManager.STREAM_MUSIC, yon, AudioManager.FLAG_SHOW_UI);
                return true;
            }
            if (eylem.equals("fener")) {
                CameraManager k = c.getSystemService(CameraManager.class);
                for (String id : k.getCameraIdList()) {
                    Boolean var = k.getCameraCharacteristics(id)
                            .get(CameraCharacteristics.FLASH_INFO_AVAILABLE);
                    if (var != null && var) {
                        k.setTorchMode(id, deger.equals("ac"));
                        return true;
                    }
                }
                return false;
            }
            Intent i;
            if (eylem.equals("alarm")) {
                String[] z = deger.split(":");
                i = new Intent(AlarmClock.ACTION_SET_ALARM)
                        .putExtra(AlarmClock.EXTRA_HOUR, Integer.parseInt(z[0].trim()))
                        .putExtra(AlarmClock.EXTRA_MINUTES, Integer.parseInt(z[1].trim()))
                        .putExtra(AlarmClock.EXTRA_SKIP_UI, true);
            } else if (eylem.equals("zamanlayici")) {
                i = new Intent(AlarmClock.ACTION_SET_TIMER)
                        .putExtra(AlarmClock.EXTRA_LENGTH, Integer.parseInt(deger.trim()))
                        .putExtra(AlarmClock.EXTRA_SKIP_UI, true);
            } else {
                i = new Intent(sayfa(deger));
            }
            c.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private static String sayfa(String ad) {
        switch (ad) {
            case "wifi": return Settings.ACTION_WIFI_SETTINGS;
            case "bluetooth": return Settings.ACTION_BLUETOOTH_SETTINGS;
            case "ses": return Settings.ACTION_SOUND_SETTINGS;
            case "ekran": return Settings.ACTION_DISPLAY_SETTINGS;
            case "pil": return Intent.ACTION_POWER_USAGE_SUMMARY;
            case "konum": return Settings.ACTION_LOCATION_SOURCE_SETTINGS;
            case "uygulamalar": return Settings.ACTION_APPLICATION_SETTINGS;
            case "bildirim": return "android.settings.NOTIFICATION_SETTINGS";
            case "internet": return Settings.ACTION_WIRELESS_SETTINGS;
            case "depolama": return Settings.ACTION_INTERNAL_STORAGE_SETTINGS;
            default: return Settings.ACTION_SETTINGS;
        }
    }
}
