package com.tyxy.kuai.page;

import android.widget.FrameLayout;
import android.widget.ScrollView;

import com.tyxy.kuai.ui.Card;
import com.tyxy.kuai.ui.KqAct;
import com.tyxy.kuai.ui.U;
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

    public void bottomPad(int dp) {
        col.setPadding(T.dp(act, 16), T.dp(act, 4), T.dp(act, 16), T.dp(act, dp));
    }

    public final void refresh() {
        try {
            render();
        } catch (Throwable t) {
            com.tyxy.kuai.KqApp.crash(t, "页面渲染");
            fallback(t);
        }
    }

    protected abstract void render();

    private void fallback(Throwable t) {
        try {
            col.removeAllViews();
            Card c = new Card(act, 22, 16);
            c.noPress();
            android.widget.LinearLayout v = new android.widget.LinearLayout(act);
            v.setOrientation(android.widget.LinearLayout.VERTICAL);
            v.addView(T.text(act, "这一块内容生成失败", 15, T.DANGER, true));
            android.widget.TextView s = T.text(act, "框架继续运行，可将下面的信息复制给技术支持用于定位。", 11.5f, T.DIM, false);
            s.setPadding(0, T.dp(act, 6), 0, T.dp(act, 10));
            v.addView(s);
            v.addView(U.mono(act, com.tyxy.kuai.MainActivity.trace(t), 10.2f, T.FAINT));
            v.addView(T.space(act, 10));
            v.addView(U.button(act, "重试", true, T.ACCENT, new android.view.View.OnClickListener() {
                @Override
                public void onClick(android.view.View x) {
                    refresh();
                }
            }));
            c.addView(v);
            col.addView(c);
        } catch (Throwable ignored) {
        }
    }

    public void onResult(int code, int res, android.content.Intent data) {
    }
}
