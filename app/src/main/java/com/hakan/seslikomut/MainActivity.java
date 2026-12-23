package com.hakan.seslikomut;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.drawable.GradientDrawable;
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

/** Ana hologram ekranı, ayarlar ve rutinler. */
public class MainActivity extends Activity {
    private LinearLayout ekran;
    private String sayfa = "ana";

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (state != null) sayfa = state.getString("sayfa", "ana");
        ciz();
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{
                    Manifest.permission.RECORD_AUDIO,
                    Manifest.permission.POST_NOTIFICATIONS}, 2);
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putString("sayfa", sayfa);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!hazirMi()) return;
        servis("basla");
        if (getIntent().getBooleanExtra("konus", false)) {
            getIntent().removeExtra("konus");
            servis("konus");
        }
    }

    @Override
    public void onBackPressed() {
        if (sayfa.equals("ana")) super.onBackPressed();
        else git("ana");
    }

    private boolean hazirMi() {
        return checkSelfPermission(Manifest.permission.RECORD_AUDIO)
                == PackageManager.PERMISSION_GRANTED && Settings.canDrawOverlays(this);
    }

    private void servis(String is) {
        startForegroundService(new Intent(this, DinlemeServisi.class).setAction(is));
    }

    private void git(String yeni) {
        sayfa = yeni;
        ciz();
    }

    private void ciz() {
        ekran = new LinearLayout(this);
        ekran.setOrientation(LinearLayout.VERTICAL);
        ekran.setPadding(48, 48, 48, 64);
        ScrollView kaydirma = new ScrollView(this);
        kaydirma.setBackgroundColor(0xFF02080F);
        kaydirma.setFitsSystemWindows(true);
        kaydirma.setFillViewport(true);
        kaydirma.addView(ekran);
        setContentView(kaydirma);

        if (sayfa.equals("ayarlar")) ayarlar();
        else if (sayfa.equals("rutinler")) rutinler();
        else anaSayfa();
    }

    private void anaSayfa() {
        baslik(Isim.oku(this).split(",")[0].trim().toUpperCase(Ayar.yerel(this)));
        ReaktorView r = new ReaktorView(this);
        r.setOnClickListener(v -> {
            if (hazirMi()) servis("konus");
            else mesaj("Önce Ayarlar'dan izinleri ver");
        });
        int boy = (int) (320 * getResources().getDisplayMetrics().density);
        ekran.addView(r, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, boy));
        yazi(!hazirMi() ? "İzinler eksik: Ayarlar'a gir"
                : "Konuşmak için reaktöre dokun").setGravity(Gravity.CENTER);
        dugme("RUTİNLER", () -> git("rutinler"));
        dugme("AYARLAR", () -> git("ayarlar"));
    }

    private void ayarlar() {
        baslik("AYARLAR");
        dugme("Üstte göster izni", () -> startActivity(new Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:" + getPackageName()))));
        dugme("Tam kontrol (Erişilebilirlik)", () -> startActivity(
                new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));

        dugme("Tema: " + Ayar.TEMALAR[Ayar.tema(this)], () -> {
            Ayar.al(this).edit()
                    .putInt("tema", (Ayar.tema(this) + 1) % Ayar.TEMALAR.length).apply();
            ciz();
        });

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
        anahtar.setHint("Yeni anahtarı buraya yapıştır");
        anahtar.setInputType(InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        dugme("ANAHTARI KAYDET", () -> {
            String a = anahtar.getText().toString().trim();
            if (a.isEmpty()) {
                mesaj("Kutu boş");
                return;
            }
            Ayar.al(this).edit().putString("anahtar", a).apply();
            ciz();
        });
        dugme("Anahtarı sil (yapay zekayı kapat)", () -> {
            Ayar.al(this).edit().remove("anahtar").apply();
            ciz();
        });

        dugme("Dil: " + Ayar.sec(this, "Türkçe", "English"), () -> {
            Ayar.al(this).edit()
                    .putString("dil", Ayar.ingilizce(this) ? "tr" : "en")
                    .remove("ses").apply();
            ciz();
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
        dugme("‹ GERİ", () -> git("ana"));
    }

    private void rutinler() {
        baslik("RUTİNLER");
        yazi("Sözü söyleyince tarif edilen işler yapılır (yapay zeka anahtarı gerekir).");
        for (String ad : Rutin.adlar(this)) {
            yazi("\"" + ad + "\": " + Rutin.tarif(this, ad));
            dugme("Sil: " + ad, () -> {
                Rutin.sil(this, ad);
                ciz();
            });
        }
        yazi("Yeni rutin: ne diyeceksin?");
        EditText ad = kutu("");
        ad.setHint("örnek: işe gidiyorum");
        yazi("Ne yapılsın?");
        EditText tarif = kutu("");
        tarif.setHint("örnek: Haritalar'ı aç ve pil durumunu söyle");
        dugme("RUTİNİ EKLE", () -> {
            String a = ad.getText().toString().trim();
            String t = tarif.getText().toString().trim();
            if (a.length() < 3 || t.isEmpty()) {
                mesaj("İki kutuyu da doldur");
                return;
            }
            Rutin.ekle(this, a, t);
            ciz();
        });
        dugme("‹ GERİ", () -> git("ana"));
    }

    private void dene() {
        Ses.soyle(this, Ayar.sec(this, "Buyur ", "Yes ") + Ses.hitap(this), null);
    }

    private void baslik(String s) {
        TextView t = yazi(s);
        t.setTextSize(28);
        t.setLetterSpacing(.3f);
        t.setGravity(Gravity.CENTER);
    }

    private TextView yazi(String s) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextColor(Ayar.renk(this));
        t.setTextSize(16);
        t.setPadding(0, 32, 0, 8);
        ekran.addView(t);
        return t;
    }

    private EditText kutu(String s) {
        EditText e = new EditText(this);
        e.setText(s);
        e.setTextColor(0xFFFFFFFF);
        e.setHintTextColor(0xFF607080);
        ekran.addView(e);
        return e;
    }

    private void dugme(String s, Runnable r) {
        Button b = new Button(this);
        b.setText(s);
        b.setTextColor(Ayar.renk(this));
        GradientDrawable cerceve = new GradientDrawable();
        cerceve.setColor(0xFF06131F);
        cerceve.setStroke(3, Ayar.renk(this));
        cerceve.setCornerRadius(24);
        b.setBackground(cerceve);
        b.setOnClickListener(v -> r.run());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = 24;
        ekran.addView(b, lp);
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
        ciz();
    }

    private void mesaj(String m) {
        Toast.makeText(this, m, Toast.LENGTH_LONG).show();
    }
}
