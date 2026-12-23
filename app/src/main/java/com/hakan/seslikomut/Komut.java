package com.hakan.seslikomut;

import android.accessibilityservice.AccessibilityService;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.net.Uri;
import android.view.accessibility.AccessibilityNodeInfo;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class Komut {
    private static final List<String> DOLGU = Arrays.asList(
            "aç", "açar", "misin", "gir", "girer", "başlat", "çal", "lütfen",
            "bana", "şu", "ya", "asistan", "open", "please", "play", "start", "go", "to");
    private static final List<String> RISKLI = Arrays.asList(
            "sil", "satın", "öde", "onayla", "gönder", "delete", "buy", "pay",
            "confirm", "send", "paylaş", "share", "transfer", "havale", "sesli ara",
            "görüntülü", "call", "kaldır", "remove", "install", "yükle", "sıfırla",
            "fabrika", "reset", "erase", "devre dışı", "disable");
    private static final Pattern YENI_AD = Pattern.compile(
            "(?:(?:adın|adını|ismin|ismini) (.+) (?:yap|olsun)|your name is (.+))$");
    private static final Pattern YENI_HITAP = Pattern.compile(
            "(?:bana (.+) (?:de|diye seslen|diye hitap et)|call me (.+))$");
    private static final Pattern DOKUN = Pattern.compile(
            "^(?:(.+?) (?:dokun|tıkla|bas)|(?:tap|click|press) (.+))$");
    private static final Pattern YAZ = Pattern.compile(
            "^(?:(?:şunu yaz|type|write) (.+)|(.+) yaz)$");

    private static Runnable onayBekleyen;
    static String sonYazilan = "";

    static boolean onayBekliyor() {
        return onayBekleyen != null;
    }

    static void iptal() {
        onayBekleyen = null;
        sonYazilan = "";
    }

    static String onayIste(Context c, String soru, Runnable is) {
        onayBekleyen = is;
        return soru + Ayar.sec(c, " Evet de.", " Say yes.");
    }

    /** Dokunduysa null; aksi halde söylenecek soru veya hata. */
    static String guvenliDokun(Context c, String hedef, String aciklama) {
        ErisimServisi e = ErisimServisi.aktif;
        Locale y = Ayar.yerel(c);
        AccessibilityNodeInfo n = e == null ? null : e.hedefBul(hedef, y);
        if (n == null) {
            return Ayar.sec(c, "Ekranda bulamadım ", "Not on screen ") + Ses.hitap(c);
        }
        String etiket = e.etiket(n);
        String kucuk = " " + etiket.toLowerCase(y);
        for (String r : RISKLI) {
            if (kucuk.contains(" " + r)) {
                String yazi = sonYazilan.isEmpty() ? ""
                        : Ayar.sec(c, " Yazılan: ", " Text: ") + sonYazilan + ".";
                return onayIste(c, aciklama + " " + etiket + yazi
                        + Ayar.sec(c, " Basayım mı?", " Shall I press it?"), () -> {
                    ErisimServisi s = ErisimServisi.aktif;
                    AccessibilityNodeInfo m = s == null ? null : s.hedefBul(hedef, y);
                    if (m != null && s.etiket(m).equals(etiket)) s.tikla(m);
                });
            }
        }
        return e.tikla(n) ? null
                : Ayar.sec(c, "Dokunamadım ", "Could not tap ") + Ses.hitap(c);
    }

    /** Komutu yapar ve cevabı döndürür; yapay zekaya bırakılacaksa null. */
    static String calistir(Context c, String soylenen) {
        Locale y = Ayar.yerel(c);
        String ham = soylenen.replaceAll("[?!,.](?=\\s|$)", "").trim();
        String temiz = ham.toLowerCase(y);
        String h = Ses.hitap(c);
        String tamam = Ayar.sec(c, "Tamam ", "Okay ") + h;

        if (onayBekleyen != null) {
            Runnable is = onayBekleyen;
            onayBekleyen = null;
            if (temiz.equals("evet") || temiz.equals("yes")) {
                is.run();
                sonYazilan = "";
                return tamam;
            }
            return Ayar.sec(c, "Vazgeçtim ", "Cancelled ") + h;
        }

        Matcher m = YENI_HITAP.matcher(temiz);
        if (m.find()) {
            String yeni = basHarf(grup(m), y);
            Ses.hitapYaz(c, yeni);
            return Ayar.sec(c, "Tamam ", "Okay ") + yeni;
        }
        m = YENI_AD.matcher(temiz);
        if (m.find() && grup(m).length() >= 3) {
            Isim.yaz(c, grup(m));
            return Ayar.sec(c, "Adımı değiştirdim ", "Name changed ") + h;
        }

        // Yapay zeka açıkken yalnızca anlık gezinme komutları telefonda kalır.
        if (Zeka.acik(c) && !temiz.matches("geri( dön| git)?|ana (ekran|sayfa)(a)?( dön| git)?"
                + "|aşağı( kaydır| in)?|yukarı( kaydır| çık)?|sola kaydır|sağa kaydır")) {
            return null;
        }

        ErisimServisi e = ErisimServisi.aktif;
        int global = 0;
        if (temiz.matches("geri( dön| git)?|go back|back")) {
            global = AccessibilityService.GLOBAL_ACTION_BACK;
        } else if (temiz.matches("ana (ekran|sayfa)(a)?( dön| git)?|(go )?home")) {
            global = AccessibilityService.GLOBAL_ACTION_HOME;
        } else if (temiz.matches("son uygulamalar(ı aç)?|recent apps")) {
            global = AccessibilityService.GLOBAL_ACTION_RECENTS;
        } else if (temiz.matches("bildirimler(i)?( aç| göster)?|(open )?notifications")) {
            global = AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS;
        }
        boolean asagi = temiz.matches("aşağı( kaydır| in)?|scroll down");
        boolean yukari = temiz.matches("yukarı( kaydır| çık)?|scroll up");
        boolean sola = temiz.matches("sola kaydır|swipe left");
        boolean saga = temiz.matches("sağa kaydır|swipe right");
        boolean gonder = temiz.matches("gönder|send( it)?");
        Matcher dm = DOKUN.matcher(temiz);
        boolean dokunma = dm.find();
        Matcher ym = YAZ.matcher(temiz);
        boolean yazma = ym.find();

        if (global != 0 || asagi || yukari || sola || saga || gonder || dokunma || yazma) {
            if (e == null) {
                return Ayar.sec(c, "Önce panelden tam kontrolü aç ",
                        "Please enable full control first ") + h;
            }
            if (global != 0) e.performGlobalAction(global);
            else if (asagi) e.kaydir(.5f, .75f, .5f, .3f);
            else if (yukari) e.kaydir(.5f, .3f, .5f, .75f);
            else if (sola) e.kaydir(.85f, .5f, .15f, .5f);
            else if (saga) e.kaydir(.15f, .5f, .85f, .5f);
            else if (gonder) return dokun(c, Ayar.sec(c, "gönder", "send"));
            else if (dokunma) {
                return dokun(c, grup(dm).replaceAll("['’]\\p{L}+", "").trim());
            } else {
                int i = ym.group(1) != null ? 1 : 2;
                String metin = ham.substring(ym.start(i), ym.end(i));
                if (!e.yaz(metin)) {
                    return Ayar.sec(c, "Yazı kutusu bulamadım ", "No text box ") + h;
                }
            }
            return tamam;
        }

        return ac(c, temiz.replaceAll("['’]\\p{L}+", ""));
    }

    private static String dokun(Context c, String hedef) {
        String cevap = guvenliDokun(c, hedef, "");
        return cevap != null ? cevap : Ayar.sec(c, "Tamam ", "Okay ") + Ses.hitap(c);
    }

    private static String grup(Matcher m) {
        return (m.group(1) != null ? m.group(1) : m.group(2)).trim();
    }

    private static String sade(String s) {
        return s.toLowerCase(new Locale("tr", "TR")).replace('ı', 'i').replace(" ", "");
    }

    private static String basHarf(String s, Locale y) {
        StringBuilder b = new StringBuilder();
        for (String k : s.trim().split("\\s+")) {
            if (b.length() > 0) b.append(' ');
            b.append(k.substring(0, 1).toUpperCase(y)).append(k.substring(1));
        }
        return b.toString();
    }

    private static String ac(Context c, String temiz) {
        List<String> adlar = Arrays.asList(
                Isim.oku(c).toLowerCase(Ayar.yerel(c)).split("\\s*,\\s*"));
        List<String> kelimeler = new ArrayList<>();
        boolean youtube = false, google = false, ara = false, site = false;
        for (String k : temiz.split("\\s+")) {
            String s = sade(k);
            if (s.equals("youtube")) youtube = true;
            else if (s.equals("google")) google = true;
            else if (s.equals("ara") || s.equals("search")) ara = true;
            else if (s.startsWith("site")) site = true;
            else if (!DOLGU.contains(k) && !adlar.contains(k)) kelimeler.add(k);
        }
        String kalan = String.join(" ", kelimeler);

        if (youtube && !kalan.isEmpty()) {
            return adres(c, "https://www.youtube.com/results?search_query=" + Uri.encode(kalan));
        }
        if (kalan.contains(".com")) {
            return adres(c, "https://" + kalan.replace(" ", ""));
        }
        if ((google && ara) || site) {
            return adres(c, "https://www.google.com/search?q=" + Uri.encode(kalan));
        }

        String acilan = uygulamaAc(c, youtube ? "youtube" : google ? "google" : kalan);
        if (acilan == null) {
            if (Zeka.acik(c)) return null;
            return Ayar.sec(c, "Anlayamadım ", "I did not get that ") + Ses.hitap(c);
        }
        return acilan + Ayar.sec(c, " açılıyor ", " opening ") + Ses.hitap(c);
    }

    /** Açtığı uygulamanın adını döndürür; bulamazsa null. */
    static String uygulamaAc(Context c, String ad) {
        String aranan = sade(ad);
        PackageManager pm = c.getPackageManager();
        Intent ana = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        String paket = null;
        String bulunan = "";
        int enUzun = 0;
        for (ResolveInfo r : pm.queryIntentActivities(ana, 0)) {
            String gorunen = r.loadLabel(pm).toString();
            String etiket = sade(gorunen);
            boolean uyar = aranan.equals(etiket)
                    || (etiket.length() >= 3 && aranan.startsWith(etiket)
                        && aranan.length() - etiket.length() <= 3);
            if (uyar && etiket.length() > enUzun) {
                paket = r.activityInfo.packageName;
                bulunan = gorunen;
                enUzun = etiket.length();
            }
        }
        if (paket == null) return null;
        c.startActivity(pm.getLaunchIntentForPackage(paket)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        return bulunan;
    }

    static boolean urlAc(Context c, String url) {
        try {
            c.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private static String adres(Context c, String url) {
        return urlAc(c, url)
                ? Ayar.sec(c, "Açıyorum ", "Opening ") + Ses.hitap(c)
                : Ayar.sec(c, "Açamadım ", "Could not open ") + Ses.hitap(c);
    }
}
