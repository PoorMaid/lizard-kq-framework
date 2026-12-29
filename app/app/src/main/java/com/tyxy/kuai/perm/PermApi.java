package com.tyxy.kuai.perm;

import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;

import java.util.HashMap;
import java.util.Map;

public class PermApi {

    private static final Map<String, Integer> MIN = new HashMap<>();
    private static final Map<String, String> OP = new HashMap<>();
    private static final Map<String, String> NAME = new HashMap<>();

    static {
        MIN.put("storage_all", 30);
        MIN.put("install", 26);
        MIN.put("overlay", 23);
        MIN.put("write_settings", 23);
        MIN.put("usage", 21);

        OP.put("storage_all", "MANAGE_EXTERNAL_STORAGE");
        OP.put("install", "REQUEST_INSTALL_PACKAGES");
        OP.put("overlay", "SYSTEM_ALERT_WINDOW");
        OP.put("write_settings", "WRITE_SETTINGS");
        OP.put("usage", "GET_USAGE_STATS");
        OP.put("notify", "POST_NOTIFICATION");
        OP.put("a11y", "BIND_ACCESSIBILITY_SERVICE");

        NAME.put("storage_all", "所有文件访问");
        NAME.put("install", "安装未知应用");
        NAME.put("overlay", "悬浮窗");
        NAME.put("write_settings", "修改系统设置");
        NAME.put("usage", "使用情况访问");
        NAME.put("battery", "忽略电池优化");
        NAME.put("alarm", "精确闹钟");
        NAME.put("accessibility", "无障碍服务");
        NAME.put("device_admin", "设备管理");
    }

    public static int minApi(String special) {
        Integer v = MIN.get(special);
        return v == null ? 0 : v;
    }

    public static String op(String special) {
        return OP.get(special);
    }

    public static String label(String special) {
        String v = NAME.get(special);
        return v == null ? special : v;
    }

    public static boolean exists(Context c, String perm) {
        if (perm == null || perm.length() == 0) {
            return false;
        }
        try {
            c.getPackageManager().getPermissionInfo(perm, 0);
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    public static boolean usable(Context c, PermDef d) {
        if (d == null) {
            return false;
        }
        if (d.priv != null) {
            return true;
        }
        if (d.special != null) {
            int min = minApi(d.special);
            return min == 0 || Build.VERSION.SDK_INT >= min;
        }
        return true;
    }

    public static boolean noneOnDevice(Context c, PermDef d) {
        if (d == null || d.android == null) {
            return true;
        }
        for (String p : d.android) {
            if (exists(c, p)) {
                return false;
            }
        }
        return true;
    }

    public static String why(PermDef d) {
        if (d == null) {
            return "";
        }
        if (d.special != null && minApi(d.special) > 0) {
            return "需要 Android " + minApi(d.special) + " 及以上";
        }
        return "本机 Android " + Build.VERSION.SDK_INT + " 没有这项权限";
    }

    public static String[] grantPerms(PermDef d) {
        if (d == null || d.android == null) {
            return new String[0];
        }
        java.util.ArrayList<String> out = new java.util.ArrayList<>();
        for (String p : d.android) {
            if (p != null && p.startsWith("android.permission.")) {
                out.add(p);
            }
        }
        return out.toArray(new String[0]);
    }

    public static int sdk() {
        return Build.VERSION.SDK_INT;
    }

    public static String device() {
        return Build.MANUFACTURER + " " + Build.MODEL + " · Android " + Build.VERSION.RELEASE + " (API " + Build.VERSION.SDK_INT + ")";
    }

    public static boolean changeable(Context c, String perm) {
        try {
            android.content.pm.PermissionInfo i = c.getPackageManager().getPermissionInfo(perm, 0);
            int base = i.protectionLevel & android.content.pm.PermissionInfo.PROTECTION_MASK_BASE;
            if (base == android.content.pm.PermissionInfo.PROTECTION_DANGEROUS) {
                return true;
            }
            return (i.protectionLevel & android.content.pm.PermissionInfo.PROTECTION_FLAG_DEVELOPMENT) != 0
                    || base == android.content.pm.PermissionInfo.PROTECTION_SIGNATURE
                    || base == android.content.pm.PermissionInfo.PROTECTION_SIGNATURE_OR_SYSTEM;
        } catch (Throwable t) {
            return false;
        }
    }

    public static boolean pm(Context c, String perm) {
        try {
            return c.checkSelfPermission(perm) == PackageManager.PERMISSION_GRANTED;
        } catch (Throwable t) {
            return false;
        }
    }
}
