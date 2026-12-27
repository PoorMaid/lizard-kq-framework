package com.tyxy.kuai.page;

import android.app.ProgressDialog;
import android.content.Intent;
import android.net.Uri;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.tyxy.kuai.KqApp;
import com.tyxy.kuai.SpecActivity;
import com.tyxy.kuai.core.Task;
import com.tyxy.kuai.data.Parser;
import com.tyxy.kuai.ui.Card;
import com.tyxy.kuai.ui.GlassBg;
import com.tyxy.kuai.ui.KqAct;
import com.tyxy.kuai.ui.T;
import com.tyxy.kuai.ui.U;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.List;

public class StoreView extends P {

    public static final int REQ_IMPORT = 4101;
    public static final int REQ_TREE = 4102;
    private static final String[] SAMPLES = {"sys.kqpg", "term.kqpg", "files.kqpg", "apps.kqpg", "notes.kqpg", "browser.kqpg"};
    private static final String[][] META = {
            {"系统管理台", "Dhizuku 设备所有者：改设置、管应用、授权限", "system"},
            {"终端", "Root / Shizuku / 应用身份执行命令", "cap.shell"},
            {"文件管家", "浏览与读写私有目录、共享存储", "cap.file"},
            {"应用管理", "列出应用、强制停止与卸载", "cap.app"},
            {"便签", "纯本地便签，演示存储与界面", "cap.file"},
            {"浏览器", "原生快程序，自带多标签 WebView", "native"},
    };

    public StoreView(KqAct a) {
        super(a);
        refresh();
    }

    @Override
    protected void render() {
        col.removeAllViews();
        col.addView(importCard());
        col.addView(U.section(act, "内置示例"));
        for (int i = 0; i < SAMPLES.length; i++) {
            col.addView(sample(SAMPLES[i], META[i][0], META[i][1], META[i][2]));
            col.addView(T.space(act, 9));
        }
        col.addView(U.section(act, "开发者"));
        col.addView(devCard());
    }

    private View importCard() {
        Card c = new Card(act, 26, 18);
        c.noPress();
        GlassBg g = GlassBg.card();
        g.radius = T.dp(act, 26);
        g.top = T.alpha(T.WARN, 42);
        g.bottom = T.alpha(T.WARN, 10);
        g.strokeTop = T.alpha(T.WARN, 110);
        g.strokeBottom = T.alpha(T.WARN, 24);
        c.setBackground(g);
        c.bg = g;
        LinearLayout v = new LinearLayout(act);
        v.setOrientation(LinearLayout.VERTICAL);
        TextView t = T.text(act, "导入快程序包", 16, T.TEXT, true);
        v.addView(t);
        TextView s = T.text(act, "单个 .kqpg 装一个；zip 里放多个 .kqpg 会当成应用集，可以勾选批量安装并批量配权限。", 11.5f, T.DIM, false);
        s.setPadding(0, T.dp(act, 6), 0, T.dp(act, 14));
        v.addView(s);
        v.addView(U.button(act, "选择安装包", true, T.ACCENT, new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                pick();
            }
        }));
        v.addView(T.space(act, 8));
        v.addView(U.button(act, "从链接安装", false, T.ACCENT2, new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                urlInstall();
            }
        }));
        c.addView(v);
        return c;
    }

    private void setPane(File set) {
        try {
            act.startActivity(new Intent(act, com.tyxy.kuai.BundleActivity.class).putExtra("path", set.getAbsolutePath()));
        } catch (Throwable t) {
            act.toast("打开应用集失败：" + t.getMessage());
        }
    }

    private void pickTree() {
        try {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
            act.startActivityForResult(i, REQ_TREE);
        } catch (Throwable t) {
            act.toast("无法打开目录选择器：" + t.getMessage());
        }
    }

    private void exportKit(final Uri tree) {
        final ProgressDialog pd = new ProgressDialog(act);
        pd.setMessage("正在写入开发套件…");
        pd.setCancelable(false);
        pd.show();
        Task.io(new Runnable() {
            @Override
            public void run() {
                String msg;
                try {
                    msg = com.tyxy.kuai.data.DevKit.export(act, tree, "蜥蜴快程序开发套件-" + KqApp.VERSION + ".zip");
                } catch (Throwable t) {
                    msg = "导出失败：" + t.getMessage();
                }
                final String m = msg;
                Task.ui(new Runnable() {
                    @Override
                    public void run() {
                        pd.dismiss();
                        act.toast(m);
                        new android.app.AlertDialog.Builder(act)
                                .setTitle("开发套件")
                                .setMessage(m + "\n\n解压后先看 README.md：里面是五分钟上手流程、目录说明和两种类型的区别。")
                                .setPositiveButton("知道了", null)
                                .show();
                    }
                });
            }
        });
    }

    private void pick() {
        try {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.setType("*/*");
            act.startActivityForResult(i, REQ_IMPORT);
        } catch (Throwable t) {
            act.toast("无法打开文件选择器：" + t.getMessage());
        }
    }

    private void urlInstall() {
        final android.widget.EditText et = new android.widget.EditText(act);
        et.setHint("https://…/app.kqpg");
        et.setTextColor(T.TEXT);
        et.setHintTextColor(T.FAINT);
        et.setSingleLine(true);
        int p = T.dp(act, 14);
        et.setPadding(p, p, p, p);
        new android.app.AlertDialog.Builder(act)
                .setTitle("从链接安装")
                .setView(et)
                .setPositiveButton("下载安装", new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface d, int w) {
                        doUrl(et.getText().toString().trim());
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void doUrl(final String url) {
        if (url.length() == 0) {
            act.toast("先填链接");
            return;
        }
        final ProgressDialog pd = new ProgressDialog(act);
        pd.setMessage("正在下载…");
        pd.setCancelable(false);
        pd.show();
        Task.io(new Runnable() {
            @Override
            public void run() {
                final File f;
                final com.tyxy.kuai.data.Installer.Preview pv;
                try {
                    f = KqApp.app.installer.stageUrl(url);
                    pv = KqApp.app.installer.preview(f);
                } catch (Throwable t) {
                    final String m = "下载失败：" + t.getMessage();
                    Task.ui(new Runnable() {
                        @Override
                        public void run() {
                            pd.dismiss();
                            act.toast(m);
                        }
                    });
                    return;
                }
                Task.ui(new Runnable() {
                    @Override
                    public void run() {
                        pd.dismiss();
                        showPreview(f, pv);
                    }
                });
            }
        });
    }


    public void onResult(int code, int res, Intent data) {
        if (code == REQ_TREE) {
            if (res != android.app.Activity.RESULT_OK || data == null || data.getData() == null) {
                return;
            }
            exportKit(data.getData());
            return;
        }
        if (code != REQ_IMPORT || res != android.app.Activity.RESULT_OK || data == null || data.getData() == null) {
            return;
        }
        takeUri(data.getData());
    }

    public void incoming(Uri u) {
        takeUri(u);
    }

    private void takeUri(final Uri u) {
        if (u == null) {
            return;
        }
        final ProgressDialog pd = new ProgressDialog(act);
        pd.setMessage("正在读取安装包…");
        pd.setCancelable(false);
        pd.show();
        Task.io(new Runnable() {
            @Override
            public void run() {
                final com.tyxy.kuai.data.Installer.Preview pv;
                final File f;
                try {
                    f = KqApp.app.installer.stageUri(u);
                    if (com.tyxy.kuai.data.AppSet.isSet(f)) {
                        final File set = f;
                        Task.ui(new Runnable() {
                            @Override
                            public void run() {
                                pd.dismiss();
                                setPane(set);
                            }
                        });
                        return;
                    }
                    if (!KqApp.app.installer.isKqpg(f)) {
                        f.delete();
                        throw new Exception("这个文件不是快程序安装包，里面没有 manifest.json");
                    }
                    pv = KqApp.app.installer.preview(f);
                } catch (Throwable t) {
                    final String m = "读取失败：" + (t.getMessage() == null ? "未知原因" : t.getMessage());
                    Task.ui(new Runnable() {
                        @Override
                        public void run() {
                            pd.dismiss();
                            act.toast(m);
                        }
                    });
                    return;
                }
                Task.ui(new Runnable() {
                    @Override
                    public void run() {
                        pd.dismiss();
                        showPreview(f, pv);
                    }
                });
            }
        });
    }

    private void showPreview(final File f, final com.tyxy.kuai.data.Installer.Preview pv) {
        StringBuilder sb = new StringBuilder();
        sb.append("名称  ").append(pv.spec.name).append('\n');
        sb.append("标识  ").append(pv.spec.id).append('\n');
        sb.append("版本  ").append(pv.spec.version).append(" (").append(pv.spec.vcode).append(")\n");
        sb.append("作者  ").append(pv.spec.author == null || pv.spec.author.length() == 0 ? "未填写" : pv.spec.author).append('\n');
        sb.append("类型  ").append(pv.spec.type.equals("native") ? "原生（classes.dex）" : "Web（网页资源）").append('\n');
        sb.append("大小  ").append(pv.size < 1024 ? pv.size + " 字节" : (pv.size / 1024) + " KB").append('\n');
        sb.append("声明  ").append(pv.spec.perms.size()).append(" 项权限，其中高危 ").append(pv.high).append(" 项\n");
        sb.append(pv.update ? "状态  覆盖升级已安装的版本\n" : "状态  全新安装\n");
        if (!pv.spec.desc.isEmpty()) {
            sb.append("简介  ").append(pv.spec.desc).append('\n');
        }
        sb.append("\n安装后不会自动获得权限，需要到权限中心逐项放行或信任此应用。");
        new android.app.AlertDialog.Builder(act)
                .setTitle("安装预检")
                .setMessage(sb.toString())
                .setPositiveButton("安装", new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface d, int w) {
                        doInstall(f);
                    }
                })
                .setNegativeButton("取消", new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface d, int w) {
                        f.delete();
                    }
                })
                .show();
    }

    private void doInstall(final File f) {
        final ProgressDialog pd = new ProgressDialog(act);
        pd.setMessage("正在安装…");
        pd.setCancelable(false);
        pd.show();
        Task.io(new Runnable() {
            @Override
            public void run() {
                String msg;
                boolean ok = false;
                java.util.List<String> warns = new java.util.ArrayList<>();
                try {
                    com.tyxy.kuai.data.Installer.Result r = KqApp.app.installer.install(f);
                    msg = (r.update ? "已更新 " : "已安装 ") + r.spec.name + "\n请到「权限中心」按需开启权限";
                    if (r.warn != null) {
                        warns.addAll(r.warn);
                    }
                    ok = true;
                } catch (Throwable t) {
                    msg = "安装失败：" + t.getMessage();
                } finally {
                    f.delete();
                }
                final boolean fok = ok;
                final String fm = msg;
                final java.util.List<String> fw = warns;
                Task.ui(new Runnable() {
                    @Override
                    public void run() {
                        pd.dismiss();
                        act.toast(fm);
                        if (fok && act instanceof com.tyxy.kuai.MainActivity) {
                            ((com.tyxy.kuai.MainActivity) act).go(0);
                        }
                        if (!fw.isEmpty()) {
                            StringBuilder sb = new StringBuilder();
                            for (String w : fw) {
                                sb.append("· ").append(w).append('\n');
                            }
                            new android.app.AlertDialog.Builder(act).setTitle("安装提示").setMessage(sb.toString()).setPositiveButton("知道了", null).show();
                        }
                        refresh();
                    }
                });
            }
        });
    }


    private View sample(final String asset, String name, String desc, String tag) {
        Card c = new Card(act, 20, 12);
        LinearLayout h = new LinearLayout(act);
        h.setGravity(Gravity.CENTER_VERTICAL);
        h.addView(U.letterTile(act, name.substring(0, 1), tag.equals("native") ? T.ACCENT2 : tag.equals("system") ? T.WARN : T.ACCENT, 38));
        LinearLayout mid = new LinearLayout(act);
        mid.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(0, -2, 1f);
        mlp.leftMargin = T.dp(act, 10);
        LinearLayout l1 = new LinearLayout(act);
        l1.setGravity(Gravity.CENTER_VERTICAL);
        l1.addView(T.text(act, name, 14, T.TEXT, true));
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(-2, -2);
        clp.leftMargin = T.dp(act, 6);
        l1.addView(U.chip(act, tag.equals("native") ? "原生" : tag.equals("system") ? "Dhizuku" : "Web", tag.equals("native") ? T.ACCENT2 : tag.equals("system") ? T.WARN : T.ACCENT), clp);
        mid.addView(l1);
        TextView s = T.text(act, desc, 10.5f, T.DIM, false);
        s.setPadding(0, T.dp(act, 3), 0, 0);
        mid.addView(s);
        h.addView(mid, mlp);
        TextView b = T.text(act, "安装", 12, 0xFF04120F, true);
        b.setGravity(Gravity.CENTER);
        b.setPadding(T.dp(act, 14), T.dp(act, 7), T.dp(act, 14), T.dp(act, 7));
        GlassBg bg = GlassBg.solid(T.alpha(T.ACCENT, 235), 0xFF3BE3C2);
        bg.radius = T.dp(act, 13);
        b.setBackground(bg);
        b.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                installAsset(asset);
            }
        });
        h.addView(b);
        c.addView(h);
        return c;
    }

    private void installAsset(final String asset) {
        final ProgressDialog pd = new ProgressDialog(act);
        pd.setMessage("正在读取内置示例…");
        pd.setCancelable(false);
        pd.show();
        Task.io(new Runnable() {
            @Override
            public void run() {
                final File f;
                final com.tyxy.kuai.data.Installer.Preview pv;
                try {
                    f = KqApp.app.installer.stageAsset("samples/" + asset);
                    pv = KqApp.app.installer.preview(f);
                } catch (Throwable t) {
                    final String m = "读取失败：" + t.getMessage();
                    Task.ui(new Runnable() {
                        @Override
                        public void run() {
                            pd.dismiss();
                            act.toast(m);
                        }
                    });
                    return;
                }
                Task.ui(new Runnable() {
                    @Override
                    public void run() {
                        pd.dismiss();
                        showPreview(f, pv);
                    }
                });
            }
        });
    }


    private View devCard() {
        Card c = new Card(act, 22, 6);
        c.noPress();
        LinearLayout v = new LinearLayout(act);
        v.setOrientation(LinearLayout.VERTICAL);
        v.addView(row("导出完整开发套件", "选一个目录，写出教程/模板/示例/SDK 的 zip", new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                pickTree();
            }
        }));
        v.addView(T.hline(act, 0));
        v.addView(row("查看快程序规范", "manifest.json 全字段与打包要求", new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                act.startActivity(new Intent(act, SpecActivity.class));
            }
        }));
        v.addView(T.hline(act, 0));
        v.addView(row("导出 manifest 模板", "写入 手机/Android/data/包名/files/kq-manifest.json", new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                exportTemplate();
            }
        }));
        v.addView(T.hline(act, 0));
        v.addView(row("生成空壳工程说明", "handoff 文档含打包脚本与目录结构", new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                act.startActivity(new Intent(act, SpecActivity.class).putExtra("tab", 1));
            }
        }));
        c.addView(v);
        return c;
    }

    private View row(String title, String sub, View.OnClickListener l) {
        LinearLayout h = new LinearLayout(act);
        h.setGravity(Gravity.CENTER_VERTICAL);
        h.setPadding(T.dp(act, 12), T.dp(act, 12), T.dp(act, 12), T.dp(act, 12));
        LinearLayout v = new LinearLayout(act);
        v.setOrientation(LinearLayout.VERTICAL);
        v.addView(T.text(act, title, 13.5f, T.TEXT, true));
        TextView s = T.text(act, sub, 10.5f, T.DIM, false);
        s.setPadding(0, T.dp(act, 3), 0, 0);
        v.addView(s);
        h.addView(v, new LinearLayout.LayoutParams(0, -2, 1f));
        h.addView(T.text(act, "›", 18, T.FAINT, false));
        h.setClickable(true);
        h.setOnClickListener(l);
        return h;
    }

    private void exportTemplate() {
        try {
            File d = act.getExternalFilesDir(null);
            File f = new File(d, "kq-manifest.json");
            FileOutputStream os = new FileOutputStream(f);
            os.write(Parser.template().getBytes("UTF-8"));
            os.close();
            act.toast("已写入 " + f.getAbsolutePath());
        } catch (Throwable t) {
            act.toast("写入失败：" + t.getMessage());
        }
    }

    public static List<String> samples() {
        List<String> l = new ArrayList<>();
        for (String s : SAMPLES) {
            l.add(s);
        }
        return l;
    }
}
