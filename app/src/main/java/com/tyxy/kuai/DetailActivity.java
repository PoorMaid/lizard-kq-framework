package com.tyxy.kuai;

import com.tyxy.kuai.perm.Snap;

import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.tyxy.kuai.core.Task;
import com.tyxy.kuai.perm.Catalog;
import com.tyxy.kuai.perm.HostPerms;
import com.tyxy.kuai.perm.PermDef;
import com.tyxy.kuai.runtime.NativeProgramActivity;
import com.tyxy.kuai.runtime.WebProgramActivity;
import com.tyxy.kuai.data.Reg;
import com.tyxy.kuai.data.Spec;
import com.tyxy.kuai.ui.Card;
import com.tyxy.kuai.ui.GlassBg;
import com.tyxy.kuai.ui.KqAct;
import com.tyxy.kuai.ui.Switch;
import com.tyxy.kuai.ui.T;
import com.tyxy.kuai.ui.U;

import java.util.List;

public class DetailActivity extends KqAct {

    private Spec spec;
    private LinearLayout col;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        String pkg = getIntent().getStringExtra("pkg");
        spec = pkg == null ? null : KqApp.app.db.get(pkg);
        if (spec == null) {
            toast("快程序不存在");
            finish();
            return;
        }
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.addView(top(spec.name, true));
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

    private void pickStartPage() {
        if (spec.external()) {
            final java.util.List<String> hist = Reg.pages(spec.id);
            String[] names = new String[hist.size() + 2];
            names[0] = "自定义地址…";
            names[1] = "恢复默认首页";
            for (int i = 0; i < hist.size(); i++) {
                names[i + 2] = hist.get(i);
            }
            new android.app.AlertDialog.Builder(this)
                    .setTitle("启动页面")
                    .setItems(names, new android.content.DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(android.content.DialogInterface d, int which) {
                            if (which == 0) {
                                askUrl();
                                return;
                            }
                            if (which == 1) {
                                Reg.setStartPage(spec.id, "");
                                build();
                                toast("已恢复默认首页");
                                return;
                            }
                            String u = hist.get(which - 2);
                            Reg.setStartPage(spec.id, u);
                            build();
                            toast("启动时直接进这一页");
                        }
                    })
                    .setNegativeButton("取消", null)
                    .show();
            return;
        }
        final java.util.List<String> hits = new java.util.ArrayList<>();
        collectPages(new java.io.File(spec.dir), "", hits);
        java.util.Collections.sort(hits);
        String def = spec.entry == null || spec.entry.length() == 0 ? "index.html" : spec.entry;
        if (!hits.contains(def)) {
            hits.add(0, def);
        }
        String[] names = new String[hits.size()];
        for (int i = 0; i < hits.size(); i++) {
            String h = hits.get(i);
            names[i] = h.equals(def) ? h + "（默认入口）" : h;
        }
        new android.app.AlertDialog.Builder(this)
                .setTitle("选择启动页面")
                .setItems(names, new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface d, int which) {
                        String p2 = hits.get(which);
                        Reg.setStartPage(spec.id, p2.equals(def) ? "" : p2);
                        build();
                        toast(p2.equals(def) ? "已恢复默认入口" : "启动时直接进 " + p2);
                    }
                })
                .setNeutralButton("恢复默认", new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface d, int w) {
                        Reg.setStartPage(spec.id, "");
                        build();
                        toast("已恢复默认入口");
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void collectPages(java.io.File dir, String pre, java.util.List<String> out) {
        if (dir == null || !dir.exists() || out.size() > 60) {
            return;
        }
        java.io.File[] fs = dir.listFiles();
        if (fs == null) {
            return;
        }
        java.util.Arrays.sort(fs);
        for (java.io.File f : fs) {
            if (f == null) {
                continue;
            }
            String n = f.getName();
            if (f.isDirectory()) {
                if (!n.startsWith(".") && !"assets".equals(n)) {
                    collectPages(f, pre + n + "/", out);
                }
                continue;
            }
            if (n.toLowerCase().endsWith(".html") || n.toLowerCase().endsWith(".htm")) {
                out.add(pre + n);
            }
        }
    }

    private void build() {
        try {
            buildInner();
        } catch (Throwable t) {
            KqApp.crash(t, "详情页");
            col.removeAllViews();
            Card c = new Card(this, 22, 16);
            c.noPress();
            LinearLayout v = new LinearLayout(this);
            v.setOrientation(LinearLayout.VERTICAL);
            v.addView(T.text(this, "这一页没能画出来", 15, T.DANGER, true));
            v.addView(U.mono(this, MainActivity.trace(t), 10.2f, T.FAINT));
            v.addView(T.space(this, 10));
            v.addView(U.button(this, "重试", true, T.ACCENT, new View.OnClickListener() {
                @Override
                public void onClick(View x) {
                    build();
                }
            }));
            c.addView(v);
            col.addView(c);
        }
    }

    private void buildInner() {
        col.removeAllViews();
        col.addView(hero());
        col.addView(T.space(this, 12));
        col.addView(actions());
        col.addView(T.space(this, 10));
        col.addView(runCard());
        col.addView(T.space(this, 10));
        col.addView(privCard());
        col.addView(T.space(this, 10));
        col.addView(dataCard());
        col.addView(U.section(this, "已声明的权限"));
        col.addView(declared());
        col.addView(U.section(this, "全部权限开关"));
        col.addView(allPerms());
        col.addView(U.section(this, "运行日志"));
        col.addView(logs());
    }

    private View hero() {
        Card c = new Card(this, 26, 18);
        c.noPress();
        GlassBg g = GlassBg.card();
        g.radius = T.dp(this, 26);
        g.top = T.alpha(T.ACCENT, 40);
        g.bottom = T.alpha(T.ACCENT2, 12);
        g.strokeTop = T.alpha(T.ACCENT, 110);
        g.strokeBottom = T.alpha(T.ACCENT2, 26);
        c.setBackground(g);
        c.bg = g;
        LinearLayout h = new LinearLayout(this);
        h.setGravity(Gravity.CENTER_VERTICAL);
        h.addView(U.appIcon(this, spec.iconPath(), spec.name, 58));
        LinearLayout v = new LinearLayout(this);
        v.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams vlp = new LinearLayout.LayoutParams(0, -2, 1f);
        vlp.leftMargin = T.dp(this, 14);
        v.addView(T.text(this, spec.name, 18, T.TEXT, true));
        TextView a = T.text(this, spec.author + " · v" + spec.version + " (" + spec.vcode + ")", 11.5f, T.DIM, false);
        a.setPadding(0, T.dp(this, 4), 0, 0);
        v.addView(a);
        LinearLayout tags = new LinearLayout(this);
        tags.setPadding(0, T.dp(this, 8), 0, 0);
        tags.addView(U.chip(this, spec.type.equals("native") ? "原生" : "Web", spec.type.equals("native") ? T.ACCENT2 : T.ACCENT));
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(-2, -2);
        clp.leftMargin = T.dp(this, 6);
        tags.addView(U.chip(this, KqApp.app.gate.count(spec.id) + " 项已开", T.OK), clp);
        if (KqApp.app.gate.trusted(spec.id)) {
            LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(-2, -2);
            tlp.leftMargin = T.dp(this, 6);
            tags.addView(U.chip(this, "信任中", T.WARN), tlp);
        }
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-2, -2);
        slp.leftMargin = T.dp(this, 6);
        tags.addView(U.chip(this, spec.signed() ? "已签名 · " + spec.sigKey : "未签名", spec.signed() ? T.OK : T.FAINT), slp);
        if (!spec.ui) {
            LinearLayout.LayoutParams ulp = new LinearLayout.LayoutParams(-2, -2);
            ulp.leftMargin = T.dp(this, 6);
            tags.addView(U.chip(this, "无界面", T.ACCENT2), ulp);
        }
        v.addView(tags);
        h.addView(v, vlp);
        TextView desc = T.text(this, spec.desc.length() == 0 ? "（该程序未填写简介）" : spec.desc, 11.5f, T.DIM, false);
        desc.setPadding(0, T.dp(this, 12), 0, 0);
        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);
        com.tyxy.kuai.core.Vw.add(wrap, h);
        wrap.addView(desc);
        TextView meta = T.text(this, spec.id + "  ·  " + (spec.size / 1024) + " KB  ·  SHA256 " + (spec.sha.length() > 16 ? spec.sha.substring(0, 16) : spec.sha) + "…", 10.2f, T.FAINT, false);
        meta.setPadding(0, T.dp(this, 8), 0, 0);
        wrap.addView(meta);
        com.tyxy.kuai.core.Vw.add(c, wrap);
        return c;
    }

    private View actions() {
        LinearLayout h = new LinearLayout(this);
        h.setOrientation(LinearLayout.HORIZONTAL);
        h.addView(U.button(this, "启动", true, T.ACCENT, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                launch();
            }
        }), new LinearLayout.LayoutParams(0, -2, 1f));
        h.addView(T.space(this, 10));
        h.addView(U.button(this, spec.enabled ? "停用" : "启用", false, T.WARN, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                KqApp.app.db.setEnabled(spec.id, !spec.enabled);
                spec.enabled = !spec.enabled;
                build();
                toast(spec.enabled ? "已启用" : "已停用");
            }
        }), new LinearLayout.LayoutParams(0, -2, 1f));
        h.addView(T.space(this, 10));
        h.addView(U.button(this, "卸载", false, T.DANGER, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                confirmUninstall();
            }
        }), new LinearLayout.LayoutParams(0, -2, 1f));
        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.addView(h);
        wrap.addView(T.space(this, 10));
        wrap.addView(U.button(this, "信任此应用 · 全部权限一键给", true, T.ACCENT2, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                oneTap();
            }
        }));
        wrap.addView(T.space(this, 10));
        wrap.addView(U.button(this, "添加到桌面", false, T.ACCENT2, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String msg = com.tyxy.kuai.runtime.Shortcuts.pin(DetailActivity.this, spec.id, spec.name, spec.iconPath());
                toast(msg);
            }
        }));
        return wrap;
    }

    private View privCard() {
        Card c = new Card(this, 22, 14);
        c.noPress();
        LinearLayout v = new LinearLayout(this);
        v.setOrientation(LinearLayout.VERTICAL);
        v.addView(T.text(this, "本程序的提权通道", 13.5f, T.TEXT, true));
        TextView note = T.text(this, "Root / Shizuku / Dhizuku 由框架本体申请，本体通了以后在这里把通道能力授给「" + spec.name + "」。",
                10.5f, T.DIM, false);
        note.setPadding(0, T.dp(this, 4), 0, T.dp(this, 8));
        v.addView(note);
        chan(v, "Root", "cap.shell_root", com.tyxy.kuai.priv.Priv.rootReady(), com.tyxy.kuai.priv.Priv.rootText());
        chan(v, "Shizuku", "cap.shell_shell", com.tyxy.kuai.priv.Priv.szGranted(),
                com.tyxy.kuai.priv.Priv.szGranted() ? "已连通 Shell 身份" : "未连接 Shizuku");
        chan(v, "Dhizuku", "cap.pkg_priv", com.tyxy.kuai.priv.Priv.dzGranted(), com.tyxy.kuai.priv.Priv.dzText());
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setPadding(0, T.dp(this, 10), 0, 0);
        r.addView(U.button(this, "一键开通本程序提权", true, T.WARN, new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                privAll();
            }
        }), new LinearLayout.LayoutParams(0, -2, 1f));
        r.addView(T.space(this, 10));
        r.addView(U.button(this, "去特权通道", false, T.ACCENT2, new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                startActivity(new Intent(DetailActivity.this, PrivActivity.class));
            }
        }), new LinearLayout.LayoutParams(0, -2, 1f));
        v.addView(r);
        c.addView(v);
        return c;
    }

    private void chan(LinearLayout v, String name, String key, boolean hostOk, String note) {
        PermDef d = Catalog.byKey(key);
        LinearLayout h = new LinearLayout(this);
        h.setGravity(Gravity.CENTER_VERTICAL);
        h.setPadding(0, T.dp(this, 7), 0, T.dp(this, 7));
        LinearLayout mid = new LinearLayout(this);
        mid.setOrientation(LinearLayout.VERTICAL);
        mid.addView(T.one(T.text(this, name, 13, T.TEXT, true)));
        TextView sub = T.text(this, (hostOk ? "框架已获得 · " : "框架未获得 · ") + note, 10, hostOk ? T.OK : T.WARN, false);
        sub.setPadding(0, T.dp(this, 2), 0, 0);
        mid.addView(sub);
        h.addView(mid, new LinearLayout.LayoutParams(0, -2, 1f));
        if (!hostOk) {
            TextView go = T.text(this, "去申请", 11, T.ACCENT2, true);
            go.setPadding(T.dp(this, 6), T.dp(this, 4), T.dp(this, 10), T.dp(this, 4));
            go.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View x) {
                    startActivity(new Intent(DetailActivity.this, PrivActivity.class));
                }
            });
            h.addView(go);
        }
        if (d == null) {
            h.addView(T.text(this, "未知", 11, T.FAINT, false));
            v.addView(h);
            return;
        }
        final Switch sw = new Switch(this);
        boolean on = KqApp.app.gate.app(spec.id, key);
        sw.on(on && hostOk);
        sw.usable(true);
        sw.listen(new Switch.OnCheck() {
            @Override
            public void onCheck(final boolean val) {
                if (!val) {
                    KqApp.app.gate.set(spec.id, d.key, false);
                    return;
                }
                if (!Snap.sure(DetailActivity.this, d)) {
                    HostPerms.request(DetailActivity.this, d, new HostPerms.Cb() {
                        @Override
                        public void done(boolean ok, String msg) {
                            if (ok) {
                                KqApp.app.gate.set(spec.id, d.key, true);
                                toast("已对 " + spec.name + " 开通");
                            } else {
                                toast(msg);
                                sw.set(false, true, false);
                            }
                            build();
                        }
                    });
                    return;
                }
                KqApp.app.gate.set(spec.id, d.key, true);
            }
        });
        h.addView(sw);
        v.addView(h);
    }

    private void privAll() {
        String[] keys = {"cap.shell_app", "cap.shell_shell", "cap.shell_root", "cap.pkg_priv", "cap.vpn", "cap.device_admin", "cap.sysinfo", "cap.settings"};
        int ok = 0;
        int block = 0;
        for (String k : keys) {
            PermDef d = Catalog.byKey(k);
            if (d == null) {
                continue;
            }
            if (!Snap.sure(this, d)) {
                block++;
                continue;
            }
            KqApp.app.gate.set(spec.id, k, true);
            ok++;
        }
        build();
        toast(block == 0 ? ("已对 " + spec.name + " 开通 " + ok + " 项提权能力")
                : ("已开通 " + ok + " 项，还有 " + block + " 项要先在「特权通道」给框架本体授权"));
    }

    private View dataCard() {
        Card c = new Card(this, 22, 14);
        c.noPress();
        LinearLayout v = new LinearLayout(this);
        v.setOrientation(LinearLayout.VERTICAL);
        v.addView(T.text(this, "数据与存储", 13.5f, T.TEXT, true));
        final TextView size = T.text(this, "统计中…", 10.5f, T.DIM, false);
        size.setPadding(0, T.dp(this, 4), 0, T.dp(this, 8));
        v.addView(size);
        TextView note = T.text(this, "程序本体是解压后的文件，属于程序的一部分，不能单独清理，只能「卸载」；私有数据是运行时写下的东西，「清除数据」会把私有数据与缓存一起清掉，程序回到刚装好时的状态；缓存只存临时文件，清了不影响数据。", 10.5f, T.FAINT, false);
        note.setLineSpacing(T.dp(this, 3), 1f);
        note.setPadding(0, 0, 0, T.dp(this, 10));
        v.addView(note);
        Task.io(new Runnable() {
            @Override
            public void run() {
                long app = 0;
                try {
                    app = com.tyxy.kuai.data.Installer.size(new java.io.File(spec.dir));
                } catch (Throwable ignored) {
                }
                long d = KqApp.app.installer.dataSize(spec.id);
                long cc = KqApp.app.installer.cacheSize(spec.id);
                final String txt = "本体 " + mb(app) + "（不可清理）\n私有数据 " + mb(d) + " · 缓存 " + mb(cc) + " · 数据上限 " + mb(com.tyxy.kuai.runtime.Api.QUOTA);
                Task.ui(new Runnable() {
                    @Override
                    public void run() {
                        size.setText(txt);
                    }
                });
            }
        });
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.addView(U.button(this, "清除数据", false, T.WARN, new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                new android.app.AlertDialog.Builder(DetailActivity.this)
                        .setTitle("清除数据")
                        .setMessage("会把私有数据和缓存一起清空，程序变成刚装好时的样子；程序本体和已开的权限保留。要继续吗？")
                        .setPositiveButton("清除", new android.content.DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(android.content.DialogInterface d2, int w) {
                                KqApp.app.installer.clearData(spec.id);
                                toast("已清除数据与缓存");
                                build();
                            }
                        })
                        .setNegativeButton("取消", null)
                        .show();
            }
        }), new LinearLayout.LayoutParams(0, -2, 1f));
        r.addView(T.space(this, 8));
        r.addView(U.button(this, "清理缓存", false, T.DIM, new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                KqApp.app.installer.clearCache(spec.id);
                toast("缓存已清理");
                build();
            }
        }), new LinearLayout.LayoutParams(0, -2, 1f));
        r.addView(T.space(this, 8));
        r.addView(U.button(this, "导出数据", false, T.ACCENT2, new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                toast("正在打包…");
                Task.io(new Runnable() {
                    @Override
                    public void run() {
                        String msg;
                        try {
                            java.io.File f = KqApp.app.installer.exportData(spec.id);
                            msg = "已导出到 " + f.getAbsolutePath();
                        } catch (Throwable t) {
                            msg = "导出失败：" + t.getMessage();
                        }
                        final String fm = msg;
                        Task.ui(new Runnable() {
                            @Override
                            public void run() {
                                toast(fm);
                            }
                        });
                    }
                });
            }
        }), new LinearLayout.LayoutParams(0, -2, 1f));
        v.addView(r);
        v.addView(T.space(this, 8));
        v.addView(U.button(this, "导出安装包 (.kqpg)", false, T.ACCENT, new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                toast("正在打包…");
                Task.io(new Runnable() {
                    @Override
                    public void run() {
                        String msg;
                        try {
                            java.io.File f = KqApp.app.installer.exportPackage(spec.id);
                            msg = "已导出到 " + f.getAbsolutePath();
                        } catch (Throwable t) {
                            msg = "导出失败：" + t.getMessage();
                        }
                        final String fm = msg;
                        Task.ui(new Runnable() {
                            @Override
                            public void run() {
                                toast(fm);
                            }
                        });
                    }
                });
            }
        }));
        c.addView(v);
        return c;
    }

    private View runCard() {
        Card c = new Card(this, 22, 14);
        c.noPress();
        LinearLayout v = new LinearLayout(this);
        v.setOrientation(LinearLayout.VERTICAL);
        v.addView(T.text(this, "运行管理", 13.5f, T.TEXT, true));

        boolean live = com.tyxy.kuai.runtime.ProgramService.running(spec.id);
        v.addView(T.text(this, (spec.enabled ? "已启用" : "已停用") + (spec.ui ? " · 有界面" : " · 无界面") + (live ? " · 后台运行中" : ""), 10.5f, live ? T.OK : T.DIM, false));

        v.addView(regLabel("后台运行"));
        LinearLayout seg = new LinearLayout(this);
        seg.setOrientation(LinearLayout.HORIZONTAL);
        final int mode = Reg.bg(spec.id);
        for (int i = 0; i < 3; i++) {
            final int m = i;
            TextView t = U.button(this, Reg.bgName(m), m == mode, m == mode ? T.ACCENT : T.DIM, new View.OnClickListener() {
                @Override
                public void onClick(View x) {
                    Reg.setBg(spec.id, m);
                    build();
                    toast("「" + spec.name + "」后台策略已改为 " + Reg.bgName(m));
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f);
            if (i > 0) {
                lp.leftMargin = T.dp(this, 6);
            }
            seg.addView(t, lp);
        }
        v.addView(seg);
        v.addView(regHint(Reg.bgHint(mode)));

        regRow(v, "在列表中隐藏", Reg.hidden(spec.id) ? "已隐藏，可在隐私中心取消" : "正常显示", Reg.hidden(spec.id) ? "取消隐藏" : "隐藏", new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                boolean h = !Reg.hidden(spec.id);
                Reg.setHidden(spec.id, h);
                build();
                toast(h ? "已隐藏，在「设置 · 隐私中心」里能找回" : "已取消隐藏");
            }
        });

        final String page = Reg.startPage(spec.id);
        regRow(v, "启动页面", page.length() == 0 ? (spec.external() ? "网址首页" : "默认入口 " + spec.entry) : page, page.length() == 0 ? "设置" : "修改", new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                pickStartPage();
            }
        });

        regRow(v, "进入密码", Reg.hasPw(spec.id) ? "已设置，启动时要输密码" : "未设置", Reg.hasPw(spec.id) ? "修改" : "设置", new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                askPw(new Ask() {
                    @Override
                    public void on(String v) {
                        if (v.length() == 0) {
                            Reg.setPw(spec.id, "");
                            toast("已取消进入密码");
                        } else {
                            Reg.setPw(spec.id, v);
                            toast("已设置进入密码，下次启动要输入");
                        }
                        build();
                    }
                }, new Runnable() {
                    @Override
                    public void run() {
                        Reg.setPw(spec.id, "");
                        build();
                        toast("已取消进入密码");
                    }
                });
            }
        });

        regRow(v, "程序账号", Reg.hasAcc(spec.id) ? "账号 " + Reg.acc(spec.id) : "未设置", Reg.hasAcc(spec.id) ? "修改" : "设置", new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                askAcc();
            }
        });

        final int lv = Reg.logLevel(spec.id);
        regRow(v, "日志等级", lv < 0 ? "跟随全局（" + com.tyxy.kuai.core.Set.logLevelName() + "）" : com.tyxy.kuai.data.Logs.labelOf(lv), "设置", new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                String[] items = {"跟随全局", "调试（最详细）", "信息", "警告", "错误（只看问题）"};
                new android.app.AlertDialog.Builder(DetailActivity.this)
                        .setTitle("「" + spec.name + "」的日志等级")
                        .setItems(items, new android.content.DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(android.content.DialogInterface d, int w) {
                                Reg.setLogLevel(spec.id, w - 1);
                                build();
                                toast(w == 0 ? "已跟随全局等级" : "已设为 " + com.tyxy.kuai.data.Logs.labelOf(w - 1));
                            }
                        })
                        .show();
            }
        });

        regRow(v, "运行日志", "这个程序产生的脚本、接口、权限与报错", "查看", new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                startActivity(new Intent(DetailActivity.this, com.tyxy.kuai.LogActivity.class).putExtra("pkg", spec.id));
            }
        });

        v.addView(T.space(this, 6));
        final boolean lk = Reg.linkable(spec.id);
        regRow(v, "允许被互联打开", lk ? "其他快程序可以带参打开本程序" : "其他快程序无法打开本程序", lk ? "禁止" : "允许", new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                boolean b3 = !Reg.linkable(spec.id);
                Reg.setLinkable(spec.id, b3);
                build();
                toast(b3 ? "已允许其他快程序带参打开本程序" : "已禁止被其他快程序打开");
            }
        });
        v.addView(T.space(this, 6));

        if (!spec.ui) {
            final boolean boot = Reg.autostart(spec.id);
            regRow(v, "开机自启", boot ? "开机后自动转入后台" : "开机时不自动启动", boot ? "关闭" : "开启", new View.OnClickListener() {
                @Override
                public void onClick(View x) {
                    boolean b2 = !Reg.autostart(spec.id);
                    Reg.setAutostart(spec.id, b2);
                    if (b2) {
                        KqApp.app.gate.set(spec.id, "cap.boot", true);
                        KqApp.app.gate.audit(spec.id, "cap.boot", "grant", "开启开机自启");
                    }
                    build();
                    toast(b2 ? "开机或打开框架后会自动转入后台" : "已关闭开机自启");
                }
            });
            LinearLayout br = new LinearLayout(this);
            br.setOrientation(LinearLayout.HORIZONTAL);
            br.addView(U.button(this, live ? "停止后台" : "后台启动", true, live ? T.DANGER : T.ACCENT, new View.OnClickListener() {
                @Override
                public void onClick(View x) {
                    if (com.tyxy.kuai.runtime.ProgramService.running(spec.id)) {
                        com.tyxy.kuai.runtime.ProgramService.stop(DetailActivity.this, spec.id);
                        toast("已请求停止");
                    } else {
                        com.tyxy.kuai.runtime.ProgramService.start(DetailActivity.this, spec, "详情页手动启动");
                        toast("已转入后台运行，可在通知里看到");
                    }
                    build();
                }
            }), new LinearLayout.LayoutParams(0, -2, 1f));
            br.addView(T.space(this, 10));
            br.addView(U.button(this, "查看使用统计", false, T.ACCENT2, new View.OnClickListener() {
                @Override
                public void onClick(View x) {
                    startActivity(new Intent(DetailActivity.this, UsageActivity.class).putExtra("pkg", spec.id));
                }
            }), new LinearLayout.LayoutParams(0, -2, 1f));
            v.addView(br);
        } else {
            v.addView(T.space(this, 6));
            v.addView(U.button(this, "查看使用统计", false, T.ACCENT2, new View.OnClickListener() {
                @Override
                public void onClick(View x) {
                    startActivity(new Intent(DetailActivity.this, UsageActivity.class).putExtra("pkg", spec.id));
                }
            }));
        }

        c.addView(v);
        return c;
    }

    private interface Ask {
        void on(String v);
    }

    private TextView regLabel(String s) {
        TextView t = T.text(this, s, 12.5f, T.TEXT, true);
        t.setPadding(0, T.dp(this, 12), 0, T.dp(this, 6));
        return t;
    }

    private TextView regHint(String s) {
        TextView t = T.text(this, s, 10, T.FAINT, false);
        t.setPadding(0, T.dp(this, 5), 0, 0);
        return t;
    }

    private void regRow(LinearLayout p, String name, String val, String btn, View.OnClickListener l) {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(android.view.Gravity.CENTER_VERTICAL);
        r.setPadding(0, T.dp(this, 9), 0, 0);
        LinearLayout mid = new LinearLayout(this);
        mid.setOrientation(LinearLayout.VERTICAL);
        mid.addView(T.one(T.text(this, name, 12.5f, T.TEXT, true)));
        TextView sub = T.text(this, val, 10, T.DIM, false);
        sub.setPadding(0, T.dp(this, 2), 0, 0);
        mid.addView(sub);
        r.addView(mid, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView b = U.button(this, btn, false, T.ACCENT2, l);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.leftMargin = T.dp(this, 8);
        r.addView(b, lp);
        p.addView(r);
    }

    private void ask(String title, String hint, String def, final Ask ok) {
        final android.widget.EditText ed = com.tyxy.kuai.ui.U.field(this, hint);
        ed.setText(def == null ? "" : def);
        ed.setTextSize(12.5f);
        ed.setBackground(com.tyxy.kuai.ui.GlassBg.soft().round(T.dp(this, 12)));
        ed.setPadding(T.dp(this, 12), T.dp(this, 10), T.dp(this, 12), T.dp(this, 10));
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(T.dp(this, 18), T.dp(this, 6), T.dp(this, 18), 0);
        TextView h = T.text(this, hint, 10.5f, T.FAINT, false);
        h.setPadding(0, 0, 0, T.dp(this, 8));
        box.addView(h);
        box.addView(ed, new LinearLayout.LayoutParams(-1, -2));
        new android.app.AlertDialog.Builder(this)
                .setTitle(title)
                .setView(box)
                .setPositiveButton("保存", new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface d, int w) {
                        ok.on(ed.getText() == null ? "" : ed.getText().toString());
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void askPw(final Ask ok, final Runnable clear) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(T.dp(this, 18), T.dp(this, 6), T.dp(this, 18), 0);
        final android.widget.EditText a = com.tyxy.kuai.ui.U.field(this, "新密码，留空表示取消密码");
        a.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
        a.setBackground(com.tyxy.kuai.ui.GlassBg.soft().round(T.dp(this, 12)));
        box.addView(a, new LinearLayout.LayoutParams(-1, -2));
        box.addView(T.space(this, 8));
        final android.widget.EditText b = com.tyxy.kuai.ui.U.field(this, "再输一次");
        b.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
        b.setBackground(com.tyxy.kuai.ui.GlassBg.soft().round(T.dp(this, 12)));
        box.addView(b, new LinearLayout.LayoutParams(-1, -2));
        box.addView(T.space(this, 8));
        final android.widget.TextView tip = T.text(this, "", 10.5f, T.DANGER, false);
        tip.setVisibility(android.view.View.GONE);
        box.addView(tip);
        new android.app.AlertDialog.Builder(this)
                .setTitle("进入密码")
                .setMessage("设置后，每次从桌面或列表启动这个快程序都要先输密码；密码只保存加盐哈希，本机不可反查。")
                .setView(box)
                .setPositiveButton("保存", new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface d, int w) {
                        String p = a.getText() == null ? "" : a.getText().toString();
                        String q = b.getText() == null ? "" : b.getText().toString();
                        if (p.length() == 0) {
                            clear.run();
                            return;
                        }
                        if (p.length() < 4) {
                            toast("密码至少 4 位，这次没保存");
                            return;
                        }
                        if (!p.equals(q)) {
                            toast("两次输入不一致，这次没保存");
                            return;
                        }
                        ok.on(p);
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void askAcc() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(T.dp(this, 18), T.dp(this, 6), T.dp(this, 18), 0);
        final android.widget.EditText u = com.tyxy.kuai.ui.U.field(this, "账号，留空表示取消账号");
        u.setText(Reg.acc(spec.id));
        u.setBackground(com.tyxy.kuai.ui.GlassBg.soft().round(T.dp(this, 12)));
        box.addView(u, new LinearLayout.LayoutParams(-1, -2));
        box.addView(T.space(this, 8));
        final android.widget.EditText p = com.tyxy.kuai.ui.U.field(this, "密码");
        p.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
        p.setBackground(com.tyxy.kuai.ui.GlassBg.soft().round(T.dp(this, 12)));
        box.addView(p, new LinearLayout.LayoutParams(-1, -2));
        new android.app.AlertDialog.Builder(this)
                .setTitle("程序账号")
                .setMessage("设置后启动这个快程序要先登录；账号密码只存本机，加盐哈希保存。")
                .setView(box)
                .setPositiveButton("保存", new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface d, int w) {
                        String a = u.getText() == null ? "" : u.getText().toString().trim();
                        String b = p.getText() == null ? "" : p.getText().toString();
                        if (a.length() == 0) {
                            Reg.setAcc(spec.id, "", "");
                            toast("已取消程序账号");
                        } else if (b.length() < 4) {
                            toast("密码至少 4 位，这次没保存");
                            return;
                        } else {
                            Reg.setAcc(spec.id, a, b);
                            toast("已设置账号 " + a);
                        }
                        build();
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void oneTap() {
        KqApp.app.gate.setTrust(spec.id, true);
        int ok = 0;
        int block = 0;
        for (String k : spec.perms) {
            PermDef d = Catalog.byKey(k);
            if (d == null) {
                continue;
            }
            if (!Snap.sure(this, d)) {
                block++;
                continue;
            }
            KqApp.app.gate.set(spec.id, k, true);
            ok++;
        }
        build();
        toast(block == 0 ? ("已信任「" + spec.name + "」，开通 " + ok + " 项声明的权限")
                : ("已信任并开通 " + ok + " 项，另有 " + block + " 项要先在「权限 · 特权通道」给框架本体授权"));
    }

    private void confirmUninstall() {
        new android.app.AlertDialog.Builder(this)
                .setTitle("卸载 " + spec.name)
                .setMessage("会删除程序本体（解压后的文件）、私有数据、缓存和全部授权记录，不能恢复。")
                .setPositiveButton("卸载", new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface d, int w) {
                        com.tyxy.kuai.runtime.ProgramService.stop(DetailActivity.this, spec.id);
                        KqApp.app.installer.uninstall(spec.id);
                        toast("已卸载");
                        finish();
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private static String mb(long n) {
        if (n < 1024) {
            return n + " 字节";
        }
        if (n < 1048576) {
            return String.format(java.util.Locale.CHINA, "%.1f KB", n / 1024f);
        }
        return String.format(java.util.Locale.CHINA, "%.1f MB", n / 1048576f);
    }

    private void launch() {
        if (!spec.enabled) {
            toast("已被停用");
            return;
        }
        Intent i = new Intent(this, ProgramRouterActivity.class);
        i.putExtra("pkg", spec.id);
        startActivity(i);
    }

    private View declared() {
        Card c = new Card(this, 22, 8);
        c.noPress();
        LinearLayout v = new LinearLayout(this);
        v.setOrientation(LinearLayout.VERTICAL);
        if (spec.perms.isEmpty()) {
            v.addView(T.text(this, "该程序没有声明权限，只能使用沙箱内的能力。", 11.5f, T.DIM, false));
        }
        for (String k : spec.perms) {
            PermDef d = Catalog.byKey(k);
            if (d != null) {
                v.addView(permRow(d, true));
            }
        }
        v.addView(T.space(this, 6));
        LinearLayout btns = new LinearLayout(this);
        btns.setOrientation(LinearLayout.HORIZONTAL);
        btns.addView(U.button(this, "按建议开启", true, T.ACCENT, new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                KqApp.app.gate.applySuggest(spec);
                build();
                toast("已按 suggest 授权");
            }
        }), new LinearLayout.LayoutParams(0, -2, 1f));
        btns.addView(T.space(this, 10));
        btns.addView(U.button(this, "全部关闭", false, T.DANGER, new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                KqApp.app.gate.revokeAll(spec.id);
                build();
                toast("已全部关闭");
            }
        }), new LinearLayout.LayoutParams(0, -2, 1f));
        v.addView(btns);
        c.addView(v);
        return c;
    }

    private View allPerms() {
        LinearLayout v = new LinearLayout(this);
        v.setOrientation(LinearLayout.VERTICAL);
        for (String g : Catalog.groups()) {
            Card c = new Card(this, 22, 6);
            c.noPress();
            LinearLayout inner = new LinearLayout(this);
            inner.setOrientation(LinearLayout.VERTICAL);
            TextView head = T.text(this, g, 12.5f, T.ACCENT, true);
            head.setPadding(T.dp(this, 12), T.dp(this, 12), 0, T.dp(this, 4));
            inner.addView(head);
            for (PermDef d : Catalog.group(g)) {
                inner.addView(permRow(d, false));
            }
            c.addView(inner);
            v.addView(c);
            v.addView(T.space(this, 10));
        }
        return v;
    }

    private View permRow(final PermDef d, boolean declared) {
        LinearLayout h = new LinearLayout(this);
        h.setGravity(Gravity.CENTER_VERTICAL);
        h.setPadding(T.dp(this, 12), T.dp(this, 8), T.dp(this, 10), T.dp(this, 8));
        LinearLayout mid = new LinearLayout(this);
        mid.setOrientation(LinearLayout.VERTICAL);
        LinearLayout l1 = new LinearLayout(this);
        l1.setGravity(Gravity.CENTER_VERTICAL);
        l1.addView(T.text(this, d.name, 13, declared ? T.TEXT : T.alpha(T.TEXT, 220), declared));
        int lv = d.level;
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(-2, -2);
        clp.leftMargin = T.dp(this, 6);
        l1.addView(U.chip(this, d.levelName(), lv >= 3 ? T.DANGER : lv == 2 ? T.WARN : lv == 1 ? T.ACCENT2 : T.FAINT), clp);
        mid.addView(l1);
        TextView sub = T.text(this, d.desc, 10, T.FAINT, false);
        sub.setPadding(0, T.dp(this, 2), 0, 0);
        mid.addView(sub);
        h.addView(mid, new LinearLayout.LayoutParams(0, -2, 1f));
        final Switch sw = new Switch(this);
        boolean granted = KqApp.app.gate.app(spec.id, d.key);
        boolean host = Snap.sure(this, d);
        sw.on(granted && host);
        sw.usable(host);
        sw.listen(new Switch.OnCheck() {
            @Override
            public void onCheck(final boolean on) {
                if (!on) {
                    KqApp.app.gate.set(spec.id, d.key, false);
                    return;
                }
                if (!Snap.sure(DetailActivity.this, d)) {
                    HostPerms.request(DetailActivity.this, d, new HostPerms.Cb() {
                        @Override
                        public void done(boolean ok, String msg) {
                            if (ok) {
                                KqApp.app.gate.set(spec.id, d.key, true);
                                toast("已对 " + spec.name + " 开启「" + d.name + "」");
                            } else {
                                toast(msg);
                                sw.set(false, true, false);
                            }
                        }
                    });
                    return;
                }
                KqApp.app.gate.set(spec.id, d.key, true);
            }
        });
        h.addView(sw);
        if (!host) {
            TextView hint = T.text(this, "先给框架", 9, T.WARN, true);
            hint.setPadding(0, 0, T.dp(this, 6), 0);
            h.addView(hint);
            h.setClickable(true);
            h.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    HostPerms.request(DetailActivity.this, d, new HostPerms.Cb() {
                        @Override
                        public void done(boolean ok, String msg) {
                            toast(msg);
                            build();
                        }
                    });
                }
            });
        }
        return h;
    }

    private View logs() {
        Card c = new Card(this, 22, 12);
        c.noPress();
        LinearLayout v = new LinearLayout(this);
        v.setOrientation(LinearLayout.VERTICAL);
        List<String> ls = KqApp.app.db.logs(spec.id, 12);
        if (ls.isEmpty()) {
            v.addView(T.text(this, "暂无调用记录", 11.5f, T.DIM, false));
        } else {
            for (String l : ls) {
                String[] p = l.split("\\|", -1);
                v.addView(T.text(this, (p.length > 3 ? p[3] : "") + "  " + (p.length > 2 ? p[2] : ""), 11.5f, T.TEXT, false));
                TextView d = U.mono(this, p.length > 4 ? p[4] : "", 10.2f, T.FAINT);
                d.setSingleLine(true);
                v.addView(d);
            }
        }
        v.addView(T.space(this, 8));
        final boolean g = com.tyxy.kuai.core.Set.debug();
        final String only = com.tyxy.kuai.core.Prefs.debugPkg();
        final boolean mine = g && (only.length() == 0 || only.equals(spec.id));
        String mode;
        if (!g) {
            mode = "关 · 点这里只给本程序开";
        } else if (only.length() == 0) {
            mode = "全开 · 每个程序都有「调」按钮，点这里收窄到本程序";
        } else if (only.equals(spec.id)) {
            mode = "仅本程序 · 点这里改为全开";
        } else {
            mode = "在别的程序上 · 点这里改到本程序";
        }
        TextView dbg = T.text(this, "调试面板：" + mode, 10.5f, mine ? T.ACCENT : T.DIM, false);
        dbg.setPadding(T.dp(this, 4), T.dp(this, 8), T.dp(this, 4), T.dp(this, 8));
        dbg.setClickable(true);
        dbg.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                if (!g) {
                    com.tyxy.kuai.core.Set.debug(true);
                    com.tyxy.kuai.core.Prefs.debugPkg(spec.id);
                } else if (only.length() == 0) {
                    com.tyxy.kuai.core.Prefs.debugPkg(spec.id);
                } else if (only.equals(spec.id)) {
                    com.tyxy.kuai.core.Prefs.debugPkg("");
                } else {
                    com.tyxy.kuai.core.Prefs.debugPkg(spec.id);
                }
                toast("已保存，重进程序生效");
                build();
            }
        });
        v.addView(dbg);
        v.addView(U.button(this, "查看这个程序的全部日志", false, T.ACCENT2, new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                startActivity(new android.content.Intent(DetailActivity.this, com.tyxy.kuai.LogActivity.class).putExtra("pkg", spec.id));
            }
        }));
        c.addView(v);
        return c;
    }

    private void askUrl() {
        ask("启动页面", "填网址，例如 https://example.com/app；留空恢复首页", Reg.startPage(spec.id), new Ask() {
            @Override
            public void on(String v) {
                Reg.setStartPage(spec.id, v.trim());
                build();
                toast(v.trim().length() == 0 ? "已恢复首页" : "启动时会直接进这一页");
            }
        });
    }
}
