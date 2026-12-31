package com.tyxy.kuai;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.tyxy.kuai.core.Task;
import com.tyxy.kuai.data.Logs;
import com.tyxy.kuai.data.Store;
import com.tyxy.kuai.ui.Card;
import com.tyxy.kuai.ui.GlassBg;
import com.tyxy.kuai.ui.KqAct;
import com.tyxy.kuai.ui.T;
import com.tyxy.kuai.ui.U;

import java.util.List;

public class LogActivity extends KqAct {

    private static final int REQ_TREE = 6411;

    private static final String[] LEVELS = {"全部", "调试", "信息", "警告", "错误"};
    private static final int[] LEVEL_VALUES = {Logs.DEBUG, Logs.DEBUG, Logs.INFO, Logs.WARN, Logs.ERROR};

    private LinearLayout col;
    private LinearLayout list;
    private LinearLayout scopeRow;
    private TextView count;
    private TextView sum;
    private final TextView[] chips = new TextView[5];

    private String pkg;
    private boolean allPrograms;
    private int minLevel = Logs.INFO;
    private int mode = 2;
    private String q = "";
    private android.widget.EditText search;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        pkg = getIntent() == null ? null : getIntent().getStringExtra("pkg");
        if (pkg != null && pkg.length() == 0) {
            pkg = null;
        }
        allPrograms = pkg == null;
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.addView(top("运行日志", true));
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
        col.addView(summary());
        col.addView(T.space(this, 12));
        col.addView(scopeFilters());
        col.addView(T.space(this, 10));
        col.addView(levelFilters());
        col.addView(T.space(this, 10));
        search = U.field(this, "搜关键字：接口名、文件名、报错内容");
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
                load();
            }
        });
        col.addView(U.searchBox(this, search), new LinearLayout.LayoutParams(-1, -2));
        col.addView(T.space(this, 12));
        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        col.addView(list, new LinearLayout.LayoutParams(-1, -2));
        load();
    }

    private View summary() {
        Card c = new Card(this, 22, 14);
        c.noPress();
        LinearLayout v = new LinearLayout(this);
        v.setOrientation(LinearLayout.VERTICAL);
        LinearLayout h = new LinearLayout(this);
        h.setGravity(Gravity.CENTER_VERTICAL);
        h.addView(T.text(this, "脚本、接口、权限与崩溃记录统一汇入本页", 13.5f, T.TEXT, true), new LinearLayout.LayoutParams(0, -2, 1f));
        count = U.chip(this, "0 条", T.ACCENT);
        h.addView(count);
        v.addView(h);
        sum = T.text(this, "", 10.5f, T.DIM, false);
        sum.setPadding(0, T.dp(this, 5), 0, 0);
        v.addView(sum);
        TextView tip = T.text(this, "程序内的 console.log / warn / error 会自动记录；也可调用 kq.log('warn', '…') 主动写入。", 10, T.FAINT, false);
        tip.setPadding(0, T.dp(this, 6), 0, 0);
        v.addView(tip);

        LinearLayout r1 = new LinearLayout(this);
        r1.setPadding(0, T.dp(this, 12), 0, 0);
        r1.addView(U.button(this, "刷新", true, T.ACCENT, new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                load();
            }
        }), new LinearLayout.LayoutParams(0, -2, 1f));
        r1.addView(T.space(this, 8));
        r1.addView(U.button(this, "复制全部", false, T.ACCENT2, new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                copyAll();
            }
        }), new LinearLayout.LayoutParams(0, -2, 1f));
        r1.addView(T.space(this, 8));
        r1.addView(U.button(this, "导出", false, T.ACCENT2, new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                pickTree();
            }
        }), new LinearLayout.LayoutParams(0, -2, 1f));
        v.addView(r1);

        LinearLayout r2 = new LinearLayout(this);
        r2.setPadding(0, T.dp(this, 8), 0, 0);
        r2.addView(U.button(this, "诊断报告", false, T.ACCENT2, new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                startActivity(new Intent(LogActivity.this, ReportActivity.class));
            }
        }), new LinearLayout.LayoutParams(0, -2, 1f));
        r2.addView(T.space(this, 8));
        r2.addView(U.button(this, allPrograms ? "清空全部日志" : "清空这个程序的日志", false, T.DANGER, new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                confirmClear();
            }
        }), new LinearLayout.LayoutParams(0, -2, 1f));
        v.addView(r2);
        c.addView(v);
        return c;
    }

    private View scopeFilters() {
        scopeRow = new LinearLayout(this);
        scopeRow.setGravity(Gravity.CENTER_VERTICAL);
        if (pkg == null) {
            scopeRow.addView(U.chip(this, "全部程序", T.ACCENT));
            return scopeRow;
        }
        scopeRow.addView(chip("这个程序", !allPrograms, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                allPrograms = false;
                repaintScope();
                load();
            }
        }));
        scopeRow.addView(T.space(this, 8));
        scopeRow.addView(chip("全部程序", allPrograms, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                allPrograms = true;
                repaintScope();
                load();
            }
        }));
        return scopeRow;
    }

    private void repaintScope() {
        if (scopeRow == null || pkg == null) {
            return;
        }
        for (int i = 0; i < scopeRow.getChildCount(); i++) {
            View v = scopeRow.getChildAt(i);
            if (v instanceof TextView && v.getTag() instanceof Boolean) {
                boolean mine = (Boolean) v.getTag();
                paint((TextView) v, mine ? !allPrograms : allPrograms);
            }
        }
    }

    private TextView chip(String label, boolean on, View.OnClickListener l) {
        TextView t = T.text(this, label, 11.5f, T.DIM, true);
        t.setGravity(Gravity.CENTER);
        t.setPadding(T.dp(this, 12), T.dp(this, 7), T.dp(this, 12), T.dp(this, 7));
        t.setClickable(true);
        t.setTag("这个程序".equals(label) ? Boolean.TRUE : Boolean.FALSE);
        t.setOnClickListener(l);
        paint(t, on);
        return t;
    }

    private void paint(TextView t, boolean on) {
        t.setTextColor(on ? 0xFF04120F : T.DIM);
        GlassBg g = on ? GlassBg.solid(T.alpha(T.ACCENT, 240), T.alpha(T.ACCENT, 255)) : GlassBg.accent(T.ACCENT);
        g.radius = T.dp(this, 12);
        t.setBackground(g);
        t.setAlpha(on ? 1f : 0.6f);
    }

    private View levelFilters() {
        LinearLayout h = new LinearLayout(this);
        h.setGravity(Gravity.CENTER_VERTICAL);
        for (int i = 0; i < LEVELS.length; i++) {
            final int idx = i;
            TextView t = T.text(this, LEVELS[i], 11.5f, T.DIM, true);
            t.setGravity(Gravity.CENTER);
            t.setPadding(T.dp(this, 11), T.dp(this, 7), T.dp(this, 11), T.dp(this, 7));
            t.setClickable(true);
            t.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    minLevel = LEVEL_VALUES[idx];
                    mode = idx;
                    for (int j = 0; j < chips.length; j++) {
                        if (chips[j] != null) {
                            paintChipIndex(j, j == idx);
                        }
                    }
                    load();
                }
            });
            chips[i] = t;
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            if (i > 0) {
                lp.leftMargin = T.dp(this, 7);
            }
            h.addView(t, lp);
        }
        for (int j = 0; j < chips.length; j++) {
            paintChipIndex(j, j == 2);
        }
        return h;
    }

    private void paintChipIndex(int i, boolean on) {
        if (chips[i] == null) {
            return;
        }
        chips[i].setTextColor(on ? 0xFF04120F : T.DIM);
        GlassBg g = on ? GlassBg.solid(T.alpha(T.ACCENT, 240), T.alpha(T.ACCENT, 255)) : GlassBg.accent(T.ACCENT);
        g.radius = T.dp(this, 12);
        chips[i].setBackground(g);
        chips[i].setAlpha(on ? 1f : 0.6f);
    }

    private void load() {
        if (list == null) {
            return;
        }
        final int lv = minLevel;
        final String fPkg = allPrograms ? null : pkg;
        final String kw = q;
        Task.serial(new Runnable() {
            @Override
            public void run() {
                List<Logs.Row> got = Logs.tail(300, lv, fPkg, kw);
                final List<Logs.Row> rows = new java.util.ArrayList<>();
                boolean onlyDebug = lv == Logs.DEBUG && mode == 1;
                for (Logs.Row r : got) {
                    if (onlyDebug && r.level > Logs.DEBUG) {
                        continue;
                    }
                    rows.add(r);
                }
                int n = -1;
                try {
                    n = Logs.count();
                } catch (Throwable t) {
                    n = -1;
                }
                final int total = n;
                Task.ui(new Runnable() {
                    @Override
                    public void run() {
                        render(rows, total);
                    }
                });
            }
        });
    }

    private void render(List<Logs.Row> rows, int total) {
        if (list == null) {
            return;
        }
        list.removeAllViews();
        if (count != null) {
            count.setText(rows.size() + " 条");
        }
        if (sum != null) {
            long data = 0;
            try {
                data = Store.size(com.tyxy.kuai.data.Paths.dbFile(this));
            } catch (Throwable ignored) {
            }
            int crashes = Logs.crashCount(LogActivity.this);
            sum.setText("显示 " + rows.size() + " 条 · 库里共 " + total + " 条 · 上限 2000 条 · 库文件 " + kb(data) + (crashes > 0 ? " · 崩溃归档 " + crashes + " 份" : ""));
        }
        if (rows.isEmpty()) {
            TextView t = T.text(this, "当前筛选条件下暂无记录。", 12, T.FAINT, false);
            t.setGravity(Gravity.CENTER);
            t.setPadding(T.dp(this, 10), T.dp(this, 26), T.dp(this, 10), T.dp(this, 26));
            list.addView(t, new LinearLayout.LayoutParams(-1, -2));
            return;
        }
        for (int i = rows.size() - 1; i >= 0; i--) {
            list.addView(row(rows.get(i)), new LinearLayout.LayoutParams(-1, -2));
            list.addView(T.space(this, 7));
        }
    }

    private View row(final Logs.Row r) {
        int color = Logs.colorOf(r.level);
        Card c = new Card(this, 18, 11);
        c.noPress();
        LinearLayout v = new LinearLayout(this);
        v.setOrientation(LinearLayout.VERTICAL);
        LinearLayout h = new LinearLayout(this);
        h.setGravity(Gravity.CENTER_VERTICAL);
        h.addView(T.text(this, Logs.stamp(r.ts), 10, T.FAINT, false));
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(0, -2, 1f);
        slp.leftMargin = T.dp(this, 8);
        String src = r.source == null ? "" : r.source;
        if (src.startsWith("perm:")) {
            src = "权限 " + src.substring(5);
        } else if (src.equals(Logs.S_WEB)) {
            src = "脚本";
        } else if (src.equals(Logs.S_CONSOLE)) {
            src = "控制台";
        } else if (src.equals(Logs.S_API)) {
            src = "程序";
        } else if (src.equals(Logs.S_CRASH)) {
            src = "崩溃";
        } else if (src.equals(Logs.S_PERM)) {
            src = "权限";
        }
        h.addView(T.text(this, src, 11, color, true), slp);
        h.addView(U.chip(this, Logs.labelOf(r.level), color));
        v.addView(h);
        if (r.pkg != null && r.pkg.length() > 0) {
            TextView p = T.text(this, r.pkg, 10.2f, T.DIM, false);
            p.setPadding(0, T.dp(this, 3), 0, 0);
            v.addView(p);
        }
        final TextView body = U.mono(this, r.text, 10, T.TEXT);
        body.setMaxLines(6);
        body.setPadding(0, T.dp(this, 5), 0, 0);
        body.setClickable(true);
        body.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                body.setMaxLines(body.getMaxLines() == 6 ? 200 : 6);
            }
        });
        v.addView(body);
        c.addView(v);
        return c;
    }

    private void copyAll() {
        try {
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm == null) {
                toast("这台设备没有剪贴板服务");
                return;
            }
            cm.setPrimaryClip(ClipData.newPlainText("kq-log", Logs.copyText(minLevel, allPrograms ? null : pkg, q)));
            toast("已复制到剪贴板");
        } catch (Throwable t) {
            toast("复制失败：" + t.getMessage());
        }
    }

    private void pickTree() {
        try {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                    | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
            startActivityForResult(i, REQ_TREE);
        } catch (Throwable t) {
            toast("这台设备不支持选择目录：" + t.getMessage());
        }
    }

    private void confirmClear() {
        final String target = allPrograms ? null : pkg;
        new android.app.AlertDialog.Builder(this)
                .setTitle(target == null ? "清空全部日志" : "清空这个程序的日志")
                .setMessage("删除后无法恢复，如需保留请先导出。")
                .setNegativeButton("取消", null)
                .setPositiveButton("清空", new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface d, int w) {
                        Logs.clearPkg(target);
                        toast("已清空");
                        load();
                    }
                })
                .show();
    }

    @Override
    protected void onActivityResult(int code, int res, Intent data) {
        super.onActivityResult(code, res, data);
        if (code != REQ_TREE || res != RESULT_OK || data == null || data.getData() == null) {
            return;
        }
        final Uri tree = data.getData();
        final int lv = minLevel;
        final String fPkg = allPrograms ? null : pkg;
        final String kw = q;
        toast("正在导出…");
        Task.io(new Runnable() {
            @Override
            public void run() {
                String msg;
                try {
                    msg = Logs.export(LogActivity.this, tree, Logs.fileName(), lv, fPkg, kw);
                } catch (Throwable t) {
                    msg = "导出失败：" + (t.getMessage() == null ? t.getClass().getSimpleName() : t.getMessage());
                }
                final String m = msg;
                Task.ui(new Runnable() {
                    @Override
                    public void run() {
                        toast(m);
                    }
                });
            }
        });
    }

    private static String kb(long n) {
        if (n < 1024) {
            return n + " B";
        }
        if (n < 1024 * 1024) {
            return (n / 1024) + " KB";
        }
        return String.format(java.util.Locale.ROOT, "%.1f MB", n / 1024.0 / 1024.0);
    }
}
