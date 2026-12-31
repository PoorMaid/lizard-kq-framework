package com.tyxy.kuai;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.tyxy.kuai.data.Env;
import com.tyxy.kuai.perm.HostPerms;
import com.tyxy.kuai.ui.Card;
import com.tyxy.kuai.ui.GlassBg;
import com.tyxy.kuai.ui.KqAct;
import com.tyxy.kuai.ui.T;
import com.tyxy.kuai.ui.U;

import java.util.List;

public class EnvActivity extends KqAct {

    private LinearLayout col;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        LinearLayout top = top("环境自检", true);
        action(top, "复制报告", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                copy();
            }
        });
        page.addView(top);
        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(T.dp(this, 16), T.dp(this, 4), T.dp(this, 16), navH + T.dp(this, 30));
        sv.addView(col, new ScrollView.LayoutParams(-1, -2));
        page.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));
        host.addView(page, new android.widget.FrameLayout.LayoutParams(-1, -1));
        build();
    }

    private void build() {
        col.removeAllViews();
        try {
            paint();
        } catch (Throwable t) {
            col.removeAllViews();
            col.addView(fail(t));
        }
    }

    private View fail(Throwable t) {
        Card c = new Card(this, 22, 16);
        c.noPress();
        LinearLayout v = new LinearLayout(this);
        v.setOrientation(LinearLayout.VERTICAL);
        v.addView(T.text(this, "检测没有完成", 14, T.WARN, true));
        final String detail = t.getClass().getSimpleName() + (t.getMessage() == null ? "" : "：" + t.getMessage());
        TextView s = T.text(this, detail + "\n\n环境检测会读取系统版本、WebView 内核、存储模式、通知与悬浮窗授权等状态，个别机型在这些接口上会直接抛异常。可点下面的按钮复制这段错误，再回到设置页重新进入一次。", 11, T.DIM, false);
        s.setLineSpacing(T.dp(this, 3), 1f);
        s.setPadding(0, T.dp(this, 8), 0, T.dp(this, 12));
        v.addView(s);
        v.addView(U.button(this, "复制错误信息", false, T.ACCENT2, new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                try {
                    android.content.ClipboardManager cm = (android.content.ClipboardManager) getSystemService(android.content.Context.CLIPBOARD_SERVICE);
                    cm.setPrimaryClip(android.content.ClipData.newPlainText("kq-env", detail));
                    toast("已复制");
                } catch (Throwable e) {
                    toast("复制失败");
                }
            }
        }));
        v.addView(T.space(this, 8));
        v.addView(U.button(this, "重新检测", true, T.ACCENT, new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                Env.dropCache();
                build();
            }
        }));
        c.addView(v);
        return c;
    }

    private void paint() {
        List<Env.Item> items = Env.items(this);
        int score = Env.score(items);
        col.addView(head(score));
        col.addView(T.space(this, 12));
        int need = 0;
        int warn = 0;
        for (Env.Item i : items) {
            if (i.state == Env.NEED || i.state == Env.BAD) {
                need++;
            } else if (i.state == Env.WARN) {
                warn++;
            }
        }
        if (need > 0 || warn > 0) {
            col.addView(todo(items));
            col.addView(T.space(this, 12));
        }
        col.addView(U.section(this, "各项状态"));
        Card c = new Card(this, 22, 4);
        c.noPress();
        LinearLayout v = new LinearLayout(this);
        v.setOrientation(LinearLayout.VERTICAL);
        for (int i = 0; i < items.size(); i++) {
            final Env.Item it = items.get(i);
            if (i > 0) {
                v.addView(T.hline(this, 0));
            }
            v.addView(row(it));
        }
        c.addView(v);
        col.addView(c);
        col.addView(T.space(this, 12));
        col.addView(note());
    }

    private View head(int sc) {
        Card c = new Card(this, 24, 16);
        c.noPress();
        LinearLayout v = new LinearLayout(this);
        v.setOrientation(LinearLayout.VERTICAL);
        LinearLayout h = new LinearLayout(this);
        h.setGravity(Gravity.CENTER_VERTICAL);
        TextView t = T.text(this, "这台设备能跑什么、缺什么，一眼看完", 13.5f, T.TEXT, true);
        h.addView(t, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView chip = U.chip(this, sc + " 分", sc >= 90 ? T.OK : (sc >= 70 ? T.WARN : T.DANGER));
        h.addView(chip);
        v.addView(h);
        TextView sub = T.text(this, "不同安卓版本的授权方式存在差异：Android 11 起全盘访问需单独授权，Android 10 及以下使用运行时读写权限；Android 13 起通知权限需单独授予。本页按当前系统逐项判定。", 10.5f, T.DIM, false);
        sub.setPadding(0, T.dp(this, 6), 0, 0);
        v.addView(sub);
        LinearLayout r = new LinearLayout(this);
        r.setPadding(0, T.dp(this, 12), 0, 0);
        r.addView(U.button(this, "重新检测", true, T.ACCENT, new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                Env.dropCache();
                build();
            }
        }), new LinearLayout.LayoutParams(0, -2, 1f));
        r.addView(T.space(this, 8));
        r.addView(U.button(this, "复制报告", false, T.ACCENT2, new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                copy();
            }
        }), new LinearLayout.LayoutParams(0, -2, 1f));
        v.addView(r);
        c.addView(v);
        return c;
    }

    private View todo(List<Env.Item> items) {
        Card c = new Card(this, 22, 14);
        c.noPress();
        LinearLayout v = new LinearLayout(this);
        v.setOrientation(LinearLayout.VERTICAL);
        v.addView(T.text(this, "要先处理这些", 13.5f, T.WARN, true));
        for (Env.Item i : items) {
            if (!i.bad()) {
                continue;
            }
            TextView b = T.text(this, "· " + i.name + "：" + (i.fix.length() > 0 ? i.fix : i.value), 10.5f, T.DIM, false);
            b.setPadding(0, T.dp(this, 5), 0, 0);
            v.addView(b);
        }
        c.addView(v);
        return c;
    }

    private View row(final Env.Item it) {
        LinearLayout h = new LinearLayout(this);
        h.setOrientation(LinearLayout.HORIZONTAL);
        h.setGravity(Gravity.CENTER_VERTICAL);
        h.setPadding(T.dp(this, 12), T.dp(this, 11), T.dp(this, 12), T.dp(this, 11));
        View dot = new View(this);
        GlassBg g = GlassBg.accent(it.color());
        g.radius = T.dp(this, 4);
        dot.setBackground(g);
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(T.dp(this, 8), T.dp(this, 8));
        dlp.rightMargin = T.dp(this, 10);
        h.addView(dot, dlp);
        LinearLayout m = new LinearLayout(this);
        m.setOrientation(LinearLayout.VERTICAL);
        LinearLayout t1 = new LinearLayout(this);
        t1.setGravity(Gravity.CENTER_VERTICAL);
        t1.addView(T.text(this, it.name, 13, T.TEXT, true), new LinearLayout.LayoutParams(0, -2, 1f));
        t1.addView(T.text(this, it.label(), 10, it.color(), true));
        m.addView(t1);
        TextView val = T.text(this, it.value, 10.5f, T.DIM, false);
        val.setPadding(0, T.dp(this, 3), 0, 0);
        m.addView(val);
        if (it.fix.length() > 0) {
            TextView fx = T.text(this, it.fix, 10, it.color(), false);
            fx.setPadding(0, T.dp(this, 3), 0, 0);
            m.addView(fx);
        }
        h.addView(m, new LinearLayout.LayoutParams(0, -2, 1f));
        boolean jump = it.page != null || it.intent != null;
        if (jump) {
            TextView go = T.text(this, "去处理", 11, T.ACCENT, true);
            go.setPadding(T.dp(this, 10), T.dp(this, 6), T.dp(this, 10), T.dp(this, 6));
            go.setBackground(GlassBg.soft().round(T.dp(this, 14)));
            h.addView(go);
            h.setClickable(true);
            h.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    go(it);
                }
            });
        }
        return h;
    }

    private void go(Env.Item it) {
        if (it.page != null) {
            String err = HostPerms.open(this, it.page);
            if (err != null) {
                toast(err);
                try {
                    new android.app.AlertDialog.Builder(this)
                            .setTitle("系统页面打不开")
                            .setMessage(err + "\n\n同一项权限在不同安卓版本、不同厂商系统里的名字和位置都不一样，这个版本上可能被改名或藏起来了。\n\n" + HostPerms.manualHint(it.page))
                            .setPositiveButton("知道了", null)
                            .show();
                } catch (Throwable ignored) {
                }
            } else {
                toast("在系统页面里开好，回来点「重新检测」");
            }
            return;
        }
        if (it.intent != null) {
            try {
                it.intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(it.intent);
            } catch (Throwable t) {
                toast("打不开这个页面：" + t.getClass().getSimpleName());
            }
        }
    }

    private View note() {
        Card c = new Card(this, 22, 14);
        c.noPress();
        TextView t = T.text(this, "报告里只写版本、内核、权限状态与内存，不带任何文件内容、账号或位置信息。排障时整段复制发过来就够定位。", 10, T.FAINT, false);
        t.setLineSpacing(T.dp(this, 3), 1f);
        c.addView(t);
        return c;
    }

    private void copy() {
        try {
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            cm.setPrimaryClip(ClipData.newPlainText("kq-env", Env.report(this)));
            toast("环境报告已复制");
        } catch (Throwable t) {
            toast("复制失败：" + t.getClass().getSimpleName());
        }
    }
}
