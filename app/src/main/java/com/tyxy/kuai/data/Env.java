package com.tyxy.kuai.data;

import android.Manifest;
import android.app.ActivityManager;
import android.app.AlarmManager;
import android.app.admin.DevicePolicyManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.os.PowerManager;
import android.os.StatFs;
import android.provider.Settings;
import android.webkit.WebView;

import com.tyxy.kuai.KqApp;
import com.tyxy.kuai.priv.Priv;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class Env {

    public static final int OK = 0;
    public static final int WARN = 1;
    public static final int NEED = 2;
    public static final int BAD = 3;

    public static class Item {
        public String key;
        public String name;
        public String value;
        public String fix;
        public int state;
        public String page;
        public Intent intent;

        public boolean bad() {
            return state >= NEED;
        }

        public int color() {
            if (state == OK) {
                return 0xFF4BE38E;
            }
            if (state == WARN) {
                return 0xFFFFB457;
            }
            if (state == NEED) {
                return 0xFF7C7BFF;
            }
            return 0xFFFF5D7E;
        }

        public String label() {
            if (state == OK) {
                return "正常";
            }
            if (state == WARN) {
                return "可选";
            }
            if (state == NEED) {
                return "待授权";
            }
            return "不可用";
        }
    }

    private static Item item(String key, String name, String value, int state, String fix) {
        Item i = new Item();
        i.key = key;
        i.name = name;
        i.value = value;
        i.state = state;
        i.fix = fix == null ? "" : fix;
        return i;
    }

    public static String webviewName(Context c) {
        try {
            if (Build.VERSION.SDK_INT >= 26) {
                PackageInfo p = WebView.getCurrentWebViewPackage();
                if (p != null) {
                    return p.packageName;
                }
            }
        } catch (Throwable ignored) {
        }
        String[] pkgs = {"com.google.android.webview", "com.android.webview", "com.android.chrome"};
        for (String s : pkgs) {
            try {
                c.getPackageManager().getPackageInfo(s, 0);
                return s;
            } catch (Throwable ignored) {
            }
        }
        return "";
    }

    public static String webviewVersion(Context c) {
        try {
            if (Build.VERSION.SDK_INT >= 26) {
                PackageInfo p = WebView.getCurrentWebViewPackage();
                if (p != null) {
                    return p.versionName == null ? "" : p.versionName;
                }
            }
        } catch (Throwable ignored) {
        }
        String n = webviewName(c);
        if (n.length() == 0) {
            return "";
        }
        try {
            return c.getPackageManager().getPackageInfo(n, 0).versionName;
        } catch (Throwable t) {
            return "";
        }
    }

    public static int webviewMajor(Context c) {
        String v = webviewVersion(c);
        int i = v.indexOf('.');
        try {
            return Integer.parseInt(i > 0 ? v.substring(0, i) : v);
        } catch (Throwable t) {
            return 0;
        }
    }

    public static boolean allFiles(Context c) {
        if (Build.VERSION.SDK_INT < 30) {
            return true;
        }
        try {
            return Environment.isExternalStorageManager();
        } catch (Throwable t) {
            return false;
        }
    }

    public static String storageMode(Context c) {
        if (Build.VERSION.SDK_INT >= 30) {
            return allFiles(c) ? "全盘访问（30+ 已授权）" : "分区存储（30+ 未授予全盘）";
        }
        boolean w = c.checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED;
        return w ? "传统存储（29 及以下，已授权读写）" : "传统存储（29 及以下，未授权读写）";
    }

    public static boolean canInstall(Context c) {
        if (Build.VERSION.SDK_INT < 26) {
            return true;
        }
        try {
            return c.getPackageManager().canRequestPackageInstalls();
        } catch (Throwable t) {
            return false;
        }
    }

    public static boolean batteryFree(Context c) {
        if (Build.VERSION.SDK_INT < 23) {
            return true;
        }
        try {
            PowerManager p = (PowerManager) c.getSystemService(Context.POWER_SERVICE);
            return p != null && p.isIgnoringBatteryOptimizations(c.getPackageName());
        } catch (Throwable t) {
            return false;
        }
    }

    public static boolean alarmOk(Context c) {
        if (Build.VERSION.SDK_INT < 31) {
            return true;
        }
        try {
            AlarmManager a = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
            return a == null || a.canScheduleExactAlarms();
        } catch (Throwable t) {
            return false;
        }
    }

    public static boolean overlay(Context c) {
        try {
            return Settings.canDrawOverlays(c);
        } catch (Throwable t) {
            return false;
        }
    }

    public static boolean notif(Context c) {
        if (Build.VERSION.SDK_INT < 33) {
            return true;
        }
        try {
            return c.checkSelfPermission("android.permission.POST_NOTIFICATIONS") == PackageManager.PERMISSION_GRANTED;
        } catch (Throwable t) {
            return false;
        }
    }

    public static long freeMb(Context c) {
        try {
            StatFs s = new StatFs(c.getFilesDir().getAbsolutePath());
            return s.getAvailableBytes() / 1048576L;
        } catch (Throwable t) {
            return -1;
        }
    }

    public static String selinux() {
        try {
            File f = new File("/sys/fs/selinux/enforce");
            if (!f.exists() || !f.canRead()) {
                return "";
            }
            java.io.FileInputStream in = new java.io.FileInputStream(f);
            int b = in.read();
            in.close();
            return b == '1' ? "Enforcing" : "Permissive";
        } catch (Throwable t) {
            return "";
        }
    }

    public static boolean dark(Context c) {
        try {
            int m = c.getResources().getConfiguration().uiMode & android.content.res.Configuration.UI_MODE_NIGHT_MASK;
            return m == android.content.res.Configuration.UI_MODE_NIGHT_YES;
        } catch (Throwable t) {
            return false;
        }
    }

    public static String channel() {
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

    public static List<Item> items(Context c) {
        List<Item> l = new ArrayList<>();
        try {
        int sdk = Build.VERSION.SDK_INT;
        Item os = item("os", "Android 版本", Build.VERSION.RELEASE + " · API " + sdk,
                sdk >= 24 ? OK : BAD, sdk >= 24 ? "" : "框架最低 Android 7.0（API 24），这台机型太旧");
        os.intent = new Intent(Settings.ACTION_DEVICE_INFO_SETTINGS);
        l.add(os);

        String abi = Build.SUPPORTED_ABIS.length > 0 ? Build.SUPPORTED_ABIS[0] : "?";
        l.add(item("abi", "处理器架构", abi + " · " + Build.MANUFACTURER + " " + Build.MODEL, OK, ""));

        String wvName = webviewName(c);
        String wvVer = webviewVersion(c);
        int wvMajor = webviewMajor(c);
        Item wv;
        if (wvName.length() == 0) {
            wv = item("webview", "WebView 内核", "未找到", BAD, "系统缺少 WebView，网页型快程序打不开；去应用商店装 Android System WebView");
            wv.intent = new Intent(Intent.ACTION_VIEW, Uri.parse("market://search?q=Android System WebView"));
        } else if (wvMajor > 0 && wvMajor < 80) {
            wv = item("webview", "WebView 内核", wvName + " · " + wvVer, NEED,
                    "内核偏旧（低于 80），部分新语法会报错；建议在应用商店更新 WebView");
            wv.intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + wvName));
        } else {
            wv = item("webview", "WebView 内核", wvName + " · " + wvVer + (wvMajor > 0 ? "（Chromium " + wvMajor + "）" : ""), OK, "");
            if (wvName.length() > 0) {
                wv.intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + wvName));
            }
        }
        l.add(wv);

        boolean all = allFiles(c);
        Item st;
        if (sdk >= 30) {
            st = item("storage_all", "外部存储", storageMode(c), all ? OK : NEED,
                    all ? "" : "「所有文件访问」未授予：快程序的 shared / 外部目录读写会失败，点这里去开");
            if (!all) {
                st.page = "storage_all";
            }
        } else {
            boolean w = c.checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED;
            st = item("storage", "外部存储", storageMode(c), w ? OK : NEED,
                    w ? "" : "Android 9 及以下走运行时权限，未授予时外部目录不可写");
            if (!w) {
                st.page = "storage_all";
            }
        }
        l.add(st);

        boolean nf = notif(c);
        Item nt = item("notif", "通知权限", nf ? "已允许" : "未允许", nf ? OK : WARN,
                nf ? "" : "Android 13 起通知要单独授权；截图、下载完成提示收不到就来这里开");
        if (!nf) {
            Intent i = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS);
            i.putExtra(Settings.EXTRA_APP_PACKAGE, c.getPackageName());
            nt.intent = i;
        }
        l.add(nt);

        boolean ov = overlay(c);
        Item oi = item("overlay", "悬浮窗", ov ? "已允许" : "未允许", ov ? OK : WARN,
                ov ? "" : "dev.overlay 与浮层类功能需要它；不用可以不开");
        if (!ov) {
            oi.page = "overlay";
        }
        l.add(oi);

        boolean ins = canInstall(c);
        Item ii = item("install", "安装未知应用", ins ? "已允许" : "未允许", ins ? OK : NEED,
                ins ? "" : "app.install 用它调系统安装器；不给就只能装框架内的 kqpg");
        if (!ins) {
            ii.page = "install";
        }
        l.add(ii);

        boolean bat = batteryFree(c);
        Item bi = item("battery", "电池优化", bat ? "已忽略（不受限）" : "受系统限制", bat ? OK : WARN,
                bat ? "" : "长任务、下载、截图服务可能被系统掐掉；建议加入不优化名单");
        if (!bat) {
            bi.page = "battery";
        }
        l.add(bi);

        boolean al = alarmOk(c);
        Item ai = item("alarm", "精确闹钟", al ? "可用" : "未授权", al ? OK : WARN,
                al ? "" : "dev.alarm 精确到分钟要靠它；Android 12 起需单独授权");
        if (!al) {
            ai.page = "alarm";
        }
        l.add(ai);

        boolean ay = com.tyxy.kuai.service.KqA11y.ready();
        Item aa = item("accessibility", "无障碍服务", ay ? "已连接" : "未连接", ay ? OK : NEED,
                ay ? "" : "a11y.* 全套（点击、输入、返回、读界面）都要它；不接这些接口会直接报未开启");
        if (!ay) {
            aa.page = "accessibility";
        }
        l.add(aa);

        String ch = channel();
        Item ci = item("channel", "特权通道", ch.length() == 0 ? "未接入" : ch + " 已接入",
                ch.length() == 0 ? WARN : OK,
                ch.length() == 0 ? "可选：批量授权、静默装应用、改系统设置要走 Root / Shizuku / Dhizuku 之一" : "");
        if (ch.length() == 0 && KqApp.app != null) {
            ci.intent = new Intent(c, com.tyxy.kuai.PrivActivity.class);
            ci.intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        }
        l.add(ci);

        long mb = freeMb(c);
        Item fi = item("space", "可用空间", mb < 0 ? "读不到" : mb + " MB",
                mb < 0 ? WARN : (mb < 200 ? (mb < 50 ? BAD : NEED) : OK),
                mb < 0 ? "" : (mb < 200 ? (mb < 50 ? "空间几乎耗尽，安装与解包会失败，先清缓存" : "空间偏紧，大包安装可能失败") : ""));
        if (mb >= 0 && mb < 200) {
            fi.intent = new Intent(c, com.tyxy.kuai.StorageActivity.class);
            fi.intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        }
        l.add(fi);

        String se = selinux();
        l.add(item("selinux", "SELinux", se.length() == 0 ? "读不到（正常）" : se,
                "Permissive".equals(se) ? WARN : OK,
                "Permissive".equals(se) ? "系统处于宽松模式，文件和权限行为会与常规不一致" : ""));

        l.add(item("theme", "当前主题", dark(c) ? "深色" : "浅色", OK, ""));
        } catch (Throwable t) {
            l.add(item("env_error", "环境检测", "部分项目读取失败：" + (t.getMessage() == null ? t.getClass().getSimpleName() : t.getMessage()), WARN, ""));
        }
        return l;
    }

    private static int cachedScore = -1;
    private static long cachedAt;

    public static int scoreCached(Context c) {
        long now = System.currentTimeMillis();
        if (cachedScore >= 0 && now - cachedAt < 5000) {
            return cachedScore;
        }
        int v = score(c);
        cachedScore = v;
        cachedAt = now;
        return v;
    }

    public static void dropCache() {
        cachedScore = -1;
        cachedAt = 0;
    }

    public static int score(List<Item> list) {
        int sum = 0;
        int n = 0;
        for (Item i : list) {
            n++;
            if (i.state == OK) {
                sum += 100;
            } else if (i.state == WARN) {
                sum += 60;
            } else if (i.state == NEED) {
                sum += 30;
            }
        }
        return n == 0 ? 100 : sum / n;
    }

    public static int score(Context c) {
        return score(items(c));
    }

    public static int count(Context c, int state) {
        int k = 0;
        for (Item i : items(c)) {
            if (i.state == state) {
                k++;
            }
        }
        return k;
    }

    public static JSONObject json(Context c) throws Exception {
        JSONObject o = new JSONObject();
        o.put("android", Build.VERSION.RELEASE);
        o.put("sdk", Build.VERSION.SDK_INT);
        o.put("abi", Build.SUPPORTED_ABIS.length > 0 ? Build.SUPPORTED_ABIS[0] : "");
        o.put("brand", Build.BRAND);
        o.put("model", Build.MODEL);
        o.put("webview", webviewName(c));
        o.put("webviewVersion", webviewVersion(c));
        o.put("webviewMajor", webviewMajor(c));
        o.put("storage", storageMode(c));
        o.put("allFiles", allFiles(c));
        o.put("notif", notif(c));
        o.put("overlay", overlay(c));
        o.put("install", canInstall(c));
        o.put("battery", batteryFree(c));
        o.put("alarm", alarmOk(c));
        o.put("a11y", com.tyxy.kuai.service.KqA11y.ready());
        o.put("channel", channel());
        o.put("freeMb", freeMb(c));
        o.put("selinux", selinux());
        o.put("dark", dark(c));
        o.put("admin", admin(c));
        o.put("score", score(c));
        JSONArray need = new JSONArray();
        JSONArray warn = new JSONArray();
        for (Item i : items(c)) {
            if (i.state == NEED || i.state == BAD) {
                need.put(i.key);
            } else if (i.state == WARN) {
                warn.put(i.key);
            }
        }
        o.put("need", need);
        o.put("warn", warn);
        return o;
    }

    public static boolean admin(Context c) {
        try {
            DevicePolicyManager d = (DevicePolicyManager) c.getSystemService(Context.DEVICE_POLICY_SERVICE);
            return d != null && d.isAdminActive(new android.content.ComponentName(c, com.tyxy.kuai.service.KqAdmin.class));
        } catch (Throwable t) {
            return false;
        }
    }

    public static String report(Context c) {
        List<Item> list = items(c);
        int need = 0;
        int warn = 0;
        for (Item i : list) {
            if (i.state == NEED || i.state == BAD) {
                need++;
            } else if (i.state == WARN) {
                warn++;
            }
        }
        StringBuilder b = new StringBuilder();
        b.append("蜥蜴快程序框架 ").append(KqApp.VERSION).append(" 环境自检\n");
        b.append("健康度 ").append(score(list)).append("/100 · 待处理 ").append(need)
                .append(" 项 · 可选 ").append(warn).append(" 项\n");
        b.append("----------------\n");
        for (Item i : list) {
            b.append("[").append(i.label()).append("] ").append(i.name).append("：").append(i.value).append("\n");
        }
        b.append("----------------\n");
        ActivityManager am = (ActivityManager) c.getSystemService(Context.ACTIVITY_SERVICE);
        if (am != null) {
            ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
            am.getMemoryInfo(mi);
            b.append("内存 总 ").append(mi.totalMem / 1048576).append("MB / 可用 ").append(mi.availMem / 1048576)
                    .append("MB · 低内存设备 ").append(am.isLowRamDevice()).append("\n");
        }
        b.append("线程池 ").append(com.tyxy.kuai.core.Task.stats()).append("\n");
        b.append("时间 ").append(new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.CHINA)
                .format(new java.util.Date())).append("\n");
        return b.toString();
    }
}
