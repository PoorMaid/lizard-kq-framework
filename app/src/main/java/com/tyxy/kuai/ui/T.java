package com.tyxy.kuai.ui;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

public class T {

    public static final int BG = 0xFF05070C;
    public static final int TEXT = 0xFFEDF3FA;
    public static final int DIM = 0xFF94A3B8;
    public static final int FAINT = 0xFF5C6A7E;
    public static final int ACCENT = 0xFF3BE3C2;
    public static final int ACCENT2 = 0xFF7C7BFF;
    public static final int WARN = 0xFFFFB457;
    public static final int DANGER = 0xFFFF5D7E;
    public static final int OK = 0xFF4BE38E;

    public static void toast(Context c, String s) {
        if (c == null || s == null) {
            return;
        }
        android.widget.Toast.makeText(c, s, android.widget.Toast.LENGTH_SHORT).show();
    }

    public static int dp(Context c, float v) {
        return (int) (v * c.getResources().getDisplayMetrics().density + 0.5f);
    }

    public static int dp(float v) {
        return (int) (v * android.content.res.Resources.getSystem().getDisplayMetrics().density + 0.5f);
    }

    public static int sp(Context c, float v) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, v, c.getResources().getDisplayMetrics());
    }

    public static int alpha(int color, int a) {
        return Color.argb(a, Color.red(color), Color.green(color), Color.blue(color));
    }

    public static TextView text(Context c, String s, float size, int color, boolean bold) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        if (bold) {
            t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        }
        t.setIncludeFontPadding(false);
        if (android.os.Build.VERSION.SDK_INT >= 23) {
            t.setBreakStrategy(android.text.Layout.BREAK_STRATEGY_SIMPLE);
            t.setHyphenationFrequency(android.text.Layout.HYPHENATION_FREQUENCY_NONE);
        }
        return t;
    }

    public static TextView one(TextView t) {
        t.setSingleLine(true);
        t.setMaxLines(1);
        t.setEllipsize(android.text.TextUtils.TruncateAt.END);
        return t;
    }

    public static TextView two(TextView t) {
        t.setMaxLines(2);
        t.setEllipsize(android.text.TextUtils.TruncateAt.END);
        return t;
    }

    public static TextView wrap(TextView t) {
        t.setSingleLine(false);
        t.setMaxLines(3);
        t.setEllipsize(null);
        return t;
    }

    public static TextView fit(TextView t, String s, float big, float small, int limit) {
        t.setTextSize(s != null && s.length() > limit ? small : big);
        return t;
    }

    public static View space(Context c, int h) {
        View v = new View(c);
        v.setLayoutParams(new ViewGroup.LayoutParams(1, dp(c, h)));
        return v;
    }

    public static View hline(Context c, int pad) {
        View v = new View(c);
        v.setBackgroundColor(0x14FFFFFF);
        ViewGroup.LayoutParams lp = new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(c, 0.7f)));
        v.setLayoutParams(lp);
        v.setPadding(pad, 0, pad, 0);
        return v;
    }

    public static Typeface mono() {
        return Typeface.create("monospace", Typeface.NORMAL);
    }
}
