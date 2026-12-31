package com.tyxy.kuai;

import android.app.usage.UsageStats;
import android.app.usage.UsageStatsManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.tyxy.kuai.core.Task;
import com.tyxy.kuai.data.Logs;
import com.tyxy.kuai.data.Reg;
import com.tyxy.kuai.data.Spec;
import com.tyxy.kuai.perm.Catalog;
import com.tyxy.kuai.perm.HostPerms;
import com.tyxy.kuai.perm.PermDef;
import com.tyxy.kuai.ui.Card;
import com.tyxy.kuai.ui.Chart;
import com.tyxy.kuai.ui.KqAct;
import com.tyxy.kuai.ui.T;
import com.tyxy.kuai.ui.U;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class UsageActivity extends KqAct {

    private static class SysRow {
        String name;
        String pkg;
        long ms;
        Drawable icon;
    }

    private static final String[] TAB_NAMES = {"快程序", "系统应用"};

    private LinearLayout col;
    private int tab;
    private String focus;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        focus = getIntent() == null ? null : getIntent().getStringExtra("pkg");
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.addView(top("使用情况", true));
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

    @Override
    protected void onResume() {
        super.onResume();
        if (col != null && col.getChildCount() > 0) {
            build();
        }
    }

    private void build() {
        col.removeAllViews();
        col.addView(tabs());
        col.addView(T.space(this, 12));
        if (tab == 0) {
            buildPrograms();
        } else {
            buildSystem();
        }
    }

    private LinearLayout tabs() {
        LinearLayout t = new LinearLayout(this);
        t.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < TAB_NAMES.length; i++) {
            final int k = i;
            TextView b = U.button(this, TAB_NAMES[i], tab == i, tab == i ? T.ACCENT : T.DIM, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    tab = k;
                    build();
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f);
            if (i > 0) {
                lp.leftMargin = T.dp(this, 8);
            }
            t.addView(b, lp);
        }
        return t;
    }

    private void buildPrograms() {
        long today = 0;
        List<Spec> all = KqApp.app.installer.list();
        for (Spec s : all) {
            today += Reg.today(s.id);
        }
        Card head = new Card(this, 22, 14);
        head.noPress();
        LinearLayout h = new LinearLayout(this);
        h.setOrientation(LinearLayout.VERTICAL);
        h.addView(T.text(this, "今日 " + Reg.dur(today), 20, T.TEXT, true));
        h.addView(T.text(this, "累计 " + Reg.dur(Reg.all()) + " · " + all.size() + " 个快程序 · 只统计真正进入前台的时间", 10.5f, T.DIM, false));
        head.addView(h);
        col.addView(head);
        col.addView(T.space(this, 10));

        List<Reg.Row> rows = Reg.board();
        Card pieBox = new Card(this, 22, 12);
        pieBox.noPress();
        Chart.Pie pie = new Chart.Pie(this);
        pieBox.addView(pie, new LinearLayout.LayoutParams(-1, T.dp(this, 156)));
        col.addView(pieBox);
        List<Float> vals = new ArrayList<>();
        LinearLayout legend = new LinearLayout(this);
        legend.setOrientation(LinearLayout.VERTICAL);
        legend.setPadding(0, T.dp(this, 8), 0, 0);
        int n = 0;
        for (Reg.Row r : rows) {
            if (r.ms <= 0 || n >= 8) {
                continue;
            }
            vals.add((float) r.ms);
            legend.addView(legendRow(Chart.colors()[n % Chart.colors().length], r.name, Reg.dur(r.ms) + " · " + r.pct + "%"));
            n++;
        }
        pie.data(vals);
        if (vals.isEmpty()) {
            legend.addView(T.text(this, "还没有记录。打开任意快程序用一会儿，这里就开始统计。", 10.5f, T.FAINT, false));
        }
        col.addView(legend);
        col.addView(T.space(this, 12));

        Card barBox = new Card(this, 22, 12);
        barBox.noPress();
        LinearLayout bv = new LinearLayout(this);
        bv.setOrientation(LinearLayout.VERTICAL);
        bv.addView(T.text(this, "最近 7 天", 13.5f, T.TEXT, true));
        Chart.Bars bars = new Chart.Bars(this);
        bv.addView(bars, new LinearLayout.LayoutParams(-1, T.dp(this, 128)));
        barBox.addView(bv);
        col.addView(barBox);
        long[] week = Reg.week();
        float[] ws = new float[7];
        for (int i = 0; i < 7; i++) {
            ws[i] = week[i];
        }
        bars.data(Reg.weekLabels(), ws);

        col.addView(U.section(this, focus == null ? "明细" : "明细 · 当前程序置顶"));
        if (rows.isEmpty()) {
            Card c = new Card(this, 20, 14);
            c.noPress();
            c.addView(T.text(this, "还没有安装任何快程序。", 11.5f, T.DIM, false));
            col.addView(c);
            return;
        }
        if (focus != null) {
            List<Reg.Row> sorted = new ArrayList<>();
            for (Reg.Row r : rows) {
                if (r.id.equals(focus)) {
                    sorted.add(r);
                }
            }
            for (Reg.Row r : rows) {
                if (!r.id.equals(focus)) {
                    sorted.add(r);
                }
            }
            rows = sorted;
        }
        for (Reg.Row r : rows) {
            col.addView(detailRow(r));
            col.addView(T.space(this, 8));
        }
        Card foot = new Card(this, 20, 12);
        foot.noPress();
        LinearLayout f = new LinearLayout(this);
        f.setOrientation(LinearLayout.VERTICAL);
        f.addView(T.text(this, "统计口径：从进入前台到离开的时间段，单段超过 6 小时不计（防止挂在后台误统计）；只存本机。", 10, T.FAINT, false));
        f.addView(T.space(this, 8));
        f.addView(U.button(this, "清零本机统计", false, T.WARN, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Reg.resetUsage();
                build();
                toast("已清零");
            }
        }));
        foot.addView(f);
        col.addView(foot);
    }

    private View legendRow(int color, String name, String val) {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(0, T.dp(this, 4), 0, 0);
        View dot = new View(this);
        android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
        g.setShape(android.graphics.drawable.GradientDrawable.OVAL);
        g.setColor(color);
        dot.setBackground(g);
        r.addView(dot, new LinearLayout.LayoutParams(T.dp(this, 8), T.dp(this, 8)));
        TextView n = T.text(this, name, 11.5f, T.TEXT, false);
        n.setPadding(T.dp(this, 8), 0, 0, 0);
        r.addView(n, new LinearLayout.LayoutParams(0, -2, 1f));
        r.addView(T.text(this, val, 10.5f, T.DIM, false));
        return r;
    }

    private View detailRow(Reg.Row r) {
        Card c = new Card(this, 20, 12);
        c.setClickable(true);
        LinearLayout v = new LinearLayout(this);
        v.setOrientation(LinearLayout.VERTICAL);
        LinearLayout h = new LinearLayout(this);
        h.setGravity(Gravity.CENTER_VERTICAL);
        Spec s = KqApp.app.db.get(r.id);
        String icon = s == null ? null : s.iconPath();
        h.addView(U.appIcon(this, icon, r.name, 34));
        LinearLayout mid = new LinearLayout(this);
        mid.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(0, -2, 1f);
        mlp.leftMargin = T.dp(this, 10);
        mid.addView(T.text(this, r.name, 13, T.TEXT, true));
        String when = "";
        long f = Reg.firstToday(r.id);
        long l = Reg.lastToday(r.id);
        if (f > 0) {
            when = " · " + Reg.clock(f) + (l > f ? "–" + Reg.clock(l) : "");
        }
        mid.addView(T.text(this, "今日 " + Reg.dur(Reg.today(r.id)) + when + " · 累计 " + Reg.dur(r.ms) + " · 占 " + r.pct + "%", 10, T.DIM, false));
        h.addView(mid, mlp);
        boolean live = com.tyxy.kuai.runtime.ProgramService.running(r.id);
        h.addView(U.chip(this, live ? "运行中" : Reg.bgName(Reg.bg(r.id)), live ? T.OK : T.FAINT));
        v.addView(h);
        Chart.Bar bar = new Chart.Bar(this);
        bar.set(r.pct / 100f, Chart.colors()[Math.min(7, r.pct / 13)]);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(-1, T.dp(this, 5));
        blp.topMargin = T.dp(this, 9);
        v.addView(bar, blp);
        c.addView(v);
        final String id = r.id;
        c.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                startActivity(new Intent(UsageActivity.this, DetailActivity.class).putExtra("pkg", id));
            }
        });
        return c;
    }

    private void buildSystem() {
        if (!HostPerms.granted(this, Catalog.byKey("sys.usage"))) {
            Card c = new Card(this, 22, 14);
            c.noPress();
            LinearLayout v = new LinearLayout(this);
            v.setOrientation(LinearLayout.VERTICAL);
            v.addView(T.text(this, "需要「使用情况访问」权限", 14, T.TEXT, true));
            TextView note = T.text(this, "安卓把全机的应用使用数据放在系统里，要在系统设置里把「使用情况访问」授给本框架才能读出来。数据只在本机展示，不会上传。", 10.5f, T.DIM, false);
            note.setLineSpacing(T.dp(this, 3), 1f);
            note.setPadding(0, T.dp(this, 6), 0, T.dp(this, 10));
            v.addView(note);
            v.addView(U.button(this, "去申请", true, T.ACCENT, new View.OnClickListener() {
                @Override
                public void onClick(View x) {
                    com.tyxy.kuai.perm.PermDef d = Catalog.byKey("sys.usage");
                    HostPerms.request(UsageActivity.this, d, new HostPerms.Cb() {
                        @Override
                        public void done(boolean ok, String msg) {
                            toast(msg);
                            build();
                        }
                    });
                }
            }));
            c.addView(v);
            col.addView(c);
            return;
        }
        Card load = new Card(this, 22, 14);
        load.noPress();
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.addView(T.text(this, "读取中…", 13, T.TEXT, true));
        box.addView(T.text(this, "正在向系统查询今天各应用的使用时长。", 10.5f, T.DIM, false));
        load.addView(box);
        col.addView(load);
        Task.io(new Runnable() {
            @Override
            public void run() {
                final List<SysRow> rows = querySystem();
                Task.ui(new Runnable() {
                    @Override
                    public void run() {
                        fillSystem(rows);
                    }
                });
            }
        });
    }

    private List<SysRow> querySystem() {
        List<SysRow> out = new ArrayList<>();
        try {
            UsageStatsManager m = (UsageStatsManager) getSystemService(Context.USAGE_STATS_SERVICE);
            if (m == null) {
                return out;
            }
            Calendar c = Calendar.getInstance();
            c.set(Calendar.HOUR_OF_DAY, 0);
            c.set(Calendar.MINUTE, 0);
            c.set(Calendar.SECOND, 0);
            c.set(Calendar.MILLISECOND, 0);
            long from = c.getTimeInMillis();
            long now = System.currentTimeMillis();
            List<UsageStats> st = m.queryUsageStats(UsageStatsManager.INTERVAL_BEST, from, now);
            PackageManager pm = getPackageManager();
            Map<String, SysRow> map = new HashMap<>();
            if (st != null) {
                for (UsageStats u : st) {
                    if (u == null || u.getTotalTimeInForeground() <= 0) {
                        continue;
                    }
                    SysRow r = map.get(u.getPackageName());
                    if (r == null) {
                        r = new SysRow();
                        r.pkg = u.getPackageName();
                        map.put(r.pkg, r);
                    }
                    r.ms = Math.max(r.ms, u.getTotalTimeInForeground());
                }
            }
            for (SysRow r : map.values()) {
                try {
                    ApplicationInfo ai = pm.getApplicationInfo(r.pkg, 0);
                    r.name = pm.getApplicationLabel(ai).toString();
                    r.icon = pm.getApplicationIcon(ai);
                } catch (Throwable t) {
                    r.name = r.pkg;
                }
                out.add(r);
            }
            Collections.sort(out, new Comparator<SysRow>() {
                @Override
                public int compare(SysRow a, SysRow b) {
                    if (a.ms == b.ms) {
                        return 0;
                    }
                    return a.ms > b.ms ? -1 : 1;
                }
            });
        } catch (Throwable t) {
            Logs.write(Logs.WARN, Logs.S_SYS, null, "使用统计读取失败：" + t.getMessage());
        }
        return out;
    }

    private void fillSystem(List<SysRow> rows) {
        if (isFinishing()) {
            return;
        }
        col.removeAllViews();
        col.addView(tabs());
        col.addView(T.space(this, 12));
        long total = 0;
        for (SysRow r : rows) {
            total += r.ms;
        }
        Card head = new Card(this, 22, 14);
        head.noPress();
        LinearLayout h = new LinearLayout(this);
        h.setOrientation(LinearLayout.VERTICAL);
        h.addView(T.text(this, "今日全机 " + Reg.dur(total), 20, T.TEXT, true));
        h.addView(T.text(this, rows.size() + " 个应用今天有前台使用记录", 10.5f, T.DIM, false));
        head.addView(h);
        col.addView(head);
        col.addView(T.space(this, 10));
        if (rows.isEmpty()) {
            Card c = new Card(this, 20, 14);
            c.noPress();
            c.addView(T.text(this, "系统没有返回今天的使用数据。权限可能刚授予还没生效，重启本应用后再看。", 11, T.DIM, false));
            col.addView(c);
            return;
        }
        Card pieBox = new Card(this, 22, 12);
        pieBox.noPress();
        Chart.Pie pie = new Chart.Pie(this);
        pieBox.addView(pie, new LinearLayout.LayoutParams(-1, T.dp(this, 156)));
        col.addView(pieBox);
        List<Float> vals = new ArrayList<>();
        for (int i = 0; i < rows.size() && i < 8; i++) {
            vals.add((float) rows.get(i).ms);
        }
        pie.data(vals);
        col.addView(T.space(this, 12));
        int i = 0;
        for (SysRow r : rows) {
            if (i >= 60) {
                break;
            }
            Card c = new Card(this, 20, 10);
            c.noPress();
            LinearLayout v = new LinearLayout(this);
            v.setOrientation(LinearLayout.VERTICAL);
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            ImageView iv = new ImageView(this);
            if (r.icon != null) {
                iv.setImageDrawable(r.icon);
            }
            row.addView(iv, new LinearLayout.LayoutParams(T.dp(this, 30), T.dp(this, 30)));
            LinearLayout mid = new LinearLayout(this);
            mid.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(0, -2, 1f);
            mlp.leftMargin = T.dp(this, 10);
            mid.addView(T.text(this, r.name, 12.5f, T.TEXT, true));
            int pct = total <= 0 ? 0 : (int) Math.round(r.ms * 100.0 / total);
            mid.addView(T.text(this, Reg.dur(r.ms) + " · " + pct + "%", 10, T.DIM, false));
            row.addView(mid, mlp);
            v.addView(row);
            Chart.Bar bar = new Chart.Bar(this);
            bar.set(pct / 100f, Chart.colors()[i % Chart.colors().length]);
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(-1, T.dp(this, 4));
            blp.topMargin = T.dp(this, 8);
            v.addView(bar, blp);
            c.addView(v);
            col.addView(c);
            col.addView(T.space(this, 7));
            i++;
        }
    }
}
