package com.tyxy.kuai.page;

import android.content.Intent;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.tyxy.kuai.DetailActivity;
import com.tyxy.kuai.ProgramRouterActivity;
import com.tyxy.kuai.KqApp;
import com.tyxy.kuai.data.Spec;
import com.tyxy.kuai.perm.Catalog;
import com.tyxy.kuai.perm.Snap;
import com.tyxy.kuai.perm.HostPerms;
import com.tyxy.kuai.perm.PermDef;
import com.tyxy.kuai.priv.Priv;
import com.tyxy.kuai.runtime.NativeProgramActivity;
import com.tyxy.kuai.runtime.WebProgramActivity;
import com.tyxy.kuai.ui.Card;
import com.tyxy.kuai.ui.GlassBg;
import com.tyxy.kuai.ui.KqAct;
import com.tyxy.kuai.ui.T;
import com.tyxy.kuai.ui.U;

import java.util.List;

public class HomeView extends P {

    private android.widget.EditText search;
    private LinearLayout listBox;
    private TextView countView;
    private String q = "";

    public HomeView(KqAct a) {
        super(a);
        refresh();
    }

    @Override
    protected void render() {
        col.removeAllViews();
        List<Spec> apps = KqApp.app.installer.list();
        int granted = 0;
        for (Spec s : apps) {
            granted += KqApp.app.gate.count(s.id);
        }
        if (!com.tyxy.kuai.data.Sign.selfOfficial(act)) {
            col.addView(repackage());
            col.addView(T.space(act, 12));
        }
        col.addView(hero(apps.size(), granted));
        col.addView(T.space(act, 14));
        col.addView(quick());
        col.addView(T.space(act, 12));
        col.addView(privStrip());
        int missing = 0;
        for (PermDef d : Catalog.all()) {
            try {
                if (!Snap.sure(act, d)) {
                    missing++;
                }
            } catch (Throwable ignored) {
            }
        }
        if (missing > 0) {
            col.addView(T.space(act, 12));
            col.addView(tip(missing));
        }
        LinearLayout head = new LinearLayout(act);
        head.setGravity(Gravity.CENTER_VERTICAL);
        TextView sec = U.section(act, "已安装快程序");
        head.addView(sec, new LinearLayout.LayoutParams(0, -2, 1f));
        countView = T.text(act, apps.size() + " 个", 11, T.FAINT, false);
        TextView add = T.text(act, "＋ 新建", 11, T.ACCENT, true);
        add.setPadding(T.dp(act, 10), T.dp(act, 4), T.dp(act, 10), T.dp(act, 4));
        GlassBg ag = GlassBg.accent(T.ACCENT);
        ag.radius = T.dp(act, 11);
        add.setBackground(ag);
        add.setClickable(true);
        add.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                newProgram();
            }
        });
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(-2, -2);
        alp.rightMargin = T.dp(act, 10);
        head.addView(add, alp);
        head.addView(countView);
        col.addView(head);
        if (apps.isEmpty()) {
            col.addView(empty(), new LinearLayout.LayoutParams(-1, -2));
            return;
        }
        search = U.field(act, "搜索名称、包名、作者");
        search.setText(q);
        search.addTextChangedListener(new android.text.TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void onTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void afterTextChanged(android.text.Editable e) {
                q = e == null ? "" : e.toString().trim();
                fill();
            }
        });
        col.addView(U.searchBox(act, search), new LinearLayout.LayoutParams(-1, -2));
        col.addView(T.space(act, 10));
        listBox = new LinearLayout(act);
        listBox.setOrientation(LinearLayout.VERTICAL);
        col.addView(listBox, new LinearLayout.LayoutParams(-1, -2));
        fill();
    }

    private void fill() {
        if (listBox == null) {
            return;
        }
        listBox.removeAllViews();
        List<Spec> all = KqApp.app.installer.list();
        java.util.ArrayList<Spec> hit = new java.util.ArrayList<>();
        String k = q == null ? "" : q.toLowerCase();
        int hidden = 0;
        for (Spec s : all) {
            if (com.tyxy.kuai.data.Reg.hidden(s.id)) {
                hidden++;
                continue;
            }
            if (k.length() == 0) {
                hit.add(s);
                continue;
            }
            String hay = ((s.name == null ? "" : s.name) + " " + (s.id == null ? "" : s.id) + " "
                    + (s.author == null ? "" : s.author) + " " + (s.category == null ? "" : s.category)).toLowerCase();
            if (hay.contains(k)) {
                hit.add(s);
            }
        }
        java.util.Collections.sort(hit, new java.util.Comparator<Spec>() {
            @Override
            public int compare(Spec a, Spec b) {
                if (a.lastRun != b.lastRun) {
                    return a.lastRun > b.lastRun ? -1 : 1;
                }
                String x = a.name == null ? "" : a.name;
                String y = b.name == null ? "" : b.name;
                return x.compareToIgnoreCase(y);
            }
        });
        if (countView != null) {
            countView.setText((k.length() == 0 ? hit.size() + " 个" : hit.size() + " / " + (all.size() - hidden)) + (hidden > 0 ? " · 隐藏 " + hidden : ""));
        }
        if (hit.isEmpty()) {
            TextView t = T.text(act, "没有匹配「" + q + "」的快程序", 12, T.FAINT, false);
            t.setGravity(Gravity.CENTER);
            t.setPadding(0, T.dp(act, 22), 0, T.dp(act, 22));
            listBox.addView(t, new LinearLayout.LayoutParams(-1, -2));
            return;
        }
        int i = 0;
        for (Spec s : hit) {
            listBox.addView(appRow(s), new LinearLayout.LayoutParams(-1, -2));
            listBox.addView(T.space(act, 10));
            i++;
            if (i >= 60) {
                break;
            }
        }
    }

    private View repackage() {
        Card c = new Card(act, 18, 14);
        c.noPress();
        com.tyxy.kuai.ui.GlassBg g = com.tyxy.kuai.ui.GlassBg.card();
        g.radius = T.dp(act, 18);
        g.top = T.alpha(T.DANGER, 46);
        g.bottom = T.alpha(T.DANGER, 12);
        g.strokeTop = T.alpha(T.DANGER, 120);
        g.strokeBottom = T.alpha(T.DANGER, 30);
        c.setBackground(g);
        c.bg = g;
        LinearLayout v = new LinearLayout(act);
        v.setOrientation(LinearLayout.VERTICAL);
        v.addView(T.text(act, "框架本体签名与官方不一致", 13.5f, T.DANGER, true));
        String cert = com.tyxy.kuai.data.Sign.selfCert(act);
        TextView s = T.text(act, "这份安装包的签名不是官方证书，可能被重新打包过。当前证书 " + (cert.length() > 16 ? cert.substring(0, 16) + "…" : cert), 11, T.DIM, false);
        s.setPadding(0, T.dp(act, 6), 0, 0);
        v.addView(s);
        c.addView(v);
        return c;
    }

    private View privStrip() {
        boolean d = Priv.dzGranted();
        boolean s = Priv.szGranted();
        boolean r = Priv.rootReady();
        Card c = new Card(act, 20, 13);
        c.noPress();
        LinearLayout h = new LinearLayout(act);
        h.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout v = new LinearLayout(act);
        v.setOrientation(LinearLayout.VERTICAL);
        v.addView(T.text(act, "特权通道", 12.5f, T.TEXT, true));
        LinearLayout chips = new LinearLayout(act);
        chips.setPadding(0, T.dp(act, 5), 0, 0);
        chips.addView(U.chip(act, "Root " + (r ? "✓" : "×"), r ? T.OK : T.FAINT));
        LinearLayout.LayoutParams c1 = new LinearLayout.LayoutParams(-2, -2);
        c1.leftMargin = T.dp(act, 5);
        chips.addView(U.chip(act, "Shizuku " + (s ? "✓" : "×"), s ? T.OK : T.FAINT), c1);
        LinearLayout.LayoutParams c2 = new LinearLayout.LayoutParams(-2, -2);
        c2.leftMargin = T.dp(act, 5);
        chips.addView(U.chip(act, "Dhizuku " + (d ? "✓" : "×"), d ? T.OK : T.FAINT), c2);
        v.addView(chips);
        LinearLayout.LayoutParams vlp = new LinearLayout.LayoutParams(0, -2, 1f);
        vlp.rightMargin = T.dp(act, 8);
        h.addView(v, vlp);
        h.addView(U.button(act, d ? "已授权" : (Priv.dzInstalled() ? "申请 Dhizuku" : "获取 Dhizuku"), !d, d ? T.OK : T.WARN, new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                if (Priv.dzGranted()) {
                    act.startActivity(new android.content.Intent(act, com.tyxy.kuai.PrivActivity.class));
                    return;
                }
                if (!Priv.dzInstalled()) {
                    act.startActivity(new android.content.Intent(act, com.tyxy.kuai.PrivActivity.class));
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
        }));
        c.addView(h);
        return c;
    }

    private View tip(final int missing) {
        Card c = new Card(act, 20, 13);
        c.setClickable(true);
        c.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (act instanceof com.tyxy.kuai.MainActivity) {
                    ((com.tyxy.kuai.MainActivity) act).go(1);
                }
            }
        });
        LinearLayout h = new LinearLayout(act);
        h.setGravity(Gravity.CENTER_VERTICAL);
        View tile = U.tile(act, com.tyxy.kuai.ui.Glyph.SHIELD, T.WARN, 28);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(T.dp(act, 28), T.dp(act, 28));
        h.addView(tile, tlp);
        LinearLayout v = new LinearLayout(act);
        v.setOrientation(LinearLayout.VERTICAL);
        TextView s = T.text(act, "框架本体还有 " + missing + " 项权限没给", 12.5f, T.TEXT, true);
        v.addView(s);
        TextView d = T.text(act, "系统权限必须先给框架，快程序才能逐项放行", 10, T.DIM, false);
        d.setPadding(0, T.dp(act, 2), 0, 0);
        d.setMaxLines(2);
        v.addView(d);
        LinearLayout.LayoutParams vlp = new LinearLayout.LayoutParams(0, -2, 1f);
        vlp.leftMargin = T.dp(act, 10);
        vlp.rightMargin = T.dp(act, 8);
        h.addView(v, vlp);
        TextView go = T.text(act, "去授权", 11.5f, T.ACCENT, true);
        go.setSingleLine(true);
        GlassBg gb = GlassBg.accent(T.ACCENT);
        gb.radius = T.dp(act, 12);
        go.setPadding(T.dp(act, 11), T.dp(act, 6), T.dp(act, 11), T.dp(act, 6));
        go.setBackground(gb);
        h.addView(go, new LinearLayout.LayoutParams(-2, -2));
        c.addView(h);
        return c;
    }

    private View hero(int n, int granted) {
        Card c = new Card(act, 28, 20);
        GlassBg g = GlassBg.card();
        g.radius = T.dp(act, 28);
        g.top = T.alpha(T.ACCENT, 54);
        g.bottom = T.alpha(T.ACCENT2, 18);
        g.strokeTop = T.alpha(T.ACCENT, 130);
        g.strokeBottom = T.alpha(T.ACCENT2, 40);
        c.setBackground(g);
        c.bg = g;
        c.noPress();
        LinearLayout v = new LinearLayout(act);
        v.setOrientation(LinearLayout.VERTICAL);
        TextView tag = T.text(act, "QUICK  PROGRAM  FRAMEWORK", 9.5f, T.alpha(0xFFFFFFFF, 160), true);
        tag.setLetterSpacing(0.18f);
        v.addView(tag);
        TextView big = T.text(act, String.valueOf(n), 46, 0xFFFFFFFF, true);
        big.setPadding(0, T.dp(act, 10), 0, 0);
        v.addView(big);
        TextView lb = T.text(act, "个快程序运行在这个框架里", 12.5f, T.alpha(0xFFFFFFFF, 200), false);
        v.addView(lb);
        LinearLayout stats = new LinearLayout(act);
        stats.setOrientation(LinearLayout.HORIZONTAL);
        stats.setPadding(0, T.dp(act, 16), 0, 0);
        stats.addView(stat("已授权", granted + " 项"), new LinearLayout.LayoutParams(0, -2, 1f));
        stats.addView(stat("权限项", Catalog.count() + " 项"), new LinearLayout.LayoutParams(0, -2, 1f));
        stats.addView(stat("特权", Priv.rootReady() ? "ROOT" : (Priv.szGranted() ? "SHELL" : (Priv.dzGranted() ? "DEVICE" : "普通"))), new LinearLayout.LayoutParams(0, -2, 1f));
        v.addView(stats);
        c.addView(v);
        return c;
    }

    private View stat(String k, String v) {
        LinearLayout l = new LinearLayout(act);
        l.setOrientation(LinearLayout.VERTICAL);
        TextView t1 = T.text(act, v, 14, 0xFFFFFFFF, true);
        TextView t2 = T.text(act, k, 10, T.alpha(0xFFFFFFFF, 150), false);
        t2.setPadding(0, T.dp(act, 2), 0, 0);
        l.addView(t1);
        l.addView(t2);
        return l;
    }

    private View quick() {
        LinearLayout row = new LinearLayout(act);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.addView(quickItem("权限中心", "统一管理", 5, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (act instanceof com.tyxy.kuai.MainActivity) {
                    ((com.tyxy.kuai.MainActivity) act).go(1);
                }
            }
        }), new LinearLayout.LayoutParams(0, -2, 1f));
        row.addView(T.space(act, 10));
        row.addView(quickItem("导入程序", "安装包", 2, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (act instanceof com.tyxy.kuai.MainActivity) {
                    ((com.tyxy.kuai.MainActivity) act).go(2);
                }
            }
        }), new LinearLayout.LayoutParams(0, -2, 1f));
        row.addView(T.space(act, 10));
        row.addView(quickItem("特权通道", Priv.rootReady() ? "Root 可用" : (Priv.szGranted() ? "Shizuku" : (Priv.dzGranted() ? "Dhizuku" : "Root/Shizuku")), 4, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                act.startActivity(new Intent(act, com.tyxy.kuai.PrivActivity.class));
            }
        }), new LinearLayout.LayoutParams(0, -2, 1f));
        return row;
    }

    private View quickItem(String title, String sub, int idx, View.OnClickListener l) {
        Card c = new Card(act, 20, 14);
        c.setClickable(true);
        c.setOnClickListener(l);
        int color = idx == 5 ? T.ACCENT : idx == 4 ? T.ACCENT2 : T.WARN;
        LinearLayout v = new LinearLayout(act);
        v.setOrientation(LinearLayout.VERTICAL);
        View tile = U.tile(act, idx == 5 ? com.tyxy.kuai.ui.Glyph.GRID : idx == 4 ? com.tyxy.kuai.ui.Glyph.SHIELD : com.tyxy.kuai.ui.Glyph.BOX, color, 30);
        v.addView(tile);
        TextView t = T.text(act, title, 13.5f, T.TEXT, true);
        t.setPadding(0, T.dp(act, 10), 0, 0);
        v.addView(t);
        TextView s = T.text(act, sub, 10.5f, T.DIM, false);
        s.setPadding(0, T.dp(act, 2), 0, 0);
        s.setSingleLine(true);
        s.setEllipsize(android.text.TextUtils.TruncateAt.END);
        v.addView(s);
        c.addView(v);
        c.appear(idx % 3);
        return c;
    }

    private View empty() {
        Card c = new Card(act, 24, 22);
        c.noPress();
        LinearLayout v = new LinearLayout(act);
        v.setOrientation(LinearLayout.VERTICAL);
        v.setGravity(Gravity.CENTER_HORIZONTAL);
        View tile = U.tile(act, com.tyxy.kuai.ui.Glyph.BOX, T.ACCENT, 44);
        v.addView(tile);
        TextView t = T.text(act, "还没有安装快程序", 15, T.TEXT, true);
        t.setPadding(0, T.dp(act, 12), 0, 0);
        v.addView(t);
        TextView s = T.text(act, "还没有安装程序。到「存储」页选择一个 .kqpg 程序包，或从链接直接装；也可以先按模板新建一个。示例程序在交付包的 示例程序/ 目录里。", 12, T.DIM, false);
        s.setGravity(Gravity.CENTER);
        s.setPadding(0, T.dp(act, 6), 0, T.dp(act, 14));
        v.addView(s);
        v.addView(U.button(act, "去安装", true, T.ACCENT, new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                if (act instanceof com.tyxy.kuai.MainActivity) {
                    ((com.tyxy.kuai.MainActivity) act).go(2);
                }
            }
        }));
        TextView mk = T.text(act, "或者从模板新建一个，建好立刻能跑 ›", 12, T.ACCENT2, true);
        mk.setGravity(Gravity.CENTER);
        mk.setPadding(0, T.dp(act, 14), 0, 0);
        mk.setClickable(true);
        mk.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                newProgram();
            }
        });
        v.addView(mk);
        c.addView(v);
        return c;
    }

    private void newProgram() {
        final com.tyxy.kuai.data.Scaffold sc = new com.tyxy.kuai.data.Scaffold(act, KqApp.app.installer);
        final java.util.List<com.tyxy.kuai.data.Scaffold.Kind> ks = sc.kinds();
        if (ks.isEmpty()) {
            act.toast("模板没打进安装包里，重新装一次框架");
            return;
        }
        LinearLayout box = new LinearLayout(act);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(T.dp(act, 18), T.dp(act, 6), T.dp(act, 18), 0);
        box.addView(T.text(act, "选一个起点，名字和包名都能改。建好就是一个普通快程序，能改、能删、能导出。", 11, T.DIM, false));

        LinearLayout chips = new LinearLayout(act);
        chips.setOrientation(LinearLayout.HORIZONTAL);
        chips.setPadding(0, T.dp(act, 10), 0, T.dp(act, 2));
        final int[] pick = {0};
        final TextView[] chipViews = new TextView[ks.size()];
        for (int i = 0; i < ks.size(); i++) {
            final int idx = i;
            TextView cb = T.text(act, ks.get(i).label, 11, T.DIM, true);
            cb.setPadding(T.dp(act, 11), T.dp(act, 6), T.dp(act, 11), T.dp(act, 6));
            cb.setClickable(true);
            cb.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    pick[0] = idx;
                    for (int j = 0; j < chipViews.length; j++) {
                        paintChip(chipViews[j], j == pick[0]);
                    }
                }
            });
            chipViews[i] = cb;
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            lp.rightMargin = T.dp(act, 8);
            chips.addView(cb, lp);
        }
        box.addView(chips);

        final android.widget.EditText nameF = U.field(act, "名字，例如 记账本");
        final android.widget.EditText pkgF = U.field(act, "包名，例如 com.tyxy.kq.jizhang");
        box.addView(T.space(act, 10));
        box.addView(boxed(nameF));
        box.addView(T.space(act, 10));
        box.addView(boxed(pkgF));
        TextView hint = T.text(act, "包名决定它和别的程序会不会撞车，装过就占住了，建完不能改。", 10, T.FAINT, false);
        hint.setPadding(T.dp(act, 4), T.dp(act, 8), 0, 0);
        box.addView(hint);

        final String[] auto = {sc.freePkg("新建程序")};
        final boolean[] locked = {false};
        nameF.setText("新建程序");
        pkgF.setText(auto[0]);
        nameF.addTextChangedListener(new android.text.TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void onTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void afterTextChanged(android.text.Editable e) {
                if (locked[0]) {
                    return;
                }
                auto[0] = sc.freePkg(e == null ? "" : e.toString());
                pkgF.setText(auto[0]);
            }
        });
        pkgF.addTextChangedListener(new android.text.TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void onTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void afterTextChanged(android.text.Editable e) {
                String t = e == null ? "" : e.toString().trim();
                if (!t.equals(auto[0])) {
                    locked[0] = true;
                }
            }
        });

        paintChip(chipViews[0], true);
        final android.app.AlertDialog dlg = new android.app.AlertDialog.Builder(act)
                .setTitle("从模板新建程序")
                .setView(box)
                .setNegativeButton("取消", null)
                .setPositiveButton("创建", null)
                .create();
        dlg.setOnShowListener(new android.content.DialogInterface.OnShowListener() {
            @Override
            public void onShow(android.content.DialogInterface d) {
                android.widget.Button ok = ((android.app.AlertDialog) d).getButton(android.content.DialogInterface.BUTTON_POSITIVE);
                ok.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        final android.widget.Button btn = (android.widget.Button) v;
                        final String np = nameF.getText().toString().trim();
                        final String pp = pkgF.getText().toString().trim();
                        final String kid = ks.get(pick[0]).id;
                        btn.setEnabled(false);
                        btn.setText("创建中…");
                        com.tyxy.kuai.core.Task.io(new Runnable() {
                            @Override
                            public void run() {
                                String err = null;
                                com.tyxy.kuai.data.Scaffold.Result r = null;
                                try {
                                    r = sc.create(kid, pp, np, "");
                                } catch (Throwable t) {
                                    err = t.getMessage() == null ? "创建失败，看看名字和包名" : t.getMessage();
                                }
                                final String fe = err;
                                final com.tyxy.kuai.data.Scaffold.Result fr = r;
                                com.tyxy.kuai.core.Task.ui(new Runnable() {
                                    @Override
                                    public void run() {
                                        btn.setEnabled(true);
                                        btn.setText("创建");
                                        if (fe != null) {
                                            act.toast(fe);
                                            return;
                                        }
                                        dlg.dismiss();
                                        refresh();
                                        act.toast("已创建「" + fr.spec.name + "」" + (fr.suggested ? "，模板建议的权限也一并开好了" : "") + "，点开试试");
                                    }
                                });
                            }
                        });
                    }
                });
            }
        });
        dlg.show();
    }

    private void paintChip(TextView v, boolean on) {
        v.setTextColor(on ? 0xFF04120F : T.DIM);
        GlassBg g = on ? GlassBg.solid(T.alpha(T.ACCENT, 240), T.alpha(T.ACCENT, 255)) : GlassBg.card();
        g.radius = T.dp(act, 12);
        v.setBackground(g);
    }

    private View boxed(android.widget.EditText e) {
        LinearLayout box = new LinearLayout(act);
        box.setOrientation(LinearLayout.VERTICAL);
        GlassBg g = GlassBg.card();
        g.radius = T.dp(act, 14);
        box.setBackground(g);
        box.addView(e, new LinearLayout.LayoutParams(-1, -2));
        return box;
    }

    private void menu(final Spec s) {
        final java.util.ArrayList<String> labels = new java.util.ArrayList<>();
        final java.util.ArrayList<Integer> codes = new java.util.ArrayList<>();
        labels.add("打开");
        codes.add(0);
        labels.add("详情与权限");
        codes.add(1);
        labels.add(s.enabled ? "停用" : "启用");
        codes.add(2);
        labels.add("隐藏到隐私中心");
        codes.add(3);
        labels.add("后台策略 · " + com.tyxy.kuai.data.Reg.bgName(com.tyxy.kuai.data.Reg.bg(s.id)));
        codes.add(4);
        if (!s.ui) {
            labels.add("开机自启 · " + (com.tyxy.kuai.data.Reg.autostart(s.id) ? "已开" : "未开"));
            codes.add(5);
        }
        labels.add("运行日志");
        codes.add(6);
        labels.add("卸载");
        codes.add(7);
        new android.app.AlertDialog.Builder(act)
                .setTitle(s.name)
                .setItems(labels.toArray(new String[0]), new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface d, int w) {
                        int code = codes.get(w);
                        if (code == 0) {
                            launch(s);
                            return;
                        }
                        if (code == 1) {
                            act.startActivity(new Intent(act, DetailActivity.class).putExtra("pkg", s.id));
                            return;
                        }
                        if (code == 2) {
                            KqApp.app.db.setEnabled(s.id, !s.enabled);
                            KqApp.app.installer.list();
                            refresh();
                            act.toast(s.enabled ? "已停用" : "已启用");
                            return;
                        }
                        if (code == 3) {
                            com.tyxy.kuai.data.Reg.setHidden(s.id, true);
                            refresh();
                            act.toast("已隐藏，到「我的 · 隐私中心」可以找回");
                            return;
                        }
                        if (code == 4) {
                            com.tyxy.kuai.data.Reg.setBg(s.id, (com.tyxy.kuai.data.Reg.bg(s.id) + 1) % 3);
                            refresh();
                            act.toast("「" + s.name + "」后台策略：" + com.tyxy.kuai.data.Reg.bgName(com.tyxy.kuai.data.Reg.bg(s.id)));
                            return;
                        }
                        if (code == 5) {
                            boolean b = !com.tyxy.kuai.data.Reg.autostart(s.id);
                            com.tyxy.kuai.data.Reg.setAutostart(s.id, b);
                            act.toast(b ? "开机后自动转入后台" : "已关闭开机自启");
                            return;
                        }
                        if (code == 6) {
                            act.startActivity(new Intent(act, com.tyxy.kuai.LogActivity.class).putExtra("pkg", s.id));
                            return;
                        }
                        new android.app.AlertDialog.Builder(act)
                                .setTitle("卸载 " + s.name)
                                .setMessage("会删除程序文件与全部授权记录，数据目录一并清除。")
                                .setPositiveButton("卸载", new android.content.DialogInterface.OnClickListener() {
                                    @Override
                                    public void onClick(android.content.DialogInterface dd, int ww) {
                                        KqApp.app.installer.uninstall(s.id);
                                        refresh();
                                        act.toast("已卸载");
                                    }
                                })
                                .setNegativeButton("取消", null)
                                .show();
                    }
                })
                .show();
    }

    private View appRow(final Spec s) {
        Card c = new Card(act, 22, 13);
        c.setClickable(true);
        c.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                act.startActivity(new Intent(act, DetailActivity.class).putExtra("pkg", s.id));
            }
        });
        c.setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                menu(s);
                return true;
            }
        });
        LinearLayout h = new LinearLayout(act);
        h.setGravity(Gravity.CENTER_VERTICAL);
        View icon = U.appIcon(act, s.iconPath(), s.name, 46);
        h.addView(icon);
        LinearLayout mid = new LinearLayout(act);
        mid.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(0, -2, 1f);
        mlp.leftMargin = T.dp(act, 12);
        TextView name = T.text(act, s.name, 15, T.TEXT, true);
        mid.addView(name);
        String kind = s.type.equals("native") ? "原生" : "Web";
        if (!s.ui) {
            kind = "无界面";
        } else if (s.external()) {
            kind = "网址";
        }
        String stat = s.enabled ? "" : " · 已停用";
        if (com.tyxy.kuai.runtime.ProgramService.running(s.id)) {
            stat += " · 运行中";
        }
        TextView sub = T.text(act, s.author + " · v" + s.version + " · " + kind + stat, 11, s.enabled ? T.DIM : T.WARN, false);
        sub.setPadding(0, T.dp(act, 3), 0, 0);
        mid.addView(sub);
        h.addView(mid, mlp);
        int g = KqApp.app.gate.count(s.id);
        TextView chip = U.chip(act, g + " 权限", g > 0 ? T.ACCENT : T.FAINT);
        h.addView(chip);
        final TextView run = T.text(act, "打开", 12, 0xFF04120F, true);
        run.setGravity(Gravity.CENTER);
        run.setPadding(T.dp(act, 14), T.dp(act, 7), T.dp(act, 14), T.dp(act, 7));
        GlassBg rb = GlassBg.solid(T.alpha(T.ACCENT, 235), T.alpha(T.ACCENT, 255));
        rb.radius = T.dp(act, 13);
        run.setBackground(rb);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(-2, -2);
        rlp.leftMargin = T.dp(act, 8);
        run.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                launch(s);
            }
        });
        h.addView(run, rlp);
        c.addView(h);
        return c;
    }

    private void launch(Spec s) {
        if (!s.enabled) {
            act.toast("该快程序已被停用，可在详情页的「运行管理」里启用");
            return;
        }
        Intent i = new Intent(act, ProgramRouterActivity.class);
        i.putExtra("pkg", s.id);
        try {
            act.startActivity(i);
        } catch (Throwable t) {
            act.toast("启动失败：" + t.getMessage());
        }
    }
}
