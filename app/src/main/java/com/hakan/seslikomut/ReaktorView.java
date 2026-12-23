package com.hakan.seslikomut;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.SystemClock;
import android.view.View;

/** Seçili temaya göre çizilen, açılış animasyonlu hologram reaktör. */
public class ReaktorView extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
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

        halka(c, x, y, R * .56f, R * .03f, 40, 3, -t * 12 * hizli);
        halka(c, x, y, R * .70f, R * .16f, 10, 26, t * 30 * guc * hizli);
        halka(c, x, y, R * .86f, R * .04f, 3, 80, -t * 60 * guc * hizli);
        halka(c, x, y, R * .93f, R * .025f, 72, 1.5f, t * 6);
        postInvalidateOnAnimation();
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
