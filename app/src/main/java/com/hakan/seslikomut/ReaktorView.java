package com.hakan.seslikomut;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.os.SystemClock;
import android.view.View;

/** Seçili temaya göre çizilen, açılış animasyonlu hologram reaktör. */
public class ReaktorView extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private final Path yol = new Path();
    private final long dogum = SystemClock.uptimeMillis();
    private final int renk;
    private float guc = 1f;

    public ReaktorView(Context c) {
        super(c);
        renk = Ayar.renk(c);
    }

    void guc(float g) {
        guc = g;
    }

    private int soluk(int saydamlik) {
        return (saydamlik << 24) | (renk & 0xFFFFFF);
    }

    @Override
    protected void onDraw(Canvas c) {
        float x = getWidth() / 2f, y = getHeight() / 2f;
        float acilis = Math.min(1f, (SystemClock.uptimeMillis() - dogum) / 900f);
        float yumusak = 1f - (1f - acilis) * (1f - acilis) * (1f - acilis);
        float R = Math.min(x, y) * .92f * yumusak;
        float t = SystemClock.uptimeMillis() / 1000f;
        float nabiz = 1f + .06f * guc * (float) Math.sin(t * 5);
        float hizli = 1f + (1f - yumusak) * 6f;

        p.setStyle(Paint.Style.FILL);
        p.setColor(0xCC02101C);
        c.drawCircle(x, y, R, p);
        p.setColor(soluk(0x22));
        for (int i = 6; i >= 1; i--) {
            c.drawCircle(x, y, R * (.12f + i * .035f) * nabiz, p);
        }
        p.setColor(0xFFFFFFFF);
        c.drawCircle(x, y, R * .11f * nabiz, p);
        p.setColor(soluk(0x88));
        c.drawCircle(x, y, R * .15f * nabiz, p);

        p.setStyle(Paint.Style.STROKE);
        p.setColor(renk);
        p.setStrokeWidth(R * .02f);
        c.drawCircle(x, y, R * .98f, p);
        c.drawCircle(x, y, R * .42f, p);

        dalga(c, x, y, R * .54f, R * .012f, 6, t * 1.3f, 0xEE);
        dalga(c, x, y, R * .66f, R * .010f, 5, -t * 1.0f, 0x99);
        dalga(c, x, y, R * .76f, R * .014f, 4, t * .7f, 0x66);
        halka(c, x, y, R * .86f, R * .04f, 3, 80, -t * 60 * guc * hizli);
        halka(c, x, y, R * .93f, R * .025f, 72, 1.5f, t * 6);
        postInvalidateOnAnimation();
    }

    /** Sesle birlikte kabaran dalgalı halka. */
    private void dalga(Canvas c, float x, float y, float yari, float kalin,
            int tepe, float faz, int saydamlik) {
        float genlik = yari * (.025f + .015f * guc);
        yol.rewind();
        for (int i = 0; i <= 120; i++) {
            double a = i * Math.PI * 2 / 120;
            float d = yari + genlik * (float) Math.sin(a * tepe + faz * guc);
            float px = x + d * (float) Math.cos(a), py = y + d * (float) Math.sin(a);
            if (i == 0) yol.moveTo(px, py);
            else yol.lineTo(px, py);
        }
        yol.close();
        p.setStrokeWidth(kalin);
        p.setColor(soluk(saydamlik));
        c.drawPath(yol, p);
    }

    private void halka(Canvas c, float x, float y, float yari, float kalin,
            int adet, float aci, float don) {
        p.setStrokeWidth(kalin);
        p.setColor(soluk(0xAA));
        r.set(x - yari, y - yari, x + yari, y + yari);
        for (int i = 0; i < adet; i++) {
            c.drawArc(r, don + i * 360f / adet, aci, false, p);
        }
    }
}
