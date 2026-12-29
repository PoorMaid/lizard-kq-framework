package com.tyxy.kuai.ui;

import android.content.Context;

import com.tyxy.kuai.core.Prefs;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;

public class Card extends FrameLayout {

    public GlassBg bg;
    private boolean pressable = true;

    public Card(Context c) {
        this(c, 26, 16);
    }

    public Card(Context c, float radiusDp, float padDp) {
        super(c);
        bg = GlassBg.card();
        bg.radius = T.dp(c, radiusDp);
        setBackground(bg);
        int p = T.dp(c, padDp);
        setPadding(p, p, p, p);
        setClipToPadding(false);
    }

    public Card noPress() {
        pressable = false;
        return this;
    }

    public Card tint(int color) {
        bg = GlassBg.accent(color);
        bg.radius = T.dp(getContext(), 26);
        setBackground(bg);
        return this;
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (pressable && isClickable()) {
            if (e.getAction() == MotionEvent.ACTION_DOWN) {
                animate().scaleX(0.975f).scaleY(0.975f).setDuration(120).start();
                bg.pressed = true;
                bg.invalidateSelf();
            } else if (e.getAction() == MotionEvent.ACTION_UP || e.getAction() == MotionEvent.ACTION_CANCEL) {
                animate().scaleX(1f).scaleY(1f).setDuration(180).start();
                bg.pressed = false;
                bg.invalidateSelf();
            }
        }
        return super.onTouchEvent(e);
    }

    public void appear(int index) {
        if (!Prefs.anim()) {
            setAlpha(1f);
            setTranslationY(0f);
            return;
        }
        setAlpha(0f);
        setTranslationY(T.dp(getContext(), 18));
        animate().alpha(1f).translationY(0f).setStartDelay(index * 45L).setDuration(320).start();
    }
}
