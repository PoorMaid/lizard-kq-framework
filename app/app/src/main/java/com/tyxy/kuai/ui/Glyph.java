package com.tyxy.kuai.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;

public class Glyph extends View {

    public static final int HOME = 0;
    public static final int GRID = 1;
    public static final int BOX = 2;
    public static final int USER = 3;
    public static final int SHIELD = 4;
    public static final int CODE = 5;

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private int type = HOME;
    private int color = T.DIM;

    public Glyph(Context c, int type, int color) {
        super(c);
        this.type = type;
        this.color = color;
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(T.dp(c, 1.7f));
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
        p.setColor(color);
    }

    public void setColor(int c) {
        color = c;
        p.setColor(c);
        invalidate();
    }

    @Override
    protected void onDraw(Canvas cv) {
        float w = getWidth();
        float h = getHeight();
        float s = Math.min(w, h);
        float cx = w / 2f;
        float cy = h / 2f;
        p.setColor(color);
        path.reset();
        if (type == HOME) {
            float r = s * 0.30f;
            cv.drawRoundRect(new RectF(cx - r, cy - r * 0.85f, cx + r, cy + r), r * 0.45f, r * 0.45f, p);
            p.setStyle(Paint.Style.FILL);
            cv.drawCircle(cx, cy + r * 0.12f, r * 0.22f, p);
            p.setStyle(Paint.Style.STROKE);
        } else if (type == GRID) {
            float r = s * 0.15f;
            float g = s * 0.09f;
            float o = r + g;
            for (int i = 0; i < 4; i++) {
                float x = cx + (i % 2 == 0 ? -o : o);
                float y = cy + (i < 2 ? -o : o);
                cv.drawRoundRect(new RectF(x - r, y - r, x + r, y + r), r * 0.42f, r * 0.42f, p);
            }
        } else if (type == BOX) {
            float r = s * 0.28f;
            cv.drawRoundRect(new RectF(cx - r, cy - r * 0.55f, cx + r, cy + r), r * 0.3f, r * 0.3f, p);
            cv.drawLine(cx, cy - r * 1.15f, cx, cy + r * 0.25f, p);
            path.moveTo(cx - r * 0.42f, cy - r * 0.18f);
            path.lineTo(cx, cy + r * 0.28f);
            path.lineTo(cx + r * 0.42f, cy - r * 0.18f);
            cv.drawPath(path, p);
        } else if (type == USER) {
            float r = s * 0.16f;
            cv.drawCircle(cx, cy - s * 0.12f, r, p);
            RectF arc = new RectF(cx - s * 0.28f, cy + s * 0.02f, cx + s * 0.28f, cy + s * 0.52f);
            cv.drawArc(arc, 200, 140, false, p);
        } else if (type == SHIELD) {
            float r = s * 0.30f;
            path.moveTo(cx, cy - r);
            path.lineTo(cx + r * 0.82f, cy - r * 0.55f);
            path.lineTo(cx + r * 0.72f, cy + r * 0.45f);
            path.lineTo(cx, cy + r);
            path.lineTo(cx - r * 0.72f, cy + r * 0.45f);
            path.lineTo(cx - r * 0.82f, cy - r * 0.55f);
            path.close();
            cv.drawPath(path, p);
        } else {
            float r = s * 0.28f;
            path.moveTo(cx - r * 0.7f, cy - r);
            path.lineTo(cx - r * 0.1f, cy);
            path.lineTo(cx - r * 0.7f, cy + r);
            path.moveTo(cx + r * 0.15f, cy + r);
            path.lineTo(cx + r * 0.85f, cy + r);
            cv.drawPath(path, p);
        }
    }
}
