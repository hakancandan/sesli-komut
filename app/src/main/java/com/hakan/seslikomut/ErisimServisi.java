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

    boolean dokun(String aranan, Locale yerel) {
        AccessibilityNodeInfo kok = getRootInActiveWindow();
        if (kok == null) return false;
        AccessibilityNodeInfo n = bul(kok, aranan.toLowerCase(yerel), yerel, true);
        if (n == null) n = bul(kok, aranan.toLowerCase(yerel), yerel, false);
        if (n == null) return false;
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
