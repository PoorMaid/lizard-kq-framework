package com.tyxy.kuai;

import android.app.AlertDialog;
import android.app.ProgressDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.tyxy.kuai.core.Task;
import com.tyxy.kuai.data.Cloud;
import com.tyxy.kuai.data.Db;
import com.tyxy.kuai.data.Spec;
import com.tyxy.kuai.data.Store;
import com.tyxy.kuai.ui.Card;
import com.tyxy.kuai.ui.KqAct;
import com.tyxy.kuai.ui.Switch;
import com.tyxy.kuai.ui.T;
import com.tyxy.kuai.ui.U;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class SyncActivity extends KqAct {

    private Db db;
    private Store store;
    private LinearLayout col;
    private LinearLayout oneList;
    private TextView accName;
    private TextView accSub;
    private TextView remoteSub;
    private TextView autoSub;
    private Switch autoSw;
    private boolean busy;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        db = KqApp.app.db;
        store = KqApp.app.store;
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.addView(top("云备份与同步", true));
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
        col.addView(account());
        col.addView(T.space(this, 14));
        col.addView(U.section(this, "整机同步"));
        col.addView(manual());
        col.addView(T.space(this, 14));
        col.addView(U.section(this, "自动同步"));
        col.addView(autoCard());
        col.addView(T.space(this, 14));
        col.addView(U.section(this, "按程序同步"));
        oneList = new LinearLayout(this);
        oneList.setOrientation(LinearLayout.VERTICAL);
        col.addView(oneList, new LinearLayout.LayoutParams(-1, -2));
        col.addView(T.space(this, 14));
        col.addView(note());
        loadOne();
        probeRemote();
    }

    private String mb(long b) {
        if (b >= 1024L * 1024 * 1024) {
            return String.format("%.2f GB", b / 1024.0 / 1024 / 1024);
        }
        if (b >= 1024L * 1024) {
            return String.format("%.1f MB", b / 1024.0 / 1024);
        }
        return (b / 1024) + " KB";
    }

    private Cloud.Cfg cfg() {
        return Cloud.cfg(db);
    }

    private View account() {
        Card c = new Card(this, 24, 18);
        c.noPress();
        LinearLayout v = new LinearLayout(this);
        v.setOrientation(LinearLayout.VERTICAL);
        v.addView(T.text(this, "GitHub 账号", 13, T.DIM, false));
        accName = T.text(this, "", 17, T.TEXT, true);
        accName.setPadding(0, T.dp(this, 4), 0, 0);
        v.addView(accName);
        accSub = T.text(this, "", 11, T.DIM, false);
        accSub.setPadding(0, T.dp(this, 4), 0, T.dp(this, 12));
        v.addView(accSub);
        Cloud.Cfg cf = cfg();
        if (cf.ok()) {
            final EditText et = U.field(this, "粘贴新的访问令牌可更换账号");
            et.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
            v.addView(et);
            v.addView(T.space(this, 8));
            v.addView(U.button(this, "更换账号", true, T.ACCENT, new View.OnClickListener() {
                @Override
                public void onClick(View x) {
                    connect(et.getText().toString());
                }
            }));
            v.addView(T.space(this, 8));
            v.addView(U.button(this, "断开连接", false, T.DANGER, new View.OnClickListener() {
                @Override
                public void onClick(View x) {
                    askDisconnect();
                }
            }));
        } else {
            final EditText et = U.field(this, "粘贴 GitHub 个人访问令牌（需 repo 权限）");
            et.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
            v.addView(et);
            TextView hint = T.text(this, "令牌在 GitHub 网页端 Settings → Developer settings → Personal access tokens 生成，勾选 repo 即可。首次连接会自动创建一个私有备份仓库，不公开任何数据。", 10.2f, T.FAINT, false);
            hint.setPadding(0, T.dp(this, 8), 0, T.dp(this, 12));
            v.addView(hint);
            v.addView(U.button(this, "连接并创建仓库", true, T.ACCENT, new View.OnClickListener() {
                @Override
                public void onClick(View x) {
                    connect(et.getText().toString());
                }
            }));
        }
        c.addView(v);
        refreshAcc();
        return c;
    }

    private void refreshAcc() {
        Cloud.Cfg cf = cfg();
        if (cf.ok()) {
            accName.setText(cf.user + " / " + cf.repo);
            accSub.setText("分支 " + cf.branch + " · " + Cloud.tip(db) + " · 备份含程序本体、程序数据与框架设置");
        } else {
            accName.setText("未连接");
            accSub.setText("连接后可用两种方式搬迁数据：从本机上传到云端，或从云端恢复到本机");
        }
    }

    private void connect(final String token) {
        final String tk = token == null ? "" : token.trim();
        if (tk.length() == 0) {
            toast("先去 GitHub 生成一个带 repo 权限的令牌");
            return;
        }
        if (busy) {
            return;
        }
        busy = true;
        final ProgressDialog pd = new ProgressDialog(this);
        pd.setMessage("正在验证账号并准备仓库…");
        pd.setCancelable(false);
        pd.show();
        Task.io(new Runnable() {
            @Override
            public void run() {
                String msg;
                boolean ok = false;
                String user = "";
                String repo = cfg().repo;
                try {
                    user = Cloud.login(tk);
                    Cloud.ensureRepo(tk, user, repo);
                    Cloud.save(db, tk, user, repo);
                    msg = "已连接 " + user + " / " + repo + "\n备份仓库为私有，只有本账号可见。需要定时上传时在下方打开自动同步。";
                    ok = true;
                } catch (Throwable t) {
                    msg = "连接失败：" + (t.getMessage() == null ? t.getClass().getSimpleName() : t.getMessage());
                }
                final String m = msg;
                final boolean good = ok;
                Task.ui(new Runnable() {
                    @Override
                    public void run() {
                        busy = false;
                        pd.dismiss();
                        toast(good ? "已连接" : "连接失败");
                        build();
                        if (!good) {
                            new AlertDialog.Builder(SyncActivity.this)
                                    .setTitle("连接失败")
                                    .setMessage(m + "\n\n常见原因：令牌没勾 repo 权限、令牌已过期、当前网络访问不了 api.github.com。")
                                    .setPositiveButton("知道了", null)
                                    .show();
                        }
                    }
                });
            }
        });
    }

    private void askDisconnect() {
        new AlertDialog.Builder(this)
                .setTitle("断开连接")
                .setMessage("断开后本机不再自动同步，已上传到云端的备份不会被删除。")
                .setPositiveButton("断开", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        Cloud.clear(db);
                        toast("已断开");
                        build();
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private View manual() {
        Card c = new Card(this, 24, 18);
        c.noPress();
        LinearLayout v = new LinearLayout(this);
        v.setOrientation(LinearLayout.VERTICAL);
        remoteSub = T.text(this, "正在读取云端备份…", 11.5f, T.DIM, false);
        v.addView(remoteSub);
        v.addView(T.space(this, 12));
        v.addView(U.button(this, "上传本机数据到云端", true, T.ACCENT, new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                askPush();
            }
        }));
        v.addView(T.space(this, 8));
        v.addView(U.button(this, "从云端恢复到本机", false, T.ACCENT2, new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                askPull();
            }
        }));
        TextView tip = T.text(this, "恢复时可选择增量或覆盖：增量保留本机已有数据、只补入备份中新增与更新的内容；覆盖先用备份替换本机全部程序与数据。", 10.5f, T.FAINT, false);
        tip.setPadding(0, T.dp(this, 10), 0, 0);
        v.addView(tip);
        c.addView(v);
        return c;
    }

    private void probeRemote() {
        if (!cfg().ok()) {
            if (remoteSub != null) {
                remoteSub.setText("连接账号后显示云端备份状态");
            }
            return;
        }
        Task.io(new Runnable() {
            @Override
            public void run() {
                String s;
                try {
                    Cloud.Stat st = Cloud.remote(db);
                    if (st.sha.length() == 0) {
                        s = "云端还没有备份，先上传一次";
                    } else {
                        s = "云端备份 " + (st.at.length() == 0 ? "（时间未知）" : st.at)
                                + " · " + (st.size > 0 ? mb(st.size) : "体积未知")
                                + (st.items > 0 ? " · " + st.items + " 个程序" : "");
                    }
                } catch (Throwable t) {
                    s = "读取云端状态失败：" + (t.getMessage() == null ? t.getClass().getSimpleName() : t.getMessage());
                }
                final String m = s;
                Task.ui(new Runnable() {
                    @Override
                    public void run() {
                        if (remoteSub != null) {
                            remoteSub.setText(m);
                        }
                    }
                });
            }
        });
    }

    private File snap(Spec only) throws Exception {
        File f = new File(com.tyxy.kuai.data.Paths.tmp(this), only == null ? "kq-backup.zip" : ("kq-one-" + only.id + ".zip"));
        return store.snapshot(f, only, null);
    }

    private String metaOf(Spec only, File f) {
        try {
            org.json.JSONObject o = new org.json.JSONObject();
            o.put("app", KqApp.VERSION);
            o.put("at", Cloud.now());
            o.put("atMs", System.currentTimeMillis());
            o.put("size", f.length());
            o.put("pkg", only == null ? "" : only.id);
            o.put("items", only == null ? db.apps().size() : 1);
            return o.toString();
        } catch (Throwable t) {
            return "{}";
        }
    }

    private void askOverwrite(final Spec only, final File f, final String path, final String metaJson, String when) {
        new AlertDialog.Builder(this)
                .setTitle("云端有更新的备份")
                .setMessage("云端上一份备份更新于 " + (when == null || when.length() == 0 ? "更晚的时间" : when) + "，可能是你在别的设备上传的。\n\n继续上传会用本机数据覆盖它，被覆盖的版本无法从云端找回。建议先下载云端那份看看。")
                .setPositiveButton("仍然覆盖", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        forcePush(only, f, path, metaJson);
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void forcePush(final Spec only, final File f, final String path, final String metaJson) {
        busy = true;
        final ProgressDialog pd = new ProgressDialog(this);
        pd.setMessage("正在覆盖云端备份…");
        pd.setCancelable(false);
        pd.show();
        Task.io(new Runnable() {
            @Override
            public void run() {
                String msg;
                boolean ok = false;
                try {
                    Cloud.upload(db, SyncActivity.this, f, path, (only == null ? "备份全部程序" : "备份 " + only.name) + " · " + Cloud.now(), metaJson, true);
                    msg = (only == null ? "已上传全部数据" : "已上传 " + only.name) + " · " + mb(f.length());
                    ok = true;
                } catch (Throwable t) {
                    msg = "上传失败：" + (t.getMessage() == null ? t.getClass().getSimpleName() : t.getMessage());
                }
                final String m = msg;
                final boolean good = ok;
                Task.ui(new Runnable() {
                    @Override
                    public void run() {
                        busy = false;
                        pd.dismiss();
                        toast(good ? "上传完成" : "上传失败");
                        if (good) {
                            db.log(only == null ? "" : only.id, "sync", "push", m);
                        }
                        build();
                    }
                });
            }
        });
    }

    private void askPush() {
        if (!cfg().ok()) {
            toast("先在上面连接 GitHub 账号");
            return;
        }
        if (busy) {
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("上传本机数据")
                .setMessage("会把全部程序的程序本体、程序数据与框架设置打包上传到 " + cfg().user + "/" + cfg().repo + "，覆盖云端上一份备份。缓存不包含在内。")
                .setPositiveButton("开始上传", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        push(null);
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void push(final Spec only) {
        if (busy) {
            toast("上一步还在进行");
            return;
        }
        busy = true;
        final ProgressDialog pd = new ProgressDialog(this);
        pd.setMessage(only == null ? "正在打包本机数据…" : "正在打包 " + only.name + "…");
        pd.setCancelable(false);
        pd.show();
        Task.io(new Runnable() {
            @Override
            public void run() {
                String msg;
                boolean ok = false;
                try {
                    File f = snap(only);
                    String path = only == null ? Cloud.FILE : (Cloud.DIR_ONE + "/" + only.id + ".zip");
                    final File ff = f;
                    final String pth = path;
                    final String mj = metaOf(only, f);
                    final Spec sp = only;
                    try {
                        Cloud.upload(db, SyncActivity.this, ff, pth, (only == null ? "备份全部程序" : "备份 " + only.name) + " · " + Cloud.now(), mj, false);
                        msg = (only == null ? "已上传全部数据" : "已上传 " + only.name) + " · " + mb(ff.length());
                        ok = true;
                    } catch (Cloud.Conflict cf) {
                        final String when = cf.at;
                        Task.ui(new Runnable() {
                            @Override
                            public void run() {
                                pd.dismiss();
                                busy = false;
                                askOverwrite(sp, ff, pth, mj, when);
                            }
                        });
                        return;
                    }
                } catch (Throwable t) {
                    msg = "上传失败：" + (t.getMessage() == null ? t.getClass().getSimpleName() : t.getMessage());
                }
                final String m = msg;
                final boolean good = ok;
                Task.ui(new Runnable() {
                    @Override
                    public void run() {
                        busy = false;
                        pd.dismiss();
                        toast(good ? "上传完成" : "上传失败");
                        if (good) {
                            db.log(only == null ? "" : only.id, "sync", "push", m);
                            build();
                        } else {
                            showErr("上传失败", m);
                        }
                    }
                });
            }
        });
    }

    private void askPull() {
        if (!cfg().ok()) {
            toast("先在上面连接 GitHub 账号");
            return;
        }
        if (busy) {
            return;
        }
        busy = true;
        final ProgressDialog pd = new ProgressDialog(this);
        pd.setMessage("正在读取云端备份…");
        pd.setCancelable(false);
        pd.show();
        Task.io(new Runnable() {
            @Override
            public void run() {
                File f = null;
                String msg = null;
                try {
                    Cloud.Stat st = Cloud.remote(db);
                    if (st.sha.length() == 0) {
                        msg = "云端还没有备份";
                    } else {
                        f = Cloud.download(SyncActivity.this, db, Cloud.FILE, "kq-cloud.zip");
                    }
                } catch (Throwable t) {
                    msg = "读取失败：" + (t.getMessage() == null ? t.getClass().getSimpleName() : t.getMessage());
                }
                final File zip = f;
                final String err = msg;
                Task.ui(new Runnable() {
                    @Override
                    public void run() {
                        busy = false;
                        pd.dismiss();
                        if (zip == null) {
                            showErr("无法恢复", err == null ? "云端备份不可用" : err);
                            return;
                        }
                        pickMode(zip);
                    }
                });
            }
        });
    }

    private void pickMode(final File zip) {
        final Store.BackupInfo[] box = new Store.BackupInfo[1];
        try {
            box[0] = store.readBackup(zip);
        } catch (Throwable t) {
            showErr("备份文件不完整", t.getMessage() == null ? t.getClass().getSimpleName() : t.getMessage());
            return;
        }
        final Store.BackupInfo info = box[0];
        StringBuilder sb = new StringBuilder();
        sb.append("备份时间：").append(info.created.length() == 0 ? "未知" : info.created).append("\n");
        sb.append("程序数量：").append(info.items.size()).append(" 个\n");
        sb.append("数据体积：").append(mb(info.bytes)).append("\n\n");
        if (info.items.size() > 0) {
            sb.append("包含：");
            for (int i = 0; i < info.items.size() && i < 6; i++) {
                if (i > 0) {
                    sb.append("、");
                }
                sb.append(info.items.get(i).name);
            }
            if (info.items.size() > 6) {
                sb.append(" 等");
            }
            sb.append("\n\n");
        }
        sb.append("选择恢复方式：");
        final int[] pick = {Cloud.mode(db)};
        new AlertDialog.Builder(this)
                .setTitle("从云端恢复")
                .setMessage(sb.toString())
                .setSingleChoiceItems(new String[]{"增量安装（保留本机数据，补入新增与更新）", "覆盖安装（用备份替换本机程序与数据）"}, pick[0], new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        pick[0] = w;
                    }
                })
                .setPositiveButton("开始恢复", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        db.put(Cloud.K_MODE, String.valueOf(pick[0]));
                        restore(zip, info, pick[0]);
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void restore(final File zip, final Store.BackupInfo info, final int mode) {
        if (busy) {
            return;
        }
        busy = true;
        final ProgressDialog pd = new ProgressDialog(this);
        pd.setMessage("正在恢复…");
        pd.setCancelable(false);
        pd.show();
        Task.io(new Runnable() {
            @Override
            public void run() {
                String msg;
                boolean ok = false;
                try {
                    try {
                        File keep = new File(com.tyxy.kuai.data.Paths.tmp(SyncActivity.this), "kq-before-restore.zip");
                        store.snapshot(keep, null, null);
                    } catch (Throwable ignored) {
                    }
                    msg = store.restore(zip, info, true, mode, new Store.Cb() {
                        @Override
                        public void at(String what, int done) {
                        }
                    });
                    ok = true;
                    db.log("", "sync", "pull", msg);
                } catch (Throwable t) {
                    msg = "恢复失败：" + (t.getMessage() == null ? t.getClass().getSimpleName() : t.getMessage());
                }
                final String m = msg;
                final boolean good = ok;
                Task.ui(new Runnable() {
                    @Override
                    public void run() {
                        busy = false;
                        pd.dismiss();
                        toast(good ? "恢复完成" : "恢复失败");
                        new AlertDialog.Builder(SyncActivity.this)
                                .setTitle(good ? "恢复完成" : "恢复失败")
                                .setMessage(m + (good ? "\n\n打开快程序前先在「快程序」页下拉刷新一次，已开着的程序重新进入即可看到恢复后的数据。" : ""))
                                .setPositiveButton("知道了", null)
                                .show();
                        build();
                    }
                });
            }
        });
    }

    private View autoCard() {
        Card c = new Card(this, 24, 18);
        c.noPress();
        LinearLayout v = new LinearLayout(this);
        v.setOrientation(LinearLayout.VERTICAL);
        LinearLayout h = new LinearLayout(this);
        h.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout txt = new LinearLayout(this);
        txt.setOrientation(LinearLayout.VERTICAL);
        txt.addView(T.text(this, "启动后自动上传", 14.5f, T.TEXT, true));
        autoSub = T.text(this, "", 11.2f, T.DIM, false);
        autoSub.setPadding(0, T.dp(this, 3), 0, 0);
        txt.addView(autoSub);
        h.addView(txt, new LinearLayout.LayoutParams(0, -2, 1f));
        autoSw = new Switch(this).on(Cloud.auto(db)).usable(cfg().ok());
        autoSw.listen(new Switch.OnCheck() {
            @Override
            public void onCheck(boolean on) {
                if (!cfg().ok()) {
                    toast("先连接 GitHub 账号");
                    autoSw.set(false, true, false);
                    return;
                }
                db.put(Cloud.K_AUTO, on ? "1" : "0");
                refreshAuto();
                toast(on ? "已开启自动上传" : "已关闭自动上传");
            }
        });
        h.addView(autoSw, new LinearLayout.LayoutParams(-2, -2));
        v.addView(h);
        v.addView(T.space(this, 8));
        v.addView(U.button(this, "修改自动上传间隔", false, T.ACCENT2, new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                pickGap();
            }
        }));
        c.addView(v);
        refreshAuto();
        return c;
    }

    private void refreshAuto() {
        if (autoSub == null) {
            return;
        }
        autoSub.setText("启动 30 秒后检查一次，间隔满足才上传 · 当前间隔 " + gapText());
    }

    private long gapMs() {
        return Cloud.gapMs(db);
    }

    private String gapText() {
        long h = gapMs() / 3600000L;
        if (h >= 24) {
            return "每天一次";
        }
        return h + " 小时";
    }

    private void pickGap() {
        final long[] hours = {6, 12, 24, 72};
        final String[] names = {"每 6 小时", "每 12 小时", "每天一次", "每 3 天"};
        int sel = 2;
        long cur = gapMs() / 3600000L;
        for (int i = 0; i < hours.length; i++) {
            if (hours[i] == cur) {
                sel = i;
            }
        }
        final int[] pick = {sel};
        new AlertDialog.Builder(this)
                .setTitle("自动上传间隔")
                .setSingleChoiceItems(names, sel, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        pick[0] = w;
                    }
                })
                .setPositiveButton("确定", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        db.put("sync:gap", String.valueOf(hours[pick[0]]));
                        refreshAuto();
                        toast("间隔已改为" + names[pick[0]]);
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void loadOne() {
        oneList.removeAllViews();
        List<Spec> apps = db.apps();
        if (apps.isEmpty()) {
            oneList.addView(T.text(this, "本机还没有安装程序", 11.5f, T.DIM, false));
            return;
        }
        final List<TextView> subs = new ArrayList<>();
        for (int i = 0; i < apps.size(); i++) {
            final Spec s = apps.get(i);
            Card c = new Card(this, 20, 4);
            c.noPress();
            LinearLayout v = new LinearLayout(this);
            v.setOrientation(LinearLayout.VERTICAL);
            LinearLayout h = new LinearLayout(this);
            h.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout mid = new LinearLayout(this);
            mid.setOrientation(LinearLayout.VERTICAL);
            mid.addView(T.one(T.text(this, s.name, 14, T.TEXT, true)));
            TextView sub = T.text(this, "数据读取中…", 10.5f, T.FAINT, false);
            sub.setPadding(0, T.dp(this, 3), 0, 0);
            mid.addView(sub);
            subs.add(sub);
            h.addView(mid, new LinearLayout.LayoutParams(0, -2, 1f));
            TextView up = T.text(this, "上传", 11, T.ACCENT, true);
            up.setPadding(T.dp(this, 10), T.dp(this, 6), T.dp(this, 10), T.dp(this, 6));
            up.setBackground(com.tyxy.kuai.ui.GlassBg.soft().round(T.dp(this, 14)));
            up.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View x) {
                    push(s);
                }
            });
            h.addView(up);
            TextView down = T.text(this, "拉取", 11, T.ACCENT2, true);
            down.setPadding(T.dp(this, 10), T.dp(this, 6), T.dp(this, 10), T.dp(this, 6));
            down.setBackground(com.tyxy.kuai.ui.GlassBg.soft().round(T.dp(this, 14)));
            LinearLayout.LayoutParams dl = new LinearLayout.LayoutParams(-2, -2);
            dl.leftMargin = T.dp(this, 8);
            h.addView(down, dl);
            down.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View x) {
                    pullOne(s);
                }
            });
            v.addView(h);
            c.addView(v);
            if (i > 0) {
                oneList.addView(T.space(this, 8));
            }
            oneList.addView(c);
        }
        final List<Spec> list = apps;
        Task.io(new Runnable() {
            @Override
            public void run() {
                final long[] sizes = new long[list.size()];
                final List<String> local = new ArrayList<>();
                String err = "";
                Set<String> remote = null;
                for (int i = 0; i < list.size(); i++) {
                    Spec s = list.get(i);
                    sizes[i] = Store.size(store.dataDir(s.id)) + Store.size(new File(KqApp.app.installer.root(), s.id));
                    local.add(s.id);
                }
                if (cfg().ok()) {
                    try {
                        remote = Cloud.listOne(db);
                    } catch (Throwable t) {
                        err = t.getMessage() == null ? t.getClass().getSimpleName() : t.getMessage();
                    }
                }
                final Set<String> rm = remote;
                final String e = err;
                Task.ui(new Runnable() {
                    @Override
                    public void run() {
                        for (int i = 0; i < list.size() && i < subs.size(); i++) {
                            Spec s = list.get(i);
                            String cloud = rm == null ? (e.length() > 0 ? "云端读取失败：" + e : "未连接账号") : (rm.contains(s.id) ? "云端已有备份" : "云端还没有这一项");
                            subs.get(i).setText(mb(sizes[i]) + " · " + cloud);
                        }
                    }
                });
            }
        });
    }

    private void pullOne(final Spec s) {
        if (!cfg().ok()) {
            toast("先在上面连接 GitHub 账号");
            return;
        }
        if (busy) {
            return;
        }
        busy = true;
        final ProgressDialog pd = new ProgressDialog(this);
        pd.setMessage("正在读取 " + s.name + " 的云端备份…");
        pd.setCancelable(false);
        pd.show();
        Task.io(new Runnable() {
            @Override
            public void run() {
                String msg;
                boolean ok = false;
                try {
                    File f = null;
                    try {
                        f = Cloud.download(SyncActivity.this, db, Cloud.DIR_ONE + "/" + s.id + ".zip", "kq-one-" + s.id + ".zip");
                    } catch (Throwable one) {
                        Cloud.Stat st = Cloud.remote(db);
                        if (st.sha.length() == 0) {
                            throw new Exception("云端既没有单个备份，也没有整机备份");
                        }
                        f = Cloud.download(SyncActivity.this, db, Cloud.FILE, "kq-cloud.zip");
                    }
                    msg = store.restorePkg(f, s.id, true, null);
                    ok = true;
                    db.log(s.id, "sync", "pull", msg);
                } catch (Throwable t) {
                    msg = "拉取失败：" + (t.getMessage() == null ? t.getClass().getSimpleName() : t.getMessage());
                }
                final String m = msg;
                final boolean good = ok;
                Task.ui(new Runnable() {
                    @Override
                    public void run() {
                        busy = false;
                        pd.dismiss();
                        toast(good ? "已恢复 " + s.name : "拉取失败");
                        if (good) {
                            loadOne();
                        } else {
                            showErr("拉取失败", m);
                        }
                    }
                });
            }
        });
    }

    private View note() {
        Card c = new Card(this, 22, 14);
        c.noPress();
        TextView t = T.text(this, "备份内容包括：程序本体、程序私有数据、框架设置与授权状态。缓存与运行日志不备份。数据只存在你自己的私有仓库里，框架不经过任何中转服务器。", 10.5f, T.FAINT, false);
        t.setLineSpacing(T.dp(this, 3), 1f);
        c.addView(t);
        return c;
    }

    private void showErr(String title, String msg) {
        try {
            new AlertDialog.Builder(this)
                    .setTitle(title)
                    .setMessage(msg)
                    .setPositiveButton("知道了", null)
                    .show();
        } catch (Throwable ignored) {
        }
    }
}
