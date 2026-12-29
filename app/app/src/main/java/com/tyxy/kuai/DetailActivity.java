package com.tyxy.kuai;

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
            v.addView(U.mono(this, MainActivity.trace(t), 9.5f, T.FAINT));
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
        v.addView(tags);
        h.addView(v, vlp);
        TextView desc = T.text(this, spec.desc.length() == 0 ? "（作者没有填写简介）" : spec.desc, 11.5f, T.DIM, false);
        desc.setPadding(0, T.dp(this, 12), 0, 0);
        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);
        com.tyxy.kuai.core.Vw.add(wrap, h);
        wrap.addView(desc);
        TextView meta = T.text(this, spec.id + "  ·  " + (spec.size / 1024) + " KB  ·  SHA256 " + (spec.sha.length() > 16 ? spec.sha.substring(0, 16) : spec.sha) + "…", 9.5f, T.FAINT, false);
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
        mid.addView(T.text(this, name, 13, T.TEXT, true));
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
                if (!HostPerms.granted(DetailActivity.this, d)) {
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
            if (!HostPerms.granted(this, d)) {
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
        v.addView(T.text(this, "存储", 13.5f, T.TEXT, true));
        final TextView size = T.text(this, "统计中…", 10.5f, T.DIM, false);
        size.setPadding(0, T.dp(this, 4), 0, T.dp(this, 10));
        v.addView(size);
        Task.io(new Runnable() {
            @Override
            public void run() {
                long d = KqApp.app.installer.dataSize(spec.id);
                long cc = KqApp.app.installer.cacheSize(spec.id);
                final String txt = "数据 " + mb(d) + " · 缓存 " + mb(cc) + " · 上限 " + mb(com.tyxy.kuai.runtime.Api.QUOTA);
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
                        .setMessage("会清空这个程序的数据目录，以及它的网页存储（localStorage、缓存）；程序本体和已开的权限保留。")
                        .setPositiveButton("清除", new android.content.DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(android.content.DialogInterface d2, int w) {
                                KqApp.app.installer.clearData(spec.id);
                                toast("已清除");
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

    private static String mb(long n) {
        if (n < 1024) {
            return n + " 字节";
        }
        if (n < 1048576) {
            return String.format(java.util.Locale.CHINA, "%.1f KB", n / 1024f);
        }
        return String.format(java.util.Locale.CHINA, "%.1f MB", n / 1048576f);
    }

    private void oneTap() {
        final java.util.List<String> blocked = KqApp.app.gate.trust(spec);
        int ok = Catalog.all().size() - blocked.size();
        StringBuilder sb = new StringBuilder();
        sb.append("已把「").append(spec.name).append("」设为信任应用，").append(ok).append(" 项权限直接放开，不再看它声明了什么。");
        if (!blocked.isEmpty()) {
            sb.append("\n\n还有 ").append(blocked.size()).append(" 项是框架本体没拿到的系统权限/特权通道，需要先给框架：\n");
            int n = 0;
            for (String k : blocked) {
                PermDef d = Catalog.byKey(k);
                if (d == null || n >= 6) {
                    continue;
                }
                sb.append("· ").append(d.name).append('\n');
                n++;
            }
            if (blocked.size() > 6) {
                sb.append("…");
            }
        }
        new android.app.AlertDialog.Builder(this)
                .setTitle("信任此应用")
                .setMessage(sb.toString())
                .setPositiveButton("去权限中心", new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface d2, int w) {
                        startActivity(new Intent(DetailActivity.this, PermActivity.class));
                    }
                })
                .setNegativeButton("好", null)
                .show();
        build();
    }

    private void confirmUninstall() {
        new android.app.AlertDialog.Builder(this)
                .setTitle("卸载 " + spec.name)
                .setMessage("会删除程序文件与全部授权记录，数据目录一并清除。")
                .setPositiveButton("卸载", new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface d, int w) {
                        KqApp.app.installer.uninstall(spec.id);
                        toast("已卸载");
                        finish();
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void launch() {
        if (!spec.enabled) {
            toast("已被停用");
            return;
        }
        Intent i = new Intent(this, spec.type.equals("native") ? NativeProgramActivity.class : WebProgramActivity.class);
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
        boolean host = HostPerms.granted(this, d);
        sw.on(granted && host);
        sw.usable(host);
        sw.listen(new Switch.OnCheck() {
            @Override
            public void onCheck(final boolean on) {
                if (!on) {
                    KqApp.app.gate.set(spec.id, d.key, false);
                    return;
                }
                if (!HostPerms.granted(DetailActivity.this, d)) {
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
                TextView d = U.mono(this, p.length > 4 ? p[4] : "", 9.5f, T.FAINT);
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
}
