package com.tyxy.kuai.ui;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.File;

public class U {

    public static TextView text1(Context c, String s, float size, int color, boolean bold) {
        return T.one(T.text(c, s, size, color, bold));
    }

    public static TextView section(Context c, String s) {
        TextView t = T.text(c, s, 12.5f, T.FAINT, true);
        t.setLetterSpacing(0.06f);
        t.setPadding(T.dp(c, 8), T.dp(c, 18), 0, T.dp(c, 8));
        return t;
    }

    public static TextView chip(Context c, String s, int color) {
        TextView t = T.text(c, s, 11, color, true);
        t.setPadding(T.dp(c, 8), T.dp(c, 3), T.dp(c, 8), T.dp(c, 3));
        GlassBg g = GlassBg.accent(color);
        g.radius = T.dp(c, 9);
        t.setBackground(g);
        return t;
    }

    public static TextView big(Context c, String value, String label) {
        TextView t = T.text(c, value + "\n" + label, 15, T.TEXT, true);
        return t;
    }

    public static TextView button(Context c, String s, boolean filled, int color, View.OnClickListener l) {
        int len = s == null ? 0 : s.length();
        float size = len >= 10 ? 12f : (len >= 7 ? 12.8f : (len >= 5 ? 13.6f : 14.2f));
        TextView t = T.text(c, s, size, filled ? 0xFF04120F : T.TEXT, true);
        t.setGravity(Gravity.CENTER);
        t.setSingleLine(true);
        t.setMaxLines(1);
        t.setEllipsize(android.text.TextUtils.TruncateAt.END);
        t.setIncludeFontPadding(false);
        t.setMinHeight(T.dp(c, 40));
        t.setMinWidth(T.dp(c, len >= 4 ? 62 : 48));
        t.setPadding(T.dp(c, 14), T.dp(c, 7), T.dp(c, 14), T.dp(c, 7));
        GlassBg g;
        if (filled) {
            g = GlassBg.solid(T.alpha(color, 235), T.alpha(color, 255));
            g.radius = T.dp(c, 16);
        } else {
            g = GlassBg.card();
            g.radius = T.dp(c, 16);
        }
        t.setBackground(g);
        t.setClickable(true);
        t.setOnClickListener(l);
        return t;
    }

    public static View tile(Context c, int glyphType, int color, int sizeDp) {
        FrameLayout f = new FrameLayout(c);
        int s = T.dp(c, sizeDp);
        f.setLayoutParams(new LinearLayout.LayoutParams(s, s));
        GlassBg g = GlassBg.accent(color);
        g.radius = T.dp(c, sizeDp * 0.32f);
        f.setBackground(g);
        Glyph gl = new Glyph(c, glyphType, color);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(T.dp(c, sizeDp * 0.52f), T.dp(c, sizeDp * 0.52f));
        lp.gravity = Gravity.CENTER;
        f.addView(gl, lp);
        return f;
    }

    public static View letterTile(Context c, String letter, int color, int sizeDp) {
        FrameLayout f = new FrameLayout(c);
        int s = T.dp(c, sizeDp);
        f.setLayoutParams(new LinearLayout.LayoutParams(s, s));
        GlassBg g = GlassBg.accent(color);
        g.radius = T.dp(c, sizeDp * 0.3f);
        f.setBackground(g);
        TextView t = T.text(c, letter, sizeDp * 0.42f, color, true);
        t.setGravity(Gravity.CENTER);
        f.addView(t, new FrameLayout.LayoutParams(-1, -1));
        return f;
    }

    public static View appIcon(Context c, String iconPath, String name, int sizeDp) {
        int s = T.dp(c, sizeDp);
        FrameLayout box = new FrameLayout(c);
        box.setLayoutParams(new LinearLayout.LayoutParams(s, s));
        GlassBg g = GlassBg.accent(0xFF3BE3C2);
        g.radius = T.dp(c, sizeDp * 0.3f);
        box.setBackground(g);
        Bitmap bm = com.tyxy.kuai.core.Img.icon(iconPath, s);
        if (bm != null) {
            ImageView iv = new ImageView(c);
            iv.setImageBitmap(bm);
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
            box.addView(iv, new FrameLayout.LayoutParams(-1, -1));
        } else {
            String l = name == null || name.length() == 0 ? "?" : name.substring(0, 1);
            TextView t = T.text(c, l, sizeDp * 0.44f, 0xFF06231D, true);
            t.setGravity(Gravity.CENTER);
            box.addView(t, new FrameLayout.LayoutParams(-1, -1));
        }
        return box;
    }

    public static LinearLayout row(Context c, View left, String title, String sub, View right, View.OnClickListener l) {
        LinearLayout h = new LinearLayout(c);
        h.setOrientation(LinearLayout.HORIZONTAL);
        h.setGravity(Gravity.CENTER_VERTICAL);
        h.setPadding(T.dp(c, 14), T.dp(c, 12), T.dp(c, 14), T.dp(c, 12));
        if (left != null) {
            h.addView(left);
            ViewGroup.LayoutParams g0 = left.getLayoutParams();
            if (g0 instanceof LinearLayout.LayoutParams) {
                ((LinearLayout.LayoutParams) g0).rightMargin = T.dp(c, 12);
                left.setLayoutParams(g0);
            }
        }
        LinearLayout v = new LinearLayout(c);
        v.setOrientation(LinearLayout.VERTICAL);
        TextView t1 = T.text(c, title, 14.5f, T.TEXT, true);
        v.addView(t1);
        if (sub != null && sub.length() > 0) {
            TextView t2 = T.text(c, sub, 11.5f, T.DIM, false);
            t2.setPadding(0, T.dp(c, 3), 0, 0);
            v.addView(t2);
        }
        h.addView(v, new LinearLayout.LayoutParams(0, -2, 1f));
        if (right != null) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            lp.leftMargin = T.dp(c, 8);
            h.addView(right, lp);
        }
        if (l != null) {
            h.setClickable(true);
            h.setOnClickListener(l);
        }
        return h;
    }

    public static Card statCard(Context c, String value, String label, int color) {
        Card card = new Card(c, 22, 14);
        LinearLayout v = new LinearLayout(c);
        v.setOrientation(LinearLayout.VERTICAL);
        TextView tv = T.text(c, value, 22, color, true);
        v.addView(tv);
        TextView lb = T.text(c, label, 11.5f, T.DIM, false);
        lb.setPadding(0, T.dp(c, 4), 0, 0);
        v.addView(lb);
        card.addView(v);
        return card;
    }

    public static TextView mono(Context c, String s, float size, int color) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setTypeface(T.mono());
        t.setLineSpacing(T.dp(c, 3), 1f);
        t.setTextIsSelectable(true);
        return t;
    }

    public static android.widget.EditText field(Context c, String hint) {
        android.widget.EditText e = new android.widget.EditText(c);
        e.setHint(hint);
        e.setSingleLine(true);
        e.setTextSize(13);
        e.setTextColor(T.TEXT);
        e.setHintTextColor(T.FAINT);
        e.setBackground(null);
        e.setPadding(T.dp(c, 14), T.dp(c, 11), T.dp(c, 14), T.dp(c, 11));
        return e;
    }

    public static LinearLayout searchBox(Context c, android.widget.EditText e) {
        LinearLayout box = new LinearLayout(c);
        box.setOrientation(LinearLayout.HORIZONTAL);
        box.setGravity(android.view.Gravity.CENTER_VERTICAL);
        GlassBg g = GlassBg.accent(0xFF7C7BFF);
        g.radius = T.dp(c, 14);
        box.setBackground(g);
        box.addView(e, new LinearLayout.LayoutParams(0, -2, 1f));
        return box;
    }
}
