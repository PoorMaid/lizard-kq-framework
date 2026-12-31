package com.tyxy.kuai;

import android.app.AlertDialog;
import android.app.ProgressDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.tyxy.kuai.core.Task;
import com.tyxy.kuai.data.Store;
import com.tyxy.kuai.ui.Card;
import com.tyxy.kuai.ui.KqAct;
import com.tyxy.kuai.ui.T;
import com.tyxy.kuai.ui.U;

import java.util.List;

public class StorageActivity extends KqAct {

    private static final int REQ_TREE = 0x51;
    private static final int REQ_PICK = 0x52;
    private static final int REQ_TREE_APP = 0x53;

    private String pending = null;

    private LinearLayout col;
    private LinearLayout list;
    private Store store;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        store = KqApp.app.store;
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.addView(top("存储管理", true));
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
        col.addView(actions());
        col.addView(T.space(this, 16));
        col.addView(U.section(this, "按快程序拆分"));
        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        col.addView(list, new LinearLayout.LayoutParams(-1, -2));
        load();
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

    private View summary() {
        Card c = new Card(this, 24, 18);
        c.noPress();
        LinearLayout v = new LinearLayout(this);
        v.setOrientation(LinearLayout.VERTICAL);
        v.addView(T.text(this, "框架数据", 12, T.DIM, false));
        TextView big = T.text(this, mb(store.dataTotal()), 30, T.TEXT, true);
        big.setPadding(0, T.dp(this, 4), 0, 0);
        v.addView(big);
        v.addView(T.text(this, "缓存 " + mb(store.cacheTotal()) + " · 可用 " + mb(store.free()) + " · 共 " + KqApp.app.db.apps().size() + " 个快程序", 11.5f, T.DIM, false));
        TextView why = T.text(this, "私有数据在 files/data/<包名>，可清缓存在 cache/pg/<包名>，公共交换区在 files/shared；卸载快程序会连数据一起删。", 11, T.FAINT, false);
        why.setPadding(0, T.dp(this, 10), 0, 0);
        v.addView(why);
        c.addView(v);
        return c;
    }

    private View actions() {
        LinearLayout v = new LinearLayout(this);
        v.setOrientation(LinearLayout.VERTICAL);
        v.addView(U.button(this, "清理全部缓存", false, T.ACCENT, new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                Task.io(new Runnable() {
                    @Override
                    public void run() {
                        final long before = store.cacheTotal();
                        store.clearCacheAll();
                        store.clearTmp(0);
                        Task.ui(new Runnable() {
                            @Override
                            public void run() {
                                toast("已清 " + mb(before));
                                build();
                            }
                        });
                    }
                });
            }
        }));
        v.addView(T.space(this, 8));
        v.addView(U.button(this, "清理残留数据", false, T.WARN, new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                orphanClean();
            }
        }));
        v.addView(T.space(this, 8));
        v.addView(U.button(this, "备份全部数据到目录", false, T.ACCENT2, new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                pickTree();
            }
        }));
        v.addView(T.space(this, 8));
        v.addView(U.button(this, "从备份恢复数据", false, T.OK, new View.OnClickListener() {
            @Override
            public void onClick(View x) {
                pickZip();
            }
        }));
        return v;
    }

    private void orphanClean() {
        Task.io(new Runnable() {
            @Override
            public void run() {
                final List<java.io.File> l = store.orphans();
                long sum = 0;
                for (java.io.File f : l) {
                    sum += Store.size(f);
                }
                final long s = sum;
                Task.ui(new Runnable() {
                    @Override
                    public void run() {
                        if (l.isEmpty()) {
                            toast("没有残留，很干净");
                            return;
                        }
                        new AlertDialog.Builder(StorageActivity.this)
                                .setTitle("发现 " + l.size() + " 处残留")
                                .setMessage("这些目录属于已卸载的快程序，共 " + mb(s) + "：\n" + preview(l))
                                .setNegativeButton("取消", null)
                                .setPositiveButton("删除", new android.content.DialogInterface.OnClickListener() {
                                    @Override
                                    public void onClick(android.content.DialogInterface d, int w) {
                                        Task.io(new Runnable() {
                                            @Override
                                            public void run() {
                                                final int k = store.purgeOrphans();
                                                Task.ui(new Runnable() {
                                                    @Override
                                                    public void run() {
                                                        toast("已清 " + k + " 处，回收 " + mb(s));
                                                        build();
                                                    }
                                                });
                                            }
                                        });
                                    }
                                })
                                .show();
                    }
                });
            }
        });
    }

    private String preview(List<java.io.File> l) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < l.size() && i < 8; i++) {
            if (i > 0) {
                sb.append('\n');
            }
            sb.append("· ").append(l.get(i).getName());
        }
        if (l.size() > 8) {
            sb.append("\n… 还有 ").append(l.size() - 8).append(" 处");
        }
        return sb.toString();
    }

    private void pickTree() {
        pending = null;
        try {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
            startActivityForResult(i, REQ_TREE);
        } catch (Throwable t) {
            toast("无法打开目录选择器：" + t.getMessage());
        }
    }

    private void exportOne(String pkg) {
        com.tyxy.kuai.data.Spec s = KqApp.app.db.get(pkg);
        if (s == null) {
            toast("这个程序已经不在了");
            return;
        }
        pending = pkg;
        try {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
            startActivityForResult(i, REQ_TREE_APP);
        } catch (Throwable t) {
            pending = null;
            toast("无法打开目录选择器：" + t.getMessage());
        }
    }

    private void runBackup(final Uri tree, final String pkg) {
        final com.tyxy.kuai.data.Spec s = pkg == null ? null : KqApp.app.db.get(pkg);
        if (pkg != null && s == null) {
            toast("这个程序已经不在了");
            return;
        }
        final ProgressDialog pd = new ProgressDialog(this);
        pd.setMessage("正在备份数据…");
        pd.setCancelable(false);
        pd.show();
        final String name = s == null ? "kq-data-" + System.currentTimeMillis() + ".zip" : "kq-data-" + s.id + "-" + System.currentTimeMillis() + ".zip";
        Task.io(new Runnable() {
            @Override
            public void run() {
                String msg;
                try {
                    msg = store.backup(tree, name, s, new Store.Cb() {
                        @Override
                        public void at(final String what, final int done) {
                            Task.ui(new Runnable() {
                                @Override
                                public void run() {
                                    pd.setMessage("正在备份 " + what + " … " + done + "%");
                                }
                            });
                        }
                    });
                } catch (Throwable t) {
                    msg = "备份失败：" + (t.getMessage() == null ? t.toString() : t.getMessage());
                }
                final String m = msg;
                Task.ui(new Runnable() {
                    @Override
                    public void run() {
                        pd.dismiss();
                        new AlertDialog.Builder(StorageActivity.this)
                                .setTitle(s == null ? "数据备份" : s.name + " 的数据")
                                .setMessage(m + "\n\n包里有 data/<包名> 的全部文件、cache/<包名> 和 backup.json（记录版本、权限声明和开关状态）。\n这个包能直接用「从备份恢复数据」还原；只含一个程序的包也照此还原。")
                                .setPositiveButton("知道了", null)
                                .show();
                    }
                });
            }
        });
    }

    private void pickZip() {
        try {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.setType("*/*");
            startActivityForResult(i, REQ_PICK);
        } catch (Throwable t) {
            toast("无法打开文件选择器：" + t.getMessage());
        }
    }

    private void restoreFlow(Uri uri) {
        final ProgressDialog pd = new ProgressDialog(this);
        pd.setMessage("正在读取备份…");
        pd.setCancelable(false);
        pd.show();
        Task.io(new Runnable() {
            @Override
            public void run() {
                final StringBuilder err = new StringBuilder();
                final java.io.File local;
                Store.BackupInfo info = null;
                java.io.File tmp = store.tmpDir();
                if (!tmp.exists()) {
                    tmp.mkdirs();
                }
                local = new java.io.File(tmp, "restore-" + System.currentTimeMillis() + ".zip");
                try {
                    java.io.InputStream in = getContentResolver().openInputStream(uri);
                    java.io.FileOutputStream os = new java.io.FileOutputStream(local);
                    byte[] buf = new byte[32768];
                    int n;
                    while ((n = in.read(buf)) > 0) {
                        os.write(buf, 0, n);
                    }
                    os.close();
                    in.close();
                    info = store.readBackup(local);
                } catch (Throwable t) {
                    err.append(t.getMessage() == null ? t.toString() : t.getMessage());
                }
                final Store.BackupInfo bi = info;
                Task.ui(new Runnable() {
                    @Override
                    public void run() {
                        pd.dismiss();
                        if (bi == null) {
                            local.delete();
                            new AlertDialog.Builder(StorageActivity.this)
                                    .setTitle("读不了这个备份")
                                    .setMessage(err.length() == 0 ? "备份文件损坏或不是框架导出的 zip" : err.toString())
                                    .setPositiveButton("知道了", null)
                                    .show();
                            return;
                        }
                        askRestore(local, bi);
                    }
                });
            }
        });
    }

    private void askRestore(final java.io.File zip, final Store.BackupInfo bi) {
        StringBuilder sb = new StringBuilder();
        if (bi.created.length() > 0) {
            sb.append("备份时间：").append(bi.created).append('\n');
        }
        if (!"lizard-kq-framework".equals(bi.host)) {
            sb.append("注意：这份包不是本框架导出的（host=\"").append(bi.host).append("\"），字段可能对不上，恢复前最好确认来源。\n");
        }
        sb.append("备份体积：").append(mb(bi.bytes)).append(" · 记录 ").append(bi.items.size()).append(" 个程序，其中本机已装 ").append(bi.installed()).append(" 个\n");
        int shown = 0;
        for (Store.Restore r : bi.items) {
            if (shown >= 8) {
                break;
            }
            sb.append("· ").append(r.name).append(' ').append(r.version).append(r.installed ? " · 已装" : " · 未装（跳过）").append('\n');
            shown++;
        }
        if (bi.items.size() > shown) {
            sb.append("… 还有 ").append(bi.items.size() - shown).append(" 个\n");
        }
        int newer = 0;
        for (Store.Restore r : bi.items) {
            if (!r.installed) {
                continue;
            }
            com.tyxy.kuai.data.Spec sp = KqApp.app.db.get(r.pkg);
            if (sp != null && r.vcode > sp.vcode) {
                newer++;
            }
        }
        if (newer > 0) {
            sb.append("\n注意：").append(newer).append(" 个程序的备份版本高于本机安装版本，数据格式可能不兼容，建议先把程序升级到同版本再恢复。");
        }
        if (bi.bytes > store.free()) {
            sb.append("\n注意：备份体积大于本机剩余空间，写入可能中途失败。");
        }
        sb.append("\n只写回已安装程序的数据目录，同名文件按备份覆盖，不会删除备份里没有的现有文件。");
        new AlertDialog.Builder(this)
                .setTitle("恢复这份备份？")
                .setMessage(sb.toString())
                .setNegativeButton("取消", new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface d, int w) {
                        zip.delete();
                    }
                })
                .setNeutralButton("只恢复数据", new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface d, int w) {
                        runRestore(zip, bi, false);
                    }
                })
                .setPositiveButton("恢复并重放权限", new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface d, int w) {
                        runRestore(zip, bi, true);
                    }
                })
                .show();
    }

    private void runRestore(final java.io.File zip, final Store.BackupInfo bi, final boolean perms) {
        final ProgressDialog pd = new ProgressDialog(this);
        pd.setMessage("正在恢复…");
        pd.setCancelable(false);
        pd.show();
        Task.io(new Runnable() {
            @Override
            public void run() {
                String msg;
                try {
                    msg = store.restore(zip, bi, perms, new Store.Cb() {
                        @Override
                        public void at(final String what, final int done) {
                            Task.ui(new Runnable() {
                                @Override
                                public void run() {
                                    pd.setMessage("正在恢复 " + what + " … 已写 " + done + " 个文件");
                                }
                            });
                        }
                    });
                } catch (Throwable t) {
                    msg = "恢复失败：" + (t.getMessage() == null ? t.toString() : t.getMessage());
                }
                zip.delete();
                final String m = msg;
                Task.ui(new Runnable() {
                    @Override
                    public void run() {
                        pd.dismiss();
                        new AlertDialog.Builder(StorageActivity.this)
                                .setTitle("恢复结果")
                                .setMessage(m + (perms ? "\n\n权限只对程序声明过的项生效，系统级授权仍需手动给一次。" : ""))
                                .setPositiveButton("知道了", new android.content.DialogInterface.OnClickListener() {
                                    @Override
                                    public void onClick(android.content.DialogInterface d, int w) {
                                        build();
                                    }
                                })
                                .show();
                    }
                });
            }
        });
    }

    @Override
    protected void onActivityResult(int req, int res, Intent d) {
        super.onActivityResult(req, res, d);
        if (req == REQ_PICK) {
            if (res == RESULT_OK && d != null && d.getData() != null) {
                restoreFlow(d.getData());
            }
            return;
        }
        if (req == REQ_TREE || req == REQ_TREE_APP) {
            if (res != RESULT_OK || d == null || d.getData() == null) {
                pending = null;
                return;
            }
        }
        if ((req == REQ_TREE || req == REQ_TREE_APP) && res == RESULT_OK && d != null && d.getData() != null) {
            String p = req == REQ_TREE_APP ? pending : null;
            pending = null;
            runBackup(d.getData(), p);
        }
    }

    private void load() {
        Task.io(new Runnable() {
            @Override
            public void run() {
                final List<Store.Row> rows = store.rows();
                Task.ui(new Runnable() {
                    @Override
                    public void run() {
                        list.removeAllViews();
                        if (rows.isEmpty()) {
                            list.addView(T.text(StorageActivity.this, "还没有安装快程序", 12, T.FAINT, false));
                            return;
                        }
                        for (Store.Row r : rows) {
                            list.addView(rowView(r));
                            list.addView(T.space(StorageActivity.this, 9));
                        }
                    }
                });
            }
        });
    }

    private View rowView(final Store.Row r) {
        Card c = new Card(this, 20, 12);
        c.noPress();
        LinearLayout h = new LinearLayout(this);
        h.setGravity(Gravity.CENTER_VERTICAL);
        h.addView(U.letterTile(this, r.name.isEmpty() ? "?" : r.name.substring(0, 1), T.ACCENT, 36));
        LinearLayout mid = new LinearLayout(this);
        mid.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(0, -2, 1f);
        mlp.leftMargin = T.dp(this, 10);
        mid.addView(T.one(T.text(this, r.name, 13.5f, T.TEXT, true)));
        mid.addView(T.wrap(T.text(this, "数据 " + mb(r.data) + " · 缓存 " + mb(r.cache) + " · 键值 " + (r.kvKeys > 0 ? r.kvKeys + " 项 " + mb(r.kvBytes) : "无"), 10.5f, T.DIM, false)));
        mid.addView(T.one(T.text(this, r.kvAt > 0 ? "最近写入 " + stamp(r.kvAt) : "还没有写入过数据", 10.2f, r.kvAt > 0 ? T.FAINT : T.WARN, false)));
        h.addView(mid, mlp);
        TextView b = U.chip(this, "自检", T.ACCENT2);
        b.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                audit(r);
            }
        });
        h.addView(b);
        TextView m = U.chip(this, "清理", T.WARN);
        m.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ask(r);
            }
        });
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(-2, -2);
        clp.leftMargin = T.dp(this, 6);
        h.addView(m, clp);
        c.addView(h);
        return c;
    }

    private String stamp(long t) {
        try {
            return new java.text.SimpleDateFormat("MM-dd HH:mm", java.util.Locale.CHINA).format(new java.util.Date(t));
        } catch (Throwable x) {
            return "未知时间";
        }
    }

    private void audit(final Store.Row r) {
        Task.io(new Runnable() {
            @Override
            public void run() {
                final int files = count(KqApp.app.installer.dataDir(r.pkg));
                final long quota = com.tyxy.kuai.runtime.api.DataApi.QUOTA;
                Task.ui(new Runnable() {
                    @Override
                    public void run() {
                        StringBuilder sb = new StringBuilder();
                        sb.append("标识  ").append(r.pkg).append('\n');
                        sb.append("数据目录  ").append(files).append(" 个文件 · ").append(mb(r.data)).append('\n');
                        sb.append("键值  ").append(r.kvKeys).append(" 项 · ").append(mb(r.kvBytes)).append('\n');
                        sb.append("缓存  ").append(mb(r.cache)).append('\n');
                        sb.append("最近写入  ").append(r.kvAt > 0 ? stamp(r.kvAt) : "从未写入").append("\n\n");
                        sb.append("配额  ").append(mb(quota)).append(" · 剩余 ").append(mb(Math.max(0L, quota - r.data))).append('\n');
                        sb.append(r.kvAt > 0 || r.data > 0
                                ? "结论  这个程序写过数据，读写通道正常。"
                                : "结论  还没有写过任何数据。若是刚装好还没用过属正常；用过却仍为空，去「权限中心」确认「私有目录」对这个程序是开着的。");
                        new AlertDialog.Builder(StorageActivity.this)
                                .setTitle(r.name + " 的数据自检")
                                .setMessage(sb.toString())
                                .setPositiveButton("知道了", null)
                                .setNeutralButton("导出", new android.content.DialogInterface.OnClickListener() {
                                    @Override
                                    public void onClick(android.content.DialogInterface d, int w) {
                                        exportOne(r.pkg);
                                    }
                                })
                                .show();
                    }
                });
            }
        });
    }

    private int count(java.io.File f) {
        if (f == null || !f.exists()) {
            return 0;
        }
        if (f.isFile()) {
            return 1;
        }
        int n = 0;
        java.io.File[] cs = f.listFiles();
        if (cs == null) {
            return 0;
        }
        for (java.io.File x : cs) {
            n += count(x);
        }
        return n;
    }

    private void ask(final Store.Row r) {
        new AlertDialog.Builder(this)
                .setTitle(r.name)
                .setItems(new String[]{"只清缓存（" + mb(r.cache) + "）", "清空数据（" + mb(r.data + r.kvBytes) + "）", "导出这个程序的数据"}, new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface d, int i) {
                        if (i == 0) {
                            store.clearCache(r.pkg);
                            toast("已清缓存");
                            build();
                        } else if (i == 1) {
                            store.clearData(r.pkg);
                            toast("已清空数据");
                            build();
                        } else {
                            exportOne(r.pkg);
                        }
                    }
                })
                .show();
    }
}
