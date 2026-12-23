package com.hakan.seslikomut;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.graphics.Path;
import android.graphics.Rect;
import android.os.Bundle;
import android.util.DisplayMetrics;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import java.util.Locale;

public class ErisimServisi extends AccessibilityService {
    static ErisimServisi aktif;

    @Override
    protected void onServiceConnected() {
        aktif = this;
    }

    @Override
    public void onDestroy() {
        aktif = null;
        super.onDestroy();
    }

    @Override public void onAccessibilityEvent(AccessibilityEvent e) { }
    @Override public void onInterrupt() { }

    void kaydir(float x1, float y1, float x2, float y2) {
        DisplayMetrics m = getResources().getDisplayMetrics();
        Path yol = new Path();
        yol.moveTo(m.widthPixels * x1, m.heightPixels * y1);
        yol.lineTo(m.widthPixels * x2, m.heightPixels * y2);
        dispatchGesture(new GestureDescription.Builder()
                .addStroke(new GestureDescription.StrokeDescription(yol, 0, 250))
                .build(), null, null);
    }

    AccessibilityNodeInfo hedefBul(String aranan, Locale yerel) {
        AccessibilityNodeInfo kok = getRootInActiveWindow();
        String a = aranan.toLowerCase(yerel).trim();
        if (kok == null || a.isEmpty()) return null;
        AccessibilityNodeInfo n = bul(kok, a, yerel, true);
        return n != null ? n : bul(kok, a, yerel, false);
    }

    /** Dokunulacak öğenin üzerinde yazanlar (onay gerekip gerekmediği için). */
    String etiket(AccessibilityNodeInfo n) {
        return (n.getText() == null ? "" : n.getText() + " ")
                + (n.getContentDescription() == null ? "" : n.getContentDescription());
    }

    boolean tikla(AccessibilityNodeInfo n) {
        for (AccessibilityNodeInfo p = n; p != null; p = p.getParent()) {
            if (p.isClickable()) {
                return p.performAction(AccessibilityNodeInfo.ACTION_CLICK);
            }
        }
        Rect r = new Rect();
        n.getBoundsInScreen(r);
        Path yol = new Path();
        yol.moveTo(r.centerX(), r.centerY());
        return dispatchGesture(new GestureDescription.Builder()
                .addStroke(new GestureDescription.StrokeDescription(yol, 0, 60))
                .build(), null, null);
    }

    /** Ekrandaki yazılar; banka ve cüzdan uygulamalarında null. */
    String ekran() {
        AccessibilityNodeInfo kok = getRootInActiveWindow();
        if (kok == null) return "(boş)";
        String paket = String.valueOf(kok.getPackageName()).toLowerCase(Locale.ROOT);
        if (paket.matches(".*(bank|iscep|garanti|ziraat|ykb|finans|enpara|papara|wallet).*")) {
            return null;
        }
        StringBuilder b = new StringBuilder("uygulama paketi: " + paket + "\n");
        dok(kok, b, new int[]{0});
        return b.toString();
    }

    private void dok(AccessibilityNodeInfo n, StringBuilder b, int[] adet) {
        if (adet[0] >= 80) return;
        if (n.isVisibleToUser() && !n.isPassword()) {
            String s = etiket(n).replace('\n', ' ').trim();
            if (s.length() > 80) s = s.substring(0, 80);
            if (!s.isEmpty() || n.isEditable()) {
                b.append(n.isEditable() ? "[yazı kutusu] " : "- ").append(s).append('\n');
                adet[0]++;
            }
        }
        for (int i = 0; i < n.getChildCount(); i++) {
            AccessibilityNodeInfo c = n.getChild(i);
            if (c != null) dok(c, b, adet);
        }
    }

    private AccessibilityNodeInfo bul(AccessibilityNodeInfo n, String aranan,
            Locale yerel, boolean tam) {
        if (n.isVisibleToUser()) {
            for (CharSequence y : new CharSequence[]{n.getText(), n.getContentDescription()}) {
                if (y == null) continue;
                String s = y.toString().toLowerCase(yerel).trim();
                if (tam ? s.equals(aranan) : s.contains(aranan)) return n;
            }
        }
        for (int i = 0; i < n.getChildCount(); i++) {
            AccessibilityNodeInfo c = n.getChild(i);
            if (c == null) continue;
            AccessibilityNodeInfo s = bul(c, aranan, yerel, tam);
            if (s != null) return s;
        }
        return null;
    }

    boolean yaz(String metin) {
        AccessibilityNodeInfo kok = getRootInActiveWindow();
        if (kok == null) return false;
        AccessibilityNodeInfo n = kok.findFocus(AccessibilityNodeInfo.FOCUS_INPUT);
        if (n == null) n = yaziKutusu(kok);
        if (n == null || n.isPassword()) return false;
        Bundle b = new Bundle();
        b.putCharSequence(
                AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, metin);
        return n.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, b);
    }

    private AccessibilityNodeInfo yaziKutusu(AccessibilityNodeInfo n) {
        if (n.isEditable() && n.isVisibleToUser()) return n;
        for (int i = 0; i < n.getChildCount(); i++) {
            AccessibilityNodeInfo c = n.getChild(i);
            if (c == null) continue;
            AccessibilityNodeInfo s = yaziKutusu(c);
            if (s != null) return s;
        }
        return null;
    }
}
