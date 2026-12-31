package com.tyxy.kuai.page;

import android.content.Intent;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.tyxy.kuai.DetailActivity;
import com.tyxy.kuai.KqApp;
import com.tyxy.kuai.data.Spec;
import com.tyxy.kuai.perm.Catalog;
import com.tyxy.kuai.perm.HostPerms;
import com.tyxy.kuai.perm.PermApi;
import com.tyxy.kuai.perm.PermDef;
import com.tyxy.kuai.priv.Priv;
import com.tyxy.kuai.ui.Card;
import com.tyxy.kuai.ui.GlassBg;
import com.tyxy.kuai.ui.KqAct;
import com.tyxy.kuai.ui.T;
import com.tyxy.kuai.ui.U;

import com.tyxy.kuai.core.Live;
import com.tyxy.kuai.core.Task;
import com.tyxy.kuai.data.Prune;
import com.tyxy.kuai.core.Prefs;
import com.tyxy.kuai.perm.Snap;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

public class PermView extends P {

    private int cursor;
    private final List<PermDef> queue = new ArrayList<>();
    private final HashSet<String> open = new HashSet<>();
    private String q = "";
    private boolean onlyOff = false;
    private android.widget.EditText field;
    private TextView hitView;
    private TextView sumBig;
    private TextView sumNote;
    private boolean wasSettled;
    private final java.util.HashMap<String, TextView> rowState = new java.util.HashMap<String, TextView>();
    private final java.util.HashMap<String, TextView> groupChip = new java.util.HashMap<String, TextView>();
    private final Live.Watch watcher = new Live.Watch() {
        @Override
        public void on() {
            apply();
        }
    };

    public PermView(KqAct a) {
        super(a);
        List<String> gs = Catalog.groups();
        if (!gs.isEmpty()) {
            open.add(gs.get(0));
        }
        Snap.one().watch(watcher);
        refresh();
        Snap.warm();
    }

    @Override
    protected void onDetachedFromWindow() {
        Snap.one().unwatch(watcher);
        super.onDetachedFromWindow();
    }

    @Override
    protected void render() {
        col.removeAllViews();
        sumBig = null;
        sumNote = null;
        hitView = null;
        rowState.clear();
        groupChip.clear();
        wasSettled = Snap.known() && !Snap.one().busy();
        List<PermDef> all = Catalog.all();
        int total = all.size();
        int on = Snap.countOn(all);
        col.addView(summary(on, total));
        col.addView(T.space(act, 12));
        col.addView(hostBar());
        col.addView(T.space(act, 8));
        col.addView(autoBar());
        col.addView(T.space(act, 8));
        col.addView(pruneCard());
        col.addView(T.space(act, 8));
        col.addView(wipeCard());
        col.addView(T.space(act, 10));
        col.addView(privEntry());
        col.addView(T.space(act, 10));
        col.addView(matrixEntry());
        col.addView(T.space(act, 10));
        col.addView(filterCard());
        for (String g : Catalog.groups()) {
            View c = groupCard(g);
            if (c != null) {
                col.addView(c);
            }
        }
        TextView s = U.section(act, "按快程序授权");
        col.addView(s);
        List<Spec> apps = KqApp.app.installer.list();
        if (apps.isEmpty()) {
            Card c = new Card(act, 22, 16);
            c.noPress();
            c.addView(T.text(act, "安装快程序后，这里会显示每个程序单独的授权入口", 12, T.DIM, false));
            col.addView(c);
        } else {
            for (Spec sp : apps) {
                col.addView(appGrant(sp), new LinearLayout.LayoutParams(-1, -2));
                col.addView(T.space(act, 8));
            }
        }
    }

    private View summary(int on, int total) {
        Card c = new Card(act, 26, 18);
        c.noPress();
        GlassBg g = GlassBg.card();
        g.radius = T.dp(act, 26);
        g.top = T.alpha(T.ACCENT2, 48);
        g.bottom = T.alpha(T.ACCENT, 14);
        g.strokeTop = T.alpha(T.ACCENT2, 120);
        g.strokeBottom = T.alpha(T.ACCENT, 30);
        c.setBackground(g);
        c.bg = g;
        LinearLayout v = new LinearLayout(act);
        v.setOrientation(LinearLayout.VERTICAL);
        TextView t = T.text(act, "宿主权限", 12, T.alpha(0xFFFFFFFF, 170), true);
        v.addView(t);
        LinearLayout h = new LinearLayout(act);
        h.setGravity(Gravity.BOTTOM);
        h.setPadding(0, T.dp(act, 8), 0, 0);
        sumBig = T.text(act, Snap.known() ? String.valueOf(on) : "—", 40, 0xFFFFFFFF, true);
        h.addView(sumBig);
        TextView rest = T.text(act, " / " + total + " 项已授予框架本体", 12, T.alpha(0xFFFFFFFF, 180), false);
        h.addView(rest);
        v.addView(h);
        sumNote = T.text(act, summaryNote(), 11.5f, T.alpha(0xFFFFFFFF, 165), false);
        sumNote.setPadding(0, T.dp(act, 8), 0, 0);
        v.addView(sumNote);
        c.addView(v);
        return c;
    }

    private View hostBar() {
        LinearLayout h = new LinearLayout(act);
        h.setOrientation(LinearLayout.HORIZONTAL);
        h.addView(U.button(act, "一键申请全部系统权限", true, T.ACCENT, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                batch();
            }
        }), new LinearLayout.LayoutParams(0, -2, 1f));
        h.addView(T.space(act, 10));
        h.addView(U.button(act, "重新检测", false, T.ACCENT, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Snap.reload();
                refresh();
                act.toast("正在重新检测系统授权");
            }
        }), new LinearLayout.LayoutParams(0, -2, 1f));
        return h;
    }

    private View autoBar() {
        Card c = new Card(act, 22, 12);
        c.noPress();
        LinearLayout v = new LinearLayout(act);
        v.setOrientation(LinearLayout.VERTICAL);
        v.addView(T.text(act, "自动降级授权", 13, T.TEXT, true));
        TextView s = T.text(act, "按 Root → Shizuku → Dhizuku 的顺序依次尝试，一次补齐尚未授予的权限。", 10.5f, T.DIM, false);
        s.setPadding(0, T.dp(act, 4), 0, T.dp(act, 8));
        v.addView(s);
        final TextView out = T.text(act, "", 10.5f, T.FAINT, false);
        v.addView(U.button(act, "开始自动补齐", true, T.ACCENT2, new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                out.setText("正在按 Root → Shizuku → Dhizuku 顺序尝试…");
                com.tyxy.kuai.perm.AutoGrant.run(new com.tyxy.kuai.perm.AutoGrant.Cb() {
                    @Override
                    public void done(String report, int before, int after) {
                        out.setText("已从 " + before + " 项提升到 " + after + " 项\n" + report);
                        refresh();
                    }
                });
            }
        }), new LinearLayout.LayoutParams(-1, -2));
        out.setPadding(0, T.dp(act, 8), 0, 0);
        v.addView(out);
        c.addView(v);
        return c;
    }

    private View pruneCard() {
        Card c = new Card(act, 22, 12);
        c.noPress();
        LinearLayout v = new LinearLayout(act);
        v.setOrientation(LinearLayout.VERTICAL);
        LinearLayout h = new LinearLayout(act);
        h.setGravity(Gravity.CENTER_VERTICAL);
        h.addView(T.text(act, "闲置权限自动收回", 13, T.TEXT, true), new LinearLayout.LayoutParams(0, -2, 1f));
        final com.tyxy.kuai.ui.Switch sw = new com.tyxy.kuai.ui.Switch(act);
        sw.on(Prune.enabled());
        sw.usable(true);
        sw.listen(new com.tyxy.kuai.ui.Switch.OnCheck() {
            @Override
            public void onCheck(boolean on) {
                Prune.setEnabled(on);
                refresh();
            }
        });
        h.addView(sw);
        v.addView(h);
        TextView s = T.text(act, "高危权限开启后，若该快程序连续 " + Prune.days() + " 天未运行，框架自动收回这些授权，避免长期闲置的敏感权限一直有效。关闭后不再自动处理。", 10.5f, T.DIM, false);
        s.setPadding(0, T.dp(act, 4), 0, T.dp(act, 8));
        v.addView(s);
        LinearLayout row = new LinearLayout(act);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.addView(U.button(act, "期限 " + Prune.days() + " 天", false, T.ACCENT2, new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                pickDays();
            }
        }), new LinearLayout.LayoutParams(0, -2, 1f));
        row.addView(T.space(act, 8));
        row.addView(U.button(act, "立即检查", false, T.ACCENT, new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                Task.io(new Runnable() {
                    @Override
                    public void run() {
                        Prune.run(act, "手动");
                        Task.ui(new Runnable() {
                            @Override
                            public void run() {
                                act.toast("检查完成：" + Prune.lastText());
                                refresh();
                            }
                        });
                    }
                });
            }
        }), new LinearLayout.LayoutParams(0, -2, 1f));
        v.addView(row);
        TextView last = T.text(act, "上次检查　" + Prune.lastText(), 10.5f, T.FAINT, false);
        last.setPadding(0, T.dp(act, 8), 0, 0);
        v.addView(last);
        c.addView(v);
        return c;
    }

    private void pickDays() {
        final int[] ds = {3, 7, 14, 30, 90};
        String[] items = new String[ds.length];
        for (int i = 0; i < ds.length; i++) {
            items[i] = ds[i] + " 天";
        }
        new android.app.AlertDialog.Builder(act)
                .setTitle("未运行多久后自动收回")
                .setItems(items, new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface d, int w) {
                        Prune.setDays(ds[w]);
                        refresh();
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private View wipeCard() {
        final java.util.List<Spec> apps = KqApp.app.installer.list();
        Card c = new Card(act, 22, 12);
        c.noPress();
        LinearLayout v = new LinearLayout(act);
        v.setOrientation(LinearLayout.VERTICAL);
        v.addView(T.text(act, "全部程序的授权", 13, T.TEXT, true));
        TextView s = T.text(act, "一次性收回所有快程序已开启的授权与信任状态，只影响授权，不卸载、不删除程序数据。", 10.5f, T.DIM, false);
        s.setPadding(0, T.dp(act, 4), 0, T.dp(act, 8));
        v.addView(s);
        v.addView(U.button(act, apps.isEmpty() ? "暂无可撤销的程序" : ("撤销全部 " + apps.size() + " 个程序的授权"), false, T.DANGER, new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                if (apps.isEmpty()) {
                    act.toast("还没有安装快程序");
                    return;
                }
                new android.app.AlertDialog.Builder(act)
                        .setTitle("撤销全部程序授权")
                        .setMessage("将收回 " + apps.size() + " 个快程序已开启的全部授权与信任状态。程序仍在列表中，可随时重新授权。")
                        .setNegativeButton("取消", null)
                        .setPositiveButton("撤销", new android.content.DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(android.content.DialogInterface d, int w) {
                                for (Spec sp : apps) {
                                    KqApp.app.gate.revokeAll(sp.id);
                                }
                                act.toast("已撤销 " + apps.size() + " 个程序的授权");
                                refresh();
                            }
                        })
                        .show();
            }
        }));
        c.addView(v);
        return c;
    }

    private void batch() {
        batch(Catalog.all());
    }

    private void batch(List<PermDef> src) {
        queue.clear();
        cursor = 0;
        for (PermDef d : src) {
            if (d.android != null && d.special == null && d.priv == null && !Snap.on(d.key)) {
                queue.add(d);
            }
        }
        if (queue.isEmpty()) {
            act.toast("系统权限已全部授予");
            return;
        }
        nextPerm();
    }

    private void nextPerm() {
        if (cursor >= queue.size()) {
            refresh();
            specialSheet();
            return;
        }
        final PermDef d = queue.get(cursor++);
        HostPerms.request(act, d, new HostPerms.Cb() {
            @Override
            public void done(boolean ok, String msg) {
                nextPerm();
            }
        });
    }

    private void specialSheet() {
        java.util.List<PermDef> left = new java.util.ArrayList<>();
        for (PermDef d : Catalog.all()) {
            if (d == null) {
                continue;
            }
            boolean hostOnly = d.special != null || d.priv != null;
            if (hostOnly && !Snap.on(d.key)) {
                left.add(d);
            }
        }
        if (left.isEmpty()) {
            act.toast("框架本体的权限已全部授予");
            return;
        }
        LinearLayout box = new LinearLayout(act);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(T.dp(act, 18), T.dp(act, 6), T.dp(act, 18), 0);
        TextView tip = T.text(act, "以下项目需要逐项通过系统确认，点选一项即可前往申请。", 11, T.DIM, false);
        tip.setPadding(0, 0, 0, T.dp(act, 8));
        box.addView(tip);
        for (final PermDef d : left) {
            LinearLayout row = new LinearLayout(act);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, T.dp(act, 9), 0, T.dp(act, 9));
            LinearLayout mid = new LinearLayout(act);
            mid.setOrientation(LinearLayout.VERTICAL);
            mid.addView(T.one(T.text(act, d.name, 13, T.TEXT, false)));
            TextView sub = T.text(act, d.key, 9.5f, T.FAINT, false);
            sub.setPadding(0, T.dp(act, 2), 0, 0);
            mid.addView(sub);
            row.addView(mid, new LinearLayout.LayoutParams(0, -2, 1f));
            row.addView(T.text(act, "去申请 ›", 11.5f, T.ACCENT2, true));
            row.setClickable(true);
            row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    HostPerms.request(act, d, new HostPerms.Cb() {
                        @Override
                        public void done(boolean ok, String msg) {
                            act.toast(msg);
                            refresh();
                        }
                    });
                }
            });
            box.addView(row);
        }
        android.widget.ScrollView sv = new android.widget.ScrollView(act);
        sv.addView(box, new android.widget.FrameLayout.LayoutParams(-1, -2));
        new android.app.AlertDialog.Builder(act)
                .setTitle("还差 " + left.size() + " 项系统授权")
                .setView(sv)
                .setPositiveButton("完成", new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface dlg, int w) {
                        refresh();
                    }
                })
                .show();
    }

    private View privEntry() {
        boolean d = Priv.dzGranted();
        Card c = new Card(act, 20, 14);
        c.noPress();
        LinearLayout h = new LinearLayout(act);
        h.setGravity(Gravity.CENTER_VERTICAL);
        h.addView(U.tile(act, com.tyxy.kuai.ui.Glyph.SHIELD, d ? T.OK : T.WARN, 32));
        LinearLayout v = new LinearLayout(act);
        v.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams vlp = new LinearLayout.LayoutParams(0, -2, 1f);
        vlp.leftMargin = T.dp(act, 10);
        v.addView(T.text(act, "特权通道 · Dhizuku", 13, T.TEXT, true));
        TextView s = T.text(act, Priv.dzText(), 10.5f, d ? T.OK : T.DIM, false);
        s.setPadding(0, T.dp(act, 2), 0, 0);
        v.addView(s);
        h.addView(v, vlp);
        h.addView(U.button(act, d ? "已授权" : "去申请", !d, T.ACCENT, new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                act.startActivity(new Intent(act, com.tyxy.kuai.PrivActivity.class));
            }
        }));
        c.addView(h);
        return c;
    }

    private View matrixEntry() {
        Card c = new Card(act, 20, 14);
        c.setClickable(true);
        c.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                act.startActivity(new Intent(act, com.tyxy.kuai.PermActivity.class));
            }
        });
        LinearLayout h = new LinearLayout(act);
        h.setGravity(Gravity.CENTER_VERTICAL);
        h.addView(U.tile(act, com.tyxy.kuai.ui.Glyph.GRID, T.ACCENT2, 32));
        LinearLayout v = new LinearLayout(act);
        v.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams vlp = new LinearLayout.LayoutParams(0, -2, 1f);
        vlp.leftMargin = T.dp(act, 10);
        v.addView(T.text(act, "权限矩阵", 13.5f, T.TEXT, true));
        TextView s = T.text(act, "按权限查看：这一项权限给了哪些快程序", 10.5f, T.DIM, false);
        s.setPadding(0, T.dp(act, 2), 0, 0);
        v.addView(s);
        h.addView(v, vlp);
        h.addView(T.text(act, "›", 18, T.FAINT, false));
        c.addView(h);
        return c;
    }

    private View filterCard() {
        Card c = new Card(act, 22, 12);
        c.noPress();
        LinearLayout v = new LinearLayout(act);
        v.setOrientation(LinearLayout.VERTICAL);
        LinearLayout h = new LinearLayout(act);
        h.setGravity(Gravity.CENTER_VERTICAL);
        final String now = q;
        field = U.field(act, "搜索权限：名称、key、说明");
        field.setText(now);
        if (now.length() > 0) {
            field.setSelection(now.length());
            field.requestFocus();
        }
        field.addTextChangedListener(new android.text.TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int a, int b, int d) {
            }

            @Override
            public void onTextChanged(CharSequence s, int a, int b, int d) {
            }

            @Override
            public void afterTextChanged(android.text.Editable e) {
                String n = e == null ? "" : e.toString().trim();
                if (n.equals(q)) {
                    return;
                }
                q = n;
                if (q.length() > 0) {
                    open.addAll(Catalog.groups());
                }
                refresh();
            }
        });
        h.addView(U.searchBox(act, field), new LinearLayout.LayoutParams(0, -2, 1f));
        final TextView off = T.text(act, onlyOff ? "仅未授权 ✓" : "仅未授权", 11, onlyOff ? T.WARN : T.DIM, true);
        off.setPadding(T.dp(act, 12), T.dp(act, 8), T.dp(act, 12), T.dp(act, 8));
        off.setClickable(true);
        GlassBg g = GlassBg.accent(T.WARN);
        g.radius = T.dp(act, 12);
        off.setBackground(g);
        off.setAlpha(onlyOff ? 1f : 0.4f);
        off.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                onlyOff = !onlyOff;
                refresh();
            }
        });
        LinearLayout.LayoutParams olp = new LinearLayout.LayoutParams(-2, -2);
        olp.leftMargin = T.dp(act, 8);
        h.addView(off, olp);
        v.addView(h);
        hitView = T.text(act, hitText(), 10.5f, T.FAINT, false);
        hitView.setPadding(0, T.dp(act, 6), 0, 0);
        v.addView(hitView);
        c.addView(v);
        return c;
    }

    private String hitText() {
        if (!Snap.known()) {
            return "正在检测系统授权 " + Snap.prog() + "，已检出的项目立刻可用";
        }
        if (q.length() == 0 && !onlyOff) {
            return "共 " + Catalog.count() + " 项，点分组展开逐项授权";
        }
        return "筛选后剩 " + filter(Catalog.all()).size() + " 项";
    }

    private String summaryNote() {
        if (!Snap.known()) {
            return "正在检测系统授权 " + Snap.prog() + "，检测到一项显示一项，不必等待；框架先向系统申请，再按每个快程序单独放行。";
        }
        return "框架先向系统申请，再按「每个快程序」单独放行；两者都开启，快程序才真正可用。";
    }

    private void apply() {
        boolean now = Snap.known() && !Snap.one().busy();
        if (onlyOff && now && !wasSettled) {
            wasSettled = now;
            refresh();
            return;
        }
        wasSettled = now;
        if (sumBig != null) {
            sumBig.setText(Snap.known() ? String.valueOf(Snap.countOn(Catalog.all())) : "—");
        }
        if (sumNote != null) {
            sumNote.setText(summaryNote());
        }
        if (hitView != null) {
            hitView.setText(hitText());
        }
        for (java.util.Map.Entry<String, TextView> e : rowState.entrySet()) {
            paint(e.getKey(), e.getValue());
        }
        for (java.util.Map.Entry<String, TextView> e : groupChip.entrySet()) {
            List<PermDef> list = Catalog.group(e.getKey());
            int on = Snap.countOn(list);
            e.getValue().setText(Snap.known() ? ("宿主 " + on + "/" + list.size()) : ("检测中 " + on + "/" + list.size()));
            e.getValue().setTextColor(on > 0 ? T.ACCENT : T.FAINT);
        }
    }

    private void paint(String key, TextView st) {
        Boolean b = Snap.state(key);
        PermDef d = byKey(key);
        if (d == null) {
            return;
        }
        if (!PermApi.usable(act, d)) {
            st.setText("本机不支持");
            st.setTextColor(T.FAINT);
            return;
        }
        if (b == null) {
            st.setText("检测中");
            st.setTextColor(T.FAINT);
            return;
        }
        if (b.booleanValue()) {
            st.setText("已开启");
            st.setTextColor(T.OK);
            return;
        }
        st.setText(d.priv != null ? "待授权" : "未开启");
        st.setTextColor(T.FAINT);
    }

    private PermDef byKey(String key) {
        for (PermDef d : Catalog.all()) {
            if (d != null && d.key.equals(key)) {
                return d;
            }
        }
        return null;
    }

    private List<PermDef> filter(List<PermDef> src) {
        List<PermDef> out = new ArrayList<>();
        String k = q.toLowerCase();
        for (PermDef d : src) {
            if (onlyOff && Snap.sure(act, d)) {
                continue;
            }
            if (k.length() > 0) {
                String hay = (d.name + " " + d.key + " " + (d.desc == null ? "" : d.desc) + " " + d.group).toLowerCase();
                if (!hay.contains(k)) {
                    continue;
                }
            }
            out.add(d);
        }
        return out;
    }

    private View groupCard(final String g) {
        Card c = new Card(act, 24, 6);
        c.noPress();
        LinearLayout v = new LinearLayout(act);
        v.setOrientation(LinearLayout.VERTICAL);
        List<PermDef> list = filter(Catalog.group(g));
        if (list.isEmpty()) {
            return null;
        }
        int on = Snap.countOn(list);
        boolean expanded = open.contains(g) || q.length() > 0;
        LinearLayout head = new LinearLayout(act);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(T.dp(act, 12), T.dp(act, 12), T.dp(act, 12), T.dp(6));
        head.addView(T.text(act, (expanded ? "▾ " : "▸ ") + g, 13.5f, T.TEXT, true), new LinearLayout.LayoutParams(0, -2, 1f));
        if (expanded && on < list.size()) {
            TextView all = T.text(act, "全开本组", 10.5f, T.ACCENT, true);
            all.setPadding(T.dp(act, 8), T.dp(act, 4), T.dp(act, 8), T.dp(act, 4));
            all.setClickable(true);
            all.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View x) {
                    batch(filter(Catalog.group(g)));
                }
            });
            LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(-2, -2);
            alp.rightMargin = T.dp(act, 8);
            head.addView(all, alp);
        }
        TextView chip = U.chip(act, Snap.known() ? ("宿主 " + on + "/" + list.size()) : ("检测中 " + on + "/" + list.size()), on > 0 ? T.ACCENT : T.FAINT);
        groupChip.put(g, chip);
        head.addView(chip);
        head.setClickable(true);
        head.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                if (open.contains(g)) {
                    open.remove(g);
                } else {
                    open.add(g);
                }
                refresh();
            }
        });
        v.addView(head);
        if (expanded) {
            for (final PermDef d : list) {
                v.addView(permRow(d));
            }
        } else {
            TextView tip = T.text(act, "共 " + list.size() + " 项，点标题展开逐项授权", 10.5f, T.FAINT, false);
            tip.setPadding(T.dp(act, 12), 0, T.dp(act, 12), T.dp(act, 12));
            v.addView(tip);
        }
        c.addView(v);
        return c;
    }

    private View permRow(final PermDef d) {
        final boolean usable = PermApi.usable(act, d);
        LinearLayout h = new LinearLayout(act);
        h.setGravity(Gravity.CENTER_VERTICAL);
        h.setPadding(T.dp(act, 12), T.dp(act, 9), T.dp(act, 12), T.dp(act, 9));
        LinearLayout mid = new LinearLayout(act);
        mid.setOrientation(LinearLayout.VERTICAL);
        LinearLayout l1 = new LinearLayout(act);
        l1.setGravity(Gravity.CENTER_VERTICAL);
        l1.addView(T.text(act, d.name, 13.5f, T.TEXT, false));
        int lv = d.level;
        TextView chip = U.chip(act, d.levelName(), lv >= 3 ? T.DANGER : lv == 2 ? T.WARN : lv == 1 ? T.ACCENT2 : T.FAINT);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(-2, -2);
        clp.leftMargin = T.dp(act, 6);
        l1.addView(chip, clp);
        TextView way = U.chip(act, com.tyxy.kuai.perm.Matrix.mechanism(d), T.FAINT);
        LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(-2, -2);
        wlp.leftMargin = T.dp(act, 6);
        l1.addView(way, wlp);
        mid.addView(l1);
        TextView sub = T.text(act, d.desc + hint(d), 10.5f, T.DIM, false);
        sub.setPadding(0, T.dp(act, 3), 0, 0);
        mid.addView(sub);
        h.addView(mid, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView st = T.text(act, "", 11.5f, T.FAINT, true);
        rowState.put(d.key, st);
        paint(d.key, st);
        h.addView(st);
        h.setClickable(true);
        h.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (!usable) {
                    act.toast(PermApi.why(d));
                    return;
                }
                if (Snap.on(d.key)) {
                    appSheet(d);
                    return;
                }
                HostPerms.request(act, d, new HostPerms.Cb() {
                    @Override
                    public void done(boolean ok, String msg) {
                        act.toast(msg);
                        refresh();
                        if (ok) {
                            appSheet(d);
                        }
                    }
                });
            }
        });
        return h;
    }

    private void appSheet(final PermDef d) {
        final java.util.List<Spec> apps = KqApp.app.installer.list();
        if (apps.isEmpty()) {
            act.toast("还没有安装快程序");
            return;
        }
        LinearLayout box = new LinearLayout(act);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(T.dp(act, 18), T.dp(act, 6), T.dp(act, 18), 0);
        TextView tip = T.text(act, "勾选后「" + d.name + "」才对对应快程序生效", 11, T.DIM, false);
        tip.setPadding(0, 0, 0, T.dp(act, 6));
        box.addView(tip);
        for (final Spec sp : apps) {
            LinearLayout row = new LinearLayout(act);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, T.dp(act, 8), 0, T.dp(act, 8));
            row.addView(U.appIcon(act, sp.iconPath(), sp.name, 30));
            TextView nm = T.text(act, sp.name, 13, T.TEXT, false);
            LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(0, -2, 1f);
            nlp.leftMargin = T.dp(act, 10);
            row.addView(nm, nlp);
            final com.tyxy.kuai.ui.Switch sw = new com.tyxy.kuai.ui.Switch(act);
            sw.on(KqApp.app.gate.app(sp.id, d.key));
            sw.usable(true);
            sw.listen(new com.tyxy.kuai.ui.Switch.OnCheck() {
                @Override
                public void onCheck(boolean on) {
                    KqApp.app.gate.set(sp.id, d.key, on);
                }
            });
            row.addView(sw);
            box.addView(row);
        }
        android.widget.ScrollView sv = new android.widget.ScrollView(act);
        sv.addView(box, new android.widget.FrameLayout.LayoutParams(-1, -2));
        new android.app.AlertDialog.Builder(act)
                .setTitle(d.name)
                .setView(sv)
                .setPositiveButton("完成", new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface dlg, int w) {
                        refresh();
                    }
                })
                .show();
    }

    private String hint(PermDef d) {
        if (d.special != null) {
            return " · 需在系统设置里手动开启";
        }
        if (d.priv != null) {
            return " · 由特权通道提供";
        }
        if ("cap.record".equals(d.key) || "cap.camera".equals(d.key)) {
            return " · 每次调用由系统弹窗确认";
        }
        if (d.android != null) {
            return " · 系统运行时权限";
        }
        return "";
    }

    private View appGrant(final Spec s) {
        Card c = new Card(act, 20, 12);
        c.setClickable(true);
        c.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                act.startActivity(new Intent(act, DetailActivity.class).putExtra("pkg", s.id));
            }
        });
        LinearLayout box = new LinearLayout(act);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(T.dp(act, 14), T.dp(act, 11), T.dp(act, 12), T.dp(act, 11));
        LinearLayout top = new LinearLayout(act);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.addView(U.appIcon(act, s.iconPath(), s.name, 34));
        TextView name = T.one(T.text(act, s.name, 13.5f, T.TEXT, true));
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(0, -2, 1f);
        nlp.leftMargin = T.dp(act, 10);
        top.addView(name, nlp);
        TextView arrow = T.text(act, "›", 17, T.FAINT, false);
        arrow.setSingleLine(true);
        arrow.setPadding(T.dp(act, 6), 0, 0, 0);
        top.addView(arrow);
        box.addView(top);
        LinearLayout low = new LinearLayout(act);
        low.setGravity(Gravity.CENTER_VERTICAL);
        low.setPadding(T.dp(act, 44), T.dp(act, 5), 0, 0);
        int g = KqApp.app.gate.count(s.id);
        int u = KqApp.app.gate.countUsable(s.id);
        TextView sub = T.one(T.text(act, "已开 " + g + " / " + Catalog.count() + " · 可用 " + u, 10f, T.DIM, false));
        low.addView(sub, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView grant = T.text(act, "全部授权", 11.5f, T.ACCENT2, true);
        grant.setSingleLine(true);
        grant.setPadding(T.dp(act, 8), T.dp(act, 5), T.dp(act, 8), T.dp(act, 5));
        grant.setClickable(true);
        grant.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                java.util.List<String> blocked = KqApp.app.gate.oneTap(s);
                act.toast(blocked.isEmpty() ? ("已授予 " + s.name + " 全部可用权限")
                        : ("已授予 " + s.name + " 可用权限，" + blocked.size() + " 项需先补齐框架本体权限"));
                refresh();
            }
        });
        low.addView(grant);
        TextView clear = T.text(act, "撤销", 11.5f, T.DANGER, true);
        clear.setSingleLine(true);
        clear.setPadding(T.dp(act, 8), T.dp(act, 5), T.dp(act, 2), T.dp(act, 5));
        clear.setClickable(true);
        clear.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                new android.app.AlertDialog.Builder(act)
                        .setTitle("撤销授权")
                        .setMessage("将收回「" + s.name + "」已开启的全部授权与信任状态，不卸载、不删除数据。")
                        .setNegativeButton("取消", null)
                        .setPositiveButton("撤销", new android.content.DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(android.content.DialogInterface d, int w) {
                                KqApp.app.gate.revokeAll(s.id);
                                act.toast("已撤销「" + s.name + "」的授权");
                                refresh();
                            }
                        })
                        .show();
            }
        });
        low.addView(clear);
        box.addView(low);
        c.addView(box);
        return c;
    }
}
