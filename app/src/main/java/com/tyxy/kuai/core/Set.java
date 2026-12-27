package com.tyxy.kuai.core;

import com.tyxy.kuai.data.Logs;

public class Set {

    public static boolean debug() {
        return Prefs.debug();
    }

    public static void debug(boolean v) {
        Prefs.debug(v);
    }

    public static boolean debugPanel(String pkg) {
        if (!debug()) {
            return false;
        }
        String only = Prefs.debugPkg();
        return only.length() == 0 || only.equals(pkg);
    }

    public static void debugPanel(String pkg, boolean v) {
        if (v) {
            Prefs.debugPkg(only(pkg));
        } else if (only(pkg).equals(Prefs.debugPkg())) {
            Prefs.debugPkg("");
        }
    }

    private static String only(String pkg) {
        return pkg == null ? "" : pkg;
    }

    public static int logLevel() {
        return Prefs.logLevel();
    }

    public static void logLevel(int lv) {
        Prefs.logLevel(lv);
    }

    public static String logLevelName() {
        return Logs.labelOf(logLevel());
    }

    public static String logLevelHint() {
        int lv = logLevel();
        if (lv <= Logs.DEBUG) {
            return "全收 · 调试/信息/警告/错误都进库，排查期用";
        }
        if (lv == Logs.INFO) {
            return "常规 · 调试级丢弃，库里只留信息及以上";
        }
        if (lv == Logs.WARN) {
            return "只留问题 · 信息级也丢，只记警告与错误";
        }
        return "只留错误 · 出错才写，最省库、最安静";
    }
}
