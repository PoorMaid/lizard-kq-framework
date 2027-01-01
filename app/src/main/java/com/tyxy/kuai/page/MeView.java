package com.tyxy.kuai.page;

import android.content.Intent;
import android.net.VpnService;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.tyxy.kuai.KqApp;
import com.tyxy.kuai.core.Prefs;
import com.tyxy.kuai.core.Task;
import com.tyxy.kuai.PrivActivity;
import com.tyxy.kuai.SpecActivity;
import com.tyxy.kuai.perm.Catalog;
import com.tyxy.kuai.priv.Priv;
import com.tyxy.kuai.service.TunnelService;
import com.tyxy.kuai.ui.Card;
import com.tyxy.kuai.ui.KqAct;
import com.tyxy.kuai.ui.T;
import com.tyxy.kuai.ui.U;

import java.util.List;

public class MeView extends P {

    public static final int REQ_VPN = 4201;

    public MeView(KqAct a) {
        super(a);
        refresh();
    }

    @Override
    protected void render() {
        col.removeAllViews();
        col.addView(privCard());
        col.addView(T.space(act, 12));
        col.addView(vpnCard());
        col.addView(T.space(act, 12));
        col.addView(lookCard());
        if (KqApp.lastCrash().length() > 0) {
            col.addView(T.space(act, 12));
            col.addView(crashCard());
        }
        col.addView(U.section(act, "系统工具"));
        col.addView(sysCard());
        col.addView(U.section(act, "运行日志"));
        col.addView(logCard());
        col.addView(U.section(act, "关于"));
        col.addView(aboutCard());
        col.addView(T.space(act, 14));
        TextView v = T.text(act, "蜥蜴快程序框架 · 自研框架 " + KqApp.VERSION, 11, T.FAINT, false);
        v.setGravity(Gravity.CENTER);
        col.addView(v, new LinearLayout.LayoutParams(-1, -2));
    }

    private View sysCard() {
        Card c = new Card(act, 22, 16);
        LinearLayout h = new LinearLayout(act);
        h.setGravity(Gravity.CENTER_VERTICAL);
        h.addView(U.tile(act, com.tyxy.kuai.ui.Glyph.BOX, T.ACCENT2, 38));
        LinearLayout mid = new LinearLayout(act);
        mid.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(0, -2, 1f);
        mlp.leftMargin = T.dp(act, 12);
        mid.addView(T.text(act, "组件管理", 14, T.TEXT, true));
        TextView s = T.text(act, "看每个应用的界面、服务、广播与提供者，关掉不需要的入口；也能查权限与签名、导出安装包。", 10.5f, T.DIM, false);
        s.setMaxLines(2);
        mid.addView(s);
        h.addView(mid, mlp);
        h.addView(T.text(act, "›", 18, T.FAINT, false));
        c.addView(h);
        c.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                act.startActivity(new Intent(act, com.tyxy.kuai.SysActivity.class));
            }
        });
        return c;
    }

    private View privCard() {
        Card c = new Card(act, 24, 16);
        c.noPress();
        c.setClickable(true);
        c.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                jump(new Intent(act, PrivActivity.class));
            }
        });
        LinearLayout v = new LinearLayout(act);
        v.setOrientation(LinearLayout.VERTICAL);
        TextView t = T.text(act, "特权通道", 15, T.TEXT, true);
        v.addView(t);
        v.addView(kv("Root", Priv.rootReady() ? "可用 · uid 0" : (Priv.findSu().equals("未找到") ? "未安装 su" : "已检测，未授权"), Priv.rootReady() ? T.OK : T.WARN));
        v.addView(kv("Shizuku", Priv.szText(), Priv.szGranted() ? T.OK : T.WARN));
        v.addView(kv("Dhizuku", Priv.dzText(), Priv.dzGranted() ? T.OK : T.WARN));
        LinearLayout br = new LinearLayout(act);
        br.setOrientation(LinearLayout.HORIZONTAL);
        br.setPadding(0, T.dp(act, 10), 0, 0);
        final boolean dz = Priv.dzGranted();
        br.addView(U.button(act, dz ? "Dhizuku 已授权" : (Priv.dzInstalled() ? "申请 Dhizuku" : "获取 Dhizuku"), !dz, T.WARN, new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                if (dz) {
                    act.toast("Dhizuku 通道已可用");
                    return;
                }
                if (!Priv.dzInstalled()) {
                    jump(new Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://github.com/iamr0s/Dhizuku/releases")));
                    return;
                }
                act.toast("正在向 Dhizuku 申请…");
                Priv.requestDhizuku(act, new Priv.Cb() {
                    @Override
                    public void done(boolean ok, String msg) {
                        act.toast(msg);
                        refresh();
                    }
                });
            }
        }), new LinearLayout.LayoutParams(0, -2, 1f));
        br.addView(T.space(act, 10));
        br.addView(U.button(act, "打开特权通道", false, T.ACCENT2, new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                jump(new Intent(act, PrivActivity.class));
            }
        }), new LinearLayout.LayoutParams(0, -2, 1f));
        v.addView(br);
        TextView note = T.text(act, "特权只影响「以 shell/root 身份执行命令」和能力更强的系统操作，普通权限仍然逐项授权。", 10.5f, T.DIM, false);
        note.setPadding(0, T.dp(act, 8), 0, 0);
        v.addView(note);
        c.addView(v);
        return c;
    }

    private View kv(String k, String v, int color) {
        LinearLayout h = new LinearLayout(act);
        h.setGravity(Gravity.CENTER_VERTICAL);
        h.setPadding(0, T.dp(act, 8), 0, 0);
        h.addView(T.text(act, k, 12.5f, T.DIM, false), new LinearLayout.LayoutParams(0, -2, 1f));
        h.addView(T.text(act, v, 12, color, true));
        return h;
    }

    private View vpnCard() {
        Card c = new Card(act, 22, 14);
        boolean ok = TunnelService.prepared(act);
        LinearLayout h = new LinearLayout(act);
        h.setGravity(Gravity.CENTER_VERTICAL);
        h.addView(U.tile(act, com.tyxy.kuai.ui.Glyph.SHIELD, ok ? T.OK : T.WARN, 34));
        LinearLayout v = new LinearLayout(act);
        v.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams vlp = new LinearLayout.LayoutParams(0, -2, 1f);
        vlp.leftMargin = T.dp(act, 10);
        v.addView(T.text(act, "VPN 隧道授权", 13.5f, T.TEXT, true));
        TextView s = T.text(act, ok ? "已允许框架创建 VPN，快程序可在授权后建立隧道" : "未授权，需要系统弹窗确认一次", 10.5f, T.DIM, false);
        s.setPadding(0, T.dp(act, 2), 0, 0);
        v.addView(s);
        h.addView(v, vlp);
        h.addView(T.text(act, ok ? "已授权" : "去授权", 12, ok ? T.OK : T.ACCENT, true));
        h.setClickable(true);
        h.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                if (TunnelService.prepared(act)) {
                    act.toast("已授权");
                    return;
                }
                Intent i = VpnService.prepare(act);
                if (i != null) {
                    act.startActivityForResult(i, REQ_VPN);
                }
            }
        });
        c.addView(h);
        return c;
    }

    private View lookCard() {
        Card c = new Card(act, 22, 14);
        c.noPress();
        LinearLayout v = new LinearLayout(act);
        v.setOrientation(LinearLayout.VERTICAL);
        v.addView(T.text(act, "外观与性能", 13.5f, T.TEXT, true));
        TextView d = T.text(act, "低端机或掉帧时先关动画和极光，界面操作会明显更跟手。", 10.5f, T.DIM, false);
        d.setPadding(0, T.dp(act, 4), 0, T.dp(act, 10));
        v.addView(d);
        LinearLayout r1 = new LinearLayout(act);
        r1.setOrientation(LinearLayout.HORIZONTAL);
        r1.addView(U.button(act, Prefs.anim() ? "动画：开" : "动画：关", !Prefs.anim(), T.ACCENT, new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                Prefs.anim(!Prefs.anim());
                refresh();
            }
        }), new LinearLayout.LayoutParams(0, -2, 1f));
        r1.addView(T.space(act, 10));
        r1.addView(U.button(act, Prefs.aurora() ? "极光：开" : "极光：关", !Prefs.aurora(), T.ACCENT2, new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                Prefs.aurora(!Prefs.aurora());
                act.applyLook();
                refresh();
            }
        }), new LinearLayout.LayoutParams(0, -2, 1f));
        v.addView(r1);
        LinearLayout r2 = new LinearLayout(act);
        r2.setOrientation(LinearLayout.HORIZONTAL);
        String[] names = {"玻璃：淡", "玻璃：标准", "玻璃：浓"};
        for (int i = 0; i < 3; i++) {
            final int k = i;
            if (i > 0) {
                r2.addView(T.space(act, 8));
            }
            r2.addView(U.button(act, names[i], Prefs.glass() == i, T.ACCENT, new View.OnClickListener() {
                @Override
                public void onClick(View x) {
                    Prefs.glass(k);
                    refresh();
                }
            }), new LinearLayout.LayoutParams(0, -2, 1f));
        }
        v.addView(T.space(act, 10));
        v.addView(r2);
        LinearLayout r3 = new LinearLayout(act);
        r3.setPadding(0, T.dp(act, 10), 0, 0);
        r3.addView(U.button(act, com.tyxy.kuai.core.Set.debug() ? "调试面板：开" : "调试面板：关",
                com.tyxy.kuai.core.Set.debug(), T.ACCENT, new View.OnClickListener() {
                    @Override
                    public void onClick(View x) {
                        com.tyxy.kuai.core.Set.debug(!com.tyxy.kuai.core.Set.debug());
                        act.toast(com.tyxy.kuai.core.Set.debug() ? "已开：网页程序右下角会出现「调」按钮" : "已关：所有程序都不显示调试按钮");
                        refresh();
                    }
                }), new LinearLayout.LayoutParams(0, -2, 1f));
        v.addView(r3);
        v.addView(T.text(act, "调试面板：网页型程序右下角的「调」按钮，展开看这个程序的实时日志、当前地址，还能直接敲 JS 执行。也可以在程序详情里只给某一个开。", 10, T.FAINT, false));
        v.addView(T.space(act, 10));
        v.addView(T.text(act, "日志入库级别 · 当前 " + com.tyxy.kuai.core.Set.logLevelName(), 11.5f, T.TEXT, true));
        v.addView(T.text(act, com.tyxy.kuai.core.Set.logLevelHint(), 10, T.DIM, false));
        LinearLayout r4 = new LinearLayout(act);
        r4.setPadding(0, T.dp(act, 8), 0, 0);
        String[] lv = {"调试", "信息", "警告", "错误"};
        for (int i = 0; i < 4; i++) {
            final int k = i;
            if (i > 0) {
                r4.addView(T.space(act, 6));
            }
            r4.addView(U.button(act, lv[i], com.tyxy.kuai.core.Set.logLevel() == i, T.ACCENT2, new View.OnClickListener() {
                @Override
                public void onClick(View x) {
                    com.tyxy.kuai.core.Set.logLevel(k);
                    refresh();
                }
            }), new LinearLayout.LayoutParams(0, -2, 1f));
        }
        v.addView(r4);
        c.addView(v);
        return c;
    }

    private void checkUpdate() {
        act.toast("正在检查更新…");
        Task.io(new Runnable() {
            @Override
            public void run() {
                String latest = "";
                String msg;
                try {
                    java.net.HttpURLConnection h = (java.net.HttpURLConnection) new java.net.URL("https://api.github.com/repos/PoorMaid/lizard-kq-framework/releases/latest").openConnection();
                    h.setConnectTimeout(9000);
                    h.setReadTimeout(9000);
                    h.setRequestProperty("Accept", "application/vnd.github+json");
                    int code = h.getResponseCode();
                    if (code == 200) {
                        java.io.BufferedReader br = new java.io.BufferedReader(new java.io.InputStreamReader(h.getInputStream(), "UTF-8"));
                        StringBuilder sb = new StringBuilder();
                        String line;
                        while ((line = br.readLine()) != null) {
                            sb.append(line);
                        }
                        br.close();
                        String js = sb.toString();
                        int i = js.indexOf("\"tag_name\"");
                        if (i >= 0) {
                            int a = js.indexOf('"', i + 10);
                            int b = js.indexOf('"', a + 1);
                            if (a > 0 && b > a) {
                                latest = js.substring(a + 1, b).replace("v", "").trim();
                            }
                        }
                        msg = latest.length() == 0 ? "没读到版本号" : (latest.equals(KqApp.VERSION) ? "已是最新 " + latest : "有新版本 " + latest + "（当前 " + KqApp.VERSION + "）");
                    } else {
                        msg = "检查失败 HTTP " + code;
                    }
                    h.disconnect();
                } catch (Throwable t) {
                    msg = "检查失败：" + t.getMessage();
                }
                final String fm = msg;
                final boolean has = latest.length() > 0 && !latest.equals(KqApp.VERSION);
                Task.ui(new Runnable() {
                    @Override
                    public void run() {
                        act.toast(fm);
                        if (has) {
                            new android.app.AlertDialog.Builder(act)
                                    .setTitle("发现新版本")
                                    .setMessage(fm + "\n\n要打开 Release 页面下载吗？")
                                    .setPositiveButton("打开", new android.content.DialogInterface.OnClickListener() {
                                        @Override
                                        public void onClick(android.content.DialogInterface d2, int w) {
                                            jump(new Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://github.com/PoorMaid/lizard-kq-framework/releases/latest")));
                                        }
                                    })
                                    .setNegativeButton("取消", null)
                                    .show();
                        }
                    }
                });
            }
        });
    }

    private View crashCard() {
        Card c = new Card(act, 22, 14);
        c.noPress();
        LinearLayout v = new LinearLayout(act);
        v.setOrientation(LinearLayout.VERTICAL);
        v.addView(T.text(act, "上次崩溃记录", 13.5f, T.DANGER, true));
        TextView t = U.mono(act, KqApp.lastCrash(), 10.2f, T.DIM);
        t.setPadding(0, T.dp(act, 8), 0, T.dp(act, 8));
        v.addView(t);
        LinearLayout h = new LinearLayout(act);
        h.addView(U.button(act, "复制", false, T.ACCENT, new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                android.content.ClipboardManager cm = (android.content.ClipboardManager) act.getSystemService(act.CLIPBOARD_SERVICE);
                if (cm != null) {
                    cm.setPrimaryClip(android.content.ClipData.newPlainText("kq", KqApp.lastCrash()));
                    act.toast("已复制");
                }
            }
        }), new LinearLayout.LayoutParams(0, -2, 1f));
        h.addView(T.space(act, 10));
        h.addView(U.button(act, "清除", false, T.DIM, new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                KqApp.clearCrash();
                refresh();
            }
        }), new LinearLayout.LayoutParams(0, -2, 1f));
        v.addView(h);
        c.addView(v);
        return c;
    }

    private View logCard() {
        Card c = new Card(act, 22, 12);
        c.noPress();
        LinearLayout v = new LinearLayout(act);
        v.setOrientation(LinearLayout.VERTICAL);
        List<String> logs = KqApp.app.db.logs(null, 8);
        if (logs.isEmpty()) {
            v.addView(T.text(act, "暂无记录。快程序调用权限时会写在这里。", 11.5f, T.DIM, false));
        } else {
            for (String l : logs) {
                v.addView(logLine(l));
            }
        }
        v.addView(T.space(act, 8));
        v.addView(U.button(act, "清空日志", false, T.DANGER, new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                try {
                    KqApp.app.db.getWritableDatabase().execSQL("DELETE FROM log");
                    act.toast("已清空");
                    refresh();
                } catch (Throwable t) {
                    act.toast("失败：" + t.getMessage());
                }
            }
        }));
        c.addView(v);
        return c;
    }

    private View logLine(String l) {
        String[] p = l.split("\\|", -1);
        LinearLayout h = new LinearLayout(act);
        h.setOrientation(LinearLayout.VERTICAL);
        h.setPadding(0, T.dp(act, 5), 0, T.dp(act, 5));
        String time = p.length > 0 ? p[0] : "";
        String pkg = p.length > 1 ? p[1] : "";
        String act2 = p.length > 3 ? p[3] : "";
        String detail = p.length > 4 ? p[4] : "";
        TextView t = T.text(act, act2 + "  " + shortPkg(pkg), 11.5f, T.TEXT, false);
        h.addView(t);
        TextView d = T.text(act, time(time) + "  " + detail, 10, T.FAINT, false);
        d.setSingleLine(true);
        d.setEllipsize(android.text.TextUtils.TruncateAt.END);
        h.addView(d);
        return h;
    }

    private String shortPkg(String p) {
        if (p == null) {
            return "";
        }
        com.tyxy.kuai.data.Spec s = KqApp.app.db.get(p);
        return s != null ? s.name : p;
    }

    private String time(String ts) {
        try {
            long t = Long.parseLong(ts);
            java.text.SimpleDateFormat f = new java.text.SimpleDateFormat("MM-dd HH:mm", java.util.Locale.CHINA);
            return f.format(new java.util.Date(t));
        } catch (Throwable e) {
            return "";
        }
    }

    private View aboutCard() {
        Card c = new Card(act, 22, 6);
        c.noPress();
        LinearLayout v = new LinearLayout(act);
        v.setOrientation(LinearLayout.VERTICAL);
        v.addView(row("使用情况", "今日 " + com.tyxy.kuai.data.Reg.dur(com.tyxy.kuai.data.Reg.todayAll()) + " · 占比饼图、近 7 天条形图与今日时段分布，只统计框架内快程序", new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                jump(new android.content.Intent(act, com.tyxy.kuai.UsageActivity.class));
            }
        }));
        v.addView(T.hline(act, 0));
        int run = com.tyxy.kuai.runtime.ProgramService.count();
        v.addView(row("运行状态", (run > 0 ? run + " 个在后台运行" : "当前没有后台程序") + " · 运行时长、单独停止与日志入口", new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                jump(new android.content.Intent(act, com.tyxy.kuai.RunningActivity.class));
            }
        }));
        v.addView(T.hline(act, 0));
        int srcN = com.tyxy.kuai.data.Source.all(act).size();
        int selfN = com.tyxy.kuai.data.Reg.sources().size();
        v.addView(row("应用源", srcN + " 个来源 · 内置 " + (srcN - selfN) + " · 自建 " + selfN, new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                jump(new android.content.Intent(act, com.tyxy.kuai.SourceActivity.class));
            }
        }));
        v.addView(T.hline(act, 0));
        v.addView(row("解锁有效期", "进入密码与账号验证通过后 " + com.tyxy.kuai.data.Auth.window() + " 分钟内不再重复输入", new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                pickAuthWindow();
            }
        }));
        v.addView(T.hline(act, 0));
        int hid = 0;
        for (com.tyxy.kuai.data.Spec s : KqApp.app.installer.list()) {
            if (com.tyxy.kuai.data.Reg.hidden(s.id)) {
                hid++;
            }
        }
        v.addView(row("隐私中心", (com.tyxy.kuai.data.Reg.hasPpw() ? "已上锁" : "未设隐私密码") + " · 隐藏 " + hid + " 个 · 每程序进入密码与账号", new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                jump(new android.content.Intent(act, com.tyxy.kuai.PrivacyActivity.class));
            }
        }));
        v.addView(T.hline(act, 0));
        v.addView(row("内存与清理", "系统内存 " + com.tyxy.kuai.data.Mem.info(act).usedMb + "/" + com.tyxy.kuai.data.Mem.info(act).totalMb + " MB · 一键清缓存、整理后台", new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                jump(new android.content.Intent(act, com.tyxy.kuai.MemActivity.class));
            }
        }));
        v.addView(T.hline(act, 0));
        v.addView(row("运行日志", com.tyxy.kuai.data.Logs.count() + " 条 · 级别/程序/关键字可筛、可导出", new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                jump(new android.content.Intent(act, com.tyxy.kuai.LogActivity.class));
            }
        }));
        v.addView(row("任务池", com.tyxy.kuai.core.Task.stats(), new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                refresh();
                act.toast("已刷新线程状态");
            }
        }));
        v.addView(row("程序包格式", "程序清单字段说明与 " + Catalog.count() + " 项可用权限", new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                jump(new Intent(act, SpecActivity.class));
            }
        }));
        v.addView(T.hline(act, 0));
        long size = 0;
        int n = 0;
        for (com.tyxy.kuai.data.Spec s : KqApp.app.installer.list()) {
            size += s.size;
            n++;
        }
        v.addView(T.hline(act, 0));
        v.addView(row("检查更新", "当前 " + KqApp.VERSION + " · 从 GitHub Release 拉最新", new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                checkUpdate();
            }
        }));
        v.addView(T.hline(act, 0));
        v.addView(row("环境自检", "健康度 " + com.tyxy.kuai.data.Env.scoreCached(act) + "/100 · 安卓版本/内核/存储/权限逐项判定，可复制报告", new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                jump(new android.content.Intent(act, com.tyxy.kuai.EnvActivity.class));
            }
        }));
        v.addView(row("运行框架自检", "逐页构建检查，定位打不开的页面", new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                selfTest();
            }
        }));
        v.addView(row("云备份与同步", com.tyxy.kuai.data.Cloud.tip(KqApp.app.db) + " · 数据存到自己的私有仓库，可整机或单个程序上传与拉取", new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                jump(new android.content.Intent(act, com.tyxy.kuai.SyncActivity.class));
            }
        }));
        v.addView(T.hline(act, 0));
        v.addView(row("存储占用", n + " 个快程序 · " + (size / 1024) + " KB · 缓存与备份在这里管", new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                jump(new android.content.Intent(act, com.tyxy.kuai.StorageActivity.class));
            }
        }));
        v.addView(T.hline(act, 0));
        v.addView(capRow());
        v.addView(T.hline(act, 0));
        v.addView(row("权限项总数", Catalog.count() + " 项，全部可按快程序单独开关", null));
        if (com.tyxy.kuai.service.KqA11y.ready()) {
            v.addView(T.hline(act, 0));
            v.addView(row("无障碍通道", "已连接，可在权限中心按快程序放开", new View.OnClickListener() {
                @Override
                public void onClick(View x) {
                    jump(new Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS));
                }
            }));
        }
        c.addView(v);
        return c;
    }

    private void jump(android.content.Intent i) {
        try {
            act.startActivity(i);
        } catch (Throwable t) {
            act.toast("这个页面暂时打不开：" + t.getClass().getSimpleName());
        }
    }

    private void selfTest() {
        String[] name = {"快程序", "权限", "安装", "设置"};
        StringBuilder sb = new StringBuilder();
        try {
            sb.append("版本 ").append(KqApp.VERSION).append("\n");
            sb.append("权限项 ").append(Catalog.count()).append(" 条\n");
            try {
                sb.append("已装快程序 ").append(KqApp.app.installer.list().size()).append(" 个\n\n");
            } catch (Throwable t) {
                sb.append("已装快程序 读取失败：").append(t.getClass().getSimpleName()).append("\n\n");
            }
            for (int i = 0; i < 4; i++) {
                long t0 = System.currentTimeMillis();
                try {
                    P p;
                    if (i == 0) {
                        p = new HomeView(act);
                    } else if (i == 1) {
                        p = new PermView(act);
                    } else if (i == 2) {
                        p = new StoreView(act);
                    } else {
                        p = new MeView(act);
                    }
                    long ms = System.currentTimeMillis() - t0;
                    sb.append(name[i]).append("：正常 ").append(ms).append(" ms\n");
                } catch (Throwable t) {
                    sb.append(name[i]).append("：失败 ").append(t.getClass().getSimpleName()).append("\n")
                            .append(t.getMessage() == null ? "" : t.getMessage()).append("\n");
                }
            }
        } catch (Throwable t) {
            sb.append("自检中断：").append(t.getClass().getSimpleName()).append("\n")
                    .append(t.getMessage() == null ? "" : t.getMessage());
        }
        try {
            final String text = sb.toString();
            new android.app.AlertDialog.Builder(act)
                    .setTitle("框架自检")
                    .setMessage(text)
                    .setPositiveButton("好", null)
                    .setNeutralButton("复制", new android.content.DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(android.content.DialogInterface d, int w) {
                            try {
                                android.content.ClipboardManager cm = (android.content.ClipboardManager) act.getSystemService(android.content.Context.CLIPBOARD_SERVICE);
                                cm.setPrimaryClip(android.content.ClipData.newPlainText("kq-selftest", text));
                                act.toast("已复制");
                            } catch (Throwable ignored) {
                            }
                        }
                    })
                    .show();
        } catch (Throwable ignored) {
        }
    }

    private View capRow() {
        android.widget.LinearLayout l = new android.widget.LinearLayout(act);
        l.setOrientation(android.widget.LinearLayout.HORIZONTAL);
        l.setGravity(android.view.Gravity.CENTER_VERTICAL);
        l.setPadding(T.dp(act, 16), T.dp(act, 12), T.dp(act, 12), T.dp(act, 12));
        android.widget.LinearLayout col = new android.widget.LinearLayout(act);
        col.setOrientation(android.widget.LinearLayout.VERTICAL);
        android.widget.TextView t = T.text(act, "解除单次读取上限", 15, T.TEXT, false);
        android.widget.TextView s2 = T.text(act, com.tyxy.kuai.core.Prefs.bigRead() ? "已开启 · file.read 单次上限 192MB，大视频可直接取" : "关闭 · 单次 16MB；开启后可整读大文件（吃内存，按需开）", 12, T.DIM, false);
        col.addView(t);
        col.addView(s2);
        android.widget.LinearLayout.LayoutParams lp = new android.widget.LinearLayout.LayoutParams(0, android.widget.LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        l.addView(col, lp);
        final com.tyxy.kuai.ui.Switch sw = new com.tyxy.kuai.ui.Switch(act);
        sw.set(com.tyxy.kuai.core.Prefs.bigRead(), false, false);
        sw.listen(new com.tyxy.kuai.ui.Switch.OnCheck() {
            @Override
            public void onCheck(boolean on) {
                com.tyxy.kuai.core.Prefs.bigRead(on);
                s2.setText(on ? "已开启 · file.read 单次上限 192MB，大视频可直接取" : "关闭 · 单次 16MB；开启后可整读大文件（吃内存，按需开）");
            }
        });
        l.addView(sw);
        return l;
    }

    private void pickAuthWindow() {
        final int[] mins = {5, 15, 30, 60};
        String[] txt = new String[mins.length];
        int cur = com.tyxy.kuai.data.Auth.window();
        for (int i = 0; i < mins.length; i++) {
            txt[i] = mins[i] + " 分钟" + (mins[i] == cur ? "（当前）" : "");
        }
        new android.app.AlertDialog.Builder(act)
                .setTitle("解锁有效期")
                .setItems(txt, new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface d, int w) {
                        com.tyxy.kuai.data.Auth.setWindow(mins[w]);
                        refresh();
                        act.toast("已设为 " + mins[w] + " 分钟");
                    }
                })
                .show();
    }

    private View row(String title, String sub, View.OnClickListener l) {
        LinearLayout h = new LinearLayout(act);
        h.setOrientation(LinearLayout.VERTICAL);
        h.setPadding(T.dp(act, 12), T.dp(act, 12), T.dp(act, 12), T.dp(act, 12));
        h.addView(T.text(act, title, 13.5f, T.TEXT, true));
        TextView s = T.text(act, sub, 10.5f, T.DIM, false);
        s.setPadding(0, T.dp(act, 3), 0, 0);
        h.addView(s);
        if (l != null) {
            h.setClickable(true);
            h.setOnClickListener(l);
        }
        return h;
    }
}
