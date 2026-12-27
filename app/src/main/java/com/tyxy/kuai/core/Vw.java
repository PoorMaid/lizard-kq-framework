package com.tyxy.kuai.core;

import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;

public class Vw {

    public static void add(ViewGroup parent, View v) {
        add(parent, v, null);
    }

    public static void add(ViewGroup parent, View v, ViewGroup.LayoutParams lp) {
        if (parent == null || v == null) {
            return;
        }
        ViewParent old = v.getParent();
        if (old instanceof ViewGroup) {
            ((ViewGroup) old).removeView(v);
        }
        if (lp == null) {
            parent.addView(v);
        } else {
            parent.addView(v, lp);
        }
    }

    public static void clear(ViewGroup g) {
        if (g != null) {
            g.removeAllViews();
        }
    }
}
