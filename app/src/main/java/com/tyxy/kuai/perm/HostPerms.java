package com.tyxy.kuai.perm;

import android.app.Activity;
import android.app.ActivityManager;
import android.app.AlarmManager;
import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.os.PowerManager;
import android.provider.Settings;

import com.tyxy.kuai.priv.Priv;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class HostPerms {

    public interface Cb {
        void done(boolean ok, String msg);
    }

    private static final Map<Integer, Cb> PENDING = new HashMap<>();
    private static int seq = 9000;

    public static boolean granted(Context c, PermDef d) {
        if (d == null) {
            return false;
        }
        if (!PermApi.usable(c, d)) {
            return false;
        }
        if (d.priv != null) {
            if (d.priv.equals("root")) {
                return Priv.rootReady();
            }
            if (d.priv.equals("shizuku")) {
                return Priv.szGranted();
            }
            if (d.priv.equals("dhizuku")) {
                return Priv.dzGranted();
            }
            return Priv.rootReady() || Priv.szGranted() || Priv.dzGranted();
        }
        if (d.special != null) {
            return special(c, d.special);
        }
        if (d.android == null) {
            return true;
        }
        boolean seen = false;
        boolean any = false;
        for (String p : d.android) {
            try {
                c.getPackageManager().getPermissionInfo(p, 0);
            } catch (Throwable t) {
                continue;
            }
            seen = true;
            if (c.checkSelfPermission(p) == PackageManager.PERMISSION_GRANTED) {
                any = true;
            }
        }
        if (!seen) {
            return true;
        }
        return any;
    }

    public static boolean special(Context c, String key) {
        try {
            if (key.equals("storage_all")) {
                if (Build.VERSION.SDK_INT >= 30) {
                    return Environment.isExternalStorageManager();
                }
                return c.checkSelfPermission("android.permission.WRITE_EXTERNAL_STORAGE") == PackageManager.PERMISSION_GRANTED;
            }
            if (key.equals("overlay")) {
                return Settings.canDrawOverlays(c);
            }
            if (key.equals("write_settings")) {
                return Settings.System.canWrite(c);
            }
            if (key.equals("install")) {
                if (Build.VERSION.SDK_INT >= 26) {
                    return c.getPackageManager().canRequestPackageInstalls();
                }
                return true;
            }
            if (key.equals("battery")) {
                PowerManager pm = (PowerManager) c.getSystemService(Context.POWER_SERVICE);
                return pm != null && pm.isIgnoringBatteryOptimizations(c.getPackageName());
            }
            if (key.equals("alarm")) {
                if (Build.VERSION.SDK_INT >= 31) {
                    AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
                    return am != null && am.canScheduleExactAlarms();
                }
                return true;
            }
            if (key.equals("usage")) {
                return usage(c);
            }
            if (key.equals("accessibility")) {
                return access(c);
            }
            if (key.equals("device_admin")) {
                DevicePolicyManager d = (DevicePolicyManager) c.getSystemService(Context.DEVICE_POLICY_SERVICE);
                return d != null && d.isAdminActive(new ComponentName(c, com.tyxy.kuai.service.KqAdmin.class));
            }
        } catch (Throwable t) {
            return false;
        }
        return false;
    }

    private static boolean usage(Context c) {
        try {
            if (Build.VERSION.SDK_INT >= 21) {
                android.app.AppOpsManager a = (android.app.AppOpsManager) c.getSystemService(Context.APP_OPS_SERVICE);
                int mode = a.checkOpNoThrow(android.app.AppOpsManager.OPSTR_GET_USAGE_STATS, android.os.Process.myUid(), c.getPackageName());
                return mode == android.app.AppOpsManager.MODE_ALLOWED;
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    private static boolean access(Context c) {
        try {
            if (com.tyxy.kuai.service.KqA11y.ready()) {
                return true;
            }
            android.view.accessibility.AccessibilityManager am =
                    (android.view.accessibility.AccessibilityManager) c.getSystemService(Context.ACCESSIBILITY_SERVICE);
            if (am != null) {
                java.util.List<android.accessibilityservice.AccessibilityServiceInfo> l =
                        am.getEnabledAccessibilityServiceList(android.accessibilityservice.AccessibilityServiceInfo.FEEDBACK_ALL_MASK);
                if (l != null) {
                    String me = c.getPackageName();
                    for (android.accessibilityservice.AccessibilityServiceInfo i : l) {
                        if (i.getId() != null && i.getId().startsWith(me + "/")) {
                            return true;
                        }
                    }
                }
            }
            String flat = Settings.Secure.getString(c.getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
            if (flat != null && flat.contains(c.getPackageName() + "/")) {
                return true;
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    public static void request(Activity a, PermDef d, Cb cb) {
        if (d == null) {
            cb.done(false, "未知权限");
            return;
        }
        if (d.priv != null) {
            if (d.priv.equals("root")) {
                Priv.requestRoot(adapt(cb));
                return;
            }
            if (d.priv.equals("shizuku")) {
                Priv.requestShizuku(a, adapt(cb));
                return;
            }
            if (d.priv.equals("dhizuku")) {
                Priv.requestDhizuku(a, adapt(cb));
                return;
            }
            if (Priv.rootReady()) {
                cb.done(true, "Root 已可用");
            } else {
                Priv.requestRoot(adapt(cb));
            }
            return;
        }
        if (d.special != null) {
            jump(a, d.special, cb);
            return;
        }
        if (d.android == null) {
            cb.done(true, "无需系统授权");
            return;
        }
        List<String> need = new ArrayList<>();
        for (String p : d.android) {
            if (a.checkSelfPermission(p) != PackageManager.PERMISSION_GRANTED) {
                need.add(p);
            }
        }
        if (need.isEmpty()) {
            cb.done(true, "已授权");
            return;
        }
        int code = seq++;
        PENDING.put(code, cb);
        try {
            a.requestPermissions(need.toArray(new String[0]), code);
        } catch (Throwable t) {
            PENDING.remove(code);
            cb.done(false, "无法弹出授权：" + t.getMessage());
        }
    }

    private static Priv.Cb adapt(final Cb cb) {
        return new Priv.Cb() {
            @Override
            public void done(boolean ok, String msg) {
                cb.done(ok, msg);
            }
        };
    }

    public static boolean onResult(int code, String[] perms, int[] res) {
        Cb cb = PENDING.remove(code);
        if (cb == null) {
            return false;
        }
        boolean ok = res.length > 0;
        for (int r : res) {
            if (r != PackageManager.PERMISSION_GRANTED) {
                ok = false;
            }
        }
        cb.done(ok, ok ? "授权成功" : "授权被拒绝");
        return true;
    }

    private static void jump(Activity a, String key, Cb cb) {
        Intent i = null;
        try {
            if (key.equals("storage_all")) {
                i = new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:" + a.getPackageName()));
            } else if (key.equals("overlay")) {
                i = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + a.getPackageName()));
            } else if (key.equals("write_settings")) {
                i = new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:" + a.getPackageName()));
            } else if (key.equals("install")) {
                i = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + a.getPackageName()));
            } else if (key.equals("battery")) {
                i = new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:" + a.getPackageName()));
            } else if (key.equals("alarm")) {
                if (Build.VERSION.SDK_INT >= 31) {
                    i = new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:" + a.getPackageName()));
                }
            } else if (key.equals("usage")) {
                i = new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS);
            } else if (key.equals("accessibility")) {
                i = new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS);
                try {
                    i.putExtra(":settings:fragment_args_key", a.getPackageName() + "/" + com.tyxy.kuai.service.KqA11y.class.getName());
                } catch (Throwable ignored) {
                }
            } else if (key.equals("device_admin")) {
                i = new Intent(android.app.admin.DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN);
                i.putExtra(android.app.admin.DevicePolicyManager.EXTRA_DEVICE_ADMIN, new ComponentName(a, com.tyxy.kuai.service.KqAdmin.class));
                i.putExtra(android.app.admin.DevicePolicyManager.EXTRA_ADD_EXPLANATION, "启用后框架可获得锁屏、清空数据等设备管理能力，只有在你明确开启某些高危权限后才会被使用。");
            }
        } catch (Throwable ignored) {
        }
        if (i == null) {
            cb.done(false, "该系统版本不支持此开关");
            return;
        }
        if (key.equals("storage_all")) {
            jumpAllFiles(a, cb);
            return;
        }
        try {
            a.startActivity(i);
            cb.done(false, "请在系统页面中开启后返回");
        } catch (Throwable t) {
            cb.done(false, "打不开系统页面：" + t.getMessage());
        }
    }

    private static void jumpAllFiles(Activity a, Cb cb) {
        if (Build.VERSION.SDK_INT < 30) {
            cb.done(true, "Android 10 及以下没有这个开关，用运行时存储权限即可");
            return;
        }
        Intent app = new Intent("android.settings.MANAGE_APP_ALL_FILES_ACCESS_PERMISSION", Uri.parse("package:" + a.getPackageName()));
        Intent all = new Intent("android.settings.MANAGE_ALL_FILES_ACCESS_PERMISSION");
        Intent det = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + a.getPackageName()));
        Intent[] list = new Intent[]{app, all, det, new Intent(Settings.ACTION_SETTINGS)};
        String[] why = new String[]{"", "本机没有按应用粒度的页面，已打开总开关页", "本机没有全文件访问页面，已打开应用详情，请手动进「权限」开启", "已打开系统设置，请手动找到存储/全文件访问"};
        for (int k = 0; k < list.length; k++) {
            try {
                list[k].addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                a.startActivity(list[k]);
                cb.done(false, why[k].length() == 0 ? "请在系统页面中开启后返回" : why[k]);
                return;
            } catch (Throwable ignored) {
            }
        }
        cb.done(false, "这台设备没有可打开的全文件访问页面，改用「权限授予」里的自动降级授权，走 Root / Shizuku / Dhizuku 直接授予");
    }

    public static String hint(PermDef d) {
        if (d.special != null) {
            return "需要在系统设置页单独开启";
        }
        if (d.priv != null) {
            return "需要 Root 或 Shizuku 通道";
        }
        return "";
    }

    public static boolean activityAlive(Activity a) {
        if (Build.VERSION.SDK_INT >= 22) {
            ActivityManager am = (ActivityManager) a.getSystemService(Context.ACTIVITY_SERVICE);
            return am != null && !am.isLowRamDevice();
        }
        return true;
    }
}
