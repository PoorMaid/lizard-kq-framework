package com.tyxy.kuai.page;

import android.widget.FrameLayout;
import android.widget.ScrollView;

import com.tyxy.kuai.ui.KqAct;
import com.tyxy.kuai.ui.T;

public abstract class P extends FrameLayout {

    protected final KqAct act;
    protected ScrollView sv;
    protected android.widget.LinearLayout col;

    public P(KqAct a) {
        super(a);
        act = a;
        sv = new ScrollView(a);
        sv.setFillViewport(true);
        sv.setVerticalScrollBarEnabled(false);
        col = new android.widget.LinearLayout(a);
        col.setOrientation(android.widget.LinearLayout.VERTICAL);
        int p = T.dp(a, 16);
        col.setPadding(p, T.dp(a, 4), p, T.dp(a, 28));
        sv.addView(col, new ScrollView.LayoutParams(-1, -2));
        addView(sv, new FrameLayout.LayoutParams(-1, -1));
    }

    public abstract void refresh();

    public void onResult(int code, int res, android.content.Intent data) {
    }
}
