package com.tyxy.kuai.data;

import android.content.Context;

import java.io.File;

public class Paths {

    public static final String KQP = "kqp";
    public static final String DATA = "data";
    public static final String SHARED = "shared";
    public static final String HOST = "host";
    public static final String PG = "pg";
    public static final String TMP = "tmp";

    private static File mk(File f) {
        if (!f.exists()) {
            f.mkdirs();
        }
        return f;
    }

    public static File kqp(Context c) {
        return mk(new File(c.getFilesDir(), KQP));
    }

    public static File kqpPath(Context c) {
        return new File(c.getFilesDir(), KQP);
    }

    public static File dataRoot(Context c) {
        return mk(new File(c.getFilesDir(), DATA));
    }

    public static File dataRootPath(Context c) {
        return new File(c.getFilesDir(), DATA);
    }

    public static File shared(Context c) {
        return mk(new File(c.getFilesDir(), SHARED));
    }

    public static File host(Context c) {
        return mk(new File(c.getFilesDir(), HOST));
    }

    public static File pgRoot(Context c) {
        return mk(new File(c.getCacheDir(), PG));
    }

    public static File crashDir(Context c) {
        return mk(new File(c.getFilesDir(), "crash"));
    }

    public static File crashDirPath(Context c) {
        return new File(c.getFilesDir(), "crash");
    }

    public static File crashFile(Context c) {
        return new File(c.getFilesDir(), "crash.txt");
    }

    public static File crashOld(Context c) {
        return new File(c.getFilesDir(), "crash.old.txt");
    }

    public static File dbFile(Context c) {
        return c.getDatabasePath("kq.db");
    }

    public static File bundle(Context c) {
        return mk(new File(c.getCacheDir(), "bundle"));
    }

    public static File camera(Context c) {
        return mk(new File(c.getCacheDir(), "camera"));
    }

    public static File tmp(Context c) {
        return mk(new File(c.getCacheDir(), TMP));
    }

    public static File dataOf(Context c, String pkg) {
        return mk(new File(dataRoot(c), pkg));
    }

    public static File dataPath(Context c, String pkg) {
        return new File(dataRootPath(c), pkg);
    }

    public static File cacheOf(Context c, String pkg) {
        return mk(new File(pgRoot(c), pkg));
    }

    public static File cachePath(Context c, String pkg) {
        return new File(pgRoot(c), pkg);
    }

    public static File programDir(Context c, String pkg) {
        return new File(kqpPath(c), pkg);
    }

    public static File versionDir(Context c, String pkg, int vcode) {
        return new File(programDir(c, pkg), "v" + vcode + "_" + System.currentTimeMillis());
    }
}
