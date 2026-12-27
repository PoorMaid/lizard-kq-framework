package com.tyxy.kuai.perm;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;

public class Launcher {

    public static Intent pkg(String action, String pkg) {
        Intent i = new Intent(action);
        if (pkg != null) {
            i.setData(android.net.Uri.parse("package:" + pkg));
        }
        return i;
    }

    public static boolean resolvable(Context c, Intent i) {
        if (c == null || i == null) {
            return false;
        }
        try {
            return !c.getPackageManager().queryIntentActivities(i, 0).isEmpty();
        } catch (Throwable t) {
            return false;
        }
    }

    public static String open(Activity a, Intent[] list) {
        if (a == null || list == null || list.length == 0) {
            return "没有可打开的页面";
        }
        Throwable last = null;
        for (Intent i : list) {
            if (!resolvable(a, i)) {
                continue;
            }
            try {
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                a.startActivity(i);
                return null;
            } catch (Throwable t) {
                last = t;
            }
        }
        for (Intent i : list) {
            if (i == null) {
                continue;
            }
            try {
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                a.startActivity(i);
                return null;
            } catch (Throwable t) {
                last = t;
            }
        }
        if (last == null) {
            return "这台设备的安卓系统没有这个设置页面";
        }
        String n = last.getClass().getSimpleName();
        return "这台设备的安卓系统没有这个设置页面（" + n + "）";
    }
}
