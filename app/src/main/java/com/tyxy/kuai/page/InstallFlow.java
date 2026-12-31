package com.tyxy.kuai.page;

import android.app.ProgressDialog;

import com.tyxy.kuai.KqApp;
import com.tyxy.kuai.MainActivity;
import com.tyxy.kuai.core.Task;
import com.tyxy.kuai.data.Installer;
import com.tyxy.kuai.data.Sign;
import com.tyxy.kuai.ui.KqAct;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public final class InstallFlow {

    public interface After {
        void onDone(boolean ok, String msg);
    }

    private final KqAct act;
    private After after;

    public InstallFlow(KqAct a) {
        this.act = a;
    }

    public InstallFlow after(After a) {
        this.after = a;
        return this;
    }

    public void url(final String url) {
        String u = url == null ? "" : url.trim();
        if (u.length() == 0) {
            act.toast("请先填写安装包链接");
            return;
        }
        final ProgressDialog pd = busy("正在下载安装包…");
        Task.io(new Runnable() {
            @Override
            public void run() {
                final File f;
                final Installer.Preview pv;
                try {
                    f = KqApp.app.installer.stageUrl(u);
                    pv = KqApp.app.installer.preview(f);
                } catch (Throwable t) {
                    final String m = "下载失败：" + (t.getMessage() == null ? "未知原因" : t.getMessage());
                    Task.ui(new Runnable() {
                        @Override
                        public void run() {
                            close(pd);
                            act.toast(m);
                            done(false, m);
                        }
                    });
                    return;
                }
                Task.ui(new Runnable() {
                    @Override
                    public void run() {
                        close(pd);
                        review(f, pv);
                    }
                });
            }
        });
    }

    public void file(final File f) {
        file(f, "");
    }

    public void file(final File f, final String sha256) {
        if (f == null || !f.exists()) {
            act.toast("安装包不存在");
            return;
        }
        final ProgressDialog pd = busy("正在校验安装包…");
        Task.io(new Runnable() {
            @Override
            public void run() {
                String msg = null;
                Installer.Preview pv = null;
                String got = "";
                try {
                    if (sha256 != null && sha256.trim().length() > 0) {
                        got = com.tyxy.kuai.data.Hash.file(f);
                        if (!got.equalsIgnoreCase(sha256.trim())) {
                            msg = "校验失败：安装包与来源记录的指纹不一致，已丢弃\n期望 " + sha256.trim() + "\n实际 " + got;
                        }
                    }
                    if (msg == null) {
                        pv = KqApp.app.installer.preview(f);
                    }
                } catch (Throwable t) {
                    msg = "读取安装包失败：" + (t.getMessage() == null ? "未知原因" : t.getMessage());
                }
                final String fm = msg;
                final Installer.Preview fp = pv;
                Task.ui(new Runnable() {
                    @Override
                    public void run() {
                        close(pd);
                        if (fm != null) {
                            f.delete();
                            act.toast("安装包不可用");
                            refuse("安装包校验不通过", fm, f);
                            done(false, fm);
                            return;
                        }
                        review(f, fp);
                    }
                });
            }
        });
    }

    private void refuse(String title, String msg, final File f) {
        new android.app.AlertDialog.Builder(act)
                .setTitle(title)
                .setMessage(msg + "\n\n这个文件不会安装，可以删除后重新下载。")
                .setPositiveButton("删除文件", new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface d, int w) {
                        f.delete();
                    }
                })
                .show();
    }

    private void review(final File f, final Installer.Preview pv) {
        StringBuilder sb = new StringBuilder();
        sb.append("名称  ").append(pv.spec.name).append('\n');
        sb.append("标识  ").append(pv.spec.id).append('\n');
        sb.append("版本  ").append(pv.spec.version).append(" (").append(pv.spec.vcode).append(")\n");
        sb.append("开发者  ").append(pv.spec.author == null || pv.spec.author.length() == 0 ? "未填写" : pv.spec.author).append('\n');
        sb.append("类型  ").append(pv.spec.type.equals("native") ? "原生（classes.dex）" : "Web（网页资源）").append('\n');
        sb.append("大小  ").append(pv.size < 1024 ? pv.size + " 字节" : (pv.size / 1024) + " KB").append('\n');
        sb.append("声明  ").append(pv.spec.perms.size()).append(" 项权限，其中高危 ").append(pv.high).append(" 项\n");
        if (pv.sig != null) {
            sb.append("签名  ").append(pv.sig.label()).append('\n');
        }
        sb.append(pv.update ? "状态  覆盖升级已安装的版本（程序本体替换，数据保留）\n" : "状态  全新安装\n");
        if (!pv.spec.desc.isEmpty()) {
            sb.append("简介  ").append(pv.spec.desc).append('\n');
        }
        if (Installer.sigBlocked(pv)) {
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
        if (pv.sigCode == Sign.UNSIGNED_LATER) {
            sb.append('\n').append(pv.sigNote);
            new android.app.AlertDialog.Builder(act)
                    .setTitle("新版本没有签名")
                    .setMessage(sb.toString())
                    .setPositiveButton("仍然更新", new android.content.DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(android.content.DialogInterface d, int w) {
                            install(f, true);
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
        if (Installer.sigConflict(pv)) {
            sb.append('\n').append(pv.sigNote);
            new android.app.AlertDialog.Builder(act)
                    .setTitle("安装预检 · 签名不一致")
                    .setMessage(sb.toString())
                    .setPositiveButton("卸载并更新", new android.content.DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(android.content.DialogInterface d, int w) {
                            replace(f, pv);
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
        if (pv.sig != null && pv.sigCode == Sign.FIRST_SIGNED && pv.update) {
            sb.append('\n').append(pv.sigNote);
        }
        sb.append("\n安装后不会自动获得权限，需要到权限中心逐项放行或信任此应用。");
        new android.app.AlertDialog.Builder(act)
                .setTitle("安装预检")
                .setMessage(sb.toString())
                .setPositiveButton("安装", new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface d, int w) {
                        install(f, false);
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

    private void replace(final File f, final Installer.Preview pv) {
        new android.app.AlertDialog.Builder(act)
                .setTitle("确认卸载并更新？")
                .setMessage("新的 " + pv.spec.name + " 与已装版本签名不同。\n\n继续会先删掉旧程序本体，再装新包；私有数据会保留在当前设备上。\n\n签名不同常见于：盗版、第三方改版、二次打包或病毒程序。请仅在确认该安装包来源可信时继续。")
                .setNegativeButton("取消", new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface d, int w) {
                        f.delete();
                    }
                })
                .setPositiveButton("仍然安装", new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface d, int w) {
                        install(f, true);
                    }
                })
                .show();
    }

    private void install(final File f, final boolean replace) {
        final ProgressDialog pd = busy("正在安装…");
        Task.io(new Runnable() {
            @Override
            public void run() {
                String msg;
                boolean ok = false;
                final List<String> warns = new ArrayList<>();
                try {
                    Installer.Result r = KqApp.app.installer.install(f, replace);
                    msg = (r.update ? "已更新 " : "已安装 ") + r.spec.name + (r.update ? "\n程序本体已替换，原有数据保留" : "\n请到权限中心按需开启权限");
                    if (r.warn != null) {
                        warns.addAll(r.warn);
                    }
                    ok = true;
                } catch (Throwable t) {
                    msg = "安装失败：" + (t.getMessage() == null ? "未知原因" : t.getMessage());
                } finally {
                    f.delete();
                }
                final boolean fok = ok;
                final String fm = msg;
                Task.ui(new Runnable() {
                    @Override
                    public void run() {
                        close(pd);
                        act.toast(fm);
                        if (fok && act instanceof MainActivity) {
                            ((MainActivity) act).go(0);
                        }
                        if (!warns.isEmpty()) {
                            StringBuilder sb = new StringBuilder();
                            for (String w : warns) {
                                sb.append("· ").append(w).append('\n');
                            }
                            new android.app.AlertDialog.Builder(act).setTitle("安装提示").setMessage(sb.toString()).setPositiveButton("知道了", null).show();
                        }
                        done(fok, fm);
                    }
                });
            }
        });
    }

    private void done(boolean ok, String msg) {
        if (after != null) {
            try {
                after.onDone(ok, msg);
            } catch (Throwable ignored) {
            }
        }
    }

    private ProgressDialog busy(String msg) {
        ProgressDialog pd = new ProgressDialog(act);
        pd.setMessage(msg);
        pd.setCancelable(false);
        try {
            pd.show();
        } catch (Throwable ignored) {
        }
        return pd;
    }

    private void close(ProgressDialog pd) {
        try {
            if (pd != null) {
                pd.dismiss();
            }
        } catch (Throwable ignored) {
        }
    }
}
