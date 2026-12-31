package com.tyxy.kuai;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.tyxy.kuai.data.Aligner;
import com.tyxy.kuai.page.HomeView;
import com.tyxy.kuai.page.MeView;
import com.tyxy.kuai.page.P;
import com.tyxy.kuai.page.PermView;
import com.tyxy.kuai.page.StoreView;
import com.tyxy.kuai.perm.Catalog;
import com.tyxy.kuai.ui.Card;
import com.tyxy.kuai.ui.GlassBg;
import com.tyxy.kuai.ui.KqAct;
import com.tyxy.kuai.ui.Nav;
import com.tyxy.kuai.ui.T;
import com.tyxy.kuai.ui.U;

public class MainActivity extends KqAct {

    private Nav nav;
    private FrameLayout box;
    private final P[] pages = new P[4];
    private int idx;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.addView(header());
        View safe = safeBar();
        if (safe != null) {
            col.addView(safe);
        }
        box = new FrameLayout(this);
        col.addView(box, new LinearLayout.LayoutParams(-1, 0, 1f));
        FrameLayout navBox = new FrameLayout(this);
        navBox.setPadding(T.dp(this, 14), T.dp(this, 4), T.dp(this, 14), navH + T.dp(this, 8));
        nav = new Nav(this, new Nav.OnPick() {
            @Override
            public void onPick(int i) {
                show(i, true);
            }
        });
        FrameLayout.LayoutParams nlp = new FrameLayout.LayoutParams(-1, T.dp(this, 64));
        nlp.gravity = Gravity.BOTTOM;
        navBox.addView(nav, nlp);
        col.addView(navBox, new LinearLayout.LayoutParams(-1, T.dp(this, 76) + navH));
        host.addView(col, new FrameLayout.LayoutParams(-1, -1));
        show(0, false);
        shareIn(getIntent());
        Aligner.auto();
    }

    @Override
    protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        setIntent(i);
        shareIn(i);
    }

    private void shareIn(Intent i) {
        Uri u = pickUri(i);
        if (u == null) {
            return;
        }
        try {
            show(2, true);
            ((StoreView) pages[2]).incoming(u);
        } catch (Throwable t) {
            toast("读取分享的文件失败：" + t.getMessage());
        }
    }

    private Uri pickUri(Intent i) {
        if (i == null) {
            return null;
        }
        String act = i.getAction();
        if (act == null) {
            return null;
        }
        if (act.equals(Intent.ACTION_SEND)) {
            Object o = i.getParcelableExtra(Intent.EXTRA_STREAM);
            if (o instanceof Uri) {
                return (Uri) o;
            }
        }
        if (act.equals(Intent.ACTION_SEND_MULTIPLE)) {
            java.util.ArrayList<Uri> list = i.getParcelableArrayListExtra(Intent.EXTRA_STREAM);
            if (list != null && !list.isEmpty()) {
                return list.get(0);
            }
        }
        if (act.equals(Intent.ACTION_VIEW)) {
            return i.getData();
        }
        return null;
    }

    private View safeBar() {
        if (!com.tyxy.kuai.core.Prefs.safeMode()) {
            return null;
        }
        LinearLayout h = new LinearLayout(this);
        h.setGravity(Gravity.CENTER_VERTICAL);
        h.setPadding(T.dp(this, 16), T.dp(this, 8), T.dp(this, 16), T.dp(this, 8));
        TextView t = T.text(this, "稳定模式：上次启动不完整，已自动关掉动画与极光", 10.5f, T.WARN, false);
        h.addView(t, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView b = T.text(this, "恢复", 11, T.ACCENT, true);
        b.setPadding(T.dp(this, 10), T.dp(this, 5), T.dp(this, 10), T.dp(this, 5));
        GlassBg g = GlassBg.accent(T.ACCENT);
        g.radius = T.dp(this, 11);
        b.setBackground(g);
        b.setClickable(true);
        b.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                com.tyxy.kuai.core.Prefs.safeOff();
                recreate();
            }
        });
        h.addView(b);
        return h;
    }

    private View header() {
        LinearLayout h = new LinearLayout(this);
        h.setGravity(Gravity.CENTER_VERTICAL);
        h.setPadding(T.dp(this, 18), barH + T.dp(this, 12), T.dp(this, 18), T.dp(this, 8));
        View logo = U.tile(this, com.tyxy.kuai.ui.Glyph.CODE, T.ACCENT, 38);
        h.addView(logo);
        LinearLayout v = new LinearLayout(this);
        v.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams vlp = new LinearLayout.LayoutParams(0, -2, 1f);
        vlp.leftMargin = T.dp(this, 12);
        TextView t = T.text(this, "蜥蜴快程序框架", 17.5f, T.TEXT, true);
        v.addView(t);
        TextView s = T.text(this, "QUICK PROGRAM FRAMEWORK", 8.5f, T.FAINT, true);
        s.setLetterSpacing(0.16f);
        s.setPadding(0, T.dp(this, 2), 0, 0);
        v.addView(s);
        h.addView(v, vlp);
        TextView chip = T.text(this, Catalog.count() + " 权限", 11, T.ACCENT, true);
        chip.setPadding(T.dp(this, 10), T.dp(this, 5), T.dp(this, 10), T.dp(this, 5));
        GlassBg g = GlassBg.accent(T.ACCENT);
        g.radius = T.dp(this, 12);
        chip.setBackground(g);
        h.addView(chip);
        return h;
    }

    public void go(int i) {
        if (nav != null) {
            nav.pick(i, true);
        }
        show(i, true);
    }

    private P create(int i) {
        if (i == 0) {
            return new HomeView(this);
        }
        if (i == 1) {
            return new PermView(this);
        }
        if (i == 2) {
            return new StoreView(this);
        }
        return new MeView(this);
    }

    private void show(int i, boolean animate) {
        idx = i;
        try {
            if (pages[i] == null) {
                pages[i] = create(i);
                pages[i].bottomPad(112);
            }
            box.removeAllViews();
            com.tyxy.kuai.core.Vw.add(box, pages[i], new FrameLayout.LayoutParams(-1, -1));
            View v = pages[i];
            if (animate) {
                v.setAlpha(0f);
                v.setTranslationY(T.dp(this, 10));
                v.animate().alpha(1f).translationY(0).setDuration(220).start();
            } else {
                v.setAlpha(1f);
                v.setTranslationY(0f);
            }
            pages[i].refresh();
        } catch (Throwable t) {
            KqApp.crash(t, "打开页面 " + i);
            pages[i] = null;
            box.removeAllViews();
            box.addView(errPage(t), new FrameLayout.LayoutParams(-1, -1));
        }
    }

    private View errPage(final Throwable t) {
        ScrollView sv = new ScrollView(this);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(T.dp(this, 16), barH + T.dp(this, 16), T.dp(this, 16), navH + T.dp(this, 100));
        Card c = new Card(this, 24, 16);
        c.noPress();
        LinearLayout v = new LinearLayout(this);
        v.setOrientation(LinearLayout.VERTICAL);
        v.addView(T.text(this, "这一页加载失败了", 16, T.DANGER, true));
        TextView sub = T.text(this, "框架没有退出，其他页面可以继续用。错误已经记录到「设置 · 崩溃记录」。", 11.5f, T.DIM, false);
        sub.setPadding(0, T.dp(this, 6), 0, T.dp(this, 10));
        v.addView(sub);
        TextView tr = U.mono(this, trace(t), 10, T.FAINT);
        tr.setPadding(0, 0, 0, T.dp(this, 10));
        v.addView(tr);
        v.addView(U.button(this, "重试", true, T.ACCENT, new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                show(idx, false);
            }
        }));
        c.addView(v);
        col.addView(c);
        sv.addView(col, new ScrollView.LayoutParams(-1, -2));
        return sv;
    }

    public static String trace(Throwable t) {
        java.io.StringWriter sw = new java.io.StringWriter();
        t.printStackTrace(new java.io.PrintWriter(sw));
        String s = sw.toString();
        return s.length() > 1600 ? s.substring(0, 1600) : s;
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (idx >= 0 && idx < 4 && pages[idx] != null) {
            try {
                pages[idx].refresh();
            } catch (Throwable t) {
                KqApp.crash(t, "刷新页面 " + idx);
            }
        }
    }

    @Override
    protected void onActivityResult(int code, int res, Intent data) {
        super.onActivityResult(code, res, data);
        if (pages[2] != null) {
            pages[2].onResult(code, res, data);
        }
        if (code == MeView.REQ_VPN && pages[3] != null) {
            try {
                pages[3].refresh();
            } catch (Throwable ignored) {
            }
        }
    }

    @Override
    public void onBackPressed() {
        if (idx != 0) {
            go(0);
            return;
        }
        super.onBackPressed();
    }
}
