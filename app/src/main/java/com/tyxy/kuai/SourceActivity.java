package com.tyxy.kuai;

import android.app.ProgressDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.tyxy.kuai.core.Task;
import com.tyxy.kuai.data.Logs;
import com.tyxy.kuai.data.Reg;
import com.tyxy.kuai.data.Source;
import com.tyxy.kuai.page.InstallFlow;
import com.tyxy.kuai.ui.Card;
import com.tyxy.kuai.ui.KqAct;
import com.tyxy.kuai.ui.T;
import com.tyxy.kuai.ui.U;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class SourceActivity extends KqAct {

    private static final String SAMPLE = "{\n"
            + "  \"name\": \"我的应用源\",\n"
            + "  \"updated\": \"2026-12-31\",\n"
            + "  \"items\": [\n"
            + "    {\n"
            + "      \"pkg\": \"com.example.demo\",\n"
            + "      \"name\": \"程序名称\",\n"
            + "      \"version\": \"1.0.0\",\n"
            + "      \"vcode\": 1,\n"
            + "      \"size\": 184320,\n"
            + "      \"sha256\": \"填写安装包的 SHA-256\",\n"
            + "      \"url\": \"https://example.com/demo.kqpg\",\n"
            + "      \"mirror\": [\"https://mirror.example.com/demo.kqpg\"],\n"
            + "      \"category\": \"工具\",\n"
            + "      \"note\": \"一句话说明\"\n"
            + "    }\n"
            + "  ]\n"
            + "}";

    private static final int MODE_ALL = 0;
    private static final int MODE_UPDATE = 1;
    private static final int MODE_INSTALLED = 2;

    private LinearLayout col;
    private TextView head;
    private Source.State state = new Source.State();
    private InstallFlow flow;
    private boolean loading;
    private LinearLayout introSlot;
    private LinearLayout sourceSlot;
    private LinearLayout listSlot;
    private LinearLayout chipsRow;
    private EditText search;
    private String query = "";
    private int mode = MODE_ALL;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        flow = new InstallFlow(this).after(new InstallFlow.After() {
            @Override
            public void onDone(boolean ok, String msg) {
                load(false);
            }
        });
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        LinearLayout bar = top("应用源", true);
        action(bar, "刷新", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                load(true);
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

        introSlot = new LinearLayout(this);
        introSlot.setOrientation(LinearLayout.VERTICAL);
        col.addView(introSlot, new LinearLayout.LayoutParams(-1, -2));

        col.addView(U.section(this, "来源"));
        sourceSlot = new LinearLayout(this);
        sourceSlot.setOrientation(LinearLayout.VERTICAL);
        col.addView(sourceSlot, new LinearLayout.LayoutParams(-1, -2));

        col.addView(filterCard());

        listSlot = new LinearLayout(this);
        listSlot.setOrientation(LinearLayout.VERTICAL);
        col.addView(listSlot, new LinearLayout.LayoutParams(-1, -2));

        render();
        load(false);
    }

    private View filterCard() {
        Card c = new Card(this, 20, 12);
        c.noPress();
        LinearLayout v = new LinearLayout(this);
        v.setOrientation(LinearLayout.VERTICAL);
        search = U.field(this, "搜索名称、标识或分类");
        search.setText(query);
        search.addTextChangedListener(new android.text.TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int a, int b, int d) {
            }

            @Override
            public void onTextChanged(CharSequence s, int a, int b, int d) {
            }

            @Override
            public void afterTextChanged(android.text.Editable e) {
                query = e == null ? "" : e.toString().trim();
                renderList();
            }
        });
        v.addView(U.searchBox(this, search), new LinearLayout.LayoutParams(-1, -2));
        chipsRow = new LinearLayout(this);
        chipsRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(-1, -2);
        clp.topMargin = T.dp(this, 10);
        v.addView(chipsRow, clp);
        c.addView(v);
        return c;
    }

    private int updateCount() {
        int n = 0;
        for (int i = 0; i < state.items.size(); i++) {
            Source.Entry e = state.items.get(i);
            if (Source.installed(e) && e.vcode > installedVcode(e)) {
                n++;
            }
        }
        return n;
    }

    private int installedCount() {
        int n = 0;
        for (int i = 0; i < state.items.size(); i++) {
            if (Source.installed(state.items.get(i))) {
                n++;
            }
        }
        return n;
    }

    private void renderChips() {
        chipsRow.removeAllViews();
        String[] labels = {"全部 " + state.items.size(), "可更新 " + updateCount(), "已安装 " + installedCount()};
        for (int i = 0; i < labels.length; i++) {
            final int m = i;
            TextView t = U.chip(this, labels[i], mode == i ? T.ACCENT : T.DIM);
            t.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (mode == m) {
                        return;
                    }
                    mode = m;
                    renderChips();
                    renderList();
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            if (i > 0) {
                lp.leftMargin = T.dp(this, 8);
            }
            chipsRow.addView(t, lp);
        }
    }

    private void render() {
        introSlot.removeAllViews();
        introSlot.addView(intro(), new LinearLayout.LayoutParams(-1, -2));
        introSlot.addView(T.space(this, 10));
        sourceSlot.removeAllViews();
        sourceSlot.addView(sourceCard(), new LinearLayout.LayoutParams(-1, -2));
        renderChips();
        renderList();
    }

    private void renderList() {
        if (listSlot == null) {
            return;
        }
        listSlot.removeAllViews();
        List<Source.Entry> list = filtered();
        listSlot.addView(U.section(this, "程序"));
        if (state.items.isEmpty()) {
            listSlot.addView(hintCard(loading ? "正在读取索引…" : "索引里还没有程序。刷新来源后即可浏览。"));
            return;
        }
        if (list.isEmpty()) {
            listSlot.addView(hintCard("没有匹配的程序，换个关键词或切换到「全部」。"));
            return;
        }
        listSlot.addView(itemCard(list), new LinearLayout.LayoutParams(-1, -2));
    }

    private View hintCard(String s) {
        Card c = new Card(this, 18, 14);
        c.noPress();
        c.addView(T.text(this, s, 12, T.FAINT, false), new android.widget.FrameLayout.LayoutParams(-1, -2));
        return c;
    }

    private List<Source.Entry> filtered() {
        List<Source.Entry> out = new ArrayList<Source.Entry>();
        String q = query.toLowerCase();
        for (int i = 0; i < state.items.size(); i++) {
            Source.Entry e = state.items.get(i);
            if (mode == MODE_UPDATE && !(Source.installed(e) && e.vcode > installedVcode(e))) {
                continue;
            }
            if (mode == MODE_INSTALLED && !Source.installed(e)) {
                continue;
            }
            if (q.length() > 0) {
                String blob = (e.name + " " + e.pkg + " " + (e.category == null ? "" : e.category) + " " + e.note).toLowerCase();
                if (!blob.contains(q)) {
                    continue;
                }
            }
            out.add(e);
        }
        return out;
    }

    private void load(final boolean net) {
        if (loading) {
            return;
        }
        loading = true;
        if (head != null) {
            head.setText(net ? "正在拉取来源索引…" : "正在读取本地索引…");
        }
        Task.io(new Runnable() {
            @Override
            public void run() {
                final Source.State s;
                try {
                    s = net ? Source.refresh(SourceActivity.this) : Source.cached(SourceActivity.this);
                } catch (Throwable t) {
                    Logs.write(Logs.ERROR, Logs.S_SYS, "", "应用源读取失败：" + t.getMessage());
                    Task.ui(new Runnable() {
                        @Override
                        public void run() {
                            loading = false;
                            render();
                        }
                    });
                    return;
                }
                Task.ui(new Runnable() {
                    @Override
                    public void run() {
                        loading = false;
                        state = s;
                        render();
                    }
                });
            }
        });
    }

    private View intro() {
        Card c = new Card(this, 22, 16);
        c.noPress();
        LinearLayout v = new LinearLayout(this);
        v.setOrientation(LinearLayout.VERTICAL);
        head = T.text(this, state.at <= 0 ? "还没有刷新过" : "上次刷新 " + state.updatedText(), 12.5f, T.TEXT, true);
        v.addView(head);
        v.addView(T.text(this, "应用源是一份 JSON 索引，列出程序名称、版本、地址与 SHA-256。框架按索引比对已装版本，下载后先校验指纹再进入安装预检，多个地址依次尝试。", 10.5f, T.DIM, false));
        LinearLayout r = new LinearLayout(this);
        r.setPadding(0, T.dp(this, 12), 0, 0);
        r.addView(U.button(this, "添加来源", true, T.ACCENT, new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                addDialog();
            }
        }), new LinearLayout.LayoutParams(0, -2, 1f));
        r.addView(T.space(this, 8));
        r.addView(U.button(this, "索引模板", false, T.ACCENT2, new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                copySample();
            }
        }), new LinearLayout.LayoutParams(0, -2, 1f));
        v.addView(r);
        int pend = com.tyxy.kuai.data.Updater.pending(state.items).size();
        if (pend > 0) {
            LinearLayout r2 = new LinearLayout(this);
            r2.setPadding(0, T.dp(this, 8), 0, 0);
            r2.addView(U.button(this, "全部更新（" + pend + "）", true, T.OK, new View.OnClickListener() {
                @Override
                public void onClick(View x) {
                    updateAll();
                }
            }), new LinearLayout.LayoutParams(0, -2, 1f));
            v.addView(r2);
        }
        c.addView(v);
        return c;
    }

    private void updateAll() {
        final int n = com.tyxy.kuai.data.Updater.pending(state.items).size();
        new android.app.AlertDialog.Builder(this)
                .setTitle("更新 " + n + " 个程序")
                .setMessage("逐个下载并校验指纹，通过后覆盖安装，程序数据保留。\n中途失败的程序会跳过并记入日志。")
                .setNegativeButton("取消", null)
                .setPositiveButton("开始", new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface d, int w) {
                        runUpdate(n);
                    }
                })
                .show();
    }

    private void runUpdate(int total) {
        final android.app.ProgressDialog pd = new android.app.ProgressDialog(this);
        pd.setTitle("正在更新");
        pd.setMax(total);
        pd.setProgressStyle(android.app.ProgressDialog.STYLE_HORIZONTAL);
        pd.setCancelable(true);
        pd.setOnCancelListener(new android.content.DialogInterface.OnCancelListener() {
            @Override
            public void onCancel(android.content.DialogInterface d) {
                com.tyxy.kuai.data.Updater.cancel();
            }
        });
        pd.show();
        com.tyxy.kuai.data.Updater.run(state.items, new com.tyxy.kuai.data.Updater.Cb() {
            @Override
            public void at(int index, int total, String name, boolean ok, String msg) {
                pd.setProgress(index);
                pd.setMessage((ok ? "已完成 " : "已跳过 ") + name);
            }

            @Override
            public void done(int ok, int fail, int skipped, boolean stopped) {
                try {
                    pd.dismiss();
                } catch (Throwable ignored) {
                }
                if (stopped) {
                    toast("已停止，完成 " + ok + " 个");
                } else if (fail == 0) {
                    toast("已更新 " + ok + " 个程序");
                } else {
                    new android.app.AlertDialog.Builder(SourceActivity.this)
                            .setTitle("更新完成 " + ok + " 个，失败 " + fail + " 个")
                            .setMessage(com.tyxy.kuai.data.Updater.lastReport)
                            .setPositiveButton("知道了", null)
                            .show();
                }
                load(true);
            }
        });
    }

    private void askInstallAll(final List<Source.Entry> list, String source) {
        new android.app.AlertDialog.Builder(this)
                .setTitle("安装这一来源的 " + list.size() + " 个程序？")
                .setMessage("来自「" + source + "」。没装的装上，装过但来源更新的升上去，已是最新的不动；逐个下载并校验指纹，通过后安装。")
                .setNegativeButton("取消", null)
                .setPositiveButton("开始安装", new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface d, int w) {
                        runInstallAll(list);
                    }
                })
                .show();
    }

    private void runInstallAll(List<Source.Entry> list) {
        final android.app.ProgressDialog pd = new android.app.ProgressDialog(this);
        pd.setTitle("正在安装");
        pd.setMax(list.size());
        pd.setProgressStyle(android.app.ProgressDialog.STYLE_HORIZONTAL);
        pd.setCancelable(true);
        pd.setOnCancelListener(new android.content.DialogInterface.OnCancelListener() {
            @Override
            public void onCancel(android.content.DialogInterface d) {
                com.tyxy.kuai.data.Updater.cancel();
            }
        });
        pd.show();
        com.tyxy.kuai.data.Updater.installAll(list, new com.tyxy.kuai.data.Updater.Cb() {
            @Override
            public void at(int index, int total, String name, boolean ok, String msg) {
                pd.setProgress(index);
                pd.setMessage((ok ? "已装好 " : "已跳过 ") + name);
            }

            @Override
            public void done(int ok, int fail, int skipped, boolean stopped) {
                try {
                    pd.dismiss();
                } catch (Throwable ignored) {
                }
                if (stopped) {
                    toast("已停止，装好 " + ok + " 个");
                } else if (fail == 0) {
                    toast("已装好 " + ok + " 个程序");
                } else {
                    new android.app.AlertDialog.Builder(SourceActivity.this)
                            .setTitle("装好 " + ok + " 个，失败 " + fail + " 个")
                            .setMessage(com.tyxy.kuai.data.Updater.lastReport)
                            .setPositiveButton("知道了", null)
                            .show();
                }
                load(true);
            }
        });
    }

    private View sourceCard() {
        Card c = new Card(this, 18, 6);
        c.noPress();
        LinearLayout v = new LinearLayout(this);
        v.setOrientation(LinearLayout.VERTICAL);
        if (state.sources.isEmpty()) {
            v.addView(T.text(this, "还没有添加来源。添加一份索引地址即可浏览与安装其中的程序。", 10.5f, T.FAINT, false));
        }
        for (int i = 0; i < state.sources.size(); i++) {
            final Source.Src s = state.sources.get(i);
            if (i > 0) {
                v.addView(T.hline(this, 0));
            }
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.VERTICAL);
            row.setPadding(0, T.dp(this, 9), 0, T.dp(this, 9));
            LinearLayout t1 = new LinearLayout(this);
            t1.setGravity(Gravity.CENTER_VERTICAL);
            t1.addView(T.one(T.text(this, s.label(), 13f, T.TEXT, true)), new LinearLayout.LayoutParams(0, -2, 1f));
            if (s.builtin) {
                t1.addView(U.chip(this, "内置", T.ACCENT2));
                t1.addView(T.space(this, 6));
            }
            t1.addView(U.chip(this, s.ok ? s.count + " 项" : "不可用", s.ok ? T.OK : T.DANGER));
            row.addView(t1);
            row.addView(T.one(T.text(this, s.builtin ? "内置来源 · 随版本更新" : s.url, 10.2f, T.FAINT, false)));
            if (s.err != null && s.err.length() > 0) {
                row.addView(T.two(T.text(this, s.err, 10, T.WARN, false)));
            } else if (s.updated != null && s.updated.length() > 0) {
                row.addView(T.one(T.text(this, "索引更新 " + s.updated, 10, T.DIM, false)));
            }
            LinearLayout ops = new LinearLayout(this);
            ops.setPadding(0, T.dp(this, 6), 0, 0);
            ops.addView(U.button(this, "刷新", false, T.ACCENT, new View.OnClickListener() {
                @Override
                public void onClick(View x) {
                    load(true);
                }
            }), new LinearLayout.LayoutParams(T.dp(this, 92), -2));
            ops.addView(T.space(this, 8));
            if (!s.builtin) {
                ops.addView(U.button(this, "删除", false, T.DANGER, new View.OnClickListener() {
                    @Override
                    public void onClick(View x) {
                        Reg.removeSource(s.url);
                        Source.cache(SourceActivity.this, s.url).delete();
                        load(false);
                    }
                }), new LinearLayout.LayoutParams(T.dp(this, 92), -2));
            }
            List<Source.Entry> mineList = new ArrayList<>();
            for (Source.Entry e : state.items) {
                if (e != null && s.url.equals(e.from) && !Source.installed(e)) {
                    mineList.add(e);
                }
            }
            if (!mineList.isEmpty()) {
                final List<Source.Entry> mine = mineList;
                ops.addView(T.space(this, 8));
                ops.addView(U.button(this, "安装全部 " + mine.size(), true, T.OK, new View.OnClickListener() {
                    @Override
                    public void onClick(View x) {
                        askInstallAll(mine, s.label());
                    }
                }), new LinearLayout.LayoutParams(T.dp(this, 104), -2));
            }
            row.addView(ops);
            v.addView(row);
        }
        c.addView(v);
        return c;
    }

    private View itemCard(List<Source.Entry> list) {
        Card c = new Card(this, 18, 6);
        c.noPress();
        LinearLayout v = new LinearLayout(this);
        v.setOrientation(LinearLayout.VERTICAL);
        String cat = "";
        for (int i = 0; i < list.size(); i++) {
            final Source.Entry e = list.get(i);
            String g = e.category == null ? "" : e.category;
            if (g.length() > 0 && !g.equals(cat)) {
                cat = g;
                TextView gt = T.text(this, g, 10.5f, T.ACCENT2, true);
                gt.setPadding(0, T.dp(this, 10), 0, 0);
                v.addView(gt);
            }
            if (i > 0) {
                v.addView(T.hline(this, 0));
            }
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, T.dp(this, 10), 0, T.dp(this, 10));
            row.addView(U.letterTile(this, e.name.length() > 0 ? e.name.substring(0, 1) : "程", T.ACCENT, 36), new LinearLayout.LayoutParams(T.dp(this, 36), T.dp(this, 36)));
            row.setLayoutParams(new LinearLayout.LayoutParams(-1, -2));
            LinearLayout mid = new LinearLayout(this);
            mid.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(0, -2, 1f);
            mlp.leftMargin = T.dp(this, 10);
            mid.addView(T.one(T.text(this, e.name, 13.5f, T.TEXT, true)));
            String sub = "v" + e.version + (e.sizeText().length() > 0 ? " · " + e.sizeText() : "");
            mid.addView(T.one(T.text(this, sub, 10, T.DIM, false)));
            String st = Source.status(e);
            mid.addView(T.one(T.text(this, st + (e.note.length() > 0 ? " · " + e.note : ""), 10, st.contains("可更新") ? T.WARN : T.FAINT, false)));
            row.addView(mid, mlp);
            boolean can = e.vcode > Source.hostVcode(e);
            boolean latest = e.vcode == Source.hostVcode(e);
            String label = !Source.installed(e) ? "安装" : (can ? "更新" : "已装");
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(-2, -2);
            blp.leftMargin = T.dp(this, 6);
            row.addView(U.button(this, label, can || !Source.installed(e), can || !Source.installed(e) ? T.ACCENT : T.DIM, new View.OnClickListener() {
                @Override
                public void onClick(View x) {
                    if (Source.installed(e) && e.vcode <= Source.hostVcode(e)) {
                        toast(e.vcode < Source.hostVcode(e) ? "本机这份比来源新，不需要动它" : "已经是最新的了");
                        return;
                    }
                    confirm(e);
                }
            }), blp);
            v.addView(row, new LinearLayout.LayoutParams(-1, -2));
        }
        c.addView(v, new android.widget.FrameLayout.LayoutParams(-1, -2));
        return c;
    }

    private int installedVcode(Source.Entry e) {
        com.tyxy.kuai.data.Spec s = KqApp.app.db.get(e.pkg);
        return s == null ? 0 : s.vcode;
    }

    private void confirm(final Source.Entry e) {
        StringBuilder sb = new StringBuilder();
        sb.append("名称  ").append(e.name).append('\n');
        sb.append("标识  ").append(e.pkg).append('\n');
        sb.append("版本  ").append(e.version).append(" (").append(e.vcode).append(")\n");
        if (e.author.length() > 0) {
            sb.append("开发者  ").append(e.author).append('\n');
        }
        sb.append("地址  ").append(e.urls().size()).append(" 个").append('\n');
        sb.append("指纹  ").append(e.sha.length() > 0 ? e.sha : "来源未提供，将在安装预检中确认签名").append('\n');
        sb.append("\n下载后会先校验指纹，通过后再进入安装预检。");
        new android.app.AlertDialog.Builder(this)
                .setTitle("从应用源安装")
                .setMessage(sb.toString())
                .setPositiveButton("下载", new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface d, int w) {
                        fetch(e);
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void fetch(final Source.Entry e) {
        final ProgressDialog pd = new ProgressDialog(this);
        pd.setMessage("正在下载…");
        pd.setCancelable(false);
        pd.show();
        Task.io(new Runnable() {
            @Override
            public void run() {
                final File f;
                String err = null;
                try {
                    f = Source.download(e);
                } catch (Throwable t) {
                    err = t.getMessage() == null ? "下载失败" : t.getMessage();
                    Task.ui(new Runnable() {
                        @Override
                        public void run() {
                            pd.dismiss();
                        }
                    });
                    final String m = err;
                    Task.ui(new Runnable() {
                        @Override
                        public void run() {
                            new android.app.AlertDialog.Builder(SourceActivity.this)
                                    .setTitle("下载没有完成")
                                    .setMessage(m)
                                    .setPositiveButton("知道了", null)
                                    .show();
                        }
                    });
                    return;
                }
                Logs.write(Logs.INFO, Logs.S_SYS, e.pkg, "从应用源下载完成：" + e.name + " v" + e.version);
                Task.ui(new Runnable() {
                    @Override
                    public void run() {
                        pd.dismiss();
                        flow.file(f, e.sha);
                    }
                });
            }
        });
    }

    private void addDialog() {
        final EditText et = U.field(this, "https://…/index.json");
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int p = T.dp(this, 14);
        box.setPadding(p, T.dp(this, 6), p, 0);
        box.addView(et);
        box.addView(T.text(this, "支持 http/https，索引不超过 2MB。已添加的地址会缓存 6 小时，刷新时重新拉取。", 10, T.FAINT, false));
        new android.app.AlertDialog.Builder(this)
                .setTitle("添加应用源")
                .setView(box)
                .setPositiveButton("添加", new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface d, int w) {
                        String u = et.getText().toString().trim();
                        if (u.length() == 0) {
                            toast("请先填写索引地址");
                            return;
                        }
                        if (!Reg.addSource(u)) {
                            toast("地址无效或已经添加过");
                            return;
                        }
                        load(true);
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void copySample() {
        try {
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            cm.setPrimaryClip(ClipData.newPlainText("kq-source", SAMPLE));
            toast("索引模板已复制，改好地址与指纹即可托管");
        } catch (Throwable t) {
            toast("复制失败：" + t.getMessage());
        }
    }
}
