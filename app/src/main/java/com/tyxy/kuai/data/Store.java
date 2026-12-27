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

    public Store(Context c, Installer inst, Db db) {
        this.c = c.getApplicationContext();
        this.inst = inst;
        this.db = db;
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
        return mk(new File(new File(c.getCacheDir(), "pg"), pkg));
    }

    public File shareDir() {
        return mk(new File(c.getFilesDir(), "shared"));
    }

    public File tmpDir() {
        return mk(new File(c.getCacheDir(), "tmp"));
    }

    public File hostDir() {
        return mk(new File(c.getFilesDir(), "host"));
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
        r.cache = size(new File(new File(c.getCacheDir(), "pg"), s.id));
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
        return size(new File(c.getFilesDir(), "data")) + size(new File(c.getFilesDir(), "kqp"));
    }

    public long cacheTotal() {
        return size(new File(c.getCacheDir(), "pg"));
    }

    public long free() {
        return c.getFilesDir().getUsableSpace();
    }

    public void clearCache(String pkg) {
        wipe(mk(new File(new File(c.getCacheDir(), "pg"), pkg)));
    }

    public void clearCacheAll() {
        wipe(mk(new File(c.getCacheDir(), "pg")));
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
            if (f.isFile() && f.lastModified() < edge) {
                if (f.delete()) {
                    n++;
                }
            }
        }
        wipe(mk(new File(c.getCacheDir(), "tmp")));
        return n;
    }

    public List<File> orphans() {
        List<File> l = new ArrayList<>();
        List<String> live = new ArrayList<>();
        for (Spec s : db.apps()) {
            live.add(s.id);
        }
        File data = new File(c.getFilesDir(), "data");
        File[] ds = data.listFiles();
        if (ds != null) {
            for (File f : ds) {
                if (f.isDirectory() && !live.contains(f.getName())) {
                    l.add(f);
                }
            }
        }
        File pg = new File(c.getCacheDir(), "pg");
        File[] cs = pg.listFiles();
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

    public String backup(Uri tree, String name) throws Exception {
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
        for (Spec s : db.apps()) {
            meta.add(s);
            File d = dataDir(s.id);
            n += zip(d, "data/" + s.id, zo);
            File cd = new File(new File(c.getCacheDir(), "pg"), s.id);
            if (cd.exists()) {
                n += zip(cd, "cache/" + s.id, zo);
            }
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

    private static class JSONArrayLike {
        private final StringBuilder sb = new StringBuilder("{\"host\":\"lizard-kq-framework\",\"items\":[");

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
            sb.append("]}");
        }

        String json() {
            return sb.toString() + "]}";
        }

        private static String k(String v) {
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
