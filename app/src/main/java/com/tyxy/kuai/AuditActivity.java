package com.tyxy.kuai;

import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.tyxy.kuai.core.Task;
import com.tyxy.kuai.ui.Card;
import com.tyxy.kuai.ui.GlassBg;
import com.tyxy.kuai.ui.KqAct;
import com.tyxy.kuai.ui.T;
import com.tyxy.kuai.ui.U;

import java.util.List;

public class AuditActivity extends KqAct {

    private LinearLayout col;
    private LinearLayout list;
    private TextView count;
    private String mode = "";
    private TextView[] chips = new TextView[4];
    private static final String[][] MODES = {
            {"全部", ""},
            {"拒绝", "deny"},
            {"脚本异常", "error"},
            {"授予", "grant"}
    };

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.addView(top("审计日志", true));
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
        col.addView(hint());
        col.addView(T.space(this, 12));
        col.addView(filters());
        col.addView(T.space(this, 12));
        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        col.addView(list, new LinearLayout.LayoutParams(-1, -2));
        load();
    }

    private View hint() {
        Card c = new Card(this, 22, 14);
        c.noPress();
        LinearLayout v = new LinearLayout(this);
        v.setOrientation(LinearLayout.VERTICAL);
        LinearLayout h = new LinearLayout(this);
        h.setGravity(Gravity.CENTER_VERTICAL);
        TextView t = T.text(this, "谁调了什么、被拒了什么", 13.5f, T.TEXT, true);
        h.addView(t, new LinearLayout.LayoutParams(0, -2, 1f));
        count = U.chip(this, "0 条", T.ACCENT);
        h.addView(count);
        v.addView(h);
        TextView s = T.text(this, "最近 800 条调用 / 授权 / 脚本异常都记在这里，排查问题时先看这一页。", 10.5f, T.DIM, false);
        s.setPadding(0, T.dp(this, 4), 0, 0);
        v.addView(s);
        LinearLayout btn = new LinearLayout(this);
        btn.setPadding(0, T.dp(this, 10), 0, 0);
        btn.addView(U.button(this, "刷新", false, T.ACCENT, new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                load();
            }
        }), new LinearLayout.LayoutParams(0, -2, 1f));
        btn.addView(T.space(this, 8));
        btn.addView(U.button(this, "清空", false, T.DANGER, new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                new android.app.AlertDialog.Builder(AuditActivity.this)
                        .setTitle("清空审计日志")
                        .setMessage("会删掉全部调用与授权记录，不能恢复。")
                        .setPositiveButton("清空", new android.content.DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(android.content.DialogInterface d, int w) {
                                try {
                                    KqApp.app.db.getWritableDatabase().execSQL("DELETE FROM log");
                                    toast("已清空");
                                } catch (Throwable t) {
                                    toast("清空失败：" + t.getMessage());
                                }
                                load();
                            }
                        })
                        .setNegativeButton("取消", null)
                        .show();
            }
        }), new LinearLayout.LayoutParams(0, -2, 1f));
        v.addView(btn);
        c.addView(v);
        return c;
    }

    private View filters() {
        LinearLayout h = new LinearLayout(this);
        h.setGravity(Gravity.CENTER_VERTICAL);
        for (int i = 0; i < MODES.length; i++) {
            final String key = MODES[i][1];
            final TextView t = T.text(this, MODES[i][0], 11.5f, T.DIM, true);
            t.setGravity(Gravity.CENTER);
            t.setPadding(T.dp(this, 12), T.dp(this, 7), T.dp(this, 12), T.dp(this, 7));
            t.setClickable(true);
            GlassBg g = GlassBg.accent(T.ACCENT);
            g.radius = T.dp(this, 12);
            t.setBackground(g);
            t.setAlpha(mode.equals(key) ? 1f : 0.35f);
            t.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    mode = key;
                    for (int j = 0; j < MODES.length; j++) {
                        if (chips[j] != null) {
                            chips[j].setAlpha(MODES[j][1].equals(mode) ? 1f : 0.35f);
                        }
                    }
                    load();
                }
            });
            chips[i] = t;
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            if (i > 0) {
                lp.leftMargin = T.dp(this, 8);
            }
            h.addView(t, lp);
        }
        return h;
    }

    private void load() {
        if (list == null) {
            return;
        }
        list.removeAllViews();
        final String m = mode;
        Task.serial(new Runnable() {
            @Override
            public void run() {
                final List<String> ls;
                try {
                    ls = KqApp.app.db.logsLike(300, m);
                } catch (Throwable t) {
                    Task.ui(new Runnable() {
                        @Override
                        public void run() {
                            toast("读取日志失败");
                        }
                    });
                    return;
                }
                Task.ui(new Runnable() {
                    @Override
                    public void run() {
                        if (list == null) {
                            return;
                        }
                        list.removeAllViews();
                        if (count != null) {
                            count.setText(ls.size() + " 条");
                        }
                        if (ls.isEmpty()) {
                            TextView t = T.text(AuditActivity.this, "这一档还没有记录", 12, T.FAINT, false);
                            t.setGravity(Gravity.CENTER);
                            t.setPadding(0, T.dp(AuditActivity.this, 26), 0, T.dp(AuditActivity.this, 26));
                            list.addView(t, new LinearLayout.LayoutParams(-1, -2));
                            return;
                        }
                        for (String l : ls) {
                            list.addView(row(l), new LinearLayout.LayoutParams(-1, -2));
                            list.addView(T.space(AuditActivity.this, 8));
                        }
                    }
                });
            }
        });
    }

    private View row(String l) {
        String[] p = l.split("\\|", -1);
        String ts = p.length > 0 ? p[0] : "";
        String pkg = p.length > 1 ? p[1] : "";
        String key = p.length > 2 ? p[2] : "";
        String act = p.length > 3 ? p[3] : "";
        String detail = p.length > 4 ? p[4] : "";
        int color = T.TEXT;
        if (act.equals("deny")) {
            color = T.WARN;
        } else if (act.equals("error")) {
            color = T.DANGER;
        } else if (act.equals("grant")) {
            color = T.OK;
        }
        Card c = new Card(this, 20, 12);
        c.noPress();
        LinearLayout v = new LinearLayout(this);
        v.setOrientation(LinearLayout.VERTICAL);
        LinearLayout h = new LinearLayout(this);
        h.setGravity(Gravity.CENTER_VERTICAL);
        h.addView(T.text(this, clock(ts), 10.5f, T.FAINT, false));
        LinearLayout.LayoutParams klp = new LinearLayout.LayoutParams(0, -2, 1f);
        klp.leftMargin = T.dp(this, 8);
        h.addView(T.text(this, key, 11.5f, color, true), klp);
        h.addView(U.chip(this, act, color));
        v.addView(h);
        TextView pk = T.text(this, pkg, 10.5f, T.DIM, false);
        pk.setPadding(0, T.dp(this, 3), 0, 0);
        v.addView(pk);
        if (detail != null && detail.length() > 0) {
            TextView d = U.mono(this, detail, 9.5f, T.FAINT);
            d.setMaxLines(3);
            d.setPadding(0, T.dp(this, 4), 0, 0);
            v.addView(d);
        }
        c.addView(v);
        return c;
    }

    private String clock(String ts) {
        try {
            long t = Long.parseLong(ts);
            java.text.SimpleDateFormat f = new java.text.SimpleDateFormat("MM-dd HH:mm:ss", java.util.Locale.CHINA);
            return f.format(new java.util.Date(t));
        } catch (Throwable e) {
            return ts;
        }
    }
}
