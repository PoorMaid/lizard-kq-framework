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

public class StoreView extends P {

    public static final int REQ_IMPORT = 4101;
    public static final int REQ_TREE = 4102;

    private InstallFlow flow;

    public StoreView(KqAct a) {
        super(a);
        flow = new InstallFlow(a).after(new InstallFlow.After() {
            @Override
            public void onDone(boolean ok, String msg) {
                refresh();
            }
        });
        refresh();
    }

    @Override
    protected void render() {
        col.removeAllViews();
        col.addView(officialCard());
        col.addView(T.space(act, 9));
        col.addView(U.section(act, "从文件安装"));
        col.addView(importCard());
        col.addView(T.space(act, 9));
        col.addView(U.section(act, "安装说明"));
        col.addView(helpCard());
        col.addView(T.space(act, 9));
        col.addView(U.section(act, "开发者"));
        col.addView(devCard());
    }

    private View helpCard() {
        Card c = new Card(act, 22, 6);
        c.noPress();
        LinearLayout v = new LinearLayout(act);
        v.setOrientation(LinearLayout.VERTICAL);
        v.addView(helpItem("安装方式", "选择 .kqpg 快程序安装包即可安装；安装完成后出现在「快程序」列表，可长按排序、分组或卸载。"));
        v.addView(T.hline(act, 0));
        v.addView(helpItem("批量安装", "把多个 .kqpg 放入同一个压缩包，选择该压缩包后会列出其中全部程序，可勾选后一次性安装。"));
        v.addView(T.hline(act, 0));
        v.addView(helpItem("权限授予时机", "安装过程不会自动授予权限。程序首次调用相机、存储、通知、无障碍等能力时，会提示前往权限中心逐项开启。"));
        v.addView(T.hline(act, 0));
        v.addView(helpItem("签名与安全", "签名用于校验程序未被他人修改。未签名的程序会提示后继续安装；签名不一致的程序会被拦截，避免安装被篡改的版本。"));
        c.addView(v);
        return c;
    }

    private View helpItem(String title, String body) {
        LinearLayout v = new LinearLayout(act);
        v.setOrientation(LinearLayout.VERTICAL);
        v.setPadding(T.dp(act, 13), T.dp(act, 11), T.dp(act, 13), T.dp(act, 11));
        v.addView(T.text(act, title, 13, T.TEXT, true));
        TextView s = T.text(act, body, 10.8f, T.DIM, false);
        s.setPadding(0, T.dp(act, 3), 0, 0);
        v.addView(s);
        return v;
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
        TextView t = T.text(act, "选择文件安装", 16, T.TEXT, true);
        v.addView(t);
        TextView s = T.text(act, "支持单个 .kqpg 程序包，也支持内含多个程序包的 zip 应用集；应用集会列出全部程序，可勾选后批量安装。", 11.5f, T.DIM, false);
        s.setPadding(0, T.dp(act, 6), 0, T.dp(act, 14));
        v.addView(s);
        v.addView(U.button(act, "选择程序包或应用集", true, T.ACCENT, new View.OnClickListener() {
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
        v.addView(T.space(act, 8));
        int n = com.tyxy.kuai.data.Source.all(act).size();
        v.addView(U.button(act, n > 0 ? "应用源管理（" + n + " 个来源）" : "应用源管理", false, T.ACCENT2, new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                try {
                    act.startActivity(new Intent(act, com.tyxy.kuai.SourceActivity.class));
                } catch (Throwable t) {
                    act.toast("无法打开应用源：" + t.getMessage());
                }
            }
        }));
        c.addView(v);
        return c;
    }

    private View officialCard() {
        Card c = new Card(act, 22, 16);
        c.noPress();
        LinearLayout v = new LinearLayout(act);
        v.setOrientation(LinearLayout.VERTICAL);
        v.addView(T.text(act, "官方程序集", 15, T.TEXT, true));
        int total = 0;
        int up = 0;
        StringBuilder names = new StringBuilder();
        try {
            com.tyxy.kuai.data.Source.State st = com.tyxy.kuai.data.Source.cached(act);
            for (int i = 0; i < st.items.size(); i++) {
                com.tyxy.kuai.data.Source.Entry e = st.items.get(i);
                if (!e.builtin) {
                    continue;
                }
                total++;
                String s2 = com.tyxy.kuai.data.Source.status(e);
                if (s2.startsWith("可更新")) {
                    up++;
                }
                if (names.length() < 40) {
                    if (names.length() > 0) {
                        names.append(" · ");
                    }
                    names.append(e.name);
                }
            }
        } catch (Throwable ignored) {
        }
        String sub = total == 0
                ? "内置源随框架提供，无需联网即可浏览与安装官方程序。"
                : (up > 0
                ? "内置 " + total + " 款官方程序，其中 " + up + " 款可更新；离线也能安装。"
                : "内置 " + total + " 款官方程序，离线也能安装，随框架升级同步更新。");
        TextView s = T.text(act, sub, 11.5f, T.DIM, false);
        s.setPadding(0, T.dp(act, 6), 0, T.dp(act, 4));
        v.addView(s);
        if (names.length() > 0) {
            TextView nl = T.text(act, names.toString() + (total > 4 ? " 等" : ""), 10.2f, T.FAINT, false);
            nl.setPadding(0, 0, 0, T.dp(act, 12));
            v.addView(nl);
        } else {
            v.addView(T.space(act, 10));
        }
        v.addView(U.button(act, "浏览与安装", true, T.ACCENT, new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                try {
                    act.startActivity(new Intent(act, com.tyxy.kuai.SourceActivity.class));
                } catch (Throwable t) {
                    act.toast("无法打开程序集：" + t.getMessage());
                }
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
        flow.url(url);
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
                        flow.file(f);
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
        v.addView(row("导出完整开发套件", "导出到指定目录，含教程、接口参考、模板工程与 SDK", new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                pickTree();
            }
        }));
        v.addView(T.hline(act, 0));
        v.addView(row("查看快程序规范", "manifest.json 字段说明与打包要求", new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                act.startActivity(new Intent(act, SpecActivity.class));
            }
        }));
        v.addView(T.hline(act, 0));
        v.addView(row("导出 manifest 模板", "写入本应用目录，作为新程序的起点", new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                exportTemplate();
            }
        }));
        v.addView(T.hline(act, 0));
        v.addView(row("空壳工程说明", "目录结构、打包脚本与发布流程", new View.OnClickListener() {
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

}
