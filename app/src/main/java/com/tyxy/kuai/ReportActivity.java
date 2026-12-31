package com.tyxy.kuai;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.tyxy.kuai.core.Task;
import com.tyxy.kuai.data.Logs;
import com.tyxy.kuai.ui.Card;
import com.tyxy.kuai.ui.KqAct;
import com.tyxy.kuai.ui.T;
import com.tyxy.kuai.ui.U;

import java.io.File;
import java.util.List;

public class ReportActivity extends KqAct {

    private static final int REQ_TREE = 6421;

    private LinearLayout col;
    private TextView body;
    private TextView head;
    private String text = "";

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.addView(top("诊断报告", true));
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
        Card c = new Card(this, 22, 14);
        c.noPress();
        LinearLayout v = new LinearLayout(this);
        v.setOrientation(LinearLayout.VERTICAL);
        head = T.text(this, "正在收集…", 12.5f, T.TEXT, true);
        v.addView(head);
        v.addView(T.text(this, "报告汇总设备信息、特权通道状态、权限矩阵、程序清单、崩溃堆栈与最近错误；对外分享前请确认内容范围。", 10.5f, T.DIM, false));
        LinearLayout r1 = new LinearLayout(this);
        r1.setPadding(0, T.dp(this, 12), 0, 0);
        r1.addView(U.button(this, "重新生成", true, T.ACCENT, new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                build();
            }
        }), new LinearLayout.LayoutParams(0, -2, 1f));
        r1.addView(T.space(this, 8));
        r1.addView(U.button(this, "复制", false, T.ACCENT2, new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                copy();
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
        c.addView(v);
        col.addView(c);
        col.addView(T.space(this, 12));

        Card cc = new Card(this, 18, 12);
        cc.noPress();
        LinearLayout cv = new LinearLayout(this);
        cv.setOrientation(LinearLayout.VERTICAL);
        cv.addView(T.text(this, "崩溃归档", 12.5f, T.TEXT, true));
        final List<File> files = Logs.crashFiles(this);
        if (files.isEmpty()) {
            cv.addView(T.text(this, "暂无归档。框架、任务池与页面中的未捕获异常会自动写入此处，最多保留 20 份。", 10.5f, T.FAINT, false));
        } else {
            cv.addView(T.text(this, "共 " + files.size() + " 份，点开看堆栈", 10.5f, T.DIM, false));
            for (int i = 0; i < files.size() && i < 8; i++) {
                final File f = files.get(i);
                LinearLayout row = new LinearLayout(this);
                row.setGravity(android.view.Gravity.CENTER_VERTICAL);
                row.setPadding(0, T.dp(this, 8), 0, 0);
                TextView name = T.text(this, f.getName(), 11f, T.ACCENT, true);
                name.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View x) {
                        openCrash(f);
                    }
                });
                row.addView(name, new LinearLayout.LayoutParams(0, -2, 1f));
                row.addView(U.chip(this, Logs.kb(f.length()), T.DIM));
                cv.addView(row);
            }
            if (files.size() > 8) {
                cv.addView(T.text(this, "列表仅显示最近 8 份；诊断报告会附带最新 5 份全文", 10, T.FAINT, false));
            }
            TextView clear = T.text(this, "清空崩溃归档", 11f, T.DANGER, true);
            clear.setPadding(0, T.dp(this, 12), 0, 0);
            clear.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View x) {
                    Logs.clearCrashes(ReportActivity.this);
                    KqApp.clearCrash();
                    toast("已清空");
                    build();
                }
            });
            cv.addView(clear);
        }
        cc.addView(cv);
        col.addView(cc);
        col.addView(T.space(this, 12));

        Card bc = new Card(this, 18, 12);
        bc.noPress();
        LinearLayout bv = new LinearLayout(this);
        bv.setOrientation(LinearLayout.VERTICAL);
        bv.addView(T.text(this, "报告正文", 12.5f, T.TEXT, true));
        body = U.mono(this, "…", 10.2f, T.DIM);
        body.setPadding(0, T.dp(this, 6), 0, 0);
        bv.addView(body);
        bc.addView(bv);
        col.addView(bc);

        gather();
    }

    private void gather() {
        if (head != null) {
            head.setText("正在收集…");
        }
        Task.io(new Runnable() {
            @Override
            public void run() {
                final String t = Logs.report(ReportActivity.this);
                Task.ui(new Runnable() {
                    @Override
                    public void run() {
                        text = t;
                        if (head != null) {
                            head.setText("报告已生成 · " + t.length() + " 字");
                        }
                        if (body != null) {
                            body.setText(t);
                        }
                    }
                });
            }
        });
    }

    private void copy() {
        if (text.length() == 0) {
            toast("还在生成，稍等一下");
            return;
        }
        try {
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm == null) {
                toast("这台设备没有剪贴板服务");
                return;
            }
            cm.setPrimaryClip(ClipData.newPlainText("kq-report", text));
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

    private void openCrash(File f) {
        String body = Logs.readFile(f, 64 * 1024);
        if (body.trim().length() == 0) {
            toast("这份归档读不出来");
            return;
        }
        android.widget.ScrollView sv = new android.widget.ScrollView(this);
        TextView tv = U.mono(this, body, 10.2f, T.TEXT);
        int p = T.dp(this, 14);
        tv.setPadding(p, p, p, p);
        sv.addView(tv);
        new android.app.AlertDialog.Builder(this)
                .setTitle(f.getName())
                .setView(sv)
                .setNegativeButton("关闭", null)
                .setNeutralButton("复制", new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface d, int w) {
                        try {
                            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                            if (cm != null) {
                                cm.setPrimaryClip(ClipData.newPlainText("kq-crash", Logs.readFile(f, 64 * 1024)));
                                toast("已复制");
                            }
                        } catch (Throwable t) {
                            toast("复制失败：" + t.getMessage());
                        }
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
        if (text.length() == 0) {
            toast("还在生成，稍等一下");
            return;
        }
        final String t = text;
        toast("正在导出…");
        Task.io(new Runnable() {
            @Override
            public void run() {
                String msg;
                try {
                    String name = "kq-report-" + new java.text.SimpleDateFormat("yyyyMMdd-HHmmss", java.util.Locale.ROOT).format(new java.util.Date()) + ".txt";
                    msg = Logs.exportText(ReportActivity.this, tree, name, t);
                } catch (Throwable e) {
                    msg = "导出失败：" + (e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage());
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
}
