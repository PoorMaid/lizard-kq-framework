package com.tyxy.kuai.runtime;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.tyxy.kuai.core.Set;
import com.tyxy.kuai.core.Task;
import com.tyxy.kuai.data.Logs;
import com.tyxy.kuai.ui.Card;
import com.tyxy.kuai.ui.GlassBg;
import com.tyxy.kuai.ui.KqAct;
import com.tyxy.kuai.ui.T;
import com.tyxy.kuai.ui.U;

import java.util.List;

public class DevPanel {

    private final KqAct act;
    private final FrameLayout box;
    private final android.webkit.WebView web;
    private final String pkg;
    private final Handler ui = new Handler(Looper.getMainLooper());

    private FrameLayout overlay;
    private LinearLayout list;
    private ScrollView scroll;
    private TextView url;
    private android.widget.EditText input;
    private boolean open;
    private int gen;

    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            if (!open) {
                return;
            }
            load();
            ui.postDelayed(this, 1500);
        }
    };

    private DevPanel(KqAct act, FrameLayout box, android.webkit.WebView web, String pkg) {
        this.act = act;
        this.box = box;
        this.web = web;
        this.pkg = pkg;
    }

    public static DevPanel maybeAttach(KqAct act, FrameLayout box, android.webkit.WebView web, String pkg) {
        try {
            if (!Set.debugPanel(pkg)) {
                return null;
            }
            DevPanel p = new DevPanel(act, box, web, pkg);
            p.attach();
            return p;
        } catch (Throwable t) {
            return null;
        }
    }

    private void attach() {
        TextView chip = T.text(act, "调", 13, 0xFF06121A, true);
        chip.setGravity(Gravity.CENTER);
        GlassBg g = GlassBg.accent(0xFF3BE3C2);
        g.radius = T.dp(act, 17);
        chip.setBackground(g);
        chip.setAlpha(0.86f);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(T.dp(act, 34), T.dp(act, 34));
        lp.gravity = Gravity.BOTTOM | Gravity.END;
        lp.rightMargin = T.dp(act, 10);
        lp.bottomMargin = T.dp(act, 14);
        chip.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (overlay == null) {
                    panel();
                }
                overlay.setVisibility(View.VISIBLE);
                open = true;
                load();
                ui.removeCallbacks(tick);
                ui.postDelayed(tick, 1500);
            }
        });
        box.addView(chip, lp);
    }

    private void panel() {
        overlay = new FrameLayout(act);
        overlay.setBackgroundColor(0x99000000);
        LinearLayout col = new LinearLayout(act);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(T.dp(act, 12), T.dp(act, 10), T.dp(act, 12), T.dp(act, 10));

        LinearLayout head = new LinearLayout(act);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.addView(T.text(act, "调试 · " + pkg, 13, T.TEXT, true), new LinearLayout.LayoutParams(0, -2, 1f));
        TextView close = T.text(act, "关闭", 11.5f, T.ACCENT, true);
        close.setPadding(T.dp(act, 10), T.dp(act, 6), T.dp(act, 10), T.dp(act, 6));
        close.setBackground(GlassBg.soft().round(T.dp(act, 14)));
        close.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                hide();
            }
        });
        head.addView(close);
        col.addView(head);

        url = T.text(act, "", 10.2f, T.FAINT, false);
        url.setSingleLine(true);
        url.setEllipsize(android.text.TextUtils.TruncateAt.MIDDLE);
        url.setPadding(0, T.dp(act, 5), 0, 0);
        col.addView(url);

        LinearLayout tools = new LinearLayout(act);
        tools.setPadding(0, T.dp(act, 8), 0, T.dp(act, 6));
        tools.addView(U.button(act, "刷新", true, T.ACCENT, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                load();
            }
        }), new LinearLayout.LayoutParams(0, -2, 1f));
        tools.addView(T.space(act, 6));
        tools.addView(U.button(act, "复制", false, T.ACCENT2, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                copy();
            }
        }), new LinearLayout.LayoutParams(0, -2, 1f));
        tools.addView(T.space(act, 6));
        tools.addView(U.button(act, "清空", false, T.DANGER, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Logs.clearPkg(pkg);
                load();
            }
        }), new LinearLayout.LayoutParams(0, -2, 1f));
        col.addView(tools);

        scroll = new ScrollView(act);
        scroll.setVerticalScrollBarEnabled(false);
        Card c = new Card(act, 14, 10);
        c.noPress();
        list = new LinearLayout(act);
        list.setOrientation(LinearLayout.VERTICAL);
        c.addView(list);
        scroll.addView(c, new ScrollView.LayoutParams(-1, -2));
        col.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));

        LinearLayout ex = new LinearLayout(act);
        ex.setGravity(Gravity.CENTER_VERTICAL);
        ex.setPadding(0, T.dp(act, 8), 0, 0);
        input = U.field(act, "在这里执行一句 JS，比如 kq.apis()");
        input.setTextSize(11);
        ex.addView(U.searchBox(act, input), new LinearLayout.LayoutParams(0, -2, 1f));
        ex.addView(T.space(act, 6));
        ex.addView(U.button(act, "执行", true, T.ACCENT2, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                run();
            }
        }), new LinearLayout.LayoutParams(T.dp(act, 66), -2));
        col.addView(ex);

        TextView tip = T.text(act, "console.* 自动进来；执行框的结果也会记一条日志，方便回看。", 10.2f, T.FAINT, false);
        tip.setPadding(0, T.dp(act, 5), 0, 0);
        col.addView(tip);

        Card sheet = new Card(act, 18, 0);
        sheet.noPress();
        sheet.addView(col, new FrameLayout.LayoutParams(-1, -1));
        int h = (int) (act.getResources().getDisplayMetrics().heightPixels * 0.62f);
        FrameLayout.LayoutParams slp = new FrameLayout.LayoutParams(-1, h);
        slp.gravity = Gravity.BOTTOM;
        slp.leftMargin = T.dp(act, 8);
        slp.rightMargin = T.dp(act, 8);
        slp.bottomMargin = T.dp(act, 8);
        overlay.addView(sheet, slp);
        box.addView(overlay, new FrameLayout.LayoutParams(-1, -1));
        overlay.setVisibility(View.GONE);
    }

    private void hide() {
        open = false;
        ui.removeCallbacks(tick);
        if (overlay != null) {
            overlay.setVisibility(View.GONE);
        }
    }

    private void load() {
        final int my = ++gen;
        if (url != null && web != null) {
            url.setText(web.getUrl() == null ? "" : web.getUrl());
        }
        Task.io(new Runnable() {
            @Override
            public void run() {
                final List<Logs.Row> rows = Logs.tail(80, Logs.DEBUG, pkg, "");
                Task.ui(new Runnable() {
                    @Override
                    public void run() {
                        if (my != gen || list == null || !open) {
                            return;
                        }
                        fill(rows);
                    }
                });
            }
        });
    }

    private void fill(List<Logs.Row> rows) {
        list.removeAllViews();
        if (rows.isEmpty()) {
            TextView t = T.text(act, "还没有日志。页面里 console.log 一句就会出现。", 10.5f, T.DIM, false);
            t.setPadding(T.dp(act, 4), T.dp(act, 8), T.dp(act, 4), T.dp(act, 8));
            list.addView(t);
            return;
        }
        for (Logs.Row r : rows) {
            LinearLayout line = new LinearLayout(act);
            line.setOrientation(LinearLayout.VERTICAL);
            line.setPadding(T.dp(act, 2), T.dp(act, 4), T.dp(act, 2), T.dp(act, 4));
            TextView h = T.text(act, Logs.stamp(r.ts) + "  " + Logs.labelOf(r.level) + "  " + r.source, 9, Logs.colorOf(r.level), true);
            line.addView(h);
            TextView b = T.text(act, r.text, 10, r.level >= Logs.WARN ? Logs.colorOf(r.level) : T.TEXT, false);
            b.setTextIsSelectable(true);
            line.addView(b);
            list.addView(line);
        }
        try {
            scroll.post(new Runnable() {
                @Override
                public void run() {
                    if (scroll != null) {
                        scroll.fullScroll(View.FOCUS_DOWN);
                    }
                }
            });
        } catch (Throwable ignored) {
        }
    }

    private void run() {
        if (input == null || web == null) {
            return;
        }
        String code = input.getText() == null ? "" : input.getText().toString().trim();
        if (code.length() == 0) {
            return;
        }
        Logs.write(Logs.INFO, "eval", pkg, "› " + code);
        String wrap = "(function(){try{var r=eval(" + org.json.JSONObject.quote(code) + ");"
                + "return (typeof r==='object')?JSON.stringify(r):String(r);}catch(e){return 'ERR '+e.message;}})()";
        try {
            web.evaluateJavascript(wrap, new android.webkit.ValueCallback<String>() {
                @Override
                public void onReceiveValue(String v) {
                    String s = v == null ? "" : v;
                    try {
                        Object o = new org.json.JSONArray("[" + s + "]").get(0);
                        s = o == null ? "null" : String.valueOf(o);
                    } catch (Throwable ignored) {
                    }
                    Logs.write(Logs.INFO, "eval", pkg, "‹ " + s);
                    load();
                }
            });
        } catch (Throwable t) {
            Logs.write(Logs.ERROR, "eval", pkg, "执行失败：" + t.getClass().getSimpleName());
        }
    }

    private void copy() {
        try {
            ClipboardManager cm = (ClipboardManager) act.getSystemService(Context.CLIPBOARD_SERVICE);
            StringBuilder b = new StringBuilder();
            for (Logs.Row r : Logs.tail(200, Logs.DEBUG, pkg, "")) {
                b.append(Logs.stamp(r.ts)).append("  ").append(Logs.labelOf(r.level)).append("  ")
                        .append(r.source).append("  ").append(r.text).append("\n");
            }
            cm.setPrimaryClip(ClipData.newPlainText("kq-console", b.toString()));
            act.toast("这个程序的日志已复制");
        } catch (Throwable t) {
            act.toast("复制失败：" + t.getClass().getSimpleName());
        }
    }

    public void destroy() {
        open = false;
        ui.removeCallbacks(tick);
        gen++;
    }

    public static void detach(ViewGroup parent, View v) {
        try {
            parent.removeView(v);
        } catch (Throwable ignored) {
        }
    }
}
