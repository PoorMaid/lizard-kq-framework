package com.tyxy.kuai.runtime;

import java.util.HashMap;
import java.util.Map;

public class KqArg {

    private static final Map<String, String> MAP = new HashMap<>();

    public static void set(String v) {
        set("", v);
    }

    public static String get() {
        return get("");
    }

    public static String take() {
        return take("");
    }

    public static synchronized void set(String pkg, String v) {
        MAP.put(pkg == null ? "" : pkg, v == null ? "" : v);
    }

    public static synchronized String get(String pkg) {
        String v = MAP.get(pkg == null ? "" : pkg);
        return v == null ? "" : v;
    }

    public static synchronized String take(String pkg) {
        String v = get(pkg);
        MAP.remove(pkg == null ? "" : pkg);
        return v;
    }

    public static synchronized void clear(String pkg) {
        MAP.remove(pkg == null ? "" : pkg);
    }
}
