package com.tyxy.kuai.core;

import android.content.Context;
import android.content.SharedPreferences;

public class Prefs {

    private static final String NAME = "kq-prefs";
    private static SharedPreferences sp;

    public static void init(Context c) {
        if (sp == null) {
            sp = c.getApplicationContext().getSharedPreferences(NAME, Context.MODE_PRIVATE);
        }
    }

    private static SharedPreferences p() {
        return sp;
    }

    private static boolean b(String k, boolean d) {
        try {
            return p() == null ? d : p().getBoolean(k, d);
        } catch (Throwable t) {
            return d;
        }
    }

    private static int i(String k, int d) {
        try {
            return p() == null ? d : p().getInt(k, d);
        } catch (Throwable t) {
            return d;
        }
    }

    private static void put(String k, Object v) {
        try {
            if (p() == null) {
                return;
            }
            SharedPreferences.Editor e = p().edit();
            if (v instanceof Boolean) {
                e.putBoolean(k, (Boolean) v);
            } else if (v instanceof Integer) {
                e.putInt(k, (Integer) v);
            } else if (v instanceof Long) {
                e.putLong(k, (Long) v);
            } else {
                e.putString(k, String.valueOf(v));
            }
            e.apply();
        } catch (Throwable ignored) {
        }
    }

    public static boolean anim() {
        return b("anim", true);
    }

    public static void anim(boolean v) {
        put("anim", v);
    }

    public static boolean aurora() {
        return b("aurora", true);
    }

    public static void aurora(boolean v) {
        put("aurora", v);
    }

    public static boolean bigRead() {
        return b("bigread", false);
    }

    public static void bigRead(boolean v) {
        put("bigread", v);
    }

    public static long readCap() {
        return bigRead() ? 192L * 1024 * 1024 : 16L * 1024 * 1024;
    }

    public static int glass() {
        return i("glass", 1);
    }

    public static void glass(int v) {
        put("glass", Math.max(0, Math.min(2, v)));
    }

    public static boolean debug() {
        return b("debug", false);
    }

    public static void debug(boolean v) {
        put("debug", v);
    }

    public static String debugPkg() {
        try {
            return p() == null ? "" : p().getString("debug_pkg", "");
        } catch (Throwable t) {
            return "";
        }
    }

    public static void debugPkg(String v) {
        put("debug_pkg", v == null ? "" : v);
    }

    public static int logLevel() {
        return i("log_level", 0);
    }

    public static void logLevel(int v) {
        put("log_level", Math.max(0, Math.min(3, v)));
    }

    public static boolean bootOkFlag() {
        try {
            return p() == null || p().getBoolean("boot_ok", true);
        } catch (Throwable t) {
            return true;
        }
    }

    public static void bootStart() {
        put("boot_at", System.currentTimeMillis());
        put("boot_ok", false);
    }

    public static void bootOk() {
        put("boot_ok", true);
        put("bad_boot", 0);
    }

    public static int badBoot() {
        return i("bad_boot", 0);
    }

    public static void badBootInc() {
        int n = badBoot() + 1;
        put("bad_boot", n);
        if (n >= 2) {
            anim(false);
            aurora(false);
        }
    }

    public static boolean safeMode() {
        return badBoot() > 0;
    }

    public static void safeOff() {
        badBootClear();
        anim(true);
        aurora(true);
    }

    public static long badBootClear() {
        put("bad_boot", 0);
        return 0;
    }
}
