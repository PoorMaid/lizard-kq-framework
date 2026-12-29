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

    public StoreView(KqAct a) {
        super(a);
        refresh();
    }

    @Override
    protected void render() {
        col.removeAllViews();
        col.addView(importCard());
        col.addView(T.space(act, 9));
        col.addView(U.section(act, "安装说明"));
        col.addView(helpCard());
        col.addView(T.space(act, 9));
        col.addView(U.section(act, "示例程序"));
        col.addView(exampleCard());
        col.addView(T.space(act, 9));
        col.addView(U.section(act, "开发者"));
        col.addView(devCard());
    }

    private View helpCard() {
        Card c = new Card(act, 22, 6);
        c.noPress();
        LinearLayout v = new LinearLayout(act);
        v.setOrientation(LinearLayout.VERTICAL);
        v.addView(helpItem("程序包怎么装", "在上一张卡片里选择 .kqpg 就能装；装好会出现在首页，长按可排序、分组或卸载。"));
        v.addView(T.hline(act, 0));
        v.addView(helpItem("批量装一套程序", "把多个 .kqpg 放进同一个 zip，选择这个 zip 后会列出全部程序，可以逐个勾选再一起装。"));
        v.addView(T.hline(act, 0));
        v.addView(helpItem("权限什么时候给", "安装不会自动放行权限。程序第一次用到相册、存储、通知、无障碍等能力时，会提示你到权限中心逐项开启。"));
        v.addView(T.hline(act, 0));
        v.addView(helpItem("签名是什么", "签名用来确认程序没有被别人改过。未签名的包会照常提示但可以安装；签名对不上的包会被拦下，避免装到被篡改的版本。"));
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
        TextView t = T.text(act, "安装程序", 16, T.TEXT, true);
        v.addView(t);
        TextView s = T.text(act, "选择 .kqpg 程序包即可安装；一个压缩包里放多个程序时会识别为应用集，可以勾选后批量安装。", 11.5f, T.DIM, false);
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
        if (pv.sig != null) {
            sb.append("签名  ").append(pv.sig.label()).append('\n');
        }
        sb.append(pv.update ? "状态  覆盖升级已安装的版本\n" : "状态  全新安装\n");
        if (!pv.spec.desc.isEmpty()) {
            sb.append("简介  ").append(pv.spec.desc).append('\n');
        }
        if (com.tyxy.kuai.data.Installer.sigBlocked(pv)) {
            sb.append("\n签名校验不通过，这个包已拒绝安装：\n").append(pv.sig.detail());
            new android.app.AlertDialog.Builder(act)
                    .setTitle("安装被拒绝")
                    .setMessage(sb.toString())
                    .setPositiveButton("知道了", new android.content.DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(android.content.DialogInterface d, int w) {
                            f.delete();
                        }
                    })
                    .show();
            return;
        }
        if (pv.sigCode == com.tyxy.kuai.data.Sign.UNSIGNED_LATER) {
            sb.append('\n').append(pv.sigNote);
            new android.app.AlertDialog.Builder(act)
                    .setTitle("新版本没有签名")
                    .setMessage(sb.toString())
                    .setPositiveButton("仍然更新", new android.content.DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(android.content.DialogInterface d, int w) {
                            doInstall(f, true);
                        }
                    })
                    .setNegativeButton("取消", new android.content.DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(android.content.DialogInterface d, int w) {
                            f.delete();
                        }
                    })
                    .show();
            return;
        }
        if (com.tyxy.kuai.data.Installer.sigConflict(pv)) {
            sb.append('\n').append(pv.sigNote);
            new android.app.AlertDialog.Builder(act)
                    .setTitle("安装预检 · 签名不一致")
                    .setMessage(sb.toString())
                    .setPositiveButton("卸载并更新", new android.content.DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(android.content.DialogInterface d, int w) {
                            confirmReplace(f, pv);
                        }
                    })
                    .setNegativeButton("取消", new android.content.DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(android.content.DialogInterface d, int w) {
                            f.delete();
                        }
                    })
                    .show();
            return;
        }
        if (pv.sig != null && pv.sigCode == com.tyxy.kuai.data.Sign.FIRST_SIGNED && pv.update) {
            sb.append('\n').append(pv.sigNote);
        }
        sb.append("\n安装后不会自动获得权限，需要到权限中心逐项放行或信任此应用。");
        new android.app.AlertDialog.Builder(act)
                .setTitle("安装预检")
                .setMessage(sb.toString())
                .setPositiveButton("安装", new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface d, int w) {
                        doInstall(f, false);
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

    private void confirmReplace(final File f, final com.tyxy.kuai.data.Installer.Preview pv) {
        new android.app.AlertDialog.Builder(act)
                .setTitle("确认卸载并更新？")
                .setMessage("新的 " + pv.spec.name + " 与已装版本签名不同。\n\n继续会先删掉旧程序本体，再装新包；私有数据会保留在当前设备上。\n\n签名不同常见于：盗版、第三方改版、二次打包或病毒程序。只有你确定这个包的来源时再继续。")
                .setNegativeButton("取消", new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface d, int w) {
                        f.delete();
                    }
                })
                .setPositiveButton("仍然安装", new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface d, int w) {
                        doInstall(f, true);
                    }
                })
                .show();
    }

    private void doInstall(final File f) {
        doInstall(f, false);
    }

    private void doInstall(final File f, final boolean replace) {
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
                    com.tyxy.kuai.data.Installer.Result r = KqApp.app.installer.install(f, replace);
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


    private View exampleCard() {
        Card c = new Card(act, 22, 16);
        c.noPress();
        LinearLayout v = new LinearLayout(act);
        v.setOrientation(LinearLayout.VERTICAL);
        v.addView(T.text(act, "六个示例 · 不进 APK", 15, T.TEXT, true));
        TextView s = T.text(act, "sys / term / files / apps / notes / browser 六个示例和整套教程都在交付包里：示例程序/ 目录下有六个 .kqpg，还有 应用集-六个示例.zip 可以一次勾选批量装。装过一次就留在本机，升级框架不用重装。", 11.5f, T.DIM, false);
        s.setPadding(0, T.dp(act, 6), 0, T.dp(act, 14));
        v.addView(s);
        v.addView(U.button(act, "选择 kqpg 或示例集 zip", false, T.ACCENT, new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                pick();
            }
        }));
        c.addView(v);
        return c;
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

}
