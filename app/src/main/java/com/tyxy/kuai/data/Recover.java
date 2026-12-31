package com.tyxy.kuai.data;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.view.View;
import android.widget.ScrollView;
import android.widget.TextView;

import com.tyxy.kuai.KqApp;
import com.tyxy.kuai.ProgramRouterActivity;
import com.tyxy.kuai.ui.T;

public final class Recover {

    public static final int THRESHOLD = 2;
    public static final long WINDOW_MS = 10L * 60L * 1000L;

    private Recover() {
    }

    public static int fails(String id) {
        try {
            return (int) Reg.num("fail:" + id);
        } catch (Throwable t) {
            return 0;
        }
    }

    public static long lastAt(String id) {
        try {
            return Reg.num("failat:" + id);
        } catch (Throwable t) {
            return 0;
        }
    }

    public static void ok(String id) {
        if (id == null || id.length() == 0) {
            return;
        }
        Reg.put("fail:" + id, "0");
    }

    public static int fail(String id) {
        if (id == null || id.length() == 0) {
            return 0;
        }
        long now = System.currentTimeMillis();
        int n = fails(id);
        if (now - lastAt(id) > WINDOW_MS) {
            n = 0;
        }
        n++;
        Reg.put("fail:" + id, String.valueOf(n));
        Reg.put("failat:" + id, String.valueOf(now));
        return n;
    }

    public static boolean shouldPrompt(String id, int count) {
        return count >= THRESHOLD;
    }

    public static void prompt(final Activity a, final Spec s, final Runnable retry) {
        if (a == null || s == null || a.isFinishing()) {
            return;
        }
        String size = "";
        try {
            long n = KqApp.app.installer.dataSize(s.id);
            size = n > 0 ? "（约 " + (n < 1024 ? n + " B" : (n < 1048576 ? (n / 1024) + " KB" : String.format(java.util.Locale.US, "%.1f MB", n / 1048576.0))) + "）" : "";
        } catch (Throwable ignored) {
        }
        TextView body = T.text(a, "「" + s.name + "」连续 " + fails(s.id) + " 次没能正常启动。它的数据可能已经损坏" + size + "。\n\n清除数据会把它的设置、账号和本地文件一起删除，程序本身保留；不清除可以继续尝试。", 12, T.DIM, false);
        body.setLineSpacing(T.dp(a, 3), 1f);
        ScrollView sv = new ScrollView(a);
        sv.addView(body);
        new AlertDialog.Builder(a)
                .setTitle("启动失败")
                .setView(sv)
                .setPositiveButton("清除数据并打开", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        clear(a, s);
                        if (retry != null) {
                            retry.run();
                        } else {
                            restart(a, s);
                        }
                    }
                })
                .setNegativeButton("继续尝试", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        if (retry != null) {
                            retry.run();
                        }
                    }
                })
                .setNeutralButton("取消", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                    }
                })
                .show();
    }

    public static void clear(Activity a, Spec s) {
        try {
            KqApp.app.installer.clearData(s.id);
            KqApp.app.installer.clearCache(s.id);
            Reg.clearAuth(s.id);
            Auth.clear(s.id);
            ok(s.id);
            Logs.fromAudit(s.id, "", "recover", "启动失败后清除数据");
        } catch (Throwable t) {
            if (a != null) {
                android.widget.Toast.makeText(a, "清除失败：" + t.getMessage(), android.widget.Toast.LENGTH_SHORT).show();
            }
        }
    }

    public static void restart(Activity a, Spec s) {
        try {
            Intent i = new Intent(a, ProgramRouterActivity.class);
            i.putExtra("pkg", s.id);
            a.startActivity(i);
        } catch (Throwable t) {
            if (a != null) {
                android.widget.Toast.makeText(a, "打开失败：" + t.getMessage(), android.widget.Toast.LENGTH_SHORT).show();
            }
        }
    }

    public static void notifyFailed(final Activity a, final Spec s, final Runnable retry) {
        final int n = fail(s.id);
        if (!shouldPrompt(s.id, n)) {
            return;
        }
        com.tyxy.kuai.core.Task.ui(new Runnable() {
            @Override
            public void run() {
                prompt(a, s, retry);
            }
        });
    }
}
