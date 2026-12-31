package com.tyxy.kuai;

import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.tyxy.kuai.data.Logs;
import com.tyxy.kuai.data.Mem;
import com.tyxy.kuai.data.Reg;
import com.tyxy.kuai.data.Spec;
import com.tyxy.kuai.runtime.ProgramService;
import com.tyxy.kuai.ui.Card;
import com.tyxy.kuai.ui.KqAct;
import com.tyxy.kuai.ui.T;
import com.tyxy.kuai.ui.U;

import java.util.List;

public class RunningActivity extends KqAct {

    private LinearLayout col;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        LinearLayout bar = top("运行状态", true);
        action(bar, "刷新", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                render();
            }
        });
        page.addView(bar);
        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(T.dp(this, 16), T.dp(this, 4), T.dp(this, 16), navH + T.dp(this, 32));
        sv.addView(col, new ScrollView.LayoutParams(-1, -2));
        page.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));
        host.addView(page, new android.widget.FrameLayout.LayoutParams(-1, -1));
        render();
    }

    @Override
    protected void onResume() {
        super.onResume();
        render();
    }

    private void render() {
        try {
            col.removeAllViews();
            List<ProgramService.State> list = ProgramService.states();
            col.addView(summary(list));
            col.addView(T.space(this, 10));
            col.addView(U.section(this, "在后台运行（" + list.size() + "）"));
            col.addView(body(list));
            col.addView(T.space(this, 10));
            col.addView(note());
        } catch (Throwable t) {
            KqApp.crash(t, "运行状态页");
            toast("列表生成失败，已记录");
        }
    }

    private View summary(List<ProgramService.State> list) {
        Card c = new Card(this, 22, 16);
        c.noPress();
        LinearLayout v = new LinearLayout(this);
        v.setOrientation(LinearLayout.VERTICAL);
        Mem.Info m = Mem.info(this);
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.addView(U.statCard(this, String.valueOf(list.size()), "后台快程序", T.ACCENT), new LinearLayout.LayoutParams(0, -2, 1f));
        row.addView(T.space(this, 8));
        row.addView(U.statCard(this, m.availMb + "", "可用内存 MB", T.ACCENT2), new LinearLayout.LayoutParams(0, -2, 1f));
        row.addView(T.space(this, 8));
        row.addView(U.statCard(this, m.usedPct() + "%", "系统已用", m.usedPct() >= 85 ? T.WARN : T.OK), new LinearLayout.LayoutParams(0, -2, 1f));
        v.addView(row);
        long total = 0;
        for (int i = 0; i < list.size(); i++) {
            total += Math.max(0, System.currentTimeMillis() - list.get(i).since);
        }
        v.addView(T.text(this, list.isEmpty()
                ? "当前没有快程序在后台运行。无界面程序与允许后台的网页程序会出现在这里。"
                : "累计后台运行 " + Reg.dur(total) + "，最早启动于 " + Reg.clock(earliest(list)) + "。", 10.5f, T.DIM, false));
        LinearLayout ops = new LinearLayout(this);
        ops.setPadding(0, T.dp(this, 12), 0, 0);
        ops.addView(U.button(this, "全部停止", !list.isEmpty(), T.DANGER, new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                stopAll();
            }
        }), new LinearLayout.LayoutParams(0, -2, 1f));
        ops.addView(T.space(this, 8));
        ops.addView(U.button(this, "内存与清理", false, T.ACCENT2, new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                open(MemActivity.class);
            }
        }), new LinearLayout.LayoutParams(0, -2, 1f));
        v.addView(ops);
        c.addView(v);
        return c;
    }

    private long earliest(List<ProgramService.State> list) {
        long t = 0;
        for (int i = 0; i < list.size(); i++) {
            long s = list.get(i).since;
            if (s > 0 && (t == 0 || s < t)) {
                t = s;
            }
        }
        return t == 0 ? System.currentTimeMillis() : t;
    }

    private View body(List<ProgramService.State> list) {
        Card c = new Card(this, 18, 6);
        c.noPress();
        LinearLayout v = new LinearLayout(this);
        v.setOrientation(LinearLayout.VERTICAL);
        if (list.isEmpty()) {
            v.addView(T.text(this, "没有正在运行的快程序。可以回到首页打开任意程序，或在详情页把无界面程序设为开机自启。", 10.5f, T.FAINT, false));
            c.addView(v);
            return c;
        }
        for (int i = 0; i < list.size(); i++) {
            final ProgramService.State st = list.get(i);
            if (i > 0) {
                v.addView(T.hline(this, 0));
            }
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, T.dp(this, 10), 0, T.dp(this, 10));
            Spec sp = KqApp.app.db.get(st.id);
            String icon = sp == null ? "" : sp.iconPath();
            row.addView(U.appIcon(this, icon, st.name, 36), new LinearLayout.LayoutParams(T.dp(this, 36), T.dp(this, 36)));
            LinearLayout mid = new LinearLayout(this);
            mid.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(0, -2, 1f);
            mlp.leftMargin = T.dp(this, 10);
            mid.addView(T.one(T.text(this, st.name, 13.5f, T.TEXT, true)));
            long d = st.since <= 0 ? 0 : System.currentTimeMillis() - st.since;
            mid.addView(T.one(T.text(this, (st.type.equals("native") ? "原生程序" : "网页程序") + " · 已运行 " + Reg.dur(d), 10, T.DIM, false)));
            mid.addView(T.one(T.text(this, "后台策略 " + Reg.bgName(st.bg) + " · 启动于 " + Reg.clock(st.since), 10, T.FAINT, false)));
            row.addView(mid, mlp);
            TextView log = T.text(this, "日志", 11, T.ACCENT2, true);
            log.setPadding(T.dp(this, 8), T.dp(this, 6), T.dp(this, 8), T.dp(this, 6));
            log.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View x) {
                    Intent i = new Intent(RunningActivity.this, LogActivity.class);
                    i.putExtra("pkg", st.id);
                    try {
                        startActivity(i);
                    } catch (Throwable t) {
                        toast("无法打开日志：" + t.getMessage());
                    }
                }
            });
            row.addView(log);
            row.addView(U.button(this, "停止", false, T.DANGER, new View.OnClickListener() {
                @Override
                public void onClick(View x) {
                    ProgramService.stop(RunningActivity.this, st.id);
                    Logs.write(Logs.INFO, Logs.S_SYS, st.id, "在运行状态页手动停止");
                    toast("已通知停止");
                    com.tyxy.kuai.core.Task.ui(new Runnable() {
                        @Override
                        public void run() {
                            render();
                        }
                    }, 400);
                }
            }), new LinearLayout.LayoutParams(T.dp(this, 74), T.dp(this, 36)));
            v.addView(row);
        }
        c.addView(v);
        return c;
    }

    private View note() {
        Card c = new Card(this, 18, 12);
        c.noPress();
        LinearLayout v = new LinearLayout(this);
        v.setOrientation(LinearLayout.VERTICAL);
        v.addView(T.text(this, "这里只统计框架内的快程序：无界面程序、以及选择「始终允许」后台的网页程序。系统应用与其他软件不在范围内。", 10.5f, T.DIM, false));
        v.addView(T.text(this, "程序被系统回收后不会自动无限重启，只会在下次开机或打开框架时按自启授权恢复；连续崩溃超过 2 次的页面会停止自动恢复。", 10, T.FAINT, false));
        c.addView(v);
        return c;
    }

    private void stopAll() {
        int n = ProgramService.count();
        if (n == 0) {
            toast("没有运行中的程序");
            return;
        }
        new android.app.AlertDialog.Builder(this)
                .setTitle("停止全部后台快程序？")
                .setMessage("将结束 " + n + " 个正在后台运行的快程序，未保存的临时状态会丢失；下次打开或开机自启时会重新启动。")
                .setPositiveButton("全部停止", new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface d, int w) {
                        ProgramService.stopAll(RunningActivity.this);
                        toast("已通知停止全部");
                        com.tyxy.kuai.core.Task.ui(new Runnable() {
                            @Override
                            public void run() {
                                render();
                            }
                        }, 500);
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }
}
