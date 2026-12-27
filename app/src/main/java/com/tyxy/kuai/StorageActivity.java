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
        try {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
            startActivityForResult(i, REQ_TREE);
        } catch (Throwable t) {
            toast("无法打开目录选择器：" + t.getMessage());
        }
    }

    @Override
    protected void onActivityResult(int req, int res, Intent d) {
        super.onActivityResult(req, res, d);
        if (req != REQ_TREE || res != RESULT_OK || d == null || d.getData() == null) {
            return;
        }
        final Uri tree = d.getData();
        final ProgressDialog pd = new ProgressDialog(this);
        pd.setMessage("正在备份数据…");
        pd.setCancelable(false);
        pd.show();
        Task.io(new Runnable() {
            @Override
            public void run() {
                String msg;
                try {
                    msg = store.backup(tree, "kq-data-" + System.currentTimeMillis() + ".zip");
                } catch (Throwable t) {
                    msg = "备份失败：" + t.getMessage();
                }
                final String m = msg;
                Task.ui(new Runnable() {
                    @Override
                    public void run() {
                        pd.dismiss();
                        new AlertDialog.Builder(StorageActivity.this)
                                .setTitle("数据备份")
                                .setMessage(m + "\n\n包里有 data/<包名> 的全部文件、cache/<包名> 和 backup.json（记录了每个快程序的版本与权限声明）。")
                                .setPositiveButton("知道了", null)
                                .show();
                    }
                });
            }
        });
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
        mid.addView(T.text(this, r.name, 13.5f, T.TEXT, true));
        mid.addView(T.text(this, "数据 " + mb(r.data) + " · 缓存 " + mb(r.cache), 10.5f, T.DIM, false));
        h.addView(mid, mlp);
        TextView b = U.chip(this, "清理", T.WARN);
        b.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ask(r);
            }
        });
        h.addView(b);
        c.addView(h);
        return c;
    }

    private void ask(final Store.Row r) {
        new AlertDialog.Builder(this)
                .setTitle(r.name)
                .setItems(new String[]{"只清缓存（" + mb(r.cache) + "）", "清空数据（" + mb(r.data) + "）"}, new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface d, int i) {
                        if (i == 0) {
                            store.clearCache(r.pkg);
                            toast("已清缓存");
                            build();
                        } else {
                            store.clearData(r.pkg);
                            toast("已清空数据");
                            build();
                        }
                    }
                })
                .show();
    }
}
