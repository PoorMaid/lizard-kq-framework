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

    public static final String VERSION = "1.11.0";
    public static KqApp app;
    public Db db;
    public Gate gate;
    public Installer installer;

    @Override
    public void onCreate() {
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
        Priv.init(this);
        final Thread.UncaughtExceptionHandler def = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler(new Thread.UncaughtExceptionHandler() {
            @Override
            public void uncaughtException(Thread t, Throwable e) {
                crash(e, "线程 " + t.getName());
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
    }

    private void sweep() {
        try {
            File bundle = new File(getCacheDir(), "bundle");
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
            File crash = new File(getFilesDir(), "crash.txt");
            if (crash.isFile() && crash.length() > 512 * 1024) {
                File old = new File(getFilesDir(), "crash.old.txt");
                if (old.exists()) {
                    old.delete();
                }
                crash.renameTo(old);
            }
        } catch (Throwable ignored) {
        }
        try {
            File cache = getCacheDir();
            File[] fs = cache.listFiles();
            if (fs != null) {
                long edge = System.currentTimeMillis() - 24L * 3600 * 1000;
                for (File f : fs) {
                    if (f.isFile() && f.getName().startsWith("import_") && f.lastModified() < edge) {
                        f.delete();
                    }
                }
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

    public static void crash(Throwable e, String where) {
        if (e == null) {
            return;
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
            File f = new File(app.getFilesDir(), "crash.txt");
            FileOutputStream os = new FileOutputStream(f, false);
            String s = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.CHINA).format(new Date())
                    + "  " + (where == null ? "" : where) + "\n" + MainActivity.trace(e);
            os.write(s.getBytes("UTF-8"));
            os.close();
        } catch (Throwable ignored) {
        }
    }

    public static String lastCrash() {
        try {
            File f = new File(app.getFilesDir(), "crash.txt");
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
            File f = new File(app.getFilesDir(), "crash.txt");
            if (f.exists()) {
                f.delete();
            }
        } catch (Throwable ignored) {
        }
    }
}
