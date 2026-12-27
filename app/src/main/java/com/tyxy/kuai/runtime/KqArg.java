package com.tyxy.kuai.runtime;

public class KqArg {

    private static String value = "";

    public static void set(String v) {
        value = v == null ? "" : v;
    }

    public static String get() {
        return value;
    }

    public static String take() {
        String v = value;
        value = "";
        return v;
    }
}
