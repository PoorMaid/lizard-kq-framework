package com.tyxy.kuai.data;

import android.content.Context;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.provider.DocumentsContract;

import com.tyxy.kuai.KqApp;

import org.json.JSONArray;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class Logs {

    public static final int DEBUG = 0;
    public static final int INFO = 1;
    public static final int WARN = 2;
    public static final int ERROR = 3;

    public static final String S_WEB = "web";
    public static final String S_CONSOLE = "console";
    public static final String S_API = "api";
    public static final String S_PERM = "perm";
    public static final String S_SYS = "system";
    public static final String S_CRASH = "crash";

    private static final int MAX_TEXT = 4000;
    private static final int MAX_ROWS = 2000;
    private static final long DEDUP_MS = 800;

    public static class Row {
        public long ts;
        public String pkg = "";
        public String source = "";
        public int level = INFO;
        public String text = "";
    }

    private static final List<Row> RING = new ArrayList<>();
    private static final java.util.ArrayDeque<Row> PENDING = new java.util.ArrayDeque<>(64);
    private static boolean flushing;
    private static String lastKey = "";
    private static long lastAt;
    private static int lastRepeat;

    public static int levelOf(String s) {
        if (s == null) {
            return INFO;
        }
        String v = s.trim().toLowerCase(Locale.ROOT);
        if (v.equals("debug") || v.equals("d") || v.equals("0") || v.equals("调试")) {
            return DEBUG;
        }
        if (v.equals("warn") || v.equals("warning") || v.equals("w") || v.equals("2") || v.equals("警告")) {
            return WARN;
        }
        if (v.equals("error") || v.equals("e") || v.equals("3") || v.equals("错误")) {
            return ERROR;
        }
        return INFO;
    }

    public static String keyOf(int level) {
        if (level <= DEBUG) {
            return "debug";
        }
        if (level == WARN) {
            return "warn";
        }
        if (level >= ERROR) {
            return "error";
        }
        return "info";
    }

    public static String labelOf(int level) {
        if (level <= DEBUG) {
            return "调试";
        }
        if (level == WARN) {
            return "警告";
        }
        if (level >= ERROR) {
            return "错误";
        }
        return "信息";
    }

    public static int colorOf(int level) {
        if (level >= ERROR) {
            return 0xFFFF6B6B;
        }
        if (level == WARN) {
            return 0xFFFFC46B;
        }
        if (level <= DEBUG) {
            return 0xFF7FA89C;
        }
        return 0xFF6FD3C7;
    }

    public static void debug(String source, String pkg, String text) {
        write(DEBUG, source, pkg, text);
    }

    public static void info(String source, String pkg, String text) {
        write(INFO, source, pkg, text);
    }

    public static void warn(String source, String pkg, String text) {
        write(WARN, source, pkg, text);
    }

    public static void error(String source, String pkg, String text) {
        write(ERROR, source, pkg, text);
    }

    public static int levelFor(String pkg) {
        try {
            if (pkg != null && pkg.length() > 0 && KqApp.app != null) {
                int v = Reg.logLevel(pkg);
                if (v >= DEBUG && v <= ERROR) {
                    return v;
                }
            }
        } catch (Throwable ignored) {
        }
        return com.tyxy.kuai.core.Set.logLevel();
    }

    public static boolean muted(String pkg, int level) {
        if (level >= ERROR) {
            return false;
        }
        return level < levelFor(pkg);
    }

    public static synchronized void write(int level, String source, String pkg, String text) {
        if (muted(pkg, level)) {
            return;
        }
        if (text == null) {
            return;
        }
        String t = text.trim();
        if (t.length() == 0) {
            return;
        }
        if (t.length() > MAX_TEXT) {
            t = t.substring(0, MAX_TEXT) + " …（已截断，原长 " + t.length() + "）";
        }
        String p = pkg == null ? "" : pkg;
        String s = source == null || source.length() == 0 ? S_SYS : source;
        long now = System.currentTimeMillis();
        String dedup = s + "|" + p + "|" + t;
        if (dedup.equals(lastKey) && now - lastAt < DEDUP_MS) {
            lastRepeat++;
            lastAt = now;
            for (int i = RING.size() - 1; i >= 0; i--) {
                Row r = RING.get(i);
                if (r != null && r.ts >= lastAt - DEDUP_MS && r.source.equals(s) && r.pkg.equals(p)) {
                    r.text = stripRepeat(r.text) + " ×" + lastRepeat;
                    break;
                }
            }
            return;
        }
        lastKey = dedup;
        lastAt = now;
        lastRepeat = 1;
        Row r = new Row();
        r.ts = now;
        r.pkg = p;
        r.source = s;
        r.level = level;
        r.text = t;
        RING.add(r);
        while (RING.size() > 300) {
            RING.remove(0);
        }
        PENDING.add(r);
        while (PENDING.size() > 600) {
            PENDING.poll();
        }
        schedule();
    }

    private static void schedule() {
        if (flushing) {
            return;
        }
        flushing = true;
        com.tyxy.kuai.core.Task.serial(new Runnable() {
            @Override
            public void run() {
                List<Row> batch = new ArrayList<>();
                synchronized (Logs.class) {
                    while (!PENDING.isEmpty() && batch.size() < 200) {
                        batch.add(PENDING.poll());
                    }
                }
                Db db = KqApp.app == null ? null : KqApp.app.db;
                if (db != null) {
                    for (Row one : batch) {
                        try {
                            db.log(one.pkg, one.source, keyOf(one.level), one.text);
                        } catch (Throwable ignored) {
                        }
                    }
                } else {
                    synchronized (Logs.class) {
                        for (int i = batch.size() - 1; i >= 0; i--) {
                            PENDING.addFirst(batch.get(i));
                        }
                    }
                }
                synchronized (Logs.class) {
                    flushing = false;
                }
                boolean more;
                synchronized (Logs.class) {
                    more = !PENDING.isEmpty();
                }
                if (more) {
                    schedule();
                }
            }
        });
    }

    private static String stripRepeat(String s) {
        int i = s.lastIndexOf(" ×");
        if (i > 0 && s.length() - i < 8) {
            String tail = s.substring(i + 2);
            boolean digits = tail.length() > 0;
            for (int k = 0; k < tail.length(); k++) {
                if (!Character.isDigit(tail.charAt(k))) {
                    digits = false;
                    break;
                }
            }
            if (digits) {
                return s.substring(0, i);
            }
        }
        return s;
    }

    public static synchronized List<Row> ring(int limit) {
        List<Row> out = new ArrayList<>();
        int from = Math.max(0, RING.size() - Math.max(1, limit));
        for (int i = from; i < RING.size(); i++) {
            out.add(RING.get(i));
        }
        return out;
    }

    public static List<Row> tail(int limit, int minLevel, String pkg, String q) {
        List<Row> out = new ArrayList<>();
        try {
            Db db = KqApp.app.db;
            if (db == null) {
                return out;
            }
            List<String> raw = db.logsFilter(Math.max(1, Math.min(limit, MAX_ROWS)), keyOf(minLevel), pkg, q);
            for (String line : raw) {
                Row r = parse(line);
                if (r != null) {
                    out.add(r);
                }
            }
        } catch (Throwable ignored) {
        }
        return out;
    }

    public static Row parse(String line) {
        if (line == null) {
            return null;
        }
        String[] p = line.split("\\|", 5);
        if (p.length < 5) {
            return null;
        }
        Row r = new Row();
        try {
            r.ts = Long.parseLong(p[0]);
        } catch (Throwable ignored) {
            r.ts = 0;
        }
        r.pkg = p[1] == null ? "" : p[1];
        r.source = p[2] == null ? "" : p[2];
        r.level = levelOf(p[3]);
        r.text = p[4] == null ? "" : p[4];
        return r;
    }

    public static int count() {
        try {
            return KqApp.app.db.logCount();
        } catch (Throwable t) {
            return 0;
        }
    }

    public static void clearAll() {
        try {
            KqApp.app.db.logClear(null);
        } catch (Throwable ignored) {
        }
        synchronized (Logs.class) {
            RING.clear();
            PENDING.clear();
            lastKey = "";
        }
    }

    public static void clearPkg(String pkg) {
        if (pkg == null || pkg.length() == 0) {
            clearAll();
            return;
        }
        try {
            KqApp.app.db.logClear(pkg);
        } catch (Throwable ignored) {
        }
        synchronized (Logs.class) {
            for (int i = RING.size() - 1; i >= 0; i--) {
                if (pkg.equals(RING.get(i).pkg)) {
                    RING.remove(i);
                }
            }
        }
    }

    private static final int CRASH_KEEP = 20;
    private static boolean crashing;

    public static String archive(Throwable t, String where, String thread) {
        if (t == null) {
            return "";
        }
        StringBuilder b = new StringBuilder();
        b.append("# 崩溃记录\n");
        b.append("时间    ").append(stamp(System.currentTimeMillis())).append('\n');
        b.append("线程    ").append(thread == null ? "-" : thread).append('\n');
        b.append("位置    ").append(where == null ? "-" : where).append('\n');
        b.append("类型    ").append(t.getClass().getName()).append('\n');
        b.append("信息    ").append(t.getMessage() == null ? "-" : t.getMessage()).append('\n');
        b.append("框架    ").append(KqApp.VERSION).append("\n");
        b.append("设备    ").append(Build.MANUFACTURER).append(' ').append(Build.MODEL)
                .append(" · Android ").append(Build.VERSION.RELEASE)
                .append(" · API ").append(Build.VERSION.SDK_INT)
                .append(" · ").append(Build.SUPPORTED_ABIS == null || Build.SUPPORTED_ABIS.length == 0 ? "-" : Build.SUPPORTED_ABIS[0]).append('\n');
        b.append("\n## 堆栈\n");
        b.append(stack(t, 0));
        try {
            Throwable cause = t.getCause();
            int depth = 0;
            while (cause != null && depth < 4) {
                b.append("\n## 原因 ").append(depth + 1).append('\n');
                b.append(stack(cause, 0));
                cause = cause.getCause();
                depth++;
            }
        } catch (Throwable ignored) {
        }
        String text = b.toString();
        try {
            if (KqApp.app != null) {
                File dir = Paths.crashDir(KqApp.app);
                File f = new File(dir, "crash-" + new SimpleDateFormat("yyyyMMdd-HHmmss", Locale.ROOT).format(new Date()) + ".txt");
                FileOutputStream os = new FileOutputStream(f, false);
                os.write(text.getBytes("UTF-8"));
                os.flush();
                os.close();
                trim(dir);
            }
        } catch (Throwable ignored) {
        }
        return text;
    }

    public static String stack(Throwable t, int skip) {
        StringBuilder b = new StringBuilder();
        try {
            StackTraceElement[] st = t.getStackTrace();
            int n = 0;
            for (int i = 0; st != null && i < st.length && n < 40; i++) {
                b.append("  at ").append(st[i].toString()).append('\n');
                n++;
            }
            if (st != null && st.length > 40) {
                b.append("  … 还有 ").append(st.length - 40).append(" 帧\n");
            }
        } catch (Throwable ignored) {
        }
        return b.toString();
    }

    private static void trim(File dir) {
        try {
            File[] fs = dir.listFiles();
            if (fs == null || fs.length <= CRASH_KEEP) {
                return;
            }
            java.util.Arrays.sort(fs, new java.util.Comparator<File>() {
                @Override
                public int compare(File a, File b) {
                    return a.lastModified() == b.lastModified() ? 0 : (a.lastModified() < b.lastModified() ? -1 : 1);
                }
            });
            for (int i = 0; i < fs.length - CRASH_KEEP; i++) {
                fs[i].delete();
            }
        } catch (Throwable ignored) {
        }
    }

    public static List<File> crashFiles(Context c) {
        List<File> out = new ArrayList<>();
        try {
            File[] fs = Paths.crashDirPath(c).listFiles();
            if (fs == null) {
                return out;
            }
            java.util.Arrays.sort(fs, new java.util.Comparator<File>() {
                @Override
                public int compare(File a, File b) {
                    return a.lastModified() == b.lastModified() ? 0 : (a.lastModified() < b.lastModified() ? 1 : -1);
                }
            });
            for (File f : fs) {
                if (f.isFile()) {
                    out.add(f);
                }
            }
        } catch (Throwable ignored) {
        }
        return out;
    }

    public static int crashCount(Context c) {
        return crashFiles(c).size();
    }

    public static String readFile(File f, int max) {
        try {
            if (f == null || !f.isFile()) {
                return "";
            }
            long len = Math.min(f.length(), max);
            java.io.FileInputStream in = new java.io.FileInputStream(f);
            byte[] b = new byte[(int) len];
            int off = 0;
            while (off < b.length) {
                int n = in.read(b, off, b.length - off);
                if (n <= 0) {
                    break;
                }
                off += n;
            }
            in.close();
            return new String(b, "UTF-8");
        } catch (Throwable t) {
            return "";
        }
    }

    public static void clearCrashes(Context c) {
        for (File f : crashFiles(c)) {
            f.delete();
        }
    }

    public static String report(Context c) {
        StringBuilder b = new StringBuilder();
        b.append("# 蜥蜴快程序框架 诊断报告\n");
        b.append("生成    ").append(stamp(System.currentTimeMillis())).append('\n');
        b.append("框架    ").append(KqApp.VERSION).append('\n');
        b.append("\n## 设备\n");
        b.append("厂商    ").append(Build.MANUFACTURER).append('\n');
        b.append("型号    ").append(Build.MODEL).append('\n');
        b.append("系统    Android ").append(Build.VERSION.RELEASE).append(" · API ").append(Build.VERSION.SDK_INT).append('\n');
        b.append("ABI     ").append(Build.SUPPORTED_ABIS == null ? "-" : join(Build.SUPPORTED_ABIS)).append('\n');
        b.append("SELinux ").append(selinux()).append('\n');
        try {
            android.content.pm.PackageInfo pi = c.getPackageManager().getPackageInfo(c.getPackageName(), 0);
            b.append("版本号  ").append(pi.versionName).append(" · ").append(pi.versionCode).append('\n');
            b.append("target  ").append(pi.applicationInfo == null ? "-" : pi.applicationInfo.targetSdkVersion).append('\n');
        } catch (Throwable ignored) {
        }
        b.append("\n## 特权通道\n");
        try {
            b.append("Root    ").append(com.tyxy.kuai.priv.Priv.rootReady() ? "可用" : "不可用").append('\n');
            b.append("Dhizuku ").append(com.tyxy.kuai.priv.Dz.ready() ? "已连接" : "未连接").append('\n');
            b.append("Shizuku ").append(com.tyxy.kuai.perm.HostPerms.anyChannel() ? "已就绪" : "未就绪").append('\n');
        } catch (Throwable t) {
            b.append("（读取失败：").append(t.getClass().getSimpleName()).append("）\n");
        }
        b.append("\n## 权限\n");
        try {
            int ok = 0;
            int miss = 0;
            StringBuilder lack = new StringBuilder();
            for (com.tyxy.kuai.perm.PermDef d : com.tyxy.kuai.perm.Catalog.all()) {
                if (com.tyxy.kuai.perm.HostPerms.granted(c, d)) {
                    ok++;
                } else {
                    miss++;
                    lack.append("  - ").append(d.key).append("  ").append(d.name).append('\n');
                }
            }
            b.append("已授予  ").append(ok).append(" 项\n");
            b.append("未授予  ").append(miss).append(" 项\n");
            if (miss > 0) {
                b.append("缺少：\n").append(lack);
            }
        } catch (Throwable t) {
            b.append("（读取失败：").append(t.getClass().getSimpleName()).append("）\n");
        }
        b.append("\n## 权限矩阵\n");
        try {
            for (String line : com.tyxy.kuai.perm.Matrix.audit(c)) {
                b.append(line).append('\n');
            }
        } catch (Throwable t) {
            b.append("（读取失败：").append(t.getClass().getSimpleName()).append("）\n");
        }
        b.append("\n## 程序\n");
        try {
            List<Spec> list = KqApp.app.installer.list();
            int dis = 0;
            int hid = 0;
            int run = 0;
            for (Spec s : list) {
                if (!s.enabled) {
                    dis++;
                }
                if (Reg.hidden(s.id)) {
                    hid++;
                }
                if (com.tyxy.kuai.runtime.ProgramService.running(s.id)) {
                    run++;
                }
            }
            b.append("总数    ").append(list.size()).append(" · 停用 ").append(dis).append(" · 隐藏 ").append(hid).append(" · 后台运行 ").append(run).append('\n');
            for (Spec s : list) {
                b.append("  - ").append(s.id).append("  ").append(s.name)
                        .append("  ").append(s.type).append(s.ui ? "" : " · 无界面")
                        .append(s.enabled ? "" : " · 停用")
                        .append(Reg.hidden(s.id) ? " · 隐藏" : "")
                        .append(" · 累计 ").append(Reg.dur(Reg.total(s.id))).append('\n');
            }
        } catch (Throwable t) {
            b.append("（读取失败：").append(t.getClass().getSimpleName()).append("）\n");
        }
        b.append("\n## 崩溃\n");
        List<File> crashes = crashFiles(c);
        b.append("归档    ").append(crashes.size()).append(" 份（").append(Paths.crashDirPath(c).getAbsolutePath()).append("）\n");
        for (int i = 0; i < crashes.size() && i < 5; i++) {
            File f = crashes.get(i);
            b.append("\n### ").append(f.getName()).append('\n');
            String one = readFile(f, 2400);
            b.append(one.trim().length() == 0 ? "（空）" : one.trim()).append('\n');
        }
        b.append("\n## 最近警告与错误\n");
        List<Row> rows = tail(40, WARN, null, null);
        if (rows.isEmpty()) {
            b.append("（没有记录）\n");
        }
        for (int i = rows.size() - 1; i >= 0; i--) {
            Row r = rows.get(i);
            b.append(stamp(r.ts)).append("  ").append(labelOf(r.level)).append("  ")
                    .append(r.source).append("  ").append(r.pkg.length() == 0 ? "-" : r.pkg).append("  ")
                    .append(r.text.replace("\n", " / ")).append('\n');
        }
        b.append("\n## 存储\n");
        try {
            b.append("数据库  ").append(kb(Paths.dbFile(c).length())).append('\n');
            b.append("日志条数  ").append(count()).append('\n');
        } catch (Throwable ignored) {
        }
        return b.toString();
    }

    private static String join(String[] a) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < a.length; i++) {
            if (i > 0) {
                b.append(", ");
            }
            b.append(a[i]);
        }
        return b.toString();
    }

    private static String selinux() {
        try {
            Class<?> sc = Class.forName("android.os.SELinux");
            Object v = sc.getMethod("isSELinuxEnforced").invoke(null);
            return Boolean.TRUE.equals(v) ? "Enforcing" : "Permissive";
        } catch (Throwable t) {
            return "未知";
        }
    }

    public static String kb(long n) {
        if (n < 1024) {
            return n + " B";
        }
        if (n < 1024 * 1024) {
            return (n / 1024) + " KB";
        }
        return String.format(Locale.ROOT, "%.1f MB", n / 1024.0 / 1024.0);
    }

    public static String exportText(Context c, Uri tree, String name, String text) throws Exception {
        String treeDoc = DocumentsContract.getTreeDocumentId(tree);
        Uri dir = DocumentsContract.buildDocumentUriUsingTree(tree, treeDoc);
        Uri doc = DocumentsContract.createDocument(c.getContentResolver(), dir, "text/plain", name);
        if (doc == null) {
            throw new Exception("无法在所选目录创建文件");
        }
        OutputStream os = c.getContentResolver().openOutputStream(doc, "w");
        if (os == null) {
            throw new Exception("无法写入所选目录");
        }
        byte[] data = (text == null ? "" : text).getBytes("UTF-8");
        os.write(data);
        os.flush();
        os.close();
        return "已导出 " + data.length + " 字节到 " + name;
    }

    public static String stamp(long ts) {
        return new SimpleDateFormat("MM-dd HH:mm:ss.SSS", Locale.ROOT).format(new Date(ts));
    }

    public static String fileName() {
        return "kq-log-" + new SimpleDateFormat("yyyyMMdd-HHmmss", Locale.ROOT).format(new Date()) + ".txt";
    }

    public static String dump(int minLevel, String pkg, String q) {
        List<Row> rows = tail(MAX_ROWS, minLevel, pkg, q);
        StringBuilder b = new StringBuilder();
        b.append("# 蜥蜴快程序框架 运行日志\n");
        b.append("# 导出时间 ").append(stamp(System.currentTimeMillis())).append('\n');
        b.append("# 框架版本 ").append(KqApp.VERSION).append('\n');
        b.append("# 筛选：级别≥").append(labelOf(minLevel));
        if (pkg != null && pkg.length() > 0) {
            b.append(" · 程序 ").append(pkg);
        }
        if (q != null && q.trim().length() > 0) {
            b.append(" · 关键字 ").append(q.trim());
        }
        b.append(" · 共 ").append(rows.size()).append(" 条\n\n");
        SimpleDateFormat f = new SimpleDateFormat("MM-dd HH:mm:ss.SSS", Locale.ROOT);
        for (int i = rows.size() - 1; i >= 0; i--) {
            Row r = rows.get(i);
            b.append(f.format(new Date(r.ts))).append("  ");
            b.append(pad(labelOf(r.level), 2)).append("  ");
            b.append(pad(r.source, 7)).append("  ");
            b.append(r.pkg.length() == 0 ? "-" : r.pkg).append("  ");
            b.append(r.text.replace("\n", "\n      ")).append('\n');
        }
        return b.toString();
    }

    private static String pad(String s, int n) {
        StringBuilder b = new StringBuilder(s == null ? "" : s);
        while (b.length() < n) {
            b.append(' ');
        }
        return b.toString();
    }

    public static String export(Context c, Uri tree, String name, int minLevel, String pkg, String q) throws Exception {
        String treeDoc = DocumentsContract.getTreeDocumentId(tree);
        Uri dir = DocumentsContract.buildDocumentUriUsingTree(tree, treeDoc);
        Uri doc = DocumentsContract.createDocument(c.getContentResolver(), dir, "text/plain", name);
        if (doc == null) {
            throw new Exception("无法在所选目录创建文件");
        }
        OutputStream os = c.getContentResolver().openOutputStream(doc, "w");
        if (os == null) {
            throw new Exception("无法写入所选目录");
        }
        byte[] data = dump(minLevel, pkg, q).getBytes("UTF-8");
        os.write(data);
        os.flush();
        os.close();
        return "已导出 " + data.length + " 字节到 " + name;
    }

    public static String copyText(int minLevel, String pkg, String q) {
        return dump(minLevel, pkg, q);
    }

    public static void fromAudit(String pkg, String key, String act, String detail) {
        int lv = INFO;
        if ("deny".equals(act) || "error".equals(act) || "crash".equals(act)) {
            lv = "crash".equals(act) ? ERROR : WARN;
        }
        StringBuilder b = new StringBuilder();
        b.append(act == null ? "" : act);
        if (detail != null && detail.length() > 0) {
            if (b.length() > 0) {
                b.append(" · ");
            }
            b.append(detail);
        }
        String src = key == null || key.length() == 0 ? S_PERM : ("perm:" + key);
        write(lv, src, pkg, b.toString());
    }

    public static void crash(Throwable t, String where) {
        if (t == null) {
            return;
        }
        StringBuilder b = new StringBuilder();
        b.append(where == null ? "崩溃" : where).append(" · ");
        b.append(t.getClass().getSimpleName());
        if (t.getMessage() != null) {
            b.append(": ").append(t.getMessage());
        }
        StackTraceElement[] st = t.getStackTrace();
        if (st != null) {
            for (int i = 0; i < st.length && i < 8; i++) {
                b.append("\n  at ").append(st[i].toString());
            }
        }
        write(ERROR, S_CRASH, "framework", b.toString());
    }
}
