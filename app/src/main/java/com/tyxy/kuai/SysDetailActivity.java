package com.tyxy.kuai;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.tyxy.kuai.core.Task;
import com.tyxy.kuai.data.SysApps;
import com.tyxy.kuai.priv.Priv;
import com.tyxy.kuai.ui.Card;
import com.tyxy.kuai.ui.KqAct;
import com.tyxy.kuai.ui.Switch;
import com.tyxy.kuai.ui.T;
import com.tyxy.kuai.ui.U;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class SysDetailActivity extends KqAct {

    private String pkg;
    private SysApps.App app;
    private List<SysApps.Comp> comps = new ArrayList<>();
    private List<String> perms = new ArrayList<>();
    private List<String[]> ops = new ArrayList<>();
    private List<String> libs = new ArrayList<>();
    private LinearLayout slot;
    private LinearLayout tabRow;
    private int tab;
    private boolean expanded;
    private boolean busy;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        pkg = getIntent() == null ? "" : getIntent().getStringExtra("pkg");
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.addView(top("应用详情", true));
        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        sv.setVerticalScrollBarEnabled(false);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(T.dp(this, 16), T.dp(this, 4), T.dp(this, 16), navH + T.dp(this, 28));
        sv.addView(col, new ScrollView.LayoutParams(-1, -2));
        page.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));
        host.addView(page, new FrameLayout.LayoutParams(-1, -1));
        tabRow = new LinearLayout(this);
        tabRow.setOrientation(LinearLayout.HORIZONTAL);
        slot = new LinearLayout(this);
        slot.setOrientation(LinearLayout.VERTICAL);
        col.addView(slot, new LinearLayout.LayoutParams(-1, -2));
        load();
    }

    private void load() {
        Task.io(new Runnable() {
            @Override
            public void run() {
                final SysApps.App a = SysApps.one(SysDetailActivity.this, pkg);
                final List<SysApps.Comp> cs = SysApps.comps(SysDetailActivity.this, pkg);
                final List<String> ps = SysApps.perms(SysDetailActivity.this, pkg);
                final List<String[]> op = SysApps.appops(pkg);
                final List<String> lb = SysApps.libs(SysDetailActivity.this, pkg);
                Task.ui(new Runnable() {
                    @Override
                    public void run() {
                        app = a;
                        comps = cs;
                        perms = ps;
                        ops = op;
                        libs = lb;
                        render();
                    }
                });
            }
        });
    }

    private void render() {
        if (slot == null) {
            return;
        }
        slot.removeAllViews();
        if (app == null) {
            Card c = new Card(this, 18, 16);
            c.noPress();
            c.addView(T.text(this, "没有读到这个应用，可能已经卸载", 12.5f, T.WARN, false));
            slot.addView(c);
            return;
        }
        slot.addView(headCard());
        slot.addView(T.space(this, 12));
        slot.addView(opRow());
        slot.addView(T.space(this, 12));
        paintTabs();
        slot.addView(tabRow);
        slot.addView(T.space(this, 10));
        if (tab == 0) {
            slot.addView(infoCard());
        } else if (tab == 1) {
            slot.addView(compCard());
        } else if (tab == 2) {
            slot.addView(permCard());
        } else if (tab == 3) {
            slot.addView(opsCard());
        } else {
            slot.addView(libsCard());
        }
    }

    private void paintTabs() {
        tabRow.removeAllViews();
        String[] names = {"概要", "组件 " + comps.size(), "权限 " + perms.size(), "应用权限 " + ops.size(), "共享库 " + libs.size()};
        for (int i = 0; i < names.length; i++) {
            final int idx = i;
            TextView c = U.chip(this, names[i], tab == i ? T.ACCENT : T.DIM);
            c.setPadding(T.dp(this, 14), T.dp(this, 8), T.dp(this, 14), T.dp(this, 8));
            c.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    tab = idx;
                    render();
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            if (i > 0) {
                lp.leftMargin = T.dp(this, 8);
            }
            tabRow.addView(c, lp);
        }
    }

    private View headCard() {
        Card c = new Card(this, 22, 16);
        c.noPress();
        LinearLayout h = new LinearLayout(this);
        h.setGravity(Gravity.CENTER_VERTICAL);
        FrameLayout icon = new FrameLayout(this);
        icon.setLayoutParams(new LinearLayout.LayoutParams(T.dp(this, 52), T.dp(this, 52)));
        try {
            android.widget.ImageView iv = new android.widget.ImageView(this);
            iv.setImageDrawable(getPackageManager().getApplicationIcon(app.pkg));
            icon.addView(iv, new FrameLayout.LayoutParams(-1, -1));
        } catch (Throwable t) {
        }
        h.addView(icon);
        LinearLayout mid = new LinearLayout(this);
        mid.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(0, -2, 1f);
        mlp.leftMargin = T.dp(this, 12);
        mid.addView(T.one(T.text(this, app.name, 16, T.TEXT, true)));
        mid.addView(T.one(T.text(this, app.pkg, 10.5f, T.DIM, false)));
        LinearLayout tags = new LinearLayout(this);
        tags.setGravity(Gravity.CENTER_VERTICAL);
        tags.setPadding(0, T.dp(this, 6), 0, 0);
        tags.addView(U.chip(this, "v" + app.version, T.ACCENT));
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(-2, -2);
        tlp.leftMargin = T.dp(this, 6);
        tags.addView(U.chip(this, app.kind(), app.sys ? T.ACCENT2 : T.OK), tlp);
        if (!app.enabled) {
            LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(-2, -2);
            wlp.leftMargin = T.dp(this, 6);
            tags.addView(U.chip(this, "已停用", T.WARN), wlp);
        }
        mid.addView(tags);
        h.addView(mid, mlp);
        c.addView(h);
        return c;
    }

    private View opRow() {
        Card c = new Card(this, 18, 12);
        c.noPress();
        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);
        LinearLayout r1 = new LinearLayout(this);
        r1.setOrientation(LinearLayout.HORIZONTAL);
        r1.addView(op("打开", T.ACCENT, new Runnable() {
            @Override
            public void run() {
                launch();
            }
        }), weight());
        r1.addView(op("应用信息", T.ACCENT2, new Runnable() {
            @Override
            public void run() {
                details();
            }
        }), weight(1));
        r1.addView(op("导出安装包", T.ACCENT, new Runnable() {
            @Override
            public void run() {
                exportApk();
            }
        }), weight(1));
        wrap.addView(r1);
        LinearLayout r2 = new LinearLayout(this);
        r2.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(-1, -2);
        mp.topMargin = T.dp(this, 8);
        r2.addView(op("停止运行", T.WARN, new Runnable() {
            @Override
            public void run() {
                stop();
            }
        }), weight());
        r2.addView(op("清除数据", T.DANGER, new Runnable() {
            @Override
            public void run() {
                clear();
            }
        }), weight(1));
        wrap.addView(r2, mp);
        LinearLayout r3 = new LinearLayout(this);
        r3.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams mp2 = new LinearLayout.LayoutParams(-1, -2);
        mp2.topMargin = T.dp(this, 8);
        r3.addView(op("冻结应用", T.ACCENT2, new Runnable() {
            @Override
            public void run() {
                freeze();
            }
        }), weight());
        r3.addView(op("卸载", T.DANGER, new Runnable() {
            @Override
            public void run() {
                askUninstall();
            }
        }), weight(1));
        wrap.addView(r3, mp2);
        c.addView(wrap);
        return c;
    }

    private LinearLayout.LayoutParams weight() {
        return weight(0);
    }

    private LinearLayout.LayoutParams weight(int left) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f);
        lp.leftMargin = T.dp(this, left == 0 ? 0 : 8);
        return lp;
    }

    private View op(final String label, int color, final Runnable fn) {
        TextView t = T.text(this, label, 12.5f, color, true);
        t.setGravity(Gravity.CENTER);
        t.setPadding(0, T.dp(this, 10), 0, T.dp(this, 10));
        com.tyxy.kuai.ui.GlassBg g = com.tyxy.kuai.ui.GlassBg.card();
        g.radius = T.dp(this, 14);
        t.setBackground(g);
        t.setClickable(true);
        t.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                fn.run();
            }
        });
        return t;
    }

    private View infoCard() {
        Card c = new Card(this, 18, 12);
        c.noPress();
        LinearLayout v = new LinearLayout(this);
        v.setOrientation(LinearLayout.VERTICAL);
        kv(v, "版本", "v" + app.version + "（" + app.vcode + "）");
        kv(v, "标识", app.pkg);
        kv(v, "UID", String.valueOf(app.uid));
        kv(v, "SDK", "最低 " + app.minSdk + " · 目标 " + app.targetSdk);
        kv(v, "架构", app.abi == null || app.abi.length() == 0 ? "纯 Java" : app.abi);
        kv(v, "安装包", SysApps.size(app.size));
        kv(v, "安装时间", SysApps.format(app.first));
        kv(v, "更新时间", SysApps.format(app.last));
        kv(v, "组件", app.nAct + " 界面 · " + app.nSvc + " 服务 · " + app.nRec + " 广播 · " + app.nProv + " 提供者");
        kv(v, "运行状态", app.stopped ? "已被系统停止" : (app.enabled ? "正常" : "已停用"));
        LinearLayout br = new LinearLayout(this);
        br.setOrientation(LinearLayout.HORIZONTAL);
        br.setPadding(0, T.dp(this, 10), 0, 0);
        br.addView(U.button(this, "复制包名", false, T.ACCENT, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                copy(app.pkg);
            }
        }), weight());
        br.addView(U.button(this, "复制安装包路径", false, T.ACCENT2, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                copy(app.apk);
            }
        }), weight(1));
        v.addView(br);
        c.addView(v);
        return c;
    }

    private void kv(LinearLayout v, String k, String val) {
        LinearLayout r = new LinearLayout(this);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(0, T.dp(this, 5), 0, T.dp(this, 5));
        TextView key = T.text(this, k, 11, T.DIM, false);
        key.setLayoutParams(new LinearLayout.LayoutParams(T.dp(this, 64), -2));
        r.addView(key);
        r.addView(T.one(T.text(this, val == null ? "" : val, 12, T.TEXT, false)), new LinearLayout.LayoutParams(0, -2, 1f));
        v.addView(r);
    }

    private View compCard() {
        Card c = new Card(this, 18, 12);
        c.noPress();
        LinearLayout v = new LinearLayout(this);
        v.setOrientation(LinearLayout.VERTICAL);
        TextView tip = T.text(this, canToggle()
                ? "关闭组件后，系统不再向这个入口派发请求；改完立即生效，不需要重装。"
                : "当前只能看不能改。改组件需要 Root、Shizuku 或 Dhizuku 任一通道可用。", 10.5f, canToggle() ? T.DIM : T.WARN, false);
        tip.setPadding(0, 0, 0, T.dp(this, 8));
        v.addView(tip);
        String[] kinds = {"activity", "service", "receiver", "provider"};
        String[] heads = {"界面（Activity）", "服务（Service）", "广播（Receiver）", "内容提供者（Provider）"};
        for (int i = 0; i < kinds.length; i++) {
            List<SysApps.Comp> same = new ArrayList<>();
            for (SysApps.Comp x : comps) {
                if (kinds[i].equals(x.kind)) {
                    same.add(x);
                }
            }
            TextView h = T.text(this, heads[i] + " · " + same.size(), 12.5f, T.ACCENT2, true);
            h.setPadding(0, T.dp(this, 10), 0, T.dp(this, 4));
            v.addView(h);
            if (same.isEmpty()) {
                v.addView(T.text(this, "这一类没有组件", 10.5f, T.FAINT, false));
                continue;
            }
            int limit = expanded ? same.size() : Math.min(6, same.size());
            for (int k = 0; k < limit; k++) {
                v.addView(compRow(same.get(k)));
            }
            if (!expanded && same.size() > limit) {
                TextView more = T.text(this, "展开其余 " + (same.size() - limit) + " 项", 11, T.ACCENT, true);
                more.setPadding(0, T.dp(this, 6), 0, 0);
                more.setClickable(true);
                more.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View x) {
                        expanded = true;
                        render();
                    }
                });
                v.addView(more);
            }
        }
        c.addView(v);
        return c;
    }

    private View compRow(final SysApps.Comp x) {
        LinearLayout r = new LinearLayout(this);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(0, T.dp(this, 6), 0, T.dp(this, 6));
        LinearLayout mid = new LinearLayout(this);
        mid.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(0, -2, 1f);
        mid.addView(T.one(T.text(this, x.shortName(), 12.5f, T.TEXT, false)));
        String meta = SysApps.kindName(x.kind) + (x.exported ? " · 对外" : " · 内部");
        if (x.perm != null && x.perm.length() > 0) {
            meta = meta + " · " + x.perm;
        }
        mid.addView(T.one(T.text(this, meta, 10, T.FAINT, false)));
        r.addView(mid, mlp);
        final Switch sw = new Switch(this);
        sw.on(x.enabled);
        sw.usable(canToggle());
        sw.listen(new Switch.OnCheck() {
            @Override
            public void onCheck(final boolean on) {
                if (busy) {
                    return;
                }
                if (!canToggle()) {
                    sw.on(x.enabled);
                    toast("需要 Root、Shizuku 或 Dhizuku 才能改组件");
                    return;
                }
                busy = true;
                x.enabled = on;
                Task.io(new Runnable() {
                    @Override
                    public void run() {
                        final Priv.R r = SysApps.toggle(pkg, x.cls, on);
                        Task.ui(new Runnable() {
                            @Override
                            public void run() {
                                busy = false;
                                if (r.code >= 0) {
                                    toast(on ? "已启用" : "已停用");
                                    com.tyxy.kuai.data.Logs.write(com.tyxy.kuai.data.Logs.INFO, com.tyxy.kuai.data.Logs.S_SYS, pkg,
                                            (on ? "启用" : "停用") + "组件：" + x.cls);
                                } else {
                                    x.enabled = !on;
                                    sw.on(!on);
                                    toast(r.err == null || r.err.length() == 0 ? "系统拒绝了这次修改" : r.err);
                                }
                                render();
                            }
                        });
                    }
                });
            }
        });
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(T.dp(this, 42), T.dp(this, 24));
        slp.leftMargin = T.dp(this, 8);
        r.addView(sw, slp);
        return r;
    }

    private View opsCard() {
        Card c = new Card(this, 18, 12);
        c.noPress();
        LinearLayout v = new LinearLayout(this);
        v.setOrientation(LinearLayout.VERTICAL);
        v.addView(T.text(this, "应用权限（AppOps）" + ops.size() + " 项；点一下在允许与忽略之间切换。", 10.5f, T.DIM, false));
        if (ops.isEmpty()) {
            v.addView(T.space(this, 6));
            v.addView(T.text(this, canToggle() ? "这台设备读不到 AppOps 明细" : "读取 AppOps 需要 Root / Shizuku / Dhizuku 任一通道", 10.5f, T.FAINT, false));
        }
        for (int i = 0; i < ops.size(); i++) {
            final String code = ops.get(i)[0];
            String mode = ops.get(i)[1];
            LinearLayout r = new LinearLayout(this);
            r.setGravity(Gravity.CENTER_VERTICAL);
            r.setPadding(0, T.dp(this, 6), 0, T.dp(this, 6));
            LinearLayout mid = new LinearLayout(this);
            mid.setOrientation(LinearLayout.VERTICAL);
            mid.addView(T.one(T.text(this, code.replace('_', ' ').toLowerCase(Locale.CHINA), 12, T.TEXT, false)));
            mid.addView(T.one(T.text(this, code, 9.5f, T.FAINT, false)));
            r.addView(mid, new LinearLayout.LayoutParams(0, -2, 1f));
            boolean allowed = "allow".equalsIgnoreCase(mode);
            TextView chip = U.chip(this, "allow".equalsIgnoreCase(mode) ? "允许" : ("ignore".equalsIgnoreCase(mode) ? "忽略" : "默认"), allowed ? T.OK : T.FAINT);
            chip.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View w) {
                    flipOp(code);
                }
            });
            r.addView(chip);
            v.addView(r);
        }
        c.addView(v);
        return c;
    }

    private void flipOp(final String code) {
        if (busy) {
            return;
        }
        if (!canToggle()) {
            T.toast(this, "需要 Root / Shizuku / Dhizuku 任一通道");
            return;
        }
        String cur = "default";
        for (int i = 0; i < ops.size(); i++) {
            if (code.equals(ops.get(i)[0])) {
                cur = ops.get(i)[1];
                break;
            }
        }
        final String next = "allow".equalsIgnoreCase(cur) ? "ignore" : "allow";
        busy = true;
        Task.io(new Runnable() {
            @Override
            public void run() {
                final Priv.R r = SysApps.op(pkg, code, next);
                Task.ui(new Runnable() {
                    @Override
                    public void run() {
                        busy = false;
                        if (r.code < 0) {
                            T.toast(SysDetailActivity.this, "改不动：" + r.err);
                        }
                        load();
                    }
                });
            }
        });
    }

    private View libsCard() {
        Card c = new Card(this, 18, 12);
        c.noPress();
        LinearLayout v = new LinearLayout(this);
        v.setOrientation(LinearLayout.VERTICAL);
        v.addView(T.text(this, "这个应用加载的共享库；系统应用常依赖它们，缺库会在启动时直接崩。", 10.5f, T.DIM, false));
        if (libs.isEmpty()) {
            v.addView(T.space(this, 6));
            v.addView(T.text(this, "没有引用共享库", 10.5f, T.FAINT, false));
        }
        for (int i = 0; i < libs.size(); i++) {
            LinearLayout r = new LinearLayout(this);
            r.setGravity(Gravity.CENTER_VERTICAL);
            r.setPadding(0, T.dp(this, 7), 0, T.dp(this, 7));
            r.addView(T.text(this, libs.get(i), 11.5f, T.TEXT, false), new LinearLayout.LayoutParams(0, -2, 1f));
            v.addView(r);
        }
        c.addView(v);
        return c;
    }

    private View permCard() {
        Card c = new Card(this, 18, 12);
        c.noPress();
        LinearLayout v = new LinearLayout(this);
        v.setOrientation(LinearLayout.VERTICAL);
        v.addView(T.text(this, "声明了 " + perms.size() + " 项权限；状态为系统当前判定。", 10.5f, T.DIM, false));
        if (perms.isEmpty()) {
            v.addView(T.space(this, 6));
            v.addView(T.text(this, "这个应用没有声明权限", 10.5f, T.FAINT, false));
        }
        for (int i = 0; i < perms.size(); i++) {
            String p = perms.get(i);
            LinearLayout r = new LinearLayout(this);
            r.setGravity(Gravity.CENTER_VERTICAL);
            r.setPadding(0, T.dp(this, 6), 0, T.dp(this, 6));
            LinearLayout mid = new LinearLayout(this);
            mid.setOrientation(LinearLayout.VERTICAL);
            mid.addView(T.one(T.text(this, shortPerm(p), 12, T.TEXT, false)));
            mid.addView(T.one(T.text(this, p, 9.5f, T.FAINT, false)));
            r.addView(mid, new LinearLayout.LayoutParams(0, -2, 1f));
            boolean ok = SysApps.granted(this, pkg, p);
            r.addView(U.chip(this, ok ? "已授予" : "未授予", ok ? T.OK : T.FAINT));
            v.addView(r);
        }
        c.addView(v);
        return c;
    }

    private String shortPerm(String p) {
        if (p == null) {
            return "";
        }
        int i = p.lastIndexOf('.');
        return i >= 0 ? p.substring(i + 1) : p;
    }

    private boolean canToggle() {
        return Priv.rootReady() || Priv.szGranted() || Priv.dzGranted();
    }

    private void freeze() {
        if (busy || app == null) {
            return;
        }
        if (!canToggle()) {
            T.toast(this, "需要 Root / Shizuku / Dhizuku 任一通道");
            return;
        }
        final boolean target = !app.enabled;
        busy = true;
        Task.io(new Runnable() {
            @Override
            public void run() {
                final Priv.R r = SysApps.freeze(pkg, target);
                Task.ui(new Runnable() {
                    @Override
                    public void run() {
                        busy = false;
                        if (r.code < 0) {
                            T.toast(SysDetailActivity.this, "没成功：" + r.err);
                        } else {
                            T.toast(SysDetailActivity.this, target ? "已解冻" : "已冻结");
                        }
                        load();
                    }
                });
            }
        });
    }

    private void askUninstall() {
        if (busy || app == null) {
            return;
        }
        final boolean sys = app.sys;
        android.app.AlertDialog d = new android.app.AlertDialog.Builder(this)
                .setTitle("卸载 " + app.name + "？")
                .setMessage(sys ? "这是系统应用，卸载可能影响系统功能。仅移除当前用户（--user 0）的安装，系统分区里的包还在，重启后可能恢复。"
                        : "会连同应用数据一起删除，不可恢复。")
                .setNegativeButton("取消", null)
                .setPositiveButton("卸载", new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface di, int w) {
                        doUninstall();
                    }
                })
                .create();
        d.show();
    }

    private void doUninstall() {
        if (!canToggle()) {
            T.toast(this, "卸载系统应用需要 Root / Shizuku / Dhizuku 任一通道");
            return;
        }
        busy = true;
        Task.io(new Runnable() {
            @Override
            public void run() {
                final Priv.R r = SysApps.uninstall(pkg);
                Task.ui(new Runnable() {
                    @Override
                    public void run() {
                        busy = false;
                        if (r.code < 0) {
                            T.toast(SysDetailActivity.this, "卸载失败：" + r.err);
                            return;
                        }
                        T.toast(SysDetailActivity.this, "已卸载");
                        finish();
                    }
                });
            }
        });
    }

    private void launch() {
        try {
            Intent i = getPackageManager().getLaunchIntentForPackage(pkg);
            if (i == null) {
                toast("这个应用没有可打开的界面");
                return;
            }
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (Throwable t) {
            toast("打不开：" + t.getClass().getSimpleName());
        }
    }

    private void details() {
        try {
            Intent i = new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + pkg));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (Throwable t) {
            toast("系统没有提供这个入口");
        }
    }

    private void exportApk() {
        if (app.apk == null || app.apk.length() == 0) {
            toast("读不到安装包路径");
            return;
        }
        Task.io(new Runnable() {
            @Override
            public void run() {
                String err = null;
                File out = null;
                try {
                    File src = new File(app.apk);
                    File dir = new File(getExternalCacheDir() == null ? getCacheDir() : getExternalCacheDir(), "export");
                    if (!dir.exists()) {
                        dir.mkdirs();
                    }
                    out = new File(dir, (app.name + "-" + app.version + ".apk").replaceAll("[\\\\/:*?\"<>|]", "_"));
                    FileInputStream in = new FileInputStream(src);
                    FileOutputStream os = new FileOutputStream(out);
                    byte[] b = new byte[65536];
                    int n;
                    while ((n = in.read(b)) > 0) {
                        os.write(b, 0, n);
                    }
                    in.close();
                    os.close();
                } catch (Throwable t) {
                    err = t.getMessage() == null ? "导出失败" : t.getMessage();
                }
                final String e = err;
                final File f = out;
                Task.ui(new Runnable() {
                    @Override
                    public void run() {
                        if (e != null) {
                            toast(e);
                            return;
                        }
                        Intent i = new Intent(Intent.ACTION_SEND);
                        i.setType("application/vnd.android.package-archive");
                        i.putExtra(Intent.EXTRA_STREAM, com.tyxy.kuai.service.KqFiles.uri(f));
                        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                        try {
                            startActivity(Intent.createChooser(i, "导出安装包"));
                        } catch (Throwable t) {
                            toast("没有能接收安装包的应用");
                        }
                    }
                });
            }
        });
    }

    private void stop() {
        if (!canToggle()) {
            toast("停止运行需要特权通道");
            return;
        }
        Task.io(new Runnable() {
            @Override
            public void run() {
                final Priv.R r = Priv.exec("am force-stop " + pkg, null, 15000);
                Task.ui(new Runnable() {
                    @Override
                    public void run() {
                        toast(r.code >= 0 ? "已请求停止" : (r.err == null ? "停止失败" : r.err));
                    }
                });
            }
        });
    }

    private void clear() {
        final android.app.AlertDialog.Builder b = new android.app.AlertDialog.Builder(this);
        b.setTitle("清除 " + app.name + " 的数据？");
        b.setMessage("会把它的设置、登录状态和本地文件一起删除，应用本身保留。这个操作不可撤销。");
        b.setNegativeButton("取消", null);
        b.setPositiveButton("清除", new android.content.DialogInterface.OnClickListener() {
            @Override
            public void onClick(android.content.DialogInterface d, int w) {
                if (!canToggle()) {
                    toast("清除数据需要特权通道");
                    return;
                }
                Task.io(new Runnable() {
                    @Override
                    public void run() {
                        final Priv.R r = Priv.exec("pm clear " + pkg, null, 20000);
                        Task.ui(new Runnable() {
                            @Override
                            public void run() {
                                toast(r.code >= 0 ? "已清除数据" : (r.err == null ? "清除失败" : r.err));
                            }
                        });
                    }
                });
            }
        });
        b.show();
    }

    private void copy(String s) {
        try {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            cm.setPrimaryClip(ClipData.newPlainText("kq", s));
            toast("已复制");
        } catch (Throwable t) {
            toast("复制失败");
        }
    }
}
