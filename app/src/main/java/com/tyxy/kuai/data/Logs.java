package com.tyxy.kuai.data;

import android.content.Context;
import android.net.Uri;
import android.provider.DocumentsContract;

import com.tyxy.kuai.KqApp;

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

    public static synchronized void write(int level, String source, String pkg, String text) {
        if (level < com.tyxy.kuai.core.Set.logLevel() && level < ERROR) {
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
        try {
            Db db = KqApp.app == null ? null : KqApp.app.db;
            if (db != null) {
                db.log(p, s, keyOf(level), t);
            }
        } catch (Throwable ignored) {
        }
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
