package com.tyxy.kuai;

import android.app.ProgressDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.tyxy.kuai.core.Task;
import com.tyxy.kuai.data.AppSet;
import com.tyxy.kuai.data.Installer;
import com.tyxy.kuai.ui.Card;
import com.tyxy.kuai.ui.GlassBg;
import com.tyxy.kuai.ui.KqAct;
import com.tyxy.kuai.ui.Switch;
import com.tyxy.kuai.ui.T;
import com.tyxy.kuai.ui.U;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class BundleActivity extends KqAct {

    public static final int POLICY_NONE = 0;
    public static final int POLICY_DECLARED = 1;
    public static final int POLICY_TRUST = 2;

    private final List<AppSet.Item> items = new ArrayList<>();
    private LinearLayout col;
    private LinearLayout listBox;
    private TextView setSig;
    private AppSet.Sig bundleSig;
    private TextView count;
    private String filePath;
    private String loadError = "";
    private int policy = POLICY_DECLARED;
    private final TextView[] chips = new TextView[3];
    private static final String[][] POLICIES = {
            {"不自动授权", "装完自己去权限中心逐项开"},
            {"按需授予", "只开它声明的那些权限"},
            {"全量信任", "整包信任，后续新权限自动生效"}
    };

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        filePath = getIntent() == null ? null : getIntent().getStringExtra("path");
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.addView(top("应用集导入", true));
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
        Card head = new Card(this, 24, 16);
        head.noPress();
        LinearLayout hv = new LinearLayout(this);
        hv.setOrientation(LinearLayout.VERTICAL);
        LinearLayout h = new LinearLayout(this);
        h.setGravity(Gravity.CENTER_VERTICAL);
        h.addView(T.text(this, "应用集", 16, T.TEXT, true), new LinearLayout.LayoutParams(0, -2, 1f));
        count = U.chip(this, "读取中", T.ACCENT);
        h.addView(count);
        hv.addView(h);
        TextView s = T.text(this, "一个 zip 里放多个 .kqpg，勾选要装的，装完按策略自动配权限。", 11, T.DIM, false);
        s.setPadding(0, T.dp(this, 6), 0, 0);
        hv.addView(s);
        setSig = T.text(this, "", 11, T.DIM, false);
        setSig.setPadding(0, T.dp(this, 6), 0, 0);
        hv.addView(setSig);
        head.addView(hv);
        col.addView(head);
        col.addView(T.space(this, 12));
        listBox = new LinearLayout(this);
        listBox.setOrientation(LinearLayout.VERTICAL);
        col.addView(listBox, new LinearLayout.LayoutParams(-1, -2));
        load();
    }

    private void load() {
        if (filePath == null || filePath.length() == 0) {
            loadError = "没有拿到文件";
            renderList();
            return;
        }
        items.clear();
        if (listBox != null) {
            listBox.removeAllViews();
            listBox.addView(T.text(this, "正在解压并检查每个包…", 12, T.DIM, false));
        }
        final File f = new File(filePath);
        Task.io(new Runnable() {
            @Override
            public void run() {
                List<AppSet.Item> got;
                String e = "";
                AppSet.Sig sg = null;
                try {
                    sg = AppSet.verify(f);
                    got = AppSet.scan(f, KqApp.app.installer);
                } catch (Throwable t) {
                    got = new java.util.ArrayList<>();
                    e = t.getMessage() == null ? "读取失败" : t.getMessage();
                }
                final List<AppSet.Item> r = got;
                final AppSet.Sig fsg = sg;
                final String err = e;
                Task.ui(new Runnable() {
                    @Override
                    public void run() {
                        items.clear();
                        items.addAll(r);
                        bundleSig = fsg;
                        paintSig();
                        if (err.length() > 0) {
                            loadError = err;
                        } else {
                            loadError = r.isEmpty() ? "这个 zip 里没有 .kqpg 文件" : "";
                        }
                        renderList();
                    }
                });
            }
        });
    }

    private void paintSig() {
        if (setSig == null) {
            return;
        }
        AppSet.Sig g = bundleSig;
        if (g == null) {
            setSig.setText("");
            return;
        }
        int signed = 0;
        int bad = 0;
        for (AppSet.Item it : items) {
            if (it.pv == null || it.pv.sig == null) {
                continue;
            }
            if (it.pv.sig.present && it.pv.sig.valid) {
                signed++;
            } else if (it.pv.sig.present) {
                bad++;
            }
        }
        String tail = " · 成员 " + signed + " 已签 / " + (items.size() - signed - bad) + " 未签" + (bad > 0 ? " / " + bad + " 异常" : "");
        setSig.setText(g.label() + tail + (g.valid || !g.present ? "" : "\n" + g.reason));
        setSig.setTextColor(g.present && !g.valid ? T.DANGER : g.valid ? T.OK : T.DIM);
    }

    private void renderList() {
        if (listBox == null) {
            return;
        }
        listBox.removeAllViews();
        if (count != null) {
            count.setText(items.size() + " 个");
        }
        if (items.isEmpty()) {
            TextView t = T.text(this, loadError.length() == 0 ? "没有可安装的包" : loadError, 12, T.WARN, false);
            t.setGravity(Gravity.CENTER);
            t.setPadding(0, T.dp(this, 24), 0, T.dp(this, 24));
            listBox.addView(t, new LinearLayout.LayoutParams(-1, -2));
            return;
        }
        LinearLayout tools = new LinearLayout(this);
        tools.setGravity(Gravity.CENTER_VERTICAL);
        tools.addView(U.button(this, "全选", false, T.ACCENT, new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                for (AppSet.Item it : items) {
                    it.on = it.file != null;
                }
                renderList();
            }
        }), new LinearLayout.LayoutParams(0, -2, 1f));
        tools.addView(T.space(this, 8));
        tools.addView(U.button(this, "全不选", false, T.DIM, new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                for (AppSet.Item it : items) {
                    it.on = false;
                }
                renderList();
            }
        }), new LinearLayout.LayoutParams(0, -2, 1f));
        listBox.addView(tools, new LinearLayout.LayoutParams(-1, -2));
        listBox.addView(T.space(this, 10));
        for (AppSet.Item it : items) {
            listBox.addView(row(it), new LinearLayout.LayoutParams(-1, -2));
            listBox.addView(T.space(this, 8));
        }
        listBox.addView(T.space(this, 4));
        listBox.addView(policyCard());
        listBox.addView(T.space(this, 12));
        listBox.addView(U.button(this, "开始安装", true, T.ACCENT, new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                start();
            }
        }), new LinearLayout.LayoutParams(-1, -2));
    }

    private View row(final AppSet.Item it) {
        Card c = new Card(this, 20, 12);
        c.setClickable(it.file != null);
        LinearLayout h = new LinearLayout(this);
        h.setGravity(Gravity.CENTER_VERTICAL);
        String name = it.pv == null ? it.path : it.pv.spec.name;
        String sub;
        if (it.pv == null) {
            sub = "读不出来：" + it.error;
        } else {
            sub = "v" + it.pv.spec.version + " · " + (it.pv.spec.type.equals("native") ? "原生" : "Web")
                    + " · " + it.pv.spec.perms.size() + " 权限" + (it.pv.update ? " · 覆盖" : " · 新装");
        }
        h.addView(U.appIcon(this, it.pv == null ? "" : it.pv.spec.iconPath(), name, 40));
        LinearLayout mid = new LinearLayout(this);
        mid.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(0, -2, 1f);
        mlp.leftMargin = T.dp(this, 11);
        mid.addView(T.one(T.text(this, name, 13.5f, T.TEXT, true)));
        TextView sv = T.text(this, sub, 10.5f, it.pv == null ? T.DANGER : T.DIM, false);
        sv.setPadding(0, T.dp(this, 3), 0, 0);
        mid.addView(sv);
        h.addView(mid, mlp);
        final Switch sw = new Switch(this);
        sw.on(it.on);
        sw.usable(it.file != null);
        sw.listen(new Switch.OnCheck() {
            @Override
            public void onCheck(boolean val) {
                it.on = val;
            }
        });
        h.addView(sw, new LinearLayout.LayoutParams(T.dp(this, 44), T.dp(this, 24)));
        c.addView(h);
        if (it.file != null) {
            c.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    it.on = !it.on;
                    sw.set(it.on, true, false);
                }
            });
        }
        return c;
    }

    private View policyCard() {
        Card c = new Card(this, 22, 14);
        c.noPress();
        LinearLayout v = new LinearLayout(this);
        v.setOrientation(LinearLayout.VERTICAL);
        v.addView(T.text(this, "装完怎么给权限", 13.5f, T.TEXT, true));
        TextView s = T.text(this, "只影响这次导入的程序，之后仍可在权限中心单独调整。", 10.5f, T.DIM, false);
        s.setPadding(0, T.dp(this, 4), 0, T.dp(this, 8));
        v.addView(s);
        for (int i = 0; i < POLICIES.length; i++) {
            final int idx = i;
            LinearLayout h = new LinearLayout(this);
            h.setGravity(Gravity.CENTER_VERTICAL);
            h.setPadding(0, T.dp(this, 6), 0, T.dp(this, 6));
            final TextView mark = T.text(this, policy == i ? "●" : "○", 15, policy == i ? T.ACCENT : T.FAINT, true);
            h.addView(mark);
            LinearLayout mid = new LinearLayout(this);
            mid.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(0, -2, 1f);
            mlp.leftMargin = T.dp(this, 10);
            mid.addView(T.one(T.text(this, POLICIES[i][0], 12.5f, T.TEXT, true)));
            TextView d = T.text(this, POLICIES[i][1], 10, T.FAINT, false);
            d.setPadding(0, T.dp(this, 2), 0, 0);
            mid.addView(d);
            h.addView(mid, mlp);
            h.setClickable(true);
            h.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View x) {
                    policy = idx;
                    renderList();
                }
            });
            v.addView(h);
        }
        c.addView(v);
        return c;
    }

    private void start() {
        final List<AppSet.Item> picked = new ArrayList<>();
        for (AppSet.Item it : items) {
            if (it.on && it.file != null) {
                picked.add(it);
            }
        }
        if (picked.isEmpty()) {
            toast("先勾选要装的包");
            return;
        }
        if (bundleSig != null && bundleSig.present && !bundleSig.valid) {
            new android.app.AlertDialog.Builder(this)
                    .setTitle("这份应用集签名异常")
                    .setMessage(bundleSig.reason + "\n\n继续装的话，成员包会各自按自己的签名走：签名对不上的会被拒，换签名的会单独弹确认。")
                    .setNegativeButton("取消", null)
                    .setPositiveButton("继续", new android.content.DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(android.content.DialogInterface d, int w) {
                            run(picked);
                        }
                    })
                    .show();
            return;
        }
        run(picked);
    }

    private void run(final List<AppSet.Item> picked) {
        final ProgressDialog pd = new ProgressDialog(this);
        pd.setMessage("正在安装 0/" + picked.size());
        pd.setCancelable(false);
        pd.show();
        final int mode = policy;
        Task.serial(new Runnable() {
            @Override
            public void run() {
                final StringBuilder good = new StringBuilder();
                final StringBuilder bad = new StringBuilder();
                int ok = 0;
                int fail = 0;
                for (int i = 0; i < picked.size(); i++) {
                    final AppSet.Item it = picked.get(i);
                    final int step = i + 1;
                    Task.ui(new Runnable() {
                        @Override
                        public void run() {
                            pd.setMessage("正在安装 " + step + "/" + picked.size());
                        }
                    });
                    try {
                        Installer.Result r = KqApp.app.installer.install(it.file);
                        applyPolicy(r.spec, mode);
                        ok++;
                        good.append("· ").append(r.spec.name).append("  v").append(r.spec.version).append('\n');
                    } catch (com.tyxy.kuai.data.Sign.Mismatch t) {
                        fail++;
                        String n = it.pv == null ? it.path : it.pv.spec.name;
                        bad.append("· ").append(n).append("  未通过签名校验，已跳过，可单独安装并确认来源\n");
                    } catch (Throwable t) {
                        fail++;
                        String n = it.pv == null ? it.path : it.pv.spec.name;
                        bad.append("· ").append(n).append("  ").append(t.getMessage() == null ? "安装失败" : t.getMessage()).append('\n');
                    }
                    if (it.file != null) {
                        it.file.delete();
                    }
                }
                final int fok = ok;
                final int ffail = fail;
                Task.ui(new Runnable() {
                    @Override
                    public void run() {
                        try {
                            pd.dismiss();
                        } catch (Throwable ignored) {
                        }
                        StringBuilder sb = new StringBuilder();
                        sb.append("成功 ").append(fok).append(" 个，失败 ").append(ffail).append(" 个\n");
                        if (good.length() > 0) {
                            sb.append("\n已安装\n").append(good);
                        }
                        if (bad.length() > 0) {
                            sb.append("\n失败\n").append(bad);
                        }
                        if (mode == POLICY_DECLARED) {
                            sb.append("\n权限已按声明开好，缺少的系统权限仍需给框架本体授权。");
                        } else if (mode == POLICY_TRUST) {
                            sb.append("\n已设为信任此应用，后续新权限自动生效。");
                        } else {
                            sb.append("\n没有自动授权，去权限中心逐项开。");
                        }
                        new android.app.AlertDialog.Builder(BundleActivity.this)
                                .setTitle("应用集安装完成")
                                .setMessage(sb.toString())
                                .setPositiveButton("完成", new android.content.DialogInterface.OnClickListener() {
                                    @Override
                                    public void onClick(android.content.DialogInterface d, int w) {
                                        finish();
                                    }
                                })
                                .show();
                    }
                });
            }
        });
    }

    private void applyPolicy(com.tyxy.kuai.data.Spec s, int mode) {
        if (s == null) {
            return;
        }
        if (mode == POLICY_TRUST) {
            KqApp.app.gate.trust(s);
            return;
        }
        if (mode == POLICY_DECLARED) {
            for (String k : s.perms) {
                try {
                    KqApp.app.gate.set(s.id, k, true);
                } catch (Throwable ignored) {
                }
            }
        }
    }
}
