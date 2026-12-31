package com.tyxy.kuai.data;

import android.content.Context;
import android.net.Uri;
import android.provider.DocumentsContract;

import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

public final class Store {

    public static class Row {
        public String pkg = "";
        public String name = "";
        public long data;
        public long cache;
        public long kvBytes;
        public int kvKeys;
        public long kvAt;

        public long total() {
            return data + cache + kvBytes;
        }
    }

    private final Context c;
    private final Installer inst;
    private final Db db;
    private com.tyxy.kuai.perm.Gate gate;

    public Store(Context c, Installer inst, Db db) {
        this.c = c.getApplicationContext();
        this.inst = inst;
        this.db = db;
    }

    public void gate(com.tyxy.kuai.perm.Gate g) {
        this.gate = g;
    }

    private File mk(File f) {
        if (!f.exists()) {
            f.mkdirs();
        }
        return f;
    }

    public File dataDir(String pkg) {
        return inst.dataDir(pkg);
    }

    public File cacheDir(String pkg) {
        return Paths.cacheOf(c, pkg);
    }

    public File shareDir() {
        return Paths.shared(c);
    }

    public File tmpDir() {
        return Paths.tmp(c);
    }

    public File hostDir() {
        return Paths.host(c);
    }

    public static long size(File f) {
        if (f == null || !f.exists()) {
            return 0;
        }
        if (f.isFile()) {
            return f.length();
        }
        long n = 0;
        File[] cs = f.listFiles();
        if (cs != null) {
            for (File x : cs) {
                n += size(x);
            }
        }
        return n;
    }

    public Row row(Spec s) {
        Row r = new Row();
        r.pkg = s.id;
        r.name = s.name;
        r.data = size(dataDir(s.id)) + size(new File(inst.root(), s.id));
        r.cache = size(Paths.cachePath(c, s.id));
        return r;
    }

    public List<Row> rows() {
        List<Row> l = new ArrayList<>();
        for (Spec s : db.apps()) {
            Row r = row(s);
            r.kvBytes = db.appKvBytes(s.id);
            r.kvKeys = db.appKvCount(s.id);
            r.kvAt = db.appKvTime(s.id);
            l.add(r);
        }
        Collections.sort(l, new Comparator<Row>() {
            @Override
            public int compare(Row a, Row b) {
                return Long.compare(b.total(), a.total());
            }
        });
        return l;
    }

    public long dataTotal() {
        return size(Paths.dataRootPath(c)) + size(Paths.kqpPath(c));
    }

    public long cacheTotal() {
        return size(Paths.pgRoot(c));
    }

    public long free() {
        return c.getFilesDir().getUsableSpace();
    }

    public File pgRoot() {
        return Paths.pgRoot(c);
    }

    public void clearCache(String pkg) {
        wipe(Paths.cacheOf(c, pkg));
    }

    public void clearCacheAll() {
        wipe(pgRoot());
    }

    public void clearData(String pkg) {
        wipe(dataDir(pkg));
    }

    public int clearTmp(long olderThanMs) {
        long edge = System.currentTimeMillis() - Math.max(0, olderThanMs);
        int n = 0;
        File[] fs = c.getCacheDir().listFiles();
        if (fs == null) {
            return 0;
        }
        for (File f : fs) {
            if (f.isFile() && !f.getName().startsWith("restore-") && f.lastModified() < edge) {
                if (f.delete()) {
                    n++;
                }
            }
        }
        File[] cs = Paths.camera(c).listFiles();
        if (cs != null) {
            for (File f : cs) {
                if (f.lastModified() < edge) {
                    wipe(f);
                    n++;
                }
            }
        }
        File[] ts = tmpDir().listFiles();
        if (ts != null) {
            for (File f : ts) {
                if (f.getName().startsWith("restore-")) {
                    continue;
                }
                if (f.lastModified() < edge) {
                    wipe(f);
                    n++;
                }
            }
        }
        return n;
    }

    public List<File> orphans() {
        List<File> l = new ArrayList<>();
        List<String> live = new ArrayList<>();
        for (Spec s : db.apps()) {
            live.add(s.id);
        }
        File data = Paths.dataRootPath(c);
        File[] ds = data.listFiles();
        if (ds != null) {
            for (File f : ds) {
                if (f.isDirectory() && !live.contains(f.getName())) {
                    l.add(f);
                }
            }
        }
        File[] bs = Paths.kqpPath(c).listFiles();
        if (bs != null) {
            for (File f : bs) {
                if (f.isDirectory() && !live.contains(f.getName())) {
                    l.add(f);
                }
            }
        }
        File[] cs = pgRoot().listFiles();
        if (cs != null) {
            for (File f : cs) {
                if (f.isDirectory() && !live.contains(f.getName())) {
                    l.add(f);
                }
            }
        }
        return l;
    }

    public int purgeOrphans() {
        List<File> l = orphans();
        int n = 0;
        for (File f : l) {
            wipe(f);
            n++;
        }
        return n;
    }

    public interface Cb {
        void at(String what, int done);
    }

    public static final int MERGE = 0;
    public static final int REPLACE = 1;

    public String backup(Uri tree, String name) throws Exception {
        return backup(tree, name, null, null);
    }

    public String backup(Uri tree, String name, Spec only, Cb cb) throws Exception {
        String treeDoc = DocumentsContract.getTreeDocumentId(tree);
        Uri dir = DocumentsContract.buildDocumentUriUsingTree(tree, treeDoc);
        Uri doc = DocumentsContract.createDocument(c.getContentResolver(), dir, "application/zip", name);
        if (doc == null) {
            throw new Exception("无法在所选目录创建文件");
        }
        OutputStream os = c.getContentResolver().openOutputStream(doc, "w");
        if (os == null) {
            throw new Exception("无法写入所选目录");
        }
        int n = write(os, only, cb);
        return "已备份 " + n + " 个文件到所选目录：" + name;
    }

    public File snapshot(File out, Spec only, Cb cb) throws Exception {
        File p = out.getParentFile();
        if (p != null && !p.exists()) {
            p.mkdirs();
        }
        FileOutputStream os = new FileOutputStream(out);
        write(os, only, cb);
        return out;
    }

    private int write(OutputStream os, Spec only, Cb cb) throws Exception {
        ZipOutputStream zo = new ZipOutputStream(new BufferedOutputStream(os));
        zo.setLevel(6);
        JSONArrayLike meta = new JSONArrayLike();
        int n = 0;
        List<Spec> all = only == null ? db.apps() : java.util.Collections.singletonList(only);
        int total = all.size();
        int idx = 0;
        for (Spec s : all) {
            idx++;
            if (cb != null) {
                cb.at(s.name, (idx - 1) * 100 / Math.max(1, total));
            }
            meta.add(s);
            n += zip(new File(inst.root(), s.id), "prog/" + s.id, zo);
            n += zip(dataDir(s.id), "data/" + s.id, zo);
        }
        if (only == null) {
            n += zipKv(zo);
            n += zipAppKv(zo);
        }
        if (cb != null) {
            cb.at("收尾", 100);
        }
        ZipEntry e = new ZipEntry("backup.json");
        e.setTime(0);
        zo.putNextEntry(e);
        zo.write(meta.json().getBytes("UTF-8"));
        zo.closeEntry();
        zo.finish();
        zo.close();
        return n;
    }

    public static final String KV_SKIP = "sync:";

    private int zipAppKv(ZipOutputStream zo) throws Exception {
        StringBuilder sb = new StringBuilder("{\n");
        int n = 0;
        for (Spec s : db.apps()) {
            java.util.Map<String, String> m = db.appKvAll(s.id);
            if (m.isEmpty()) {
                continue;
            }
            if (n > 0) {
                sb.append(",\n");
            }
            sb.append(jsonStr(s.id)).append(":{");
            int c = 0;
            for (java.util.Map.Entry<String, String> e : m.entrySet()) {
                if (c > 0) {
                    sb.append(',');
                }
                sb.append(jsonStr(e.getKey())).append(":").append(jsonStr(e.getValue()));
                c++;
            }
            sb.append('}');
            n++;
        }
        sb.append("\n}");
        ZipEntry e = new ZipEntry("appkv.json");
        e.setTime(0);
        zo.putNextEntry(e);
        zo.write(sb.toString().getBytes("UTF-8"));
        zo.closeEntry();
        return 1;
    }

    private int zipKv(ZipOutputStream zo) throws Exception {
        StringBuilder sb = new StringBuilder("{\n");
        int n = 0;
        for (java.util.Map.Entry<String, String> e : db.kvPrefix("").entrySet()) {
            String k = e.getKey();
            if (k == null || k.startsWith(KV_SKIP) || k.equals("boot") || k.startsWith("fail")) {
                continue;
            }
            if (n > 0) {
                sb.append(",\n");
            }
            sb.append(jsonStr(k)).append(":").append(jsonStr(e.getValue()));
            n++;
        }
        sb.append("\n}");
        ZipEntry e = new ZipEntry("kv.json");
        e.setTime(0);
        zo.putNextEntry(e);
        zo.write(sb.toString().getBytes("UTF-8"));
        zo.closeEntry();
        return 1;
    }

    private static String jsonStr(String v) {
        if (v == null) {
            return "\"\"";
        }
        StringBuilder b = new StringBuilder("\"");
        for (int i = 0; i < v.length(); i++) {
            char ch = v.charAt(i);
            if (ch == '"' || ch == '\\') {
                b.append('\\').append(ch);
            } else if (ch == '\n') {
                b.append("\\n");
            } else if (ch == '\r') {
                b.append("\\r");
            } else if (ch == '\t') {
                b.append("\\t");
            } else {
                b.append(ch);
            }
        }
        return b.append('"').toString();
    }

    public static class Restore {
        public String pkg = "";
        public String name = "";
        public String version = "";
        public int vcode;
        public long bytes;
        public int files;
        public boolean installed;
        public boolean trusted;
        public java.util.List<String> declared = new ArrayList<>();
        public java.util.List<String> granted = new ArrayList<>();
    }

    public static class BackupInfo {
        public String host = "";
        public String created = "";
        public long bytes;
        public final List<Restore> items = new ArrayList<>();

        public int installed() {
            int n = 0;
            for (Restore r : items) {
                if (r.installed) {
                    n++;
                }
            }
            return n;
        }
    }

    public BackupInfo readBackup(File zip) throws Exception {
        java.util.zip.ZipFile zf = new java.util.zip.ZipFile(zip);
        BackupInfo info = new BackupInfo();
        java.util.LinkedHashMap<String, Restore> map = new java.util.LinkedHashMap<>();
        try {
            java.util.zip.ZipEntry je = zf.getEntry("backup.json");
            if (je == null) {
                throw new Exception("这不是框架导出的数据备份（缺 backup.json）");
            }
            org.json.JSONObject root = new org.json.JSONObject(readAll(zf.getInputStream(je)));
            info.host = root.optString("host", "");
            info.created = root.optString("created", "");
            org.json.JSONArray arr = root.optJSONArray("items");
            if (arr != null) {
                for (int i = 0; i < arr.length(); i++) {
                    org.json.JSONObject o = arr.optJSONObject(i);
                    if (o == null) {
                        continue;
                    }
                    Restore r = new Restore();
                    r.pkg = o.optString("pkg", "");
                    r.name = o.optString("name", r.pkg);
                    r.version = o.optString("version", "");
                    r.vcode = o.optInt("vcode", 0);
                    r.trusted = o.optBoolean("trusted", false);
                    org.json.JSONArray ps = o.optJSONArray("perms");
                    if (ps != null) {
                        for (int k = 0; k < ps.length(); k++) {
                            r.declared.add(ps.optString(k, ""));
                        }
                    }
                    org.json.JSONArray gs = o.optJSONArray("granted");
                    if (gs != null) {
                        for (int k = 0; k < gs.length(); k++) {
                            r.granted.add(gs.optString(k, ""));
                        }
                    }
                    if (r.pkg.length() == 0) {
                        continue;
                    }
                    r.installed = db.get(r.pkg) != null;
                    map.put(r.pkg, r);
                }
            }
            java.util.Enumeration<? extends java.util.zip.ZipEntry> en = zf.entries();
            while (en.hasMoreElements()) {
                java.util.zip.ZipEntry e = en.nextElement();
                if (e.isDirectory()) {
                    continue;
                }
                String n = e.getName();
                if (!n.startsWith("data/") && !n.startsWith("cache/") && !n.startsWith("prog/")) {
                    continue;
                }
                String[] seg = n.split("/");
                if (seg.length < 3) {
                    continue;
                }
                Restore r = map.get(seg[1]);
                info.bytes += e.getSize() > 0 ? e.getSize() : 0;
                if (r != null) {
                    r.bytes += e.getSize() > 0 ? e.getSize() : 0;
                    r.files++;
                }
            }
        } finally {
            zf.close();
        }
        info.items.addAll(map.values());
        return info;
    }

    public String restore(File zip, BackupInfo info, boolean permsToo) throws Exception {
        return restore(zip, info, permsToo, MERGE, null, null);
    }

    public String restore(File zip, BackupInfo info, boolean permsToo, Cb cb) throws Exception {
        return restore(zip, info, permsToo, MERGE, null, cb);
    }

    public String restore(File zip, BackupInfo info, boolean permsToo, int mode, Cb cb) throws Exception {
        return restore(zip, info, permsToo, mode, null, cb);
    }

    public String restorePkg(File zip, String pkg, boolean permsToo, Cb cb) throws Exception {
        return restore(zip, null, permsToo, MERGE, pkg, cb);
    }

    private String restore(File zip, BackupInfo info, boolean permsToo, int mode, String onlyPkg, Cb cb) throws Exception {
        if (onlyPkg == null && info == null) {
            throw new Exception("先读取备份清单");
        }
        boolean replace = mode == REPLACE;
        java.util.zip.ZipFile zf = new java.util.zip.ZipFile(zip);
        java.util.LinkedHashSet<String> inZip = new java.util.LinkedHashSet<>();
        int entryCount = 0;
        try {
            java.util.Enumeration<? extends java.util.zip.ZipEntry> en = zf.entries();
            while (en.hasMoreElements()) {
                java.util.zip.ZipEntry e = en.nextElement();
                if (e.isDirectory()) {
                    continue;
                }
                entryCount++;
                String n = e.getName();
                String[] seg = n.split("/");
                if (seg.length >= 3 && (n.startsWith("prog/") || n.startsWith("data/"))) {
                    inZip.add(seg[1]);
                }
            }
        } finally {
            zf.close();
        }
        int removed = 0;
        if (replace && onlyPkg == null) {
            for (Spec s : db.apps()) {
                if (!inZip.contains(s.id)) {
                    inst.uninstall(s.id);
                    removed++;
                }
            }
        }
        int files = 0;
        long bytes = 0;
        int made = 0;
        int failed = 0;
        java.util.List<String> bad = new ArrayList<>();
        byte[] buf = new byte[32768];
        int tick = 0;
        zf = new java.util.zip.ZipFile(zip);
        try {
            java.util.Enumeration<? extends java.util.zip.ZipEntry> en = zf.entries();
            while (en.hasMoreElements()) {
                java.util.zip.ZipEntry e = en.nextElement();
                if (e.isDirectory()) {
                    continue;
                }
                String n = e.getName();
                if (!n.startsWith("prog/") || n.contains("..")) {
                    continue;
                }
                String[] seg = n.split("/");
                if (seg.length < 3) {
                    continue;
                }
                String pkg = seg[1];
                if (onlyPkg != null && !onlyPkg.equals(pkg)) {
                    continue;
                }
                File dir = new File(inst.root(), pkg);
                if (db.get(pkg) != null && !replace) {
                    continue;
                }
                File out = new File(dir, rel(seg, 2));
                File par = out.getParentFile();
                if (par != null && !par.exists()) {
                    par.mkdirs();
                }
                java.io.InputStream in = zf.getInputStream(e);
                java.io.FileOutputStream os = new java.io.FileOutputStream(out);
                int r;
                while ((r = in.read(buf)) > 0) {
                    os.write(buf, 0, r);
                    bytes += r;
                }
                os.close();
                in.close();
                files++;
                if (cb != null && (++tick % 24) == 0) {
                    cb.at(pkg, tick);
                }
            }
            for (String pkg : inZip) {
                if (onlyPkg != null && !onlyPkg.equals(pkg)) {
                    continue;
                }
                if (db.get(pkg) != null) {
                    continue;
                }
                File dir = new File(inst.root(), pkg);
                if (!dir.isDirectory() || !new File(dir, "manifest.json").isFile()) {
                    failed++;
                    bad.add(pkg);
                    continue;
                }
                try {
                    inst.registerDir(dir);
                    made++;
                } catch (Throwable t) {
                    failed++;
                    bad.add(pkg + "（" + t.getMessage() + "）");
                }
            }
            en = zf.entries();
            while (en.hasMoreElements()) {
                java.util.zip.ZipEntry e = en.nextElement();
                if (e.isDirectory()) {
                    continue;
                }
                String n = e.getName();
                if (n.contains("..") || n.startsWith("/") || n.equals("backup.json") || n.equals("kv.json") || n.equals("appkv.json")) {
                    continue;
                }
                boolean data = n.startsWith("data/");
                if (!data && !n.startsWith("cache/")) {
                    continue;
                }
                String[] seg = n.split("/");
                if (seg.length < 3) {
                    continue;
                }
                String pkg = seg[1];
                if (onlyPkg != null && !onlyPkg.equals(pkg)) {
                    continue;
                }
                if (db.get(pkg) == null) {
                    continue;
                }
                File dir = data ? dataDir(pkg) : cacheDir(pkg);
                if (data && replace) {
                    wipe(dir);
                }
                File out = new File(dir, rel(seg, 2));
                File par = out.getParentFile();
                if (par != null && !par.exists()) {
                    par.mkdirs();
                }
                java.io.InputStream in = zf.getInputStream(e);
                java.io.FileOutputStream os = new java.io.FileOutputStream(out);
                int r;
                while ((r = in.read(buf)) > 0) {
                    os.write(buf, 0, r);
                    bytes += r;
                }
                os.close();
                in.close();
                files++;
                if (cb != null && (++tick % 16) == 0) {
                    cb.at(pkg, tick);
                }
            }
            if (onlyPkg == null) {
                java.util.zip.ZipEntry ke = zf.getEntry("kv.json");
                if (ke != null) {
                    applyKv(zf, ke, !replace);
                }
            }
            applyAppKv(zf, zf.getEntry("appkv.json"), !replace, onlyPkg);
        } finally {
            zf.close();
        }
        int perms = 0;
        if (permsToo && gate != null) {
            BackupInfo bi = info;
            if (bi == null) {
                try {
                    bi = readBackup(zip);
                } catch (Throwable ignored) {
                }
            }
            if (bi != null) {
                for (Restore r : bi.items) {
                    if (onlyPkg != null && !onlyPkg.equals(r.pkg)) {
                        continue;
                    }
                    Spec sp = db.get(r.pkg);
                    if (sp == null) {
                        continue;
                    }
                    if (r.trusted) {
                        gate.setTrust(r.pkg, true);
                    }
                    for (String k : r.granted) {
                        if (!sp.perms.contains(k)) {
                            continue;
                        }
                        gate.set(r.pkg, k, true);
                        perms++;
                    }
                }
            }
        }
        String msg = "恢复完成：写入 " + files + " 个文件、" + (bytes / 1024) + " KB";
        if (made > 0) {
            msg += "，新增 " + made + " 个程序";
        }
        if (removed > 0) {
            msg += "，移除本机 " + removed + " 个备份中不存在的程序";
        }
        if (permsToo) {
            msg += "，重放 " + perms + " 项权限开关";
        }
        if (failed > 0) {
            msg += "；" + failed + " 个程序未能登记：" + joinBad(bad);
        }
        return msg;
    }

    private static String joinBad(java.util.List<String> l) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < l.size() && i < 3; i++) {
            if (i > 0) {
                b.append("、");
            }
            b.append(l.get(i));
        }
        if (l.size() > 3) {
            b.append(" 等");
        }
        return b.toString();
    }

    private static String rel(String[] seg, int from) {
        StringBuilder b = new StringBuilder();
        for (int i = from; i < seg.length; i++) {
            if (i > from) {
                b.append('/');
            }
            b.append(seg[i]);
        }
        return b.toString();
    }

    private void applyAppKv(java.util.zip.ZipFile zf, java.util.zip.ZipEntry je, boolean onlyMissing, String onlyPkg) throws Exception {
        if (je == null) {
            return;
        }
        String json = readAll(zf.getInputStream(je));
        org.json.JSONObject o = new org.json.JSONObject(json);
        java.util.Iterator<String> pi = o.keys();
        while (pi.hasNext()) {
            String pkg = pi.next();
            if (onlyPkg != null && !onlyPkg.equals(pkg)) {
                continue;
            }
            if (db.get(pkg) == null) {
                continue;
            }
            org.json.JSONObject m = o.optJSONObject(pkg);
            if (m == null) {
                continue;
            }
            java.util.Iterator<String> ki = m.keys();
            while (ki.hasNext()) {
                String k = ki.next();
                if (onlyMissing && db.appKvGet(pkg, k) != null) {
                    continue;
                }
                db.appKvSet(pkg, k, m.optString(k, ""));
            }
        }
    }

    private void applyKv(java.util.zip.ZipFile zf, java.util.zip.ZipEntry ke, boolean onlyMissing) throws Exception {
        String json = readAll(zf.getInputStream(ke));
        org.json.JSONObject o = new org.json.JSONObject(json);
        java.util.Iterator<String> it = o.keys();
        while (it.hasNext()) {
            String k = it.next();
            if (k == null || k.startsWith(KV_SKIP) || k.equals("boot") || k.startsWith("fail")) {
                continue;
            }
            if (onlyMissing && db.kv(k, null) != null) {
                continue;
            }
            db.put(k, o.optString(k, ""));
        }
    }

    private static String readAll(java.io.InputStream in) throws Exception {
        java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
        byte[] b = new byte[8192];
        int n;
        while ((n = in.read(b)) > 0) {
            bo.write(b, 0, n);
        }
        in.close();
        return new String(bo.toByteArray(), "UTF-8");
    }

    private class JSONArrayLike {
        private final StringBuilder sb = new StringBuilder("{\"host\":\"lizard-kq-framework\",\"created\":\"" + new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.US).format(new java.util.Date()) + "\",\"items\":[");

        void add(Spec s) {
            if (sb.charAt(sb.length() - 1) != '[') {
                sb.append(',');
            }
            sb.append("{\"pkg\":\"").append(k(s.id)).append("\",\"name\":\"").append(k(s.name)).append("\",\"version\":\"").append(k(s.version)).append("\",\"vcode\":").append(s.vcode).append(",\"perms\":[");
            for (int i = 0; i < s.perms.size(); i++) {
                if (i > 0) {
                    sb.append(',');
                }
                sb.append('"').append(k(s.perms.get(i))).append('"');
            }
            sb.append("],\"granted\":[");
            java.util.Map<String, Boolean> gm = gate == null ? null : gate.map(s.id);
            boolean first = true;
            if (gm != null) {
                for (java.util.Map.Entry<String, Boolean> e : gm.entrySet()) {
                    if (e.getValue() == null || !e.getValue()) {
                        continue;
                    }
                    if (!first) {
                        sb.append(',');
                    }
                    first = false;
                    sb.append('"').append(k(e.getKey())).append('"');
                }
            }
            sb.append("],\"trusted\":").append(gate != null && gate.trusted(s.id));
        }

        String json() {
            return sb.toString() + "]}";
        }

        private String k(String v) {
            if (v == null) {
                return "";
            }
            return v.replace("\\", "\\\\").replace("\"", "\\\"");
        }
    }

    private int zip(File base, String prefix, ZipOutputStream zo) throws Exception {
        if (!base.exists()) {
            return 0;
        }
        File[] cs = base.listFiles();
        if (cs == null) {
            return 0;
        }
        int n = 0;
        byte[] buf = new byte[32768];
        for (File f : cs) {
            String arc = prefix + "/" + f.getName();
            if (f.isDirectory()) {
                n += zip(f, arc, zo);
                continue;
            }
            ZipEntry e = new ZipEntry(arc);
            e.setTime(0);
            zo.putNextEntry(e);
            java.io.FileInputStream in = new java.io.FileInputStream(f);
            int r;
            while ((r = in.read(buf)) > 0) {
                zo.write(buf, 0, r);
            }
            in.close();
            zo.closeEntry();
            n++;
        }
        return n;
    }

    private void wipe(File f) {
        File[] cs = f.listFiles();
        if (cs != null) {
            for (File x : cs) {
                wipe(x);
            }
        }
        f.delete();
    }
}
