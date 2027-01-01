package com.tyxy.kuai;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.tyxy.kuai.core.Task;
import com.tyxy.kuai.data.SysApps;
import com.tyxy.kuai.priv.Priv;
import com.tyxy.kuai.ui.Card;
import com.tyxy.kuai.ui.KqAct;
import com.tyxy.kuai.ui.T;
import com.tyxy.kuai.ui.U;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class SysActivity extends KqAct {

    private final List<SysApps.App> all = new ArrayList<>();
    private LinearLayout listSlot;
    private TextView countView;
    private EditText search;
    private LinearLayout chipRow;
    private String q = "";
    private int filter;
    private final java.util.Set<String> live = new java.util.HashSet<>();
    private boolean batch;
    private final java.util.Set<String> sel = new java.util.HashSet<>();
    private LinearLayout batchBar;
    private int sort;
    private boolean loaded;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.addView(top("组件管理", true));
        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        sv.setVerticalScrollBarEnabled(false);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(T.dp(this, 16), T.dp(this, 4), T.dp(this, 16), navH + T.dp(this, 28));
        sv.addView(col, new ScrollView.LayoutParams(-1, -2));
        page.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));
        host.addView(page, new FrameLayout.LayoutParams(-1, -1));
        buildSlots(col);
        load();
    }

    private void buildSlots(LinearLayout col) {
        Card head = new Card(this, 20, 14);
        head.noPress();
        LinearLayout v = new LinearLayout(this);
        v.setOrientation(LinearLayout.VERTICAL);
        LinearLayout h = new LinearLayout(this);
        h.setGravity(Gravity.CENTER_VERTICAL);
        TextView t1 = T.text(this, "已安装应用", 14, T.TEXT, true);
        h.addView(t1, new LinearLayout.LayoutParams(0, -2, 1f));
        countView = T.text(this, "读取中", 11, T.FAINT, false);
        h.addView(countView);
        v.addView(h);
        TextView sub = T.text(this, "查看每个应用的组件、权限与签名，关闭组件后应用不再响应对应的入口。", 10.5f, T.DIM, false);
        sub.setPadding(0, T.dp(this, 4), 0, T.dp(this, 8));
        v.addView(sub);
        TextView tv = U.chip(this, canToggle() ? "可改组件 · 已具备特权" : "只读 · 需要特权才能改组件", canToggle() ? T.OK : T.WARN);
        v.addView(tv);
        head.addView(v);
        col.addView(head);

        col.addView(T.space(this, 12));
        search = U.field(this, "搜索名称、包名");
        search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int a, int c, int d) {
            }

            @Override
            public void onTextChanged(CharSequence s, int a, int c, int d) {
                q = s == null ? "" : s.toString().trim();
                render();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
        col.addView(search);

        chipRow = new LinearLayout(this);
        chipRow.setOrientation(LinearLayout.HORIZONTAL);
        chipRow.setPadding(0, T.dp(this, 10), 0, T.dp(this, 2));
        col.addView(chipRow, new LinearLayout.LayoutParams(-1, -2));
        paintChips();

        listSlot = new LinearLayout(this);
        listSlot.setOrientation(LinearLayout.VERTICAL);
        col.addView(listSlot, new LinearLayout.LayoutParams(-1, -2));

        batchBar = new LinearLayout(this);
        batchBar.setOrientation(LinearLayout.HORIZONTAL);
        batchBar.setGravity(Gravity.CENTER_VERTICAL);
        batchBar.setPadding(0, T.dp(this, 10), 0, 0);
        batchBar.setVisibility(View.GONE);
        col.addView(batchBar, new LinearLayout.LayoutParams(-1, -2));
    }

    private void paintBatchBar() {
        if (batchBar == null) {
            return;
        }
        batchBar.removeAllViews();
        batchBar.setVisibility(batch ? View.VISIBLE : View.GONE);
        if (!batch) {
            return;
        }
        batchBar.addView(T.text(this, "已选 " + sel.size(), 12, T.ACCENT, true), new LinearLayout.LayoutParams(0, -2, 1f));
        batchBar.addView(act("停用", T.WARN, new Runnable() {
            @Override
            public void run() {
                batchRun(false, false);
            }
        }));
        batchBar.addView(act("启用", T.OK, new Runnable() {
            @Override
            public void run() {
                batchRun(true, false);
            }
        }));
        batchBar.addView(act("停止运行", T.ACCENT2, new Runnable() {
            @Override
            public void run() {
                batchRun(false, true);
            }
        }));
        batchBar.addView(act("取消", T.DIM, new Runnable() {
            @Override
            public void run() {
                batch = false;
                sel.clear();
                paintBatchBar();
                render();
            }
        }));
    }

    private View act(String label, int color, final Runnable fn) {
        TextView t = U.chip(this, label, color);
        t.setPadding(T.dp(this, 12), T.dp(this, 7), T.dp(this, 12), T.dp(this, 7));
        t.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                fn.run();
            }
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.leftMargin = T.dp(this, 6);
        t.setLayoutParams(lp);
        return t;
    }

    private void batchRun(final boolean enable, final boolean stopOnly) {
        if (sel.isEmpty()) {
            T.toast(this, "先选几个应用");
            return;
        }
        if (!canToggle()) {
            T.toast(this, "需要 Root / Shizuku / Dhizuku 任一通道");
            return;
        }
        final java.util.List<String> targets = new java.util.ArrayList<>(sel);
        T.toast(this, "开始处理 " + targets.size() + " 个");
        Task.io(new Runnable() {
            @Override
            public void run() {
                int ok = 0;
                int bad = 0;
                for (int i = 0; i < targets.size(); i++) {
                    String p = targets.get(i);
                    Priv.R r = stopOnly ? Priv.exec("am force-stop " + p, null, 15000) : SysApps.freeze(p, enable);
                    if (r != null && r.code >= 0) {
                        ok++;
                    } else {
                        bad++;
                    }
                }
                final int fok = ok;
                final int fbad = bad;
                Task.ui(new Runnable() {
                    @Override
                    public void run() {
                        T.toast(SysActivity.this, "完成 " + fok + " 个，失败 " + fbad + " 个");
                        batch = false;
                        sel.clear();
                        loaded = false;
                        paintBatchBar();
                        load();
                    }
                });
            }
        });
    }

    private void paintChips() {
        chipRow.removeAllViews();
        String[] names = {"全部", "用户", "系统", "已停用", "运行中"};
        for (int i = 0; i < names.length; i++) {
            final int idx = i;
            TextView c = U.chip(this, names[i], filter == i ? T.ACCENT : T.DIM);
            c.setPadding(T.dp(this, 12), T.dp(this, 7), T.dp(this, 12), T.dp(this, 7));
            c.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    filter = idx;
                    paintChips();
                    render();
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            if (i > 0) {
                lp.leftMargin = T.dp(this, 6);
            }
            chipRow.addView(c, lp);
        }
        TextView sortBtn = U.chip(this, sort == 0 ? "按名称" : (sort == 1 ? "按更新" : "按大小"), T.ACCENT2);
        sortBtn.setPadding(T.dp(this, 12), T.dp(this, 7), T.dp(this, 12), T.dp(this, 7));
        sortBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                sort = (sort + 1) % 3;
                paintChips();
                render();
            }
        });
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-2, -2);
        slp.leftMargin = T.dp(this, 10);
        chipRow.addView(sortBtn, slp);
    }

    private void scanLive() {
        live.clear();
        try {
            android.app.ActivityManager am = (android.app.ActivityManager) getSystemService(ACTIVITY_SERVICE);
            if (am == null) {
                return;
            }
            java.util.List<android.app.ActivityManager.RunningAppProcessInfo> ps = am.getRunningAppProcesses();
            if (ps == null) {
                return;
            }
            for (int i = 0; i < ps.size(); i++) {
                String n = ps.get(i).processName;
                if (n == null) {
                    continue;
                }
                int c = n.indexOf(':');
                live.add(c > 0 ? n.substring(0, c) : n);
            }
        } catch (Throwable t) {
        }
    }

    private void load() {
        if (loaded && all.size() > 0) {
            return;
        }
        Task.io(new Runnable() {
            @Override
            public void run() {
                final List<SysApps.App> got = SysApps.load(SysActivity.this);
                Task.ui(new Runnable() {
                    @Override
                    public void run() {
                        all.clear();
                        all.addAll(got);
                        loaded = true;
                        scanLive();
                        paintBatchBar();
                        render();
                    }
                });
            }
        });
    }

    private void render() {
        if (listSlot == null) {
            return;
        }
        listSlot.removeAllViews();
        if (!loaded) {
            listSlot.addView(skeleton());
            return;
        }
        String k = q.toLowerCase();
        List<SysApps.App> hit = new ArrayList<>();
        for (SysApps.App a : all) {
            if (filter == 1 && a.sys) {
                continue;
            }
            if (filter == 2 && !a.sys) {
                continue;
            }
            if (filter == 3 && a.enabled) {
                continue;
            }
            if (filter == 4 && !live.contains(a.pkg)) {
                continue;
            }
            if (k.length() > 0) {
                String hay = (a.name + " " + a.pkg).toLowerCase();
                if (!hay.contains(k)) {
                    continue;
                }
            }
            hit.add(a);
        }
        if (sort == 1) {
            Collections.sort(hit, new Comparator<SysApps.App>() {
                @Override
                public int compare(SysApps.App x, SysApps.App y) {
                    return Long.compare(y.last, x.last);
                }
            });
        } else if (sort == 2) {
            Collections.sort(hit, new Comparator<SysApps.App>() {
                @Override
                public int compare(SysApps.App x, SysApps.App y) {
                    return Long.compare(y.size, x.size);
                }
            });
        }
        if (countView != null) {
            countView.setText(hit.size() + " / " + all.size());
        }
        if (hit.isEmpty()) {
            listSlot.addView(empty());
            return;
        }
        Card card = new Card(this, 18, 4);
        card.noPress();
        for (int i = 0; i < hit.size(); i++) {
            final SysApps.App a = hit.get(i);
            if (i > 0) {
                card.addView(T.hline(this, 0));
            }
            card.addView(rowView(a));
        }
        listSlot.addView(card);
    }

    private View rowView(final SysApps.App a) {
        LinearLayout h = new LinearLayout(this);
        h.setGravity(Gravity.CENTER_VERTICAL);
        h.setPadding(0, T.dp(this, 9), 0, T.dp(this, 9));
        h.setClickable(true);
        if (batch && sel.contains(a.pkg)) {
            h.setBackgroundColor(0x1F37E6D0);
        }
        h.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (batch) {
                    if (sel.contains(a.pkg)) {
                        sel.remove(a.pkg);
                    } else {
                        sel.add(a.pkg);
                    }
                    paintBatchBar();
                    render();
                    return;
                }
                open(a);
            }
        });
        h.setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                if (!batch) {
                    batch = true;
                    sel.clear();
                    sel.add(a.pkg);
                    paintBatchBar();
                    render();
                    T.toast(SysActivity.this, "已进入多选，可继续点选");
                }
                return true;
            }
        });
        FrameLayout icon = new FrameLayout(this);
        icon.setLayoutParams(new LinearLayout.LayoutParams(T.dp(this, 38), T.dp(this, 38)));
        h.addView(icon);
        try {
            android.graphics.drawable.Drawable d = getPackageManager().getApplicationIcon(a.pkg);
            android.widget.ImageView iv = new android.widget.ImageView(this);
            iv.setImageDrawable(d);
            iv.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);
            icon.addView(iv, new FrameLayout.LayoutParams(-1, -1));
        } catch (Throwable t) {
            TextView l = T.text(this, a.name.length() > 0 ? a.name.substring(0, 1) : "?", 15, T.ACCENT, true);
            l.setGravity(Gravity.CENTER);
            icon.addView(l, new FrameLayout.LayoutParams(-1, -1));
        }
        LinearLayout mid = new LinearLayout(this);
        mid.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(0, -2, 1f);
        mlp.leftMargin = T.dp(this, 10);
        LinearLayout nm = new LinearLayout(this);
        nm.setGravity(Gravity.CENTER_VERTICAL);
        nm.addView(T.one(T.text(this, a.name, 13.5f, T.TEXT, true)), new LinearLayout.LayoutParams(0, -2, 1f));
        if (!a.enabled) {
            nm.addView(U.chip(this, "已停用", T.WARN));
        } else if (live.contains(a.pkg)) {
            nm.addView(U.chip(this, "运行中", T.OK));
        } else if (a.sys) {
            nm.addView(U.chip(this, "系统", T.ACCENT2));
        }
        mid.addView(nm);
        mid.addView(T.one(T.text(this, a.pkg, 10, T.DIM, false)));
        String meta = "v" + a.version + " · " + SysApps.size(a.size) + " · 组件 " + a.comps();
        mid.addView(T.one(T.text(this, meta, 10, T.FAINT, false)));
        h.addView(mid, mlp);
        TextView arrow = T.text(this, "›", 18, T.FAINT, false);
        h.addView(arrow);
        return h;
    }

    private View skeleton() {
        Card c = new Card(this, 18, 10);
        c.noPress();
        for (int i = 0; i < 6; i++) {
            LinearLayout r = new LinearLayout(this);
            r.setGravity(Gravity.CENTER_VERTICAL);
            r.setPadding(0, T.dp(this, 8), 0, T.dp(this, 8));
            View b1 = T.text(this, "", 13, T.FAINT, false);
            b1.setBackgroundColor(0x14FFFFFF);
            r.addView(b1, new LinearLayout.LayoutParams(T.dp(this, 38), T.dp(this, 38)));
            LinearLayout m = new LinearLayout(this);
            m.setOrientation(LinearLayout.VERTICAL);
            m.setPadding(T.dp(this, 10), 0, 0, 0);
            View b2 = T.text(this, "", 13, T.FAINT, false);
            b2.setBackgroundColor(0x10FFFFFF);
            m.addView(b2, new LinearLayout.LayoutParams(T.dp(this, 120), T.dp(this, 12)));
            View b3 = T.text(this, "", 13, T.FAINT, false);
            b3.setBackgroundColor(0x0CFFFFFF);
            LinearLayout.LayoutParams b3p = new LinearLayout.LayoutParams(T.dp(this, 76), T.dp(this, 9));
            b3p.topMargin = T.dp(this, 6);
            m.addView(b3, b3p);
            r.addView(m, new LinearLayout.LayoutParams(0, -2, 1f));
            c.addView(r);
        }
        return c;
    }

    private View empty() {
        Card c = new Card(this, 18, 16);
        c.noPress();
        TextView t = T.text(this, all.isEmpty() ? "没有读到应用" : "没有匹配的应用", 12.5f, T.FAINT, false);
        t.setGravity(Gravity.CENTER);
        c.addView(t);
        return c;
    }

    private void open(SysApps.App a) {
        Intent i = new Intent(this, SysDetailActivity.class);
        i.putExtra("pkg", a.pkg);
        startActivity(i);
    }

    private boolean canToggle() {
        return Priv.rootReady() || Priv.szGranted() || Priv.dzGranted();
    }
}
