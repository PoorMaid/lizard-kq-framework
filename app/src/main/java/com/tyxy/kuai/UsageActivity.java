package com.tyxy.kuai;

import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.tyxy.kuai.data.Reg;
import com.tyxy.kuai.data.Spec;
import com.tyxy.kuai.ui.Card;
import com.tyxy.kuai.ui.Chart;
import com.tyxy.kuai.ui.KqAct;
import com.tyxy.kuai.ui.T;
import com.tyxy.kuai.ui.U;

import java.util.ArrayList;
import java.util.List;

public class UsageActivity extends KqAct {

    private LinearLayout col;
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
        buildPrograms();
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
        h.addView(T.text(this, "累计 " + Reg.dur(Reg.all()) + " · " + all.size() + " 个快程序 · 只统计框架内快程序真正在前台的时间", 10.5f, T.DIM, false));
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
        col.addView(T.space(this, 12));

        Card hourBox = new Card(this, 22, 12);
        hourBox.noPress();
        LinearLayout hv = new LinearLayout(this);
        hv.setOrientation(LinearLayout.VERTICAL);
        hv.addView(T.text(this, "今日时段分布", 13.5f, T.TEXT, true));
        String hourSub = "每根柱子一小时，越高表示这一小时里快程序在前台的时间越长";
        long[] hours = Reg.hoursToday();
        if (focus != null) {
            hours = Reg.hours(focus, Reg.day(System.currentTimeMillis()));
            Spec fs = KqApp.app.db.get(focus);
            hourSub = "只看「" + (fs == null || fs.name == null ? focus : fs.name) + "」今天每小时的占用";
        }
        hv.addView(T.text(this, hourSub, 10.5f, T.DIM, false));
        Chart.Slots slots = new Chart.Slots(this);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-1, T.dp(this, 96));
        slp.topMargin = T.dp(this, 8);
        hv.addView(slots, slp);
        slots.data(hours);
        int peakHour = -1;
        long peakMs = 0;
        long hourSum = 0;
        for (int i = 0; i < 24; i++) {
            hourSum += hours[i];
            if (hours[i] > peakMs) {
                peakMs = hours[i];
                peakHour = i;
            }
        }
        String hourFoot;
        if (peakHour < 0 || peakMs <= 0) {
            hourFoot = "今天还没有记录。";
        } else {
            hourFoot = "最集中：" + Reg.hourHint(peakHour) + " · " + Reg.dur(peakMs) + "　今日合计 " + Reg.dur(hourSum);
        }
        TextView hf = T.text(this, hourFoot, 10.5f, peakMs > 0 ? T.ACCENT : T.FAINT, false);
        hf.setPadding(0, T.dp(this, 6), 0, 0);
        hv.addView(hf);
        hourBox.addView(hv);
        col.addView(hourBox);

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
        f.addView(T.text(this, "统计口径：只记录框架内快程序从进入前台到离开的时间段，单段超过 6 小时不计（防止挂在后台误统计）；数据只存本机，系统应用与本框架自身不在统计范围。", 10, T.FAINT, false));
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
        mid.addView(T.one(T.text(this, r.name, 13, T.TEXT, true)));
        String when = "";
        long f = Reg.firstToday(r.id);
        long l = Reg.lastToday(r.id);
        if (f > 0) {
            when = " · " + Reg.clock(f) + (l > f ? "–" + Reg.clock(l) : "");
        }
        mid.addView(T.one(T.text(this, "今日 " + Reg.dur(Reg.today(r.id)) + when + " · 累计 " + Reg.dur(r.ms) + " · 占 " + r.pct + "%", 10, T.DIM, false)));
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
}
