package com.hakan.seslikomut;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.text.InputType;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;
import java.util.List;

public class MainActivity extends Activity {
    private static final int RENK = 0xFF00E5FF;
    private LinearLayout ekran;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        panel();
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{
                    Manifest.permission.RECORD_AUDIO,
                    Manifest.permission.POST_NOTIFICATIONS}, 2);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (hazirMi()) servis("basla");
    }

    private boolean hazirMi() {
        return checkSelfPermission(Manifest.permission.RECORD_AUDIO)
                == PackageManager.PERMISSION_GRANTED && Settings.canDrawOverlays(this);
    }

    private void servis(String is) {
        startForegroundService(new Intent(this, DinlemeServisi.class).setAction(is));
    }

    private void panel() {
        ekran = new LinearLayout(this);
        ekran.setOrientation(LinearLayout.VERTICAL);
        ekran.setPadding(48, 64, 48, 64);
        ScrollView kaydirma = new ScrollView(this);
        kaydirma.setBackgroundColor(0xFF02080F);
        kaydirma.addView(ekran);
        setContentView(kaydirma);

        ReaktorView r = new ReaktorView(this);
        r.setOnClickListener(v -> {
            if (hazirMi()) servis("konus");
            else mesaj("Önce izinleri ver");
        });
        int boy = (int) (220 * getResources().getDisplayMetrics().density);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(boy, boy);
        lp.gravity = Gravity.CENTER_HORIZONTAL;
        ekran.addView(r, lp);
        yazi("Konuşmak için reaktöre dokun");

        dugme("1. Üstte göster izni", () -> startActivity(new Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:" + getPackageName()))));
        dugme("2. Tam kontrol (Erişilebilirlik)", () -> startActivity(
                new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));

        yazi("Uyandırma ismi (söylenişleri virgülle ayır)");
        EditText isim = kutu(Isim.oku(this));
        yazi("Sana nasıl seslensin?");
        EditText hitap = kutu(Ses.hitap(this));
        dugme("KAYDET", () -> {
            String i = isim.getText().toString().trim();
            String h = hitap.getText().toString().trim();
            if (i.length() < 3 || h.isEmpty()) {
                mesaj("İsim en az 3 harf olmalı, hitap boş olmamalı");
                return;
            }
            Isim.yaz(this, i);
            Ses.hitapYaz(this, h);
            mesaj("Kaydedildi");
        });

        yazi("Yapay zeka anahtarı: " + (Zeka.acik(this) ? "kayıtlı" : "yok"));
        EditText anahtar = kutu("");
        anahtar.setHint("Anahtarı buraya yapıştır");
        anahtar.setHintTextColor(0xFF607080);
        anahtar.setInputType(InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        dugme("ANAHTARI KAYDET (boş = yapay zekayı kapat)", () -> {
            Ayar.al(this).edit()
                    .putString("anahtar", anahtar.getText().toString().trim()).apply();
            recreate();
        });

        dugme("Dil: " + Ayar.sec(this, "Türkçe", "English"), () -> {
            Ayar.al(this).edit()
                    .putString("dil", Ayar.ingilizce(this) ? "tr" : "en")
                    .remove("ses").apply();
            recreate();
        });

        dugme("Sesi değiştir", () -> Ses.hazirla(this, () -> {
            List<String> sesler = Ses.sesler(this);
            if (sesler.isEmpty()) {
                mesaj("Bu dil için yüklü ses yok");
                return;
            }
            int sira = (sesler.indexOf(Ayar.al(this).getString("ses", "")) + 1)
                    % sesler.size();
            Ayar.al(this).edit().putString("ses", sesler.get(sira)).apply();
            mesaj("Ses " + (sira + 1) + "/" + sesler.size());
            dene();
        }));

        ayarCubugu("Konuşma hızı", "hiz");
        ayarCubugu("Ses tonu", "ton");
        dugme("Sesi dene", this::dene);
        dugme("Dinlemeyi kapat", () -> stopService(
                new Intent(this, DinlemeServisi.class)));

        yazi("Komutlar: geri dön, ana ekran, aşağı kaydır, yukarı kaydır, "
                + "sola kaydır, bildirimleri aç, son uygulamalar, ... dokun, "
                + "... yaz, gönder, YouTube'da ... aç, kapat");
    }

    private void dene() {
        Ses.soyle(this, Ayar.sec(this, "Buyur ", "Yes ") + Ses.hitap(this), null);
    }

    private void yazi(String s) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextColor(RENK);
        t.setTextSize(16);
        t.setPadding(0, 32, 0, 8);
        ekran.addView(t);
    }

    private EditText kutu(String s) {
        EditText e = new EditText(this);
        e.setText(s);
        e.setTextColor(0xFFFFFFFF);
        ekran.addView(e);
        return e;
    }

    private void dugme(String s, Runnable r) {
        Button b = new Button(this);
        b.setText(s);
        b.setOnClickListener(v -> r.run());
        ekran.addView(b);
    }

    private void ayarCubugu(String ad, String anahtar) {
        yazi(ad);
        SeekBar s = new SeekBar(this);
        s.setMin(50);
        s.setMax(160);
        s.setProgress(Ayar.al(this).getInt(anahtar, 100));
        s.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar b, int v, boolean kullanici) {
                if (kullanici) Ayar.al(MainActivity.this).edit().putInt(anahtar, v).apply();
            }
            @Override public void onStartTrackingTouch(SeekBar b) { }
            @Override public void onStopTrackingTouch(SeekBar b) { }
        });
        ekran.addView(s);
    }

    @Override
    public void onRequestPermissionsResult(int req, String[] izin, int[] sonuc) {
        if (hazirMi()) servis("basla");
    }

    private void mesaj(String m) {
        Toast.makeText(this, m, Toast.LENGTH_LONG).show();
    }
}
