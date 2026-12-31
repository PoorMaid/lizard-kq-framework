package com.tyxy.kuai;

import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.tyxy.kuai.core.Task;
import com.tyxy.kuai.data.Mem;
import com.tyxy.kuai.data.Reg;
import com.tyxy.kuai.data.Spec;
import com.tyxy.kuai.ui.Card;
import com.tyxy.kuai.ui.Chart;
import com.tyxy.kuai.ui.KqAct;
import com.tyxy.kuai.ui.T;
import com.tyxy.kuai.ui.U;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class MemActivity extends KqAct {

    private LinearLayout col;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.addView(top("内存与清理", true));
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
        Mem.Info info = Mem.info(this);
        Card head = new Card(this, 22, 14);
        head.noPress();
        LinearLayout v = new LinearLayout(this);
        v.setOrientation(LinearLayout.VERTICAL);
        v.addView(T.text(this, "系统内存", 13.5f, T.TEXT, true));
        v.addView(T.text(this, "已用 " + info.usedMb + " MB · 可用 " + info.availMb + " MB · 共 " + info.totalMb + " MB", 11, T.DIM, false));
        Chart.Bar bar = new Chart.Bar(this);
        bar.set(info.usedPct() / 100f, info.usedPct() > 85 ? T.DANGER : info.usedPct() > 70 ? T.WARN : T.OK);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(-1, T.dp(this, 8));
        blp.topMargin = T.dp(this, 10);
        v.addView(bar, blp);
        v.addView(T.text(this, info.lowRam ? "本机被系统标记为低内存机型，建议控制同时运行的后台程序数量" : "本框架自身占用：Java 堆 " + info.javaMb + " MB · 原生 " + info.nativeMb + " MB", 10, T.FAINT, false));
        head.addView(v);
        col.addView(head);
        col.addView(T.space(this, 12));

        List<String> running2 = com.tyxy.kuai.runtime.ProgramService.ids();
        if (!running2.isEmpty()) {
            Card lc = new Card(this, 20, 12);
            lc.noPress();
            LinearLayout lv = new LinearLayout(this);
            lv.setOrientation(LinearLayout.VERTICAL);
            lv.addView(T.text(this, "正在后台运行 · " + running2.size() + " 个", 12.5f, T.OK, true));
            for (final String id : running2) {
                com.tyxy.kuai.data.Spec s2 = KqApp.app.db.get(id);
                LinearLayout r = new LinearLayout(this);
                r.setGravity(android.view.Gravity.CENTER_VERTICAL);
                r.setPadding(0, T.dp(this, 8), 0, 0);
                r.addView(T.text(this, s2 == null ? id : s2.name, 12, T.TEXT, false), new LinearLayout.LayoutParams(0, -2, 1f));
                r.addView(U.button(this, "停止", false, T.WARN, new View.OnClickListener() {
                    @Override
                    public void onClick(View x) {
                        com.tyxy.kuai.runtime.ProgramService.stop(MemActivity.this, id);
                        build();
                        toast("已请求停止");
                    }
                }));
                lv.addView(r);
            }
            lc.addView(lv);
            col.addView(lc);
            col.addView(T.space(this, 12));
        }

        Card cacheCard = new Card(this, 22, 14);
        cacheCard.noPress();
        LinearLayout cv = new LinearLayout(this);
        cv.setOrientation(LinearLayout.VERTICAL);
        cv.addView(T.text(this, "可清理的缓存", 13.5f, T.TEXT, true));
        final TextView diskLine = T.text(this, "缓存统计中…", 11, T.DIM, false);
        cv.addView(diskLine);
        Task.io(new Runnable() {
            @Override
            public void run() {
                final long[] d = Mem.disk(MemActivity.this);
                Task.ui(new Runnable() {
                    @Override
                    public void run() {
                        diskLine.setText("框架缓存 " + Mem.size(d[0]) + " · 私有数据 " + Mem.size(d[1]) + " · 各程序缓存 " + Mem.size(d[2]) + " · 合计 " + Mem.size(d[0] + d[2]));
                    }
                });
            }
        });
        cv.addView(T.space(this, 10));
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.addView(U.button(this, "一键清理", true, T.ACCENT, new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                clean();
            }
        }), new LinearLayout.LayoutParams(0, -2, 1f));
        r.addView(T.space(this, 8));
        r.addView(U.button(this, "整理后台程序", false, T.ACCENT2, new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                tidy();
            }
        }), new LinearLayout.LayoutParams(0, -2, 1f));
        cv.addView(r);
        cacheCard.addView(cv);
        col.addView(cacheCard);
        col.addView(T.space(this, 12));

        col.addView(U.section(this, "各程序占用"));
        List<Spec> list = new ArrayList<>(KqApp.app.installer.list());
        Collections.sort(list, new Comparator<Spec>() {
            @Override
            public int compare(Spec a, Spec b) {
                long x = KqApp.app.installer.dataSize(a.id) + KqApp.app.installer.cacheSize(a.id);
                long y = KqApp.app.installer.dataSize(b.id) + KqApp.app.installer.cacheSize(b.id);
                if (x == y) {
                    return 0;
                }
                return x > y ? -1 : 1;
            }
        });
        if (list.isEmpty()) {
            Card c = new Card(this, 20, 14);
            c.noPress();
            c.addView(T.text(this, "还没有安装快程序。", 11.5f, T.DIM, false));
            col.addView(c);
            return;
        }
        for (final Spec s : list) {
            Card c = new Card(this, 20, 12);
            c.noPress();
            LinearLayout v2 = new LinearLayout(this);
            v2.setOrientation(LinearLayout.VERTICAL);
            LinearLayout row = new LinearLayout(this);
            row.setGravity(android.view.Gravity.CENTER_VERTICAL);
            row.addView(U.appIcon(this, s.iconPath(), s.name, 32));
            LinearLayout mid = new LinearLayout(this);
            mid.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(0, -2, 1f);
            mlp.leftMargin = T.dp(this, 10);
            mid.addView(T.one(T.text(this, s.name, 12.5f, T.TEXT, true)));
            final TextView sub = T.text(this, "统计中…", 10, T.DIM, false);
            mid.addView(sub);
            row.addView(mid, mlp);
            boolean live = com.tyxy.kuai.runtime.ProgramService.running(s.id);
            row.addView(U.chip(this, live ? "运行中" : Reg.bgName(Reg.bg(s.id)), live ? T.OK : T.FAINT));
            TextView cl = U.button(this, "清缓存", false, T.DIM, new View.OnClickListener() {
                @Override
                public void onClick(View x) {
                    KqApp.app.installer.clearCache(s.id);
                    build();
                    toast("「" + s.name + "」缓存已清");
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            lp.leftMargin = T.dp(this, 6);
            row.addView(cl, lp);
            v2.addView(row);
            c.addView(v2);
            col.addView(c);
            col.addView(T.space(this, 7));
            Task.io(new Runnable() {
                @Override
                public void run() {
                    final long d = KqApp.app.installer.dataSize(s.id);
                    final long cc = KqApp.app.installer.cacheSize(s.id);
                    Task.ui(new Runnable() {
                        @Override
                        public void run() {
                            sub.setText("私有数据 " + Mem.size(d) + " · 缓存 " + Mem.size(cc));
                        }
                    });
                }
            });
        }
        Card note = new Card(this, 20, 12);
        note.noPress();
        TextView t = T.text(this, "能如实清掉的只有本框架和各快程序的临时缓存；其它应用的内存属于系统，安卓不允许第三方精确统计或强制回收，本页只做「尽力整理」：结束后台的无界面程序、结束本应用的后台进程，再请求系统回收一次。", 10, T.FAINT, false);
        t.setLineSpacing(T.dp(this, 3), 1f);
        note.addView(t);
        col.addView(note);
    }

    private void clean() {
        toast("清理中…");
        Task.io(new Runnable() {
            @Override
            public void run() {
                final Mem.Result r = Mem.clean(MemActivity.this, true);
                Task.ui(new Runnable() {
                    @Override
                    public void run() {
                        build();
                        showResult(r.text());
                    }
                });
            }
        });
    }

    private void showResult(String text) {
        if (col == null || text == null || text.length() == 0) {
            return;
        }
        Card c = new Card(this, 20, 12);
        c.noPress();
        TextView t = T.text(this, text, 11, T.OK, true);
        t.setLineSpacing(T.dp(this, 3), 1f);
        c.addView(t);
        col.addView(c, 0);
        col.addView(T.space(this, 10), 1);
    }

    private void tidy() {
        int n = 0;
        List<String> ids = com.tyxy.kuai.runtime.ProgramService.ids();
        for (String id : ids) {
            com.tyxy.kuai.runtime.ProgramService.stop(this, id);
            n++;
        }
        toast(n == 0 ? "没有在后台跑的无界面程序" : "已请求停止 " + n + " 个无界面程序");
        build();
    }
}
