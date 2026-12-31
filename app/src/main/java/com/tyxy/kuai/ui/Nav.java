package com.tyxy.kuai.ui;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

public class Nav extends LinearLayout {

    public interface OnPick {
        void onPick(int i);
    }

    private final String[] labels = {"快程序", "权限", "安装", "设置"};
    private final int[] glyphs = {Glyph.HOME, Glyph.SHIELD, Glyph.BOX, Glyph.USER};
    private final Glyph[] icons = new Glyph[4];
    private final TextView[] texts = new TextView[4];
    private final LinearLayout[] items = new LinearLayout[4];
    private final GlassBg[] bgs = new GlassBg[4];
    private int index;

    public Nav(Context c, final OnPick cb) {
        super(c);
        setOrientation(HORIZONTAL);
        setGravity(Gravity.CENTER_VERTICAL);
        int pad = T.dp(c, 5);
        setPadding(pad, pad, pad, pad);
        GlassBg shell = GlassBg.card();
        shell.round(T.dp(c, 25));
        shell.top = 0x1EFFFFFF;
        shell.bottom = 0x0CFFFFFF;
        setBackground(shell);
        for (int i = 0; i < 4; i++) {
            final int k = i;
            LinearLayout it = new LinearLayout(c);
            it.setOrientation(VERTICAL);
            it.setGravity(Gravity.CENTER);
            GlassBg ib = GlassBg.accent(T.ACCENT);
            ib.round(T.dp(c, 20));
            ib.alpha(0, 0);
            it.setBackground(ib);
            bgs[i] = ib;
            Glyph g = new Glyph(c, glyphs[i], T.DIM);
            it.addView(g, new LinearLayout.LayoutParams(T.dp(c, 20), T.dp(c, 20)));
            TextView t = T.text(c, labels[i], 10, T.DIM, false);
            t.setGravity(Gravity.CENTER);
            t.setSingleLine(true);
            t.setPadding(0, T.dp(c, 3), 0, 0);
            it.addView(t);
            icons[i] = g;
            texts[i] = t;
            items[i] = it;
            it.setClickable(true);
            it.setOnClickListener(new OnClickListener() {
                @Override
                public void onClick(View v) {
                    pick(k, true);
                    try {
                        cb.onPick(k);
                    } catch (Throwable ignored) {
                    }
                }
            });
            addView(it, new LinearLayout.LayoutParams(0, -1, 1f));
        }
        set(0, false);
    }

    public void pick(int i, boolean animate) {
        set(i, animate);
    }

    private void set(int i, boolean animate) {
        if (i < 0 || i > 3) {
            return;
        }
        index = i;
        for (int k = 0; k < 4; k++) {
            boolean on = k == i;
            icons[k].setColor(on ? T.ACCENT : T.DIM);
            texts[k].setTextColor(on ? T.TEXT : T.DIM);
            texts[k].setTypeface(android.graphics.Typeface.create("sans-serif-medium", on ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL));
            bgs[k].alpha(on ? 42 : 0, on ? 8 : 0);
            if (animate) {
                items[k].animate().scaleX(on ? 1f : 0.94f).scaleY(on ? 1f : 0.94f).setDuration(180).start();
            } else {
                items[k].setScaleX(on ? 1f : 0.94f);
                items[k].setScaleY(on ? 1f : 0.94f);
            }
        }
    }

    public int index() {
        return index;
    }
}
