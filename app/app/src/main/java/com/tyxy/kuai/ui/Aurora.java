package com.tyxy.kuai.ui;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.view.View;
import android.view.animation.LinearInterpolator;

public class Aurora extends View {

    private final Paint base = new Paint();
    private final Paint blob = new Paint();
    private final Paint haze = new Paint();
    private final int[] colors = {0xFF1FD8BE, 0xFF6C63FF, 0xFF2E86FF, 0xFFFF5C93, 0xFF18C4A0};
    private float t;
    private long lastTick;
    private ValueAnimator anim;
    private float w;
    private float h;

    public Aurora(Context c) {
        super(c);
        setLayerType(LAYER_TYPE_HARDWARE, null);
        blob.setAntiAlias(true);
        haze.setAntiAlias(true);
        base.setAntiAlias(true);
    }

    @Override
    protected void onSizeChanged(int nw, int nh, int ow, int oh) {
        super.onSizeChanged(nw, nh, ow, oh);
        w = nw;
        h = nh;
        if (nw <= 1 || nh <= 1) {
            return;
        }
        base.setShader(new LinearGradient(0, 0, nw * 0.4f, nh, new int[]{0xFF080B12, 0xFF05070C, 0xFF04060A}, new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
        haze.setShader(new LinearGradient(0, 0, 0, nh, new int[]{0x0AFFFFFF, 0x00FFFFFF, 0x08FFFFFF}, new float[]{0f, 0.45f, 1f}, Shader.TileMode.CLAMP));
    }

    public void start() {
        if (anim != null && anim.isRunning()) {
            return;
        }
        anim = ValueAnimator.ofFloat(0f, 1f);
        anim.setDuration(26000);
        anim.setRepeatCount(ValueAnimator.INFINITE);
        anim.setInterpolator(new LinearInterpolator());
        anim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator a) {
                t = (float) a.getAnimatedValue();
                long now = System.currentTimeMillis();
                if (now - lastTick < 32) {
                    return;
                }
                lastTick = now;
                invalidate();
            }
        });
        anim.start();
    }

    public void stop() {
        if (anim != null) {
            anim.cancel();
            anim = null;
        }
    }

    @Override
    protected void onDraw(Canvas cv) {
        cv.drawRect(0, 0, getWidth(), getHeight(), base);
        float ww = getWidth();
        float hh = getHeight();
        if (ww <= 0 || hh <= 0) {
            return;
        }
        float a = (float) (t * Math.PI * 2);
        drawBlob(cv, colors[0], ww * 0.22f + (float) Math.sin(a) * ww * 0.10f, hh * 0.16f + (float) Math.cos(a * 0.8) * hh * 0.06f, ww * 0.62f, 78);
        drawBlob(cv, colors[1], ww * 0.86f + (float) Math.cos(a * 0.9 + 1) * ww * 0.12f, hh * 0.28f + (float) Math.sin(a * 1.1) * hh * 0.10f, ww * 0.55f, 64);
        drawBlob(cv, colors[2], ww * 0.70f + (float) Math.sin(a * 0.7 + 2) * ww * 0.14f, hh * 0.72f + (float) Math.cos(a * 0.9 + 1) * hh * 0.09f, ww * 0.70f, 46);
        drawBlob(cv, colors[3], ww * 0.12f + (float) Math.cos(a * 1.2 + 3) * ww * 0.09f, hh * 0.88f + (float) Math.sin(a * 0.8) * hh * 0.07f, ww * 0.48f, 40);
        drawBlob(cv, colors[4], ww * 0.45f + (float) Math.sin(a * 0.5 + 1.5f) * ww * 0.16f, hh * 0.45f + (float) Math.cos(a * 0.6) * hh * 0.12f, ww * 0.42f, 26);
        cv.drawRect(0, 0, ww, hh, haze);
    }

    private void drawBlob(Canvas cv, int color, float cx, float cy, float r, int a) {
        if (r <= 0) {
            return;
        }
        blob.setShader(new RadialGradient(cx, cy, r, new int[]{T.alpha(color, a), T.alpha(color, a / 3), Color.TRANSPARENT}, new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
        cv.drawCircle(cx, cy, r, blob);
    }
}
