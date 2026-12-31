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
            jump(a, d, cb);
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
            cb.done(false, "无法弹出授权：" + why(t));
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

    public static boolean anyChannel() {
        try {
            return Priv.rootReady() || Priv.szGranted() || Priv.dzGranted();
        } catch (Throwable t) {
            return false;
        }
    }

    public static String channelName() {
        try {
            if (Priv.rootReady()) {
                return "Root";
            }
            if (Priv.szGranted()) {
                return "Shizuku";
            }
            if (Priv.dzGranted()) {
                return "Dhizuku";
            }
        } catch (Throwable ignored) {
        }
        return "";
    }

    private static Intent[] pages(Activity a, String key) {
        String p = a.getPackageName();
        Uri self = Uri.parse("package:" + p);
        Intent det = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, self);
        if (key.equals("storage_all")) {
            return new Intent[]{
                    Launcher.pkg("android.settings.MANAGE_APP_ALL_FILES_ACCESS_PERMISSION", p),
                    new Intent("android.settings.MANAGE_ALL_FILES_ACCESS_PERMISSION"),
                    det,
                    new Intent(Settings.ACTION_SETTINGS)};
        }
        if (key.equals("overlay")) {
            return new Intent[]{Launcher.pkg(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, p), det};
        }
        if (key.equals("write_settings")) {
            return new Intent[]{Launcher.pkg(Settings.ACTION_MANAGE_WRITE_SETTINGS, p), det};
        }
        if (key.equals("install")) {
            return new Intent[]{Launcher.pkg(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, p), det};
        }
        if (key.equals("battery")) {
            return new Intent[]{Launcher.pkg(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, p),
                    new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS), det};
        }
        if (key.equals("alarm")) {
            return new Intent[]{Launcher.pkg(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, p), det};
        }
        if (key.equals("usage")) {
            return new Intent[]{new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS), det};
        }
        if (key.equals("accessibility")) {
            Intent i = new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS);
            try {
                i.putExtra(":settings:fragment_args_key", p + "/" + com.tyxy.kuai.service.KqA11y.class.getName());
            } catch (Throwable ignored) {
            }
            return new Intent[]{i, new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS), det};
        }
        if (key.equals("device_admin")) {
            Intent i = new Intent(android.app.admin.DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN);
            i.putExtra(android.app.admin.DevicePolicyManager.EXTRA_DEVICE_ADMIN, new ComponentName(a, com.tyxy.kuai.service.KqAdmin.class));
            i.putExtra(android.app.admin.DevicePolicyManager.EXTRA_ADD_EXPLANATION, "启用后框架可获得锁屏、清空数据等设备管理能力，仅在明确开启对应高危权限后才会被调用。");
            return new Intent[]{i, new Intent(Settings.ACTION_SECURITY_SETTINGS), det};
        }
        return null;
    }

    public static String open(Activity a, String key) {
        if (key == null || key.length() == 0) {
            return "没有对应的设置页面";
        }
        if (key.equals("storage_all") && Build.VERSION.SDK_INT < 30) {
            try {
                a.requestPermissions(new String[]{"android.permission.READ_EXTERNAL_STORAGE",
                        "android.permission.WRITE_EXTERNAL_STORAGE"}, 7421);
                return null;
            } catch (Throwable t) {
                return "无法弹出授权：" + t.getClass().getSimpleName();
            }
        }
        Intent[] list = pages(a, key);
        if (list == null) {
            return "这个开关在当前安卓版本上没有独立的设置页面";
        }
        return Launcher.open(a, list);
    }

    private static void jump(final Activity a, final PermDef d, final Cb cb) {
        final String key = d.special;
        if (key.equals("storage_all") && Build.VERSION.SDK_INT < 30) {
            int code = seq++;
            PENDING.put(code, cb);
            try {
                a.requestPermissions(new String[]{"android.permission.READ_EXTERNAL_STORAGE",
                        "android.permission.WRITE_EXTERNAL_STORAGE"}, code);
            } catch (Throwable t) {
                PENDING.remove(code);
                cb.done(false, "无法弹出授权：" + why(t));
            }
            return;
        }
        Intent[] list = pages(a, key);
        String err = list == null ? "这个开关在当前安卓版本上没有独立的设置页面" : Launcher.open(a, list);
        if (err == null) {
            cb.done(false, "请在打开的系统页面里开启，回来后点「刷新状态」");
            return;
        }
        assist(a, d, err, cb);
    }

    public static String why(Throwable t) {
        if (t == null) {
            return "系统拒绝了这次请求";
        }
        String n = t.getClass().getSimpleName();
        String m = String.valueOf(t.getMessage());
        boolean en = false;
        for (int i = 0; i < m.length(); i++) {
            char c = m.charAt(i);
            if (c >= 'a' && c <= 'z') {
                en = true;
                break;
            }
        }
        if (n.contains("ActivityNotFound")) {
            return "当前安卓系统没有对应的系统页面";
        }
        if (n.contains("Security")) {
            return "系统拒绝了这次请求（权限不足）";
        }
        if (n.contains("DeadObject") || n.contains("RemoteException")) {
            return "系统服务连接已断开，请重试";
        }
        if (en) {
            return "系统返回了错误（" + n + "）";
        }
        return m;
    }

    public static String manualHint(String key) {
        if ("storage_all".equals(key)) {
            return "手动位置：设置 → 应用 → 本应用 → 权限 →「所有文件访问」，或 设置 → 特殊应用权限（部分系统写作「特殊权限」）→「所有文件访问」。安卓 10 及以下是「存储」读写授权，直接点「去申请」就会弹系统授权框。";
        }
        if ("overlay".equals(key)) {
            return "手动位置：设置 → 应用 → 本应用 →「显示在其他应用上层」，或 设置 → 特殊应用权限 →「悬浮窗」。";
        }
        if ("install".equals(key)) {
            return "手动位置：设置 → 应用 → 本应用 →「安装未知应用」，打开开关。";
        }
        if ("usage".equals(key)) {
            return "手动位置：设置 → 应用 → 特殊应用权限 →「使用情况访问权限」，找到本应用并打开。";
        }
        return "手动位置：设置 → 应用 → 特殊应用权限 →「" + PermApi.label(key) + "」。";
    }

    private static void assist(final Activity a, final PermDef d, final String why, final Cb cb) {
        final String hint = manualHint(d.special);
        if (!anyChannel()) {
            cb.done(false, why + "\n\n这台设备上没有可用的 Root / Shizuku / Dhizuku 通道。" + hint);
            return;
        }
        try {
            new android.app.AlertDialog.Builder(a)
                    .setTitle("系统页面打不开")
                    .setMessage(why + "\n\n同一权限在不同安卓版本与厂商系统中的名称和位置并不相同，当前系统上可能被改名或隐藏。\n\n" + hint + "\n\n也可以用当前的 " + channelName() + " 通道直接授予，效果和手动打开一致；授予后会重新检查真实状态，未成功将如实提示。")
                    .setNegativeButton("我自己去设置", new android.content.DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(android.content.DialogInterface x, int w) {
                            cb.done(false, hint);
                        }
                    })
                    .setPositiveButton("直接授予", new android.content.DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(android.content.DialogInterface x, int w) {
                            cb.done(false, "正在通过 " + channelName() + " 授予 " + d.name);
                            AutoGrant.applyOne(d, new AutoGrant.One() {
                                @Override
                                public void done(boolean ok, String msg) {
                                    cb.done(ok, msg);
                                }
                            });
                        }
                    })
                    .show();
        } catch (Throwable t) {
            cb.done(false, why);
        }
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
