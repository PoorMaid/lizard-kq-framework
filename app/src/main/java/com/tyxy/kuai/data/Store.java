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

        public long total() {
            return data + cache;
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
            l.add(row(s));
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
            File d = dataDir(s.id);
            n += zip(d, "data/" + s.id, zo);
            File cd = cacheDir(s.id);
            if (cd.exists()) {
                n += zip(cd, "cache/" + s.id, zo);
            }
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
        os.close();
        return "已备份 " + n + " 个文件到所选目录：" + name;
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
                if (!n.startsWith("data/") && !n.startsWith("cache/")) {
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
        return restore(zip, info, permsToo, null);
    }

    public String restore(File zip, BackupInfo info, boolean permsToo, Cb cb) throws Exception {
        if (info == null) {
            throw new Exception("先读取备份清单");
        }
        long bytes = 0;
        int files = 0;
        int done = 0;
        int skip = 0;
        int perms = 0;
        java.util.zip.ZipFile zf = new java.util.zip.ZipFile(zip);
        try {
            java.util.Enumeration<? extends java.util.zip.ZipEntry> en = zf.entries();
            byte[] buf = new byte[32768];
            int tick = 0;
            while (en.hasMoreElements()) {
                java.util.zip.ZipEntry e = en.nextElement();
                if (e.isDirectory()) {
                    continue;
                }
                String n = e.getName();
                if (n.contains("..") || n.startsWith("/")) {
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
                if (db.get(pkg) == null) {
                    skip++;
                    continue;
                }
                File dir = data ? dataDir(pkg) : cacheDir(pkg);
                StringBuilder rel = new StringBuilder();
                for (int i = 2; i < seg.length; i++) {
                    if (i > 2) {
                        rel.append('/');
                    }
                    rel.append(seg[i]);
                }
                File out = new File(dir, rel.toString());
                File p = out.getParentFile();
                if (p != null && !p.exists()) {
                    p.mkdirs();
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
                    cb.at(rel.toString(), files);
                }
            }
        } finally {
            zf.close();
        }
        for (Restore r : info.items) {
            if (!r.installed) {
                continue;
            }
            done++;
            if (!permsToo || gate == null) {
                continue;
            }
            Spec sp = db.get(r.pkg);
            if (r.trusted) {
                gate.setTrust(r.pkg, true);
            }
            for (String k : r.granted) {
                if (sp == null || !sp.perms.contains(k)) {
                    continue;
                }
                gate.set(r.pkg, k, true);
                perms++;
            }
        }
        String msg = "恢复完成：写了 " + files + " 个文件、" + (bytes / 1024) + " KB，涉及 " + done + " 个已装程序";
        if (permsToo) {
            msg += "，重放 " + perms + " 项权限开关";
        }
        if (skip > 0) {
            msg += "；跳过 " + skip + " 个未安装程序的条目";
        }
        return msg;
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
