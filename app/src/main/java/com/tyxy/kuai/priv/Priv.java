package com.tyxy.kuai.priv;

import android.app.Activity;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Handler;
import android.os.Looper;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import rikka.shizuku.Shizuku;

public class Priv {

    public static final String SZ = "moe.shizuku.privileged.api";
    public static final String SV = "com.hamondev.shevery";
    public static final String DZ = "com.rosan.dhizuku";

    public interface Cb {
        void done(boolean ok, String msg);
    }

    public static class R {
        public int code = -1;
        public String out = "";
        public String err = "";
        public String via = "app";

        public boolean ok() {
            return code == 0;
        }
    }

    private static Context app;
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static volatile boolean rootChecked;
    private static volatile boolean rootReady;
    private static volatile boolean rootBusy;
    private static volatile String rootMsg = "未检测";
    private static volatile int reqCode = 3301;
    private static volatile long lastReq;
    private static volatile String szMsg = "未检测";

    public static void init(Context c) {
        app = c.getApplicationContext();
        try {
            Shizuku.addBinderReceivedListenerSticky(new Shizuku.OnBinderReceivedListener() {
                @Override
                public void onBinderReceived() {
                    szMsg = "服务在线";
                }
            });
        } catch (Throwable ignored) {
        }
    }

    public static boolean installed(String pkg) {
        try {
            app.getPackageManager().getPackageInfo(pkg, 0);
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    public static String verOf(String pkg) {
        try {
            return app.getPackageManager().getPackageInfo(pkg, 0).versionName;
        } catch (Throwable t) {
            return "";
        }
    }

    public static boolean szPing() {
        try {
            return Shizuku.pingBinder();
        } catch (Throwable t) {
            return false;
        }
    }

    public static boolean szGranted() {
        try {
            return szPing() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED;
        } catch (Throwable t) {
            return false;
        }
    }

    public static int szUid() {
        try {
            return szPing() ? Shizuku.getUid() : -1;
        } catch (Throwable t) {
            return -1;
        }
    }

    public static boolean szInstalled() {
        return installed(SZ) || installed(SV);
    }

    public static boolean openShizuku() {
        if (app == null) {
            return false;
        }
        String[] pk = {SZ, SV};
        for (String p : pk) {
            try {
                android.content.Intent i = app.getPackageManager().getLaunchIntentForPackage(p);
                if (i != null) {
                    i.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK);
                    app.startActivity(i);
                    return true;
                }
            } catch (Throwable ignored) {
            }
        }
        return false;
    }

    public static String szText() {
        boolean s = installed(SZ);
        boolean v = installed(SV);
        if (szGranted()) {
            return "已授权 · uid " + szUid();
        }
        if (szPing()) {
            return "服务在线 · 待授权";
        }
        if (s || v) {
            return "已安装 · 服务未运行";
        }
        return "未安装 Shizuku / Shevery";
    }

    public static boolean rootReady() {
        if (!rootChecked && !rootBusy) {
            rootBusy = true;
            com.tyxy.kuai.core.Task.exec(new Runnable() {
                @Override
                public void run() {
                    probeRoot(6000);
                }
            });
        }
        return rootReady;
    }

    public static boolean rootCheckedNow() {
        return rootChecked;
    }

    public static void probeRoot(int timeout) {
        rootBusy = true;
        R r = runRoot("id", timeout);
        rootReady = r.out.contains("uid=0");
        rootChecked = true;
        rootMsg = rootReady ? "已获得 root" : ("无 root：" + firstLine(r.err.length() > 0 ? r.err : r.out));
        rootBusy = false;
    }

    public static String rootText() {
        if (!rootChecked) {
            return rootBusy ? "检测中…" : "未检测（点右侧重新检测）";
        }
        return rootMsg;
    }

    public static void recheck() {
        rootChecked = false;
        rootReady = false;
        rootBusy = false;
        rootMsg = "未检测";
    }

    public static void requestRoot(final Cb cb) {
        com.tyxy.kuai.core.Task.exec(new Runnable() {
            @Override
            public void run() {
                R r = runRoot("id", 30000);
                rootReady = r.out.contains("uid=0");
                rootChecked = true;
                rootMsg = rootReady ? "已获得 root" : ("无 root：" + firstLine(r.err.length() > 0 ? r.err : r.out));
                final boolean ok = rootReady;
                final String m = rootMsg;
                MAIN.post(new Runnable() {
                    @Override
                    public void run() {
                        cb.done(ok, m);
                    }
                });
            }
        });
    }

    public static boolean dzInstalled() {
        return app != null && Dz.installed(app);
    }

    public static boolean dzReady() {
        return Dz.ready() || (app != null && Dz.init(app));
    }

    public static boolean dzGranted() {
        return Dz.granted();
    }

    public static String dzText() {
        return app == null ? "未初始化" : Dz.text(app);
    }

    public static void dzInitLater() {
        com.tyxy.kuai.core.Task.exec(new Runnable() {
            @Override
            public void run() {
                if (app != null) {
                    Dz.init(app);
                }
            }
        });
    }

    public static void requestDhizuku(Activity a, final Cb cb) {
        Dz.request(a, new Cb() {
            @Override
            public void done(boolean ok, String msg) {
                cb.done(ok, msg);
            }
        });
    }

    public static boolean openDhizuku() {
        return app != null && Dz.open(app);
    }

    public static R runDhizuku(String cmd, int timeoutMs) {
        R r = new R();
        r.via = "dhizuku";
        Process p = null;
        try {
            p = Dz.process(cmd);
            r = drain(p, timeoutMs);
            r.via = "dhizuku";
        } catch (Throwable t) {
            r.code = -1;
            r.err = String.valueOf(t.getMessage());
        } finally {
            if (p != null) {
                try {
                    p.destroy();
                } catch (Throwable ignored) {
                }
            }
        }
        return r;
    }

    public static void requestShizuku(Activity a, final Cb cb) {
        if (!szPing()) {
            cb.done(false, "Shizuku 服务未运行，请先打开 Shizuku 并启动服务");
            return;
        }
        if (szGranted()) {
            cb.done(true, "已授权 · uid " + szUid());
            return;
        }
        long now = System.currentTimeMillis();
        if (now - lastReq < 1500) {
            cb.done(false, "授权弹窗刚弹出，请稍候");
            return;
        }
        lastReq = now;
        final CountDownLatch latch = new CountDownLatch(1);
        final int[] res = {-1};
        Shizuku.OnRequestPermissionResultListener l = new Shizuku.OnRequestPermissionResultListener() {
            @Override
            public void onRequestPermissionResult(int requestCode, int grantResult) {
                if (requestCode != reqCode) {
                    return;
                }
                res[0] = grantResult;
                latch.countDown();
            }
        };
        Shizuku.addRequestPermissionResultListener(l);
        try {
            final int code = reqCode++;
            a.runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    try {
                        Shizuku.requestPermission(code);
                    } catch (Throwable t) {
                        latch.countDown();
                    }
                }
            });
            boolean got = latch.await(60, TimeUnit.SECONDS);
            boolean ok = szGranted();
            cb.done(ok, ok ? ("授权成功 · uid " + szUid()) : (got ? "授权被拒绝或无响应" : "等待超时"));
        } catch (Throwable t) {
            cb.done(false, "授权异常：" + t.getMessage());
        } finally {
            try {
                Shizuku.removeRequestPermissionResultListener(l);
            } catch (Throwable ignored) {
            }
        }
    }

    private static String firstLine(String s) {
        if (s == null) {
            return "";
        }
        String t = s.trim();
        int i = t.indexOf('\n');
        return i > 0 ? t.substring(0, i) : t;
    }

    public static R runRoot(String cmd, int timeoutMs) {
        R r = new R();
        r.via = "root";
        Process p = null;
        try {
            p = new ProcessBuilder("su", "-c", cmd).redirectErrorStream(false).start();
            r = drain(p, timeoutMs);
            r.via = "root";
        } catch (Throwable t) {
            r.code = -1;
            r.err = String.valueOf(t.getMessage());
        } finally {
            if (p != null) {
                try {
                    p.destroy();
                } catch (Throwable ignored) {
                }
            }
        }
        return r;
    }

    public static R runShizuku(String cmd, int timeoutMs) {
        R r = new R();
        r.via = "shizuku";
        Process p = null;
        try {
            Method m = Shizuku.class.getDeclaredMethod("newProcess", String[].class, String[].class, String.class);
            m.setAccessible(true);
            p = (Process) m.invoke(null, new String[]{"/system/bin/sh", "-c", cmd}, null, null);
            r = drain(p, timeoutMs);
            r.via = "shizuku";
        } catch (Throwable t) {
            r.code = -1;
            r.err = String.valueOf(t.getMessage());
        } finally {
            if (p != null) {
                try {
                    p.destroy();
                } catch (Throwable ignored) {
                }
            }
        }
        return r;
    }

    public static R runApp(String cmd, int timeoutMs) {
        R r = new R();
        r.via = "app";
        Process p = null;
        try {
            p = new ProcessBuilder("/system/bin/sh", "-c", cmd).start();
            r = drain(p, timeoutMs);
            r.via = "app";
        } catch (Throwable t) {
            r.code = -1;
            r.err = String.valueOf(t.getMessage());
        } finally {
            if (p != null) {
                try {
                    p.destroy();
                } catch (Throwable ignored) {
                }
            }
        }
        return r;
    }

    public static boolean dzInstalledSafe() {
        return dzInstalled();
    }

    public static R exec(String cmd, String via, int timeoutMs) {
        if ("root".equals(via)) {
            if (!rootReady()) {
                R r = new R();
                r.code = -1;
                r.via = "root";
                r.err = "root 不可用";
                return r;
            }
            return runRoot(cmd, timeoutMs);
        }
        if ("shizuku".equals(via)) {
            if (!szGranted()) {
                R r = new R();
                r.code = -1;
                r.via = "shizuku";
                r.err = "Shizuku 未授权";
                return r;
            }
            return runShizuku(cmd, timeoutMs);
        }
        if ("app".equals(via)) {
            return runApp(cmd, timeoutMs);
        }
        if (!rootChecked && !rootBusy) {
            probeRoot(6000);
        }
        if (rootReady()) {
            R r = runRoot(cmd, timeoutMs);
            if (r.code >= 0) {
                return r;
            }
        }
        if (szGranted()) {
            R r = runShizuku(cmd, timeoutMs);
            if (r.code >= 0) {
                return r;
            }
        }
        if (dzGranted()) {
            R r = runDhizuku(cmd, timeoutMs);
            if (r.code >= 0) {
                return r;
            }
        }
        return runApp(cmd, timeoutMs);
    }

    private static R drain(final Process p, int timeoutMs) {
        final R r = new R();
        final StringBuilder out = new StringBuilder();
        final StringBuilder err = new StringBuilder();
        Thread to = new Thread(new Runnable() {
            @Override
            public void run() {
                read(p.getInputStream(), out);
            }
        }, "kq-pipe-out");
        to.setDaemon(true);
        Thread te = new Thread(new Runnable() {
            @Override
            public void run() {
                read(p.getErrorStream(), err);
            }
        }, "kq-pipe-err");
        te.setDaemon(true);
        to.start();
        te.start();
        try {
            boolean done = waitFor(p, timeoutMs);
            if (!done) {
                try {
                    p.destroy();
                } catch (Throwable ignored) {
                }
                err.append("\n[超时 ").append(timeoutMs / 1000).append("s，已终止]");
                r.code = 124;
            } else {
                r.code = p.exitValue();
            }
            to.join(1200);
            te.join(1200);
        } catch (Throwable t) {
            r.code = -1;
            err.append(t.getMessage());
        }
        r.out = out.toString();
        r.err = err.toString();
        return r;
    }

    private static boolean waitFor(Process p, int ms) {
        long end = System.currentTimeMillis() + ms;
        while (System.currentTimeMillis() < end) {
            try {
                p.exitValue();
                return true;
            } catch (IllegalThreadStateException e) {
                try {
                    Thread.sleep(40);
                } catch (InterruptedException ignored) {
                }
            }
        }
        return false;
    }

    private static void read(InputStream in, StringBuilder sb) {
        BufferedReader br = null;
        try {
            br = new BufferedReader(new InputStreamReader(in, "UTF-8"));
            String line;
            while ((line = br.readLine()) != null) {
                if (sb.length() < 400000) {
                    sb.append(line).append('\n');
                }
            }
        } catch (Throwable ignored) {
        } finally {
            try {
                if (br != null) {
                    br.close();
                }
            } catch (Throwable ignored) {
            }
        }
    }

    public static String summary() {
        List<String> s = new ArrayList<>();
        s.add("Root：" + (rootChecked ? (rootReady ? "可用" : "不可用") : "未检测"));
        s.add("Shizuku：" + szText());
        s.add("Dhizuku：" + dzText());
        return s.get(0) + " ｜ " + s.get(1) + " ｜ " + s.get(2);
    }

    public static String diag() {
        StringBuilder b = new StringBuilder();
        b.append("包名：").append(app.getPackageName()).append('\n');
        b.append("uid：").append(android.os.Process.myUid()).append('\n');
        b.append("机型：").append(android.os.Build.MANUFACTURER).append(' ').append(android.os.Build.MODEL).append('\n');
        b.append("系统：Android ").append(android.os.Build.VERSION.RELEASE).append(" / API ").append(android.os.Build.VERSION.SDK_INT).append('\n');
        b.append("ABI：").append(android.os.Build.SUPPORTED_ABIS.length > 0 ? android.os.Build.SUPPORTED_ABIS[0] : "?").append('\n');
        b.append("Root：").append(rootChecked ? (rootReady ? "可用" : "不可用") : "未检测").append("（").append(rootMsg).append("）\n");
        b.append("Shizuku 包：").append(installed(SZ) ? verOf(SZ) : "未安装").append('\n');
        b.append("Shevery 包：").append(installed(SV) ? verOf(SV) : "未安装").append('\n');
        b.append("Dhizuku 包：").append(installed(DZ) ? verOf(DZ) : "未安装").append('\n');
        b.append("Shizuku 状态：").append(szText()).append('\n');
        b.append("Dhizuku 状态：").append(dzText()).append('\n');
        b.append("su 路径：").append(findSu()).append('\n');
        return b.toString();
    }

    public static String findSu() {
        String[] ps = {"/system/bin/su", "/system/xbin/su", "/sbin/su", "/su/bin/su", "/data/adb/magisk/su", "/debug_ramdisk/su"};
        for (String p : ps) {
            try {
                if (new File(p).exists()) {
                    return p;
                }
            } catch (Throwable ignored) {
            }
        }
        return "未找到";
    }

    public static void writeQuiet(OutputStream os, String s) {
        try {
            os.write(s.getBytes("UTF-8"));
            os.flush();
        } catch (Throwable ignored) {
        }
    }
}
