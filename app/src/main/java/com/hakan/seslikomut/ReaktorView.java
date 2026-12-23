package com.hakan.seslikomut;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.SystemClock;
import android.view.View;

public class ReaktorView extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private float guc = 1f;

    public ReaktorView(Context c) {
        super(c);
    }

    void guc(float g) {
        guc = g;
    }

    @Override
    protected void onDraw(Canvas c) {
        float x = getWidth() / 2f, y = getHeight() / 2f;
        float R = Math.min(x, y) * .92f;
        float t = SystemClock.uptimeMillis() / 1000f;
        float nabiz = 1f + .06f * guc * (float) Math.sin(t * 5);

        p.setStyle(Paint.Style.FILL);
        p.setColor(0xCC02101C);
        c.drawCircle(x, y, R, p);
        for (int i = 6; i >= 1; i--) {
            p.setColor(0x2200E5FF);
            c.drawCircle(x, y, R * (.12f + i * .035f) * nabiz, p);
        }
        p.setColor(0xFFE0FCFF);
        c.drawCircle(x, y, R * .14f * nabiz, p);

        p.setStyle(Paint.Style.STROKE);
        p.setColor(0xFF00E5FF);
        p.setStrokeWidth(R * .03f);
        c.drawCircle(x, y, R * .98f, p);
        c.drawCircle(x, y, R * .42f, p);

        halka(c, x, y, R * .66f, R * .2f, 10, 26, t * 30 * guc);
        halka(c, x, y, R * .86f, R * .05f, 3, 80, -t * 60 * guc);
        postInvalidateOnAnimation();
    }

    private void halka(Canvas c, float x, float y, float yari, float kalin,
            int adet, float aci, float don) {
        p.setStrokeWidth(kalin);
        p.setColor(0xAA00B8E6);
        r.set(x - yari, y - yari, x + yari, y + yari);
        for (int i = 0; i < adet; i++) {
            c.drawArc(r, don + i * 360f / adet, aci, false, p);
        }
    }
}
