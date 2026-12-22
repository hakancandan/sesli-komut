package com.hakan.seslikomut;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.speech.RecognizerIntent;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MainActivity extends Activity {
    private static final Locale TR = new Locale("tr", "TR");
    private static final List<String> DOLGU = Arrays.asList(
            "aç", "açar", "misin", "gir", "girer", "başlat", "çal",
            "lütfen", "bana", "şu", "ya", "asistan");
    private static final Pattern YENI_AD = Pattern.compile(
            "(?:adın|adını|ismin|ismini) (.+) (?:yap|olsun)$");
    private static MainActivity son;
    private boolean hazir;
    private EditText kutu;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        son = this;
        menuKur();

        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{
                    Manifest.permission.RECORD_AUDIO,
                    Manifest.permission.POST_NOTIFICATIONS}, 2);
            return;
        }
        if (!Settings.canDrawOverlays(this)) {
            mesaj("'Üstte göster' iznini aç, sonra uygulamaya dön");
            startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName())));
            finish();
            return;
        }
        hazir = true;
        boolean menuden = Intent.ACTION_MAIN.equals(getIntent().getAction());
        startForegroundService(new Intent(this, DinlemeServisi.class)
                .setAction(menuden ? "devam" : "dur"));
        if (!menuden && state == null) dinle();
    }

    private void menuKur() {
        LinearLayout ekran = new LinearLayout(this);
        ekran.setOrientation(LinearLayout.VERTICAL);
        ekran.setPadding(48, 96, 48, 48);

        TextView baslik = new TextView(this);
        baslik.setText("Uyandırma ismi (farklı söylenişleri virgülle ayır)");
        baslik.setTextSize(18);

        kutu = new EditText(this);
        kutu.setText(Isim.oku(this));

        Button kaydet = new Button(this);
        kaydet.setText("KAYDET");
        kaydet.setOnClickListener(v -> {
            String yeni = kutu.getText().toString().trim();
            if (yeni.length() < 3) {
                mesaj("İsim en az 3 harf olmalı");
                return;
            }
            Isim.yaz(this, yeni);
            mesaj("Kaydedildi");
        });

        Button konus = new Button(this);
        konus.setText("KONUŞ");
        konus.setTextSize(32);
        konus.setOnClickListener(v -> dinle());

        ekran.addView(baslik);
        ekran.addView(kutu);
        ekran.addView(kaydet);
        ekran.addView(konus);
        setContentView(ekran);
    }

    @Override
    public void onRequestPermissionsResult(int req, String[] izin, int[] sonuc) {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO)
                == PackageManager.PERMISSION_GRANTED) {
            recreate();
        } else {
            mesaj("Mikrofon izni gerekli");
            finish();
        }
    }

    @Override
    protected void onDestroy() {
        if (hazir && son == this) servis("devam");
        super.onDestroy();
    }

    private void servis(String is) {
        try {
            startService(new Intent(this, DinlemeServisi.class).setAction(is));
        } catch (Exception e) {
            mesaj("Dinleme servisine ulaşılamadı");
        }
    }

    private void dinle() {
        if (hazir) servis("dur");
        Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "tr-TR");
        try {
            startActivityForResult(i, 1);
        } catch (Exception e) {
            mesaj("Ses tanıma bulunamadı");
        }
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        if (req != 1) return;
        if (res == RESULT_OK && data != null) {
            ArrayList<String> sonuc =
                    data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
            if (sonuc != null && !sonuc.isEmpty()) calistir(sonuc.get(0));
        }
        finish();
    }

    private static String sade(String s) {
        return s.toLowerCase(TR).replace('ı', 'i').replace(" ", "");
    }

    private void calistir(String soylenen) {
        String temiz = soylenen.toLowerCase(TR)
                .replaceAll("['’]\\p{L}+", "")
                .replaceAll("[?!,.](?=\\s|$)", "").trim();

        Matcher m = YENI_AD.matcher(temiz);
        if (m.find() && m.group(1).length() >= 3) {
            Isim.yaz(this, m.group(1));
            mesaj("Yeni adım: " + m.group(1));
            return;
        }

        List<String> adlar = Arrays.asList(
                Isim.oku(this).toLowerCase(TR).split("\\s*,\\s*"));
        List<String> kelimeler = new ArrayList<>();
        boolean youtube = false, google = false, ara = false, site = false;
        for (String k : temiz.split("\\s+")) {
            String s = sade(k);
            if (s.equals("youtube")) youtube = true;
            else if (s.equals("google")) google = true;
            else if (s.equals("ara")) ara = true;
            else if (s.startsWith("site")) site = true;
            else if (!DOLGU.contains(k) && !adlar.contains(k)) kelimeler.add(k);
        }
        String kalan = String.join(" ", kelimeler);

        if (youtube && !kalan.isEmpty()) {
            adres("https://www.youtube.com/results?search_query=" + Uri.encode(kalan));
        } else if (kalan.contains(".com")) {
            adres("https://" + kalan.replace(" ", ""));
        } else if ((google && ara) || site) {
            adres("https://www.google.com/search?q=" + Uri.encode(kalan));
        } else {
            String ad = youtube ? "youtube" : google ? "google" : kalan;
            uygulamaAc(ad, soylenen);
        }
    }

    private void uygulamaAc(String ad, String soylenen) {
        String aranan = sade(ad);
        PackageManager pm = getPackageManager();
        Intent ana = new Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_LAUNCHER);
        String paket = null;
        int enUzun = 0;
        for (ResolveInfo r : pm.queryIntentActivities(ana, 0)) {
            String etiket = sade(r.loadLabel(pm).toString());
            boolean uyar = aranan.equals(etiket)
                    || (etiket.length() >= 3 && aranan.startsWith(etiket)
                        && aranan.length() - etiket.length() <= 3);
            if (uyar && etiket.length() > enUzun) {
                paket = r.activityInfo.packageName;
                enUzun = etiket.length();
            }
        }
        if (paket == null) {
            mesaj("Anlamadım: " + soylenen);
            return;
        }
        startActivity(pm.getLaunchIntentForPackage(paket));
    }

    private void adres(String url) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (Exception e) {
            mesaj("Açılamadı");
        }
    }

    private void mesaj(String m) {
        Toast.makeText(this, m, Toast.LENGTH_LONG).show();
    }
}
