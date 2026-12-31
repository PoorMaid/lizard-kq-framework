package com.tyxy.kuai.ui;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.tyxy.kuai.core.Prefs;
import com.tyxy.kuai.perm.HostPerms;

public class KqAct extends Activity {

    protected Aurora aurora;
    protected FrameLayout root;
    protected FrameLayout host;
    protected LinearLayout column;
    protected int barH;
    protected int navH;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Window w = getWindow();
        w.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        w.setStatusBarColor(Color.TRANSPARENT);
        w.setNavigationBarColor(Color.TRANSPARENT);
        if (Build.VERSION.SDK_INT >= 21) {
            w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
        }
        if (Build.VERSION.SDK_INT >= 29) {
            w.setNavigationBarDividerColor(Color.TRANSPARENT);
            w.setStatusBarContrastEnforced(false);
            w.setNavigationBarContrastEnforced(false);
        }
        barH = statusH();
        navH = navH();
        root = new FrameLayout(this);
        aurora = new Aurora(this);
        root.addView(aurora, new FrameLayout.LayoutParams(-1, -1));
        host = new FrameLayout(this);
        root.addView(host, new FrameLayout.LayoutParams(-1, -1));
        setContentView(root);
    }

    public int navBarHeight() {
        return navH;
    }

    public int statusBarHeight() {
        return barH;
    }

    protected int statusH() {
        int id = getResources().getIdentifier("status_bar_height", "dimen", "android");
        return id > 0 ? getResources().getDimensionPixelSize(id) : T.dp(this, 26);
    }

    protected int navH() {
        int id = getResources().getIdentifier("navigation_bar_height", "dimen", "android");
        return id > 0 ? getResources().getDimensionPixelSize(id) : T.dp(this, 48);
    }

    protected FrameLayout content() {
        return host;
    }

    protected void page(View v, boolean topPad) {
        host.removeAllViews();
        FrameLayout wrap = new FrameLayout(this);
        wrap.setPadding(0, topPad ? barH : 0, 0, 0);
        wrap.addView(v, new FrameLayout.LayoutParams(-1, -1));
        host.addView(wrap, new FrameLayout.LayoutParams(-1, -1));
        v.setAlpha(0f);
        v.setTranslationY(T.dp(this, 12));
        v.animate().alpha(1f).translationY(0).setDuration(280).start();
    }

    protected LinearLayout top(String title, boolean back) {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(android.view.Gravity.CENTER_VERTICAL);
        bar.setPadding(T.dp(this, 14), barH + T.dp(this, 8), T.dp(this, 14), T.dp(this, 8));
        if (back) {
            TextView b = T.text(this, "←", 22, T.TEXT, false);
            b.setGravity(android.view.Gravity.CENTER);
            b.setLayoutParams(new LinearLayout.LayoutParams(T.dp(this, 40), T.dp(this, 40)));
            b.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    finish();
                }
            });
            bar.addView(b);
        }
        TextView t = T.text(this, title, 20, T.TEXT, true);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f);
        lp.leftMargin = T.dp(this, back ? 4 : 8);
        bar.addView(t, lp);
        return bar;
    }

    protected TextView action(LinearLayout bar, String s, View.OnClickListener l) {
        TextView t = T.text(this, s, 13, T.ACCENT, true);
        t.setPadding(T.dp(this, 12), T.dp(this, 8), T.dp(this, 12), T.dp(this, 8));
        t.setBackground(GlassBg.soft().round(T.dp(this, 16)));
        t.setOnClickListener(l);
        bar.addView(t);
        return t;
    }

    public void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    }

    protected void open(Class<?> c) {
        try {
            startActivity(new Intent(this, c));
        } catch (Throwable t) {
            toast("这个页面暂时打不开：" + t.getClass().getSimpleName());
        }
    }

    protected void open(Class<?> c, String extra) {
        try {
            Intent i = new Intent(this, c);
            i.putExtra("pkg", extra);
            startActivity(i);
        } catch (Throwable t) {
            toast("这个页面暂时打不开：" + t.getClass().getSimpleName());
        }
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] perms, int[] res) {
        super.onRequestPermissionsResult(code, perms, res);
        HostPerms.onResult(code, perms, res);
    }

    @Override
    protected void onResume() {
        super.onResume();
        applyLook();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (aurora != null) {
            aurora.stop();
        }
    }

    public void applyLook() {
        if (aurora == null) {
            return;
        }
        if (!Prefs.aurora()) {
            aurora.stop();
            aurora.setVisibility(View.GONE);
            return;
        }
        aurora.setVisibility(View.VISIBLE);
        if (Prefs.anim()) {
            aurora.start();
        } else {
            aurora.stop();
            aurora.invalidate();
        }
    }

    protected void bottomPad(View scroll, int extra) {
        scroll.setPadding(scroll.getPaddingLeft(), scroll.getPaddingTop(), scroll.getPaddingRight(), navH + T.dp(this, extra));
    }
}
