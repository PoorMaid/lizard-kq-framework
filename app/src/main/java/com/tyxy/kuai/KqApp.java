package com.tyxy.kuai;

import android.app.Application;

import com.tyxy.kuai.core.Img;
import com.tyxy.kuai.core.Prefs;
import com.tyxy.kuai.core.Task;
import com.tyxy.kuai.data.Db;
import com.tyxy.kuai.data.Installer;
import com.tyxy.kuai.perm.Gate;
import com.tyxy.kuai.priv.Priv;

import java.io.File;
import java.io.FileOutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class KqApp extends Application {

    public static final String VERSION = "2.18.0";
    public static KqApp app;
    public Db db;
    public Gate gate;
    public Installer installer;
    public com.tyxy.kuai.data.Store store;

    @Override
    public void onCreate() {
        com.tyxy.kuai.service.KqBeat.schedule(this);
        super.onCreate();
        app = this;
        Prefs.init(this);
        if (!Prefs.bootOkFlag()) {
            Prefs.badBootInc();
        }
        Prefs.bootStart();
        Task.ui(new Runnable() {
            @Override
            public void run() {
                Prefs.bootOk();
            }
        }, 8000);
        db = new Db(this);
        gate = new Gate(this, db);
        installer = new Installer(this, db);
        store = new com.tyxy.kuai.data.Store(this, installer, db);
        store.gate(gate);
        Priv.init(this);
        final Thread.UncaughtExceptionHandler def = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler(new Thread.UncaughtExceptionHandler() {
            @Override
            public void uncaughtException(Thread t, Throwable e) {
                crash(e, "线程 " + (t == null ? "?" : t.getName()));
                if (def != null) {
                    def.uncaughtException(t, e);
                }
            }
        });
        Task.io(new Runnable() {
            @Override
            public void run() {
                try {
                    Thread.sleep(1500);
                } catch (InterruptedException ignored) {
                }
                Priv.rootReady();
            }
        });
        Task.serial(new Runnable() {
            @Override
            public void run() {
                sweep();
            }
        });
        Task.ui(new Runnable() {
            @Override
            public void run() {
                com.tyxy.kuai.perm.Snap.warm();
            }
        }, 700);
        Task.io(new Runnable() {
            @Override
            public void run() {
                try {
                    Thread.sleep(30000);
                } catch (InterruptedException ignored) {
                }
                com.tyxy.kuai.data.Cloud.autoRun(KqApp.this, db, store);
            }
        });
        Task.io(new Runnable() {
            @Override
            public void run() {
                try {
                    Thread.sleep(8000);
                } catch (InterruptedException ignored) {
                }
                com.tyxy.kuai.data.Prune.run(KqApp.this, "启动检查");
                com.tyxy.kuai.KqApp.app.gate.fixBasic();
            }
        });
        Task.io(new Runnable() {
            @Override
            public void run() {
                try {
                    Thread.sleep(1200);
                } catch (InterruptedException ignored) {
                }
                final int n = com.tyxy.kuai.runtime.AutoStart.sweep(KqApp.this, "打开框架时自启");
                if (n > 0) {
                    com.tyxy.kuai.data.Logs.write(com.tyxy.kuai.data.Logs.INFO, com.tyxy.kuai.data.Logs.S_SYS, "", "打开框架时自启了 " + n + " 个无界面程序");
                }
            }
        });
    }

    private void sweep() {
        try {
            File bundle = com.tyxy.kuai.data.Paths.bundle(this);
            File[] fs = bundle.listFiles();
            if (fs != null) {
                long edge = System.currentTimeMillis() - 6L * 3600 * 1000;
                for (File f : fs) {
                    if (f.isFile() && f.lastModified() < edge) {
                        f.delete();
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        try {
            File crash = com.tyxy.kuai.data.Paths.crashFile(this);
            if (crash.isFile() && crash.length() > 512 * 1024) {
                File old = com.tyxy.kuai.data.Paths.crashOld(this);
                if (old.exists()) {
                    old.delete();
                }
                crash.renameTo(old);
            }
        } catch (Throwable ignored) {
        }
        try {
            if (store != null) {
                store.clearTmp(24L * 3600 * 1000);
            }
        } catch (Throwable ignored) {
        }
    }

    @Override
    public void onTrimMemory(int level) {
        super.onTrimMemory(level);
        if (level >= TRIM_MEMORY_RUNNING_LOW) {
            Img.trim();
        }
    }

    @Override
    public void onLowMemory() {
        super.onLowMemory();
        Img.trim();
    }

    private static boolean crashing;

    public static void crash(Throwable e, String where) {
        if (e == null || crashing) {
            return;
        }
        crashing = true;
        try {
            com.tyxy.kuai.data.Logs.crash(e, where);
            try {
                com.tyxy.kuai.data.Logs.archive(e, where, Thread.currentThread().getName());
            } catch (Throwable ignored) {
            }
            try {
                if (app != null) {
                    app.gate.audit("framework", "crash", where == null ? "" : where, MainActivity.trace(e));
                }
            } catch (Throwable ignored) {
            }
            try {
                if (app == null) {
                    return;
                }
                File f = com.tyxy.kuai.data.Paths.crashFile(app);
                FileOutputStream os = new FileOutputStream(f, false);
                String s = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.CHINA).format(new Date())
                        + "  " + (where == null ? "" : where) + "\n" + MainActivity.trace(e);
                os.write(s.getBytes("UTF-8"));
                os.close();
            } catch (Throwable ignored) {
            }
        } finally {
            crashing = false;
        }
    }

    public static String lastCrash() {
        try {
            File f = com.tyxy.kuai.data.Paths.crashFile(app);
            if (!f.exists()) {
                return "";
            }
            java.io.FileInputStream in = new java.io.FileInputStream(f);
            byte[] b = new byte[(int) f.length()];
            int off = 0;
            while (off < b.length) {
                int n = in.read(b, off, b.length - off);
                if (n <= 0) {
                    break;
                }
                off += n;
            }
            in.close();
            return new String(b, "UTF-8");
        } catch (Throwable t) {
            return "";
        }
    }

    public static void clearCrash() {
        try {
            File f = com.tyxy.kuai.data.Paths.crashFile(app);
            if (f.exists()) {
                f.delete();
            }
        } catch (Throwable ignored) {
        }
    }
}
