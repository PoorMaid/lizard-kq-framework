package com.tyxy.kuai.ui;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;

import com.tyxy.kuai.core.Prefs;

public class GlassBg extends Drawable {

    public float radius = 26f;
    public int top = 0x1FFFFFFF;
    public int bottom = 0x0AFFFFFF;
    public int strokeTop = 0x3DFFFFFF;
    public int strokeBottom = 0x0FFFFFFF;
    public int glow = 0;
    public boolean pressed;
    public boolean flat;

    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint hi = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pressPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rf = new RectF();
    private final RectF r2 = new RectF();
    private int lw = -1;
    private int lh = -1;

    public static GlassBg card() {
        GlassBg g = new GlassBg();
        int m = Prefs.glass();
        if (m == 0) {
            g.top = 0x12FFFFFF;
            g.bottom = 0x05FFFFFF;
            g.strokeTop = 0x30FFFFFF;
            g.strokeBottom = 0x0AFFFFFF;
        } else if (m == 2) {
            g.top = 0x2EFFFFFF;
            g.bottom = 0x12FFFFFF;
            g.strokeTop = 0x52FFFFFF;
            g.strokeBottom = 0x18FFFFFF;
        }
        return g;
    }

    public static GlassBg soft() {
        GlassBg g = new GlassBg();
        g.top = 0x14FFFFFF;
        g.bottom = 0x08FFFFFF;
        g.strokeTop = 0x2AFFFFFF;
        g.strokeBottom = 0x0AFFFFFF;
        return g;
    }

    public static GlassBg accent(int color) {
        GlassBg g = new GlassBg();
        g.top = T.alpha(color, 46);
        g.bottom = T.alpha(color, 10);
        g.strokeTop = T.alpha(color, 120);
        g.strokeBottom = T.alpha(color, 24);
        g.glow = color;
        return g;
    }

    public static GlassBg solid(int color, int stroke) {
        GlassBg g = new GlassBg();
        g.top = color;
        g.bottom = color;
        g.strokeTop = stroke;
        g.strokeBottom = stroke;
        g.flat = true;
        return g;
    }

    public GlassBg round(float r) {
        radius = r;
        return this;
    }

    public GlassBg alpha(int t, int b) {
        top = t;
        bottom = b;
        invalidateSelf();
        return this;
    }

    @Override
    public void draw(Canvas cv) {
        Rect b = getBounds();
        if (b.width() <= 0 || b.height() <= 0) {
            return;
        }
        if (b.width() != lw || b.height() != lh) {
            lw = b.width();
            lh = b.height();
            fill.setShader(new LinearGradient(0, b.top, b.width() * 0.25f, b.bottom, top, bottom, Shader.TileMode.CLAMP));
            line.setShader(new LinearGradient(0, b.top, b.width(), b.bottom, strokeTop, strokeBottom, Shader.TileMode.CLAMP));
            hi.setShader(new LinearGradient(b.width() * 0.1f, b.top, b.width() * 0.9f, b.top, new int[]{0x00FFFFFF, 0x66FFFFFF, 0x00FFFFFF}, new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
            pressPaint.setColor(0x14FFFFFF);
        }
        rf.set(b);
        rf.inset(0.5f, 0.5f);
        cv.drawRoundRect(rf, radius, radius, fill);
        if (pressed) {
            cv.drawRoundRect(rf, radius, radius, pressPaint);
        }
        r2.set(rf);
        r2.inset(0.6f, 0.6f);
        cv.drawRoundRect(r2, radius - 0.6f, radius - 0.6f, line);
        cv.drawLine(b.left + radius * 0.7f, b.top + 1.2f, b.right - radius * 0.7f, b.top + 1.2f, hi);
    }

    @Override
    public void setAlpha(int a) {
        fill.setAlpha(a);
        line.setAlpha(a);
    }

    @Override
    public void setColorFilter(ColorFilter cf) {
    }

    @Override
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }
}
