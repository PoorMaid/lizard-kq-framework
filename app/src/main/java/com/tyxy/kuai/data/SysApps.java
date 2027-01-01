package com.tyxy.kuai.data;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;

import com.tyxy.kuai.priv.Priv;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public final class SysApps {

    public static class App {
        public String pkg = "";
        public String name = "";
        public String version = "";
        public String apk = "";
        public String abi = "";
        public String sign = "";
        public int vcode;
        public int uid;
        public int minSdk;
        public int targetSdk;
        public long first;
        public long last;
        public long size;
        public boolean sys;
        public boolean enabled;
        public boolean stopped;
        public boolean updated;
        public int nAct;
        public int nSvc;
        public int nRec;
        public int nProv;

        public int comps() {
            return nAct + nSvc + nRec + nProv;
        }

        public String kind() {
            if (updated) {
                return "系统应用 · 已更新";
            }
            return sys ? "系统应用" : "用户应用";
        }
    }

    public static class Comp {
        public String pkg = "";
        public String cls = "";
        public String kind = "";
        public String perm = "";
        public boolean enabled = true;
        public boolean exported;
        public boolean system;

        public String shortName() {
            if (cls == null || cls.length() == 0) {
                return "";
            }
            int i = cls.lastIndexOf('.');
            String s = i >= 0 ? cls.substring(i + 1) : cls;
            if (s.startsWith(pkg + ".")) {
                s = s.substring(pkg.length() + 1);
            }
            return s;
        }
    }

    private SysApps() {
    }

    private static String abi(ApplicationInfo ai) {
        try {
            Object o = ApplicationInfo.class.getField("primaryCpuAbi").get(ai);
            return o == null ? "" : String.valueOf(o);
        } catch (Throwable t) {
            return "";
        }
    }

    private static boolean stopped(ApplicationInfo ai) {
        try {
            return ApplicationInfo.class.getField("stopped").getBoolean(ai);
        } catch (Throwable t) {
            return false;
        }
    }

    public static List<App> load(Context c) {
        List<App> out = new ArrayList<>();
        PackageManager pm = c.getPackageManager();
        List<PackageInfo> ps;
        try {
            ps = pm.getInstalledPackages(PackageManager.GET_ACTIVITIES | PackageManager.GET_SERVICES
                    | PackageManager.GET_RECEIVERS | PackageManager.GET_PROVIDERS);
        } catch (Throwable t) {
            return out;
        }
        for (PackageInfo p : ps) {
            if (p == null || p.applicationInfo == null) {
                continue;
            }
            App a = new App();
            a.pkg = p.packageName;
            ApplicationInfo ai = p.applicationInfo;
            try {
                a.name = String.valueOf(pm.getApplicationLabel(ai));
            } catch (Throwable t) {
                a.name = a.pkg;
            }
            a.version = p.versionName == null ? "" : p.versionName;
            a.vcode = p.versionCode;
            a.uid = ai.uid;
            a.apk = ai.sourceDir == null ? "" : ai.sourceDir;
            a.abi = abi(ai);
            a.minSdk = ai.minSdkVersion;
            a.targetSdk = ai.targetSdkVersion;
            a.first = p.firstInstallTime;
            a.last = p.lastUpdateTime;
            a.sys = (ai.flags & ApplicationInfo.FLAG_SYSTEM) != 0;
            a.updated = (ai.flags & ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0;
            a.enabled = ai.enabled;
            a.stopped = stopped(ai);
            a.nAct = p.activities == null ? 0 : p.activities.length;
            a.nSvc = p.services == null ? 0 : p.services.length;
            a.nRec = p.receivers == null ? 0 : p.receivers.length;
            a.nProv = p.providers == null ? 0 : p.providers.length;
            try {
                a.size = new File(a.apk).length();
            } catch (Throwable t) {
                a.size = 0;
            }
            out.add(a);
        }
        Collections.sort(out, new Comparator<App>() {
            @Override
            public int compare(App x, App y) {
                if (x.sys != y.sys) {
                    return x.sys ? 1 : -1;
                }
                return x.name.compareToIgnoreCase(y.name);
            }
        });
        return out;
    }

    public static App one(Context c, String pkg) {
        try {
            PackageManager pm = c.getPackageManager();
            PackageInfo p = pm.getPackageInfo(pkg, PackageManager.GET_ACTIVITIES | PackageManager.GET_SERVICES
                    | PackageManager.GET_RECEIVERS | PackageManager.GET_PROVIDERS);
            if (p == null || p.applicationInfo == null) {
                return null;
            }
            App a = new App();
            a.pkg = p.packageName;
            ApplicationInfo ai = p.applicationInfo;
            a.name = String.valueOf(pm.getApplicationLabel(ai));
            a.version = p.versionName == null ? "" : p.versionName;
            a.vcode = p.versionCode;
            a.uid = ai.uid;
            a.apk = ai.sourceDir == null ? "" : ai.sourceDir;
            a.abi = abi(ai);
            a.minSdk = ai.minSdkVersion;
            a.targetSdk = ai.targetSdkVersion;
            a.first = p.firstInstallTime;
            a.last = p.lastUpdateTime;
            a.sys = (ai.flags & ApplicationInfo.FLAG_SYSTEM) != 0;
            a.updated = (ai.flags & ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0;
            a.enabled = ai.enabled;
            a.stopped = stopped(ai);
            a.nAct = p.activities == null ? 0 : p.activities.length;
            a.nSvc = p.services == null ? 0 : p.services.length;
            a.nRec = p.receivers == null ? 0 : p.receivers.length;
            a.nProv = p.providers == null ? 0 : p.providers.length;
            try {
                a.size = new File(a.apk).length();
            } catch (Throwable t) {
                a.size = 0;
            }
            return a;
        } catch (Throwable t) {
            return null;
        }
    }

    public static List<Comp> comps(Context c, String pkg) {
        List<Comp> out = new ArrayList<>();
        try {
            PackageManager pm = c.getPackageManager();
            PackageInfo p = pm.getPackageInfo(pkg, PackageManager.GET_ACTIVITIES | PackageManager.GET_SERVICES
                    | PackageManager.GET_RECEIVERS | PackageManager.GET_PROVIDERS);
            if (p.activities != null) {
                for (int i = 0; i < p.activities.length; i++) {
                    android.content.pm.ActivityInfo a = p.activities[i];
                    if (a == null) {
                        continue;
                    }
                    Comp x = new Comp();
                    x.pkg = pkg;
                    x.cls = a.name;
                    x.kind = "activity";
                    x.perm = a.permission == null ? "" : a.permission;
                    x.enabled = a.enabled;
                    x.exported = a.exported;
                    out.add(x);
                }
            }
            if (p.services != null) {
                for (int i = 0; i < p.services.length; i++) {
                    android.content.pm.ServiceInfo a = p.services[i];
                    if (a == null) {
                        continue;
                    }
                    Comp x = new Comp();
                    x.pkg = pkg;
                    x.cls = a.name;
                    x.kind = "service";
                    x.perm = a.permission == null ? "" : a.permission;
                    x.enabled = a.enabled;
                    x.exported = a.exported;
                    out.add(x);
                }
            }
            if (p.receivers != null) {
                for (int i = 0; i < p.receivers.length; i++) {
                    android.content.pm.ActivityInfo a = p.receivers[i];
                    if (a == null) {
                        continue;
                    }
                    Comp x = new Comp();
                    x.pkg = pkg;
                    x.cls = a.name;
                    x.kind = "receiver";
                    x.perm = a.permission == null ? "" : a.permission;
                    x.enabled = a.enabled;
                    x.exported = a.exported;
                    out.add(x);
                }
            }
            if (p.providers != null) {
                for (int i = 0; i < p.providers.length; i++) {
                    android.content.pm.ProviderInfo a = p.providers[i];
                    if (a == null) {
                        continue;
                    }
                    Comp x = new Comp();
                    x.pkg = pkg;
                    x.cls = a.name;
                    x.kind = "provider";
                    x.perm = a.readPermission == null ? (a.writePermission == null ? "" : a.writePermission) : a.readPermission;
                    x.enabled = a.enabled;
                    x.exported = a.exported;
                    out.add(x);
                }
            }
        } catch (Throwable t) {
        }
        return out;
    }

    public static List<String> perms(Context c, String pkg) {
        List<String> out = new ArrayList<>();
        try {
            PackageInfo p = c.getPackageManager().getPackageInfo(pkg, PackageManager.GET_PERMISSIONS);
            if (p.requestedPermissions == null) {
                return out;
            }
            for (int i = 0; i < p.requestedPermissions.length; i++) {
                String n = p.requestedPermissions[i];
                if (n == null) {
                    continue;
                }
                out.add(n);
            }
            Collections.sort(out);
        } catch (Throwable t) {
        }
        return out;
    }

    public static boolean granted(Context c, String pkg, String perm) {
        try {
            return c.getPackageManager().checkPermission(perm, pkg) == PackageManager.PERMISSION_GRANTED;
        } catch (Throwable t) {
            return false;
        }
    }

    public static String sign(Context c, String pkg) {
        try {
            PackageInfo p = c.getPackageManager().getPackageInfo(pkg, PackageManager.GET_SIGNING_CERTIFICATES);
            if (p.signingInfo == null || p.signingInfo.getApkContentsSigners() == null
                    || p.signingInfo.getApkContentsSigners().length == 0) {
                return "";
            }
            return Hash.bytes(p.signingInfo.getApkContentsSigners()[0].toByteArray());
        } catch (Throwable t) {
            return "";
        }
    }

    public static Priv.R toggle(String pkg, String cls, boolean on) {
        if (pkg == null || cls == null || cls.length() == 0) {
            Priv.R r = new Priv.R();
            r.code = -1;
            r.err = "缺少组件名";
            return r;
        }
        String cmd = "pm " + (on ? "enable " : "disable ") + pkg + "/" + cls;
        Priv.R r = Priv.exec(cmd, null, 20000);
        if (r.code >= 0) {
            Reg.put("sys:last", cmd);
        }
        return r;
    }

    public static Priv.R freeze(String pkg, boolean on) {
        if (pkg == null || pkg.length() == 0) {
            Priv.R r = new Priv.R();
            r.code = -1;
            r.err = "缺少包名";
            return r;
        }
        String cmd = on ? ("pm enable " + pkg) : ("pm disable-user --user 0 " + pkg);
        Priv.R r = Priv.exec(cmd, null, 20000);
        if (r.code >= 0) {
            Reg.put("sys:last", cmd);
        }
        return r;
    }

    public static Priv.R uninstall(String pkg) {
        if (pkg == null || pkg.length() == 0) {
            Priv.R r = new Priv.R();
            r.code = -1;
            r.err = "缺少包名";
            return r;
        }
        String cmd = "pm uninstall --user 0 " + pkg;
        Priv.R r = Priv.exec(cmd, null, 30000);
        if (r.code >= 0) {
            Reg.put("sys:last", cmd);
        }
        return r;
    }

    public static List<String[]> appops(String pkg) {
        List<String[]> out = new ArrayList<String[]>();
        if (pkg == null || pkg.length() == 0) {
            return out;
        }
        Priv.R r = Priv.exec("appops get " + pkg, null, 15000);
        String txt = (r == null || r.out == null) ? "" : r.out;
        String[] lines = txt.split("\n");
        for (int i = 0; i < lines.length; i++) {
            String ln = lines[i].trim();
            int c = ln.indexOf(':');
            if (c <= 0) {
                continue;
            }
            String name = ln.substring(0, c).trim();
            String rest = ln.substring(c + 1).trim();
            String mode = "default";
            int sc = rest.indexOf(';');
            String head = sc >= 0 ? rest.substring(0, sc) : rest;
            head = head.trim();
            if (head.length() > 0) {
                mode = head;
            }
            if (name.indexOf(' ') > 0 || name.length() == 0) {
                continue;
            }
            out.add(new String[]{name, mode});
        }
        return out;
    }

    public static Priv.R op(String pkg, String code, String mode) {
        Priv.R r0 = new Priv.R();
        if (pkg == null || code == null || code.length() == 0) {
            r0.code = -1;
            r0.err = "缺少参数";
            return r0;
        }
        String cmd = "appops set " + pkg + " " + code + " " + mode;
        Priv.R r = Priv.exec(cmd, null, 15000);
        if (r.code >= 0) {
            Reg.put("sys:last", cmd);
        }
        return r;
    }

    public static List<String> libs(Context c, String pkg) {
        List<String> out = new ArrayList<String>();
        try {
            ApplicationInfo ai = c.getPackageManager().getApplicationInfo(pkg, 0);
            String[] arr = ai.sharedLibraryFiles;
            if (arr != null) {
                for (int i = 0; i < arr.length; i++) {
                    String p = arr[i];
                    int s = p.lastIndexOf('/');
                    out.add(s >= 0 ? p.substring(s + 1) : p);
                }
            }
        } catch (Throwable t) {
        }
        return out;
    }

    public static boolean running(Context c, String pkg) {
        try {
            android.app.ActivityManager am = (android.app.ActivityManager) c.getSystemService(Context.ACTIVITY_SERVICE);
            if (am == null) {
                return false;
            }
            java.util.List<android.app.ActivityManager.RunningAppProcessInfo> ps = am.getRunningAppProcesses();
            if (ps == null) {
                return false;
            }
            for (int i = 0; i < ps.size(); i++) {
                String n = ps.get(i).processName;
                if (n != null && (n.equals(pkg) || n.startsWith(pkg + ":"))) {
                    return true;
                }
            }
        } catch (Throwable t) {
        }
        return false;
    }

    public static boolean canToggle() {
        return Priv.rootReady() || Priv.szGranted() || Priv.dzGranted();
    }

    public static String format(long t) {
        if (t <= 0) {
            return "未知";
        }
        return new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.CHINA).format(new Date(t));
    }

    public static String size(long n) {
        if (n <= 0) {
            return "0";
        }
        if (n < 1024) {
            return n + " B";
        }
        if (n < 1024L * 1024) {
            return String.format(Locale.CHINA, "%.1f KB", n / 1024f);
        }
        if (n < 1024L * 1024 * 1024) {
            return String.format(Locale.CHINA, "%.1f MB", n / 1048576f);
        }
        return String.format(Locale.CHINA, "%.2f GB", n / 1073741824f);
    }

    public static String kindName(String kind) {
        if ("activity".equals(kind)) {
            return "界面";
        }
        if ("service".equals(kind)) {
            return "服务";
        }
        if ("receiver".equals(kind)) {
            return "广播";
        }
        return "提供者";
    }
}
