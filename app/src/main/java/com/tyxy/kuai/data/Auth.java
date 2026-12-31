package com.tyxy.kuai.data;

import java.util.HashMap;
import java.util.Map;

public final class Auth {

    public static final String PRIVACY = "__privacy__";
    public static final int MAX_FAIL = 5;
    public static final long LOCK_MS = 60L * 1000L;

    private static final Map<String, Long> OK = new HashMap<String, Long>();
    private static final Map<String, int[]> FAIL = new HashMap<String, int[]>();
    private static final Map<String, Long> LOCK = new HashMap<String, Long>();

    private Auth() {
    }

    public static int window() {
        int m = (int) Reg.num("auth:win");
        if (m <= 0) {
            return 15;
        }
        return m > 240 ? 240 : m;
    }

    public static void setWindow(int minutes) {
        if (minutes < 1) {
            minutes = 1;
        }
        if (minutes > 240) {
            minutes = 240;
        }
        Reg.put("auth:win", String.valueOf(minutes));
        OK.clear();
    }

    public static boolean ok(String id) {
        if (id == null || id.length() == 0) {
            return true;
        }
        Long at = OK.get(id);
        if (at == null) {
            return false;
        }
        if (System.currentTimeMillis() - at > window() * 60000L) {
            OK.remove(id);
            return false;
        }
        return true;
    }

    public static void mark(String id) {
        if (id != null && id.length() > 0) {
            OK.put(id, System.currentTimeMillis());
        }
    }

    public static void clear(String id) {
        if (id == null) {
            return;
        }
        OK.remove(id);
        FAIL.remove(id);
        LOCK.remove(id);
    }

    public static void clearAll() {
        OK.clear();
        FAIL.clear();
        LOCK.clear();
    }

    public static long lockedFor(String id) {
        Long until = LOCK.get(id);
        if (until == null) {
            return 0;
        }
        long left = until - System.currentTimeMillis();
        if (left <= 0) {
            LOCK.remove(id);
            return 0;
        }
        return left;
    }

    public static int fails(String id) {
        int[] v = FAIL.get(id);
        return v == null ? 0 : v[0];
    }

    public static void pass(String id) {
        if (id != null && id.length() > 0) {
            FAIL.remove(id);
            LOCK.remove(id);
        }
    }

    public static void fail(String id) {
        if (id == null || id.length() == 0) {
            return;
        }
        int[] v = FAIL.get(id);
        if (v == null) {
            v = new int[]{0};
            FAIL.put(id, v);
        }
        v[0]++;
        if (v[0] >= MAX_FAIL) {
            LOCK.put(id, System.currentTimeMillis() + LOCK_MS);
            v[0] = 0;
        }
    }

    public static String lockText(long ms) {
        long s = (ms + 999) / 1000;
        return "尝试次数过多，请 " + s + " 秒后再试";
    }
}
