package com.hakan.seslikomut;

import android.Manifest;
import android.app.Activity;
import android.content.ContentValues;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Insets;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.provider.Settings;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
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
    private Uri cekilen;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (state != null) {
            sayfa = state.getString("sayfa", "ana");
            cekilen = state.getParcelable("cekilen");
        }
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
        state.putParcelable("cekilen", cekilen);
    }

    @Override
    protected void onResume() {
        super.onResume();
        Gunluk.ekranAcik = true;
        if (sayfa.equals("ana")) ciz();
        if (!hazirMi()) return;
        servis("basla");
        if (getIntent().getBooleanExtra("konus", false)) {
            getIntent().removeExtra("konus");
            servis("konus");
        }
    }

    @Override
    protected void onPause() {
        Gunluk.ekranAcik = false;
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        Gunluk.dinleyen = null;
        super.onDestroy();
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
        Gunluk.dinleyen = null;
        if (sayfa.equals("ana")) {
            anaSayfa();
            return;
        }
        ekran = new LinearLayout(this);
        ekran.setOrientation(LinearLayout.VERTICAL);
        ekran.setPadding(48, 48, 48, 64);
        ScrollView kaydirma = new ScrollView(this);
        kaydirma.addView(ekran);
        yerlestir(kaydirma);
        if (sayfa.equals("ayarlar")) ayarlar();
        else rutinler();
    }

    /** Sistem çubukları ve klavye içeriğin üstüne binmesin. */
    private void yerlestir(View icerik) {
        FrameLayout kok = new FrameLayout(this);
        kok.setBackgroundColor(0xFF02080F);
        kok.addView(icerik);
        if (Build.VERSION.SDK_INT >= 30) {
            getWindow().setDecorFitsSystemWindows(false);
            kok.setOnApplyWindowInsetsListener((v, ic) -> {
                Insets i = ic.getInsets(WindowInsets.Type.systemBars()
                        | WindowInsets.Type.ime());
                v.setPadding(i.left, i.top, i.right, i.bottom);
                return WindowInsets.CONSUMED;
            });
        } else {
            kok.setFitsSystemWindows(true);
        }
        setContentView(kok);
    }

    private int dp(int d) {
        return (int) (d * getResources().getDisplayMetrics().density);
    }

    private TextView simge(String s, Runnable r) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(22);
        t.setTextColor(Ayar.renk(this));
        t.setGravity(Gravity.CENTER);
        t.setOnClickListener(v -> r.run());
        return t;
    }

    private GradientDrawable yuvarlak(int dolgu) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(dolgu);
        g.setStroke(dp(1), (Ayar.renk(this) & 0xFFFFFF) | 0x66000000);
        g.setCornerRadius(dp(28));
        return g;
    }

    private void anaSayfa() {
        LinearLayout ana = new LinearLayout(this);
        ana.setOrientation(LinearLayout.VERTICAL);
        ana.setPadding(dp(16), dp(8), dp(16), dp(12));

        LinearLayout ust = new LinearLayout(this);
        ust.setGravity(Gravity.CENTER_VERTICAL);
        TextView ad = new TextView(this);
        ad.setText(Isim.oku(this).split(",")[0].trim().toUpperCase(Ayar.yerel(this)));
        ad.setTextColor(0xFFFFFFFF);
        ad.setTextSize(22);
        ad.setLetterSpacing(.45f);
        ust.addView(ad, new LinearLayout.LayoutParams(0, dp(48), 1));
        ad.setGravity(Gravity.CENTER_VERTICAL);
        ust.addView(simge("☰", () -> git("rutinler")),
                new LinearLayout.LayoutParams(dp(48), dp(48)));
        ust.addView(simge("⚙", () -> git("ayarlar")),
                new LinearLayout.LayoutParams(dp(48), dp(48)));
        ana.addView(ust);

        ReaktorView reaktor = new ReaktorView(this);
        reaktor.setOnClickListener(v -> konus());
        ana.addView(reaktor, new LinearLayout.LayoutParams(-1, 0, 1.2f));

        TextView durum = new TextView(this);
        durum.setTextColor(Ayar.renk(this));
        durum.setTextSize(16);
        durum.setLetterSpacing(.45f);
        durum.setGravity(Gravity.CENTER);
        ana.addView(durum);

        LinearLayout dokum = new LinearLayout(this);
        dokum.setOrientation(LinearLayout.VERTICAL);
        ScrollView kaydirma = new ScrollView(this);
        kaydirma.setVerticalFadingEdgeEnabled(true);
        kaydirma.setFadingEdgeLength(dp(60));
        kaydirma.addView(dokum);
        ana.addView(kaydirma, new LinearLayout.LayoutParams(-1, 0, 1));

        TextView ek = new TextView(this);
        ek.setText("📷 Fotoğraf hazır: sorunu yaz veya söyle   ✕");
        ek.setTextColor(Ayar.renk(this));
        ek.setGravity(Gravity.CENTER);
        ek.setPadding(0, dp(6), 0, dp(8));
        ek.setOnClickListener(v -> Gunluk.resim(null));
        ana.addView(ek);

        LinearLayout alt = new LinearLayout(this);
        alt.setGravity(Gravity.CENTER_VERTICAL);
        EditText giris = new EditText(this);
        giris.setHint("Yaz…");
        giris.setTextColor(0xFFFFFFFF);
        giris.setHintTextColor(0xFF607080);
        giris.setSingleLine(true);
        giris.setImeOptions(EditorInfo.IME_ACTION_SEND);
        giris.setPadding(dp(20), 0, dp(20), 0);
        giris.setBackground(yuvarlak(0xFF06131F));
        Runnable gonder = () -> {
            String metin = giris.getText().toString().trim();
            if (metin.isEmpty()) {
                if (Gunluk.resim == null) return;
                metin = Ayar.sec(this, "Bu fotoğrafta ne var?", "What is in this photo?");
            }
            if (!hazirMi()) {
                mesaj("Önce Ayarlar'dan izinleri ver");
                return;
            }
            giris.setText("");
            startForegroundService(new Intent(this, DinlemeServisi.class)
                    .setAction("yazi").putExtra("metin", metin));
        };
        giris.setOnEditorActionListener((v, kod, olay) -> {
            gonder.run();
            return true;
        });
        TextView galeri = simge("🖼", this::galeridenSec);
        alt.addView(galeri, new LinearLayout.LayoutParams(dp(44), dp(52)));
        alt.addView(giris, new LinearLayout.LayoutParams(0, dp(52), 1));
        TextView ok = simge("➤", gonder);
        ok.setBackground(yuvarlak(0xFF06131F));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(44), dp(44));
        lp.leftMargin = dp(6);
        alt.addView(ok, lp);
        TextView kamera = simge("📷", this::fotografCek);
        kamera.setBackground(yuvarlak(0xFF06131F));
        LinearLayout.LayoutParams lk = new LinearLayout.LayoutParams(dp(48), dp(48));
        lk.leftMargin = dp(6);
        alt.addView(kamera, lk);
        TextView mikrofon = simge("🎤", this::konus);
        mikrofon.setBackground(yuvarlak(Ayar.renk(this)));
        LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(dp(56), dp(56));
        lp2.leftMargin = dp(6);
        alt.addView(mikrofon, lp2);
        ana.addView(alt);
        yerlestir(ana);

        Runnable yenile = () -> {
            ek.setVisibility(Gunluk.resim == null ? View.GONE : View.VISIBLE);
            durum.setText(hazirMi() ? Gunluk.durum : "İZİN GEREKLİ");
            reaktor.guc(Gunluk.durum.equals("DİNLİYOR") ? 3f
                    : Gunluk.durum.equals("KONUŞUYOR") ? 4f
                    : Gunluk.durum.equals("DÜŞÜNÜYOR") ? 5f : 1f);
            dokum.removeAllViews();
            int n = Gunluk.satirlar.size();
            for (int i = 0; i < n; i++) {
                Gunluk.Satir s = Gunluk.satirlar.get(i);
                TextView t = new TextView(this);
                t.setText(s.metin);
                t.setTextSize(s.benim ? 15 : 17);
                t.setTextColor(s.benim ? 0xFF7A8A99 : 0xFFFFFFFF);
                t.setAlpha(Math.max(.25f, 1f - (n - 1 - i) * .18f));
                t.setGravity(Gravity.CENTER);
                t.setPadding(0, dp(6), 0, dp(6));
                dokum.addView(t);
            }
            kaydirma.post(() -> kaydirma.fullScroll(View.FOCUS_DOWN));
        };
        Gunluk.dinleyen = yenile;
        yenile.run();
    }

    private void galeridenSec() {
        try {
            startActivityForResult(new Intent(Intent.ACTION_GET_CONTENT)
                    .setType("image/*"), 10);
        } catch (Exception e) {
            mesaj("Galeri açılamadı");
        }
    }

    private void fotografCek() {
        try {
            ContentValues v = new ContentValues();
            v.put(MediaStore.Images.Media.DISPLAY_NAME,
                    "athena_" + System.currentTimeMillis() + ".jpg");
            v.put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg");
            cekilen = Build.VERSION.SDK_INT >= 29 ? getContentResolver()
                    .insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, v) : null;
            Intent i = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
            if (cekilen != null) {
                i.putExtra(MediaStore.EXTRA_OUTPUT, cekilen)
                        .addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
            }
            startActivityForResult(i, 11);
        } catch (Exception e) {
            mesaj("Kamera açılamadı");
        }
    }

    @Override
    protected void onActivityResult(int istek, int sonuc, Intent veri) {
        super.onActivityResult(istek, sonuc, veri);
        if (istek != 10 && istek != 11) return;
        if (sonuc != RESULT_OK) {
            if (istek == 11 && cekilen != null) {
                getContentResolver().delete(cekilen, null, null);
            }
            return;
        }
        Uri u = istek == 11 ? cekilen : veri == null ? null : veri.getData();
        if (u == null) {
            // Eski sürümlerde kamera yalnızca küçük resim döndürür.
            Object kucuk = veri == null || veri.getExtras() == null ? null
                    : veri.getExtras().get("data");
            if (kucuk instanceof Bitmap) Gunluk.resim(Resim.kodla((Bitmap) kucuk));
            return;
        }
        new Thread(() -> {
            try {
                String r = Resim.hazirla(getApplicationContext(), u);
                runOnUiThread(() -> Gunluk.resim(r));
            } catch (Exception e) {
                runOnUiThread(() -> mesaj("Fotoğraf okunamadı"));
            }
        }).start();
    }

    private void konus() {
        if (hazirMi()) servis("konus");
        else mesaj("Önce Ayarlar'dan izinleri ver");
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
