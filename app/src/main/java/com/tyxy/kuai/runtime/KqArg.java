package com.tyxy.kuai.runtime;

import org.json.JSONObject;

import java.util.HashMap;
import java.util.Map;

public class KqArg {

    private static final Map<String, String> ARG = new HashMap<String, String>();
    private static final Map<String, String> DATA = new HashMap<String, String>();
    private static final Map<String, String> FROM = new HashMap<String, String>();
    private static final Map<String, Long> AT = new HashMap<String, Long>();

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
        set(pkg, v, "", "");
    }

    public static synchronized void set(String pkg, String arg, String data, String from) {
        String k = key(pkg);
        ARG.put(k, arg == null ? "" : arg);
        DATA.put(k, data == null ? "" : data);
        FROM.put(k, from == null ? "" : from);
        AT.put(k, System.currentTimeMillis());
    }

    public static synchronized String get(String pkg) {
        String v = ARG.get(key(pkg));
        return v == null ? "" : v;
    }

    public static synchronized String data(String pkg) {
        String v = DATA.get(key(pkg));
        return v == null ? "" : v;
    }

    public static synchronized String from(String pkg) {
        String v = FROM.get(key(pkg));
        return v == null ? "" : v;
    }

    public static synchronized long at(String pkg) {
        Long v = AT.get(key(pkg));
        return v == null ? 0 : v.longValue();
    }

    public static synchronized String take(String pkg) {
        String k = key(pkg);
        String v = ARG.get(k);
        ARG.remove(k);
        DATA.remove(k);
        FROM.remove(k);
        AT.remove(k);
        return v == null ? "" : v;
    }

    public static synchronized void clear(String pkg) {
        String k = key(pkg);
        ARG.remove(k);
        DATA.remove(k);
        FROM.remove(k);
        AT.remove(k);
    }

    public static synchronized JSONObject info(String pkg) {
        JSONObject o = new JSONObject();
        try {
            o.put("arg", get(pkg));
            o.put("data", data(pkg));
            o.put("from", from(pkg));
            o.put("at", at(pkg));
        } catch (Throwable ignored) {
        }
        return o;
    }

    public static synchronized String infoText(String pkg) {
        return info(pkg).toString();
    }

    private static String key(String pkg) {
        return pkg == null ? "" : pkg;
    }
}
