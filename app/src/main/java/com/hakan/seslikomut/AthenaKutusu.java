package com.hakan.seslikomut;

import android.app.PendingIntent;
import android.content.Intent;
import android.os.Build;
import android.service.quicksettings.TileService;

/** Hızlı ayarlar panelindeki "Athena" düğmesi. */
public class AthenaKutusu extends TileService {
    @Override
    public void onClick() {
        unlockAndRun(() -> {
            Intent i = new Intent(this, MainActivity.class)
                    .putExtra("konus", true)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            if (Build.VERSION.SDK_INT >= 34) {
                startActivityAndCollapse(PendingIntent.getActivity(this, 1, i,
                        PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
            } else {
                startActivityAndCollapse(i);
            }
        });
    }
}
