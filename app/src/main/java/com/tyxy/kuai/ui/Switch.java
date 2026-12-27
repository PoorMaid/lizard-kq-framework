package com.tyxy.kuai.ui;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

public class Switch extends View {

    public interface OnCheck {
        void onCheck(boolean on);
    }

    private final Paint track = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint thumb = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glow = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rf = new RectF();
    private boolean checked;
    private float p;
    private boolean usable = true;
    private OnCheck cb;

    public Switch(Context c) {
        super(c);
        setClickable(true);
        thumb.setColor(0xFFFFFFFF);
        thumb.setShadowLayer(4f, 0, T.dp(c, 1.5f), 0x66000000);
        setLayerType(LAYER_TYPE_SOFTWARE, null);
    }

    public Switch on(boolean b) {
        checked = b;
        p = b ? 1f : 0f;
        invalidate();
        return this;
    }

    public boolean isOn() {
        return checked;
    }

    public Switch usable(boolean u) {
        usable = u;
        setAlpha(u ? 1f : 0.45f);
        invalidate();
        return this;
    }

    public Switch listen(OnCheck c) {
        cb = c;
        return this;
    }

    public void set(boolean on) {
        set(on, true, true);
    }

    public void set(boolean on, boolean animate, boolean notify) {
        if (checked == on && !animate) {
            return;
        }
        checked = on;
        if (animate) {
            ValueAnimator a = ValueAnimator.ofFloat(p, on ? 1f : 0f);
            a.setDuration(220);
            a.setInterpolator(new DecelerateInterpolator());
            a.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                @Override
                public void onAnimationUpdate(ValueAnimator v) {
                    p = (float) v.getAnimatedValue();
                    invalidate();
                }
            });
            a.start();
        } else {
            p = on ? 1f : 0f;
            invalidate();
        }
        if (notify && cb != null) {
            cb.onCheck(on);
        }
    }

    @Override
    protected void onMeasure(int w, int h) {
        setMeasuredDimension(T.dp(getContext(), 50), T.dp(getContext(), 30));
    }

    @Override
    protected void onDraw(Canvas cv) {
        float w = getWidth();
        float h = getHeight();
        float r = h / 2f;
        rf.set(0, 0, w, h);
        int off = 0x26FFFFFF;
        int on = T.ACCENT;
        int c = blend(off, on, p);
        track.setShader(new LinearGradient(0, 0, w, h, c, blend(off, T.ACCENT2, p * 0.7f), Shader.TileMode.CLAMP));
        cv.drawRoundRect(rf, r, r, track);
        float pad = T.dp(getContext(), 3);
        float tr = r - pad;
        float x = pad + tr + (w - (pad * 2 + tr * 2)) * p;
        glow.setColor(T.alpha(0xFFFFFFFF, (int) (60 + 40 * p)));
        cv.drawCircle(x, h / 2f, tr + T.dp(getContext(), 1.2f), glow);
        cv.drawCircle(x, h / 2f, tr, thumb);
    }

    private int blend(int a, int b, float f) {
        int aa = (int) (android.graphics.Color.alpha(a) + (android.graphics.Color.alpha(b) - android.graphics.Color.alpha(a)) * f);
        int rr = (int) (android.graphics.Color.red(a) + (android.graphics.Color.red(b) - android.graphics.Color.red(a)) * f);
        int gg = (int) (android.graphics.Color.green(a) + (android.graphics.Color.green(b) - android.graphics.Color.green(a)) * f);
        int bb = (int) (android.graphics.Color.blue(a) + (android.graphics.Color.blue(b) - android.graphics.Color.blue(a)) * f);
        return android.graphics.Color.argb(aa, rr, gg, bb);
    }

    @Override
    public boolean performClick() {
        if (!usable) {
            return true;
        }
        set(!checked);
        return true;
    }
}
