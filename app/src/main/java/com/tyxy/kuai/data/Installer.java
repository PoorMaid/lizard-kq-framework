package com.tyxy.kuai.data;

import android.content.Context;
import android.net.Uri;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

public class Installer {

    public static class Result {
        public Spec spec;
        public List<String> warn = new ArrayList<>();
        public boolean update;
    }

    private final Context c;
    private final Db db;

    public Installer(Context c, Db db) {
        this.c = c;
        this.db = db;
    }

    public File root() {
        File f = new File(c.getFilesDir(), "kqp");
        if (!f.exists()) {
            f.mkdirs();
        }
        return f;
    }

    public File dataDir(String pkg) {
        File f = new File(c.getFilesDir(), "data/" + pkg);
        if (!f.exists()) {
            f.mkdirs();
        }
        return f;
    }

    public Result install(File zip) throws Exception {
        if (zip == null || !zip.exists()) {
            throw new Exception("安装包不存在");
        }
        if (zip.length() > 256L * 1024 * 1024) {
            throw new Exception("安装包超过 256MB");
        }
        ZipFile zf = new ZipFile(zip);
        String manName = findManifest(zf);
        if (manName == null) {
            zf.close();
            throw new Exception("包内缺少 manifest.json（必须放在压缩包根目录）");
        }
        ZipEntry me = zf.getEntry(manName);
        if (me.getSize() > 256 * 1024) {
            zf.close();
            throw new Exception("manifest.json 过大");
        }
        String json = readAll(zf.getInputStream(me));
        Parser.Result pr = Parser.parse(json);
        Spec s = pr.spec;
        String base = manName.length() > "manifest.json".length() ? manName.substring(0, manName.length() - "manifest.json".length()) : "";
        String entryPath = base + s.entry;
        if (s.type.equals("web")) {
            if (zf.getEntry(entryPath) == null) {
                zf.close();
                throw new Exception("入口页面不存在：" + s.entry);
            }
        } else {
            if (zf.getEntry(base + "classes.dex") == null) {
                zf.close();
                throw new Exception("原生快程序缺少 classes.dex");
            }
        }
        Spec old = db.get(s.id);
        boolean update = old != null;
        if (old != null && s.vcode < old.vcode) {
            zf.close();
            throw new Exception("新包版本号 " + s.vcode + " 低于已安装的 " + old.vcode);
        }
        long now = System.currentTimeMillis();
        File dir = new File(root(), s.id + "/v" + s.vcode + "_" + now);
        if (!dir.mkdirs()) {
            zf.close();
            throw new Exception("无法创建安装目录");
        }
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        long total = 0;
        Enumeration<? extends ZipEntry> en = zf.entries();
        byte[] buf = new byte[32768];
        while (en.hasMoreElements()) {
            ZipEntry e = en.nextElement();
            String name = e.getName();
            if (name.contains("..") || name.startsWith("/")) {
                zf.close();
                rm(dir);
                throw new Exception("包内路径非法：" + name);
            }
            if (e.isDirectory()) {
                continue;
            }
            File out = new File(dir, name);
            File p = out.getParentFile();
            if (p != null && !p.exists()) {
                p.mkdirs();
            }
            InputStream in = zf.getInputStream(e);
            OutputStream os = new FileOutputStream(out);
            int n;
            while ((n = in.read(buf)) > 0) {
                os.write(buf, 0, n);
                md.update(buf, 0, n);
                total += n;
                if (total > 512L * 1024 * 1024) {
                    os.close();
                    in.close();
                    zf.close();
                    rm(dir);
                    throw new Exception("解包后体积过大");
                }
            }
            os.close();
            in.close();
        }
        zf.close();
        s.dir = dir.getAbsolutePath();
        s.size = total;
        s.sha = hex(md.digest());
        s.installed = now;
        s.enabled = true;
        s.raw = json;
        db.save(s);
        if (old != null && old.dir != null && !old.dir.equals(s.dir)) {
            rm(new File(old.dir));
        }
        Result r = new Result();
        r.spec = s;
        r.warn = pr.warn;
        r.update = update;
        return r;
    }

    public Result installUri(Uri uri) throws Exception {
        File tmp = new File(c.getCacheDir(), "import_" + System.currentTimeMillis() + ".kqpg");
        InputStream in = c.getContentResolver().openInputStream(uri);
        if (in == null) {
            throw new Exception("无法读取文件");
        }
        FileOutputStream os = new FileOutputStream(tmp);
        byte[] b = new byte[32768];
        int n;
        while ((n = in.read(b)) > 0) {
            os.write(b, 0, n);
        }
        os.close();
        in.close();
        try {
            return install(tmp);
        } finally {
            tmp.delete();
        }
    }

    public Result installAsset(String name) throws Exception {
        File tmp = new File(c.getCacheDir(), "asset_" + System.currentTimeMillis() + ".kqpg");
        InputStream in = c.getAssets().open(name);
        FileOutputStream os = new FileOutputStream(tmp);
        byte[] b = new byte[32768];
        int n;
        while ((n = in.read(b)) > 0) {
            os.write(b, 0, n);
        }
        os.close();
        in.close();
        try {
            return install(tmp);
        } finally {
            tmp.delete();
        }
    }

    public void uninstall(String pkg) {
        Spec s = db.get(pkg);
        if (s != null && s.dir != null) {
            rm(new File(s.dir));
        }
        db.remove(pkg);
        rm(new File(c.getFilesDir(), "data/" + pkg));
    }

    public List<Spec> list() {
        return db.apps();
    }

    private String findManifest(ZipFile zf) {
        if (zf.getEntry("manifest.json") != null) {
            return "manifest.json";
        }
        Enumeration<? extends ZipEntry> en = zf.entries();
        String best = null;
        int depth = 9;
        while (en.hasMoreElements()) {
            ZipEntry e = en.nextElement();
            String n = e.getName();
            if (n.endsWith("manifest.json")) {
                int d = n.split("/").length;
                if (d < depth) {
                    depth = d;
                    best = n;
                }
            }
        }
        return best;
    }

    private String readAll(InputStream in) throws IOException {
        java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
        byte[] b = new byte[8192];
        int n;
        while ((n = in.read(b)) > 0) {
            bo.write(b, 0, n);
        }
        in.close();
        return new String(bo.toByteArray(), "UTF-8");
    }

    private static String hex(byte[] b) {
        StringBuilder s = new StringBuilder();
        for (byte x : b) {
            s.append(String.format("%02x", x));
        }
        return s.toString();
    }

    public static void rm(File f) {
        if (f == null || !f.exists()) {
            return;
        }
        File[] cs = f.listFiles();
        if (cs != null) {
            for (File x : cs) {
                rm(x);
            }
        }
        f.delete();
    }
}
