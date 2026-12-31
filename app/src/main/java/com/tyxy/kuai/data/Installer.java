package com.tyxy.kuai.data;

import android.content.Context;
import android.net.Uri;

import com.tyxy.kuai.perm.Catalog;
import com.tyxy.kuai.perm.PermDef;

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
        return Paths.kqp(c);
    }

    public File dataDir(String pkg) {
        return Paths.dataOf(c, pkg);
    }

    public boolean has(String pkg) {
        try {
            return pkg != null && db.get(pkg) != null;
        } catch (Throwable t) {
            return false;
        }
    }

    public Result registerDir(File dir) throws Exception {
        if (dir == null || !dir.isDirectory()) {
            throw new Exception("程序目录不存在");
        }
        String base = root().getCanonicalPath();
        String me = dir.getCanonicalPath();
        if (!me.startsWith(base)) {
            throw new Exception("只能登记框架自己目录下的程序");
        }
        File man = new File(dir, "manifest.json");
        if (!man.isFile()) {
            throw new Exception("目录里没有 manifest.json");
        }
        java.io.FileInputStream in = new java.io.FileInputStream(man);
        String json = readAll(in);
        in.close();
        Parser.Result pr = Parser.parse(json);
        Spec s = pr.spec;
        if (db.get(s.id) != null) {
            throw new Exception("已经装过 " + s.id + "，换一个包名");
        }
        if (s.type.equals("web")) {
            if (!s.external() && !new File(dir, s.entry).isFile()) {
                throw new Exception("入口页面不存在：" + s.entry);
            }
        } else if (!new File(dir, "classes.dex").isFile()) {
            throw new Exception("原生程序缺少 classes.dex，先在电脑上编译");
        }
        s.dir = dir.getAbsolutePath();
        s.size = size(dir);
        s.sha = fingerprint(dir);
        s.installed = System.currentTimeMillis();
        s.enabled = true;
        s.raw = json;
        db.save(s);
        try {
            com.tyxy.kuai.KqApp.app.gate.seedDefaults(s.id);
        } catch (Throwable ignored) {
        }
        Result r = new Result();
        r.spec = s;
        r.warn = pr.warn;
        r.update = false;
        return r;
    }

    public static String fingerprint(File dir) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            java.util.ArrayList<String> names = new java.util.ArrayList<>();
            collect(dir, "", names);
            java.util.Collections.sort(names);
            byte[] buf = new byte[32768];
            for (String rel : names) {
                File f = new File(dir, rel);
                md.update(rel.getBytes("UTF-8"));
                md.update((byte) 0);
                long len = f.length();
                for (int i = 0; i < 8; i++) {
                    md.update((byte) ((len >>> (i * 8)) & 0xff));
                }
                java.io.FileInputStream in = new java.io.FileInputStream(f);
                int n;
                while ((n = in.read(buf)) > 0) {
                    md.update(buf, 0, n);
                }
                in.close();
            }
            return hex(md.digest());
        } catch (Throwable t) {
            return "";
        }
    }

    private static void collect(File dir, String prefix, List<String> out) {
        File[] fs = dir.listFiles();
        if (fs == null) {
            return;
        }
        for (File f : fs) {
            String rel = prefix.length() == 0 ? f.getName() : prefix + "/" + f.getName();
            if (f.isDirectory()) {
                collect(f, rel, out);
            } else {
                out.add(rel);
            }
        }
    }

    public Result install(File zip) throws Exception {
        return install(zip, false);
    }

    public Result install(File zip, boolean replace) throws Exception {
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
            if (!s.external() && zf.getEntry(entryPath) == null) {
                zf.close();
                throw new Exception("入口页面不存在：" + s.entry);
            }
        } else {
            if (zf.getEntry(base + "classes.dex") == null) {
                zf.close();
                throw new Exception("原生快程序缺少 classes.dex");
            }
        }
        Sign.State st = Sign.verify(zip, s);
        if (st.present && !st.valid) {
            zf.close();
            throw new Sign.Mismatch("签名校验不通过：" + st.reason + "\n\n这个包可能被改动过，已拒绝安装。", st, null);
        }
        Spec old = db.get(s.id);
        boolean update = old != null;
        int code = Sign.decide(old, st);
        if (code == Sign.UNSIGNED_LATER && !replace) {
            zf.close();
            throw new Sign.Mismatch(Sign.explain(code, old, st), st, old);
        }
        if (code == Sign.MISMATCH && !replace) {
            zf.close();
            throw new Sign.Mismatch(Sign.explain(code, old, st), st, old);
        }
        if (code == Sign.MISMATCH && replace && old != null) {
            if (old.dir != null) {
                rm(new File(old.dir));
            }
            db.remove(s.id);
            update = false;
        }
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
        s.sigKey = st.key;
        s.sigHash = st.hash;
        s.raw = json;
        db.save(s);
        if (old != null && old.dir != null && !old.dir.equals(s.dir)) {
            rm(new File(old.dir));
        }
        File fam = new File(root(), s.id);
        File[] vs = fam.listFiles();
        if (vs != null) {
            for (File v : vs) {
                if (v.isDirectory() && !v.getAbsolutePath().equals(s.dir)) {
                    rm(v);
                }
            }
        }
        Result r = new Result();
        r.spec = s;
        r.warn = pr.warn;
        r.update = update;
        return r;
    }

    public static class Preview {
        public Spec spec;
        public boolean update;
        public long size;
        public int high;
        public Sign.State sig;
        public int sigCode;
        public String sigNote = "";
    }

    public static boolean sigBlocked(Preview pv) {
        return pv != null && pv.sig != null && pv.sig.present && !pv.sig.valid;
    }

    public static boolean sigConflict(Preview pv) {
        return pv != null && pv.sigCode == Sign.MISMATCH && pv.sig != null && pv.sig.valid;
    }

    public File stageUri(Uri uri) throws Exception {
        File tmp = new File(Paths.tmp(c), "import_" + System.currentTimeMillis() + ".kqpg");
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
        return tmp;
    }

    public File stageUrl(String url) throws Exception {
        if (!url.startsWith("https://") && !url.startsWith("http://")) {
            throw new Exception("只支持 http/https 链接");
        }
        File tmp = new File(Paths.tmp(c), "dl-" + System.currentTimeMillis() + ".kqpg");
        java.net.HttpURLConnection h = (java.net.HttpURLConnection) new java.net.URL(url).openConnection();
        h.setConnectTimeout(15000);
        h.setReadTimeout(30000);
        h.setInstanceFollowRedirects(true);
        int code = h.getResponseCode();
        if (code != 200) {
            h.disconnect();
            throw new Exception("下载失败 HTTP " + code);
        }
        long len = h.getContentLength();
        if (len > 256L * 1024 * 1024) {
            h.disconnect();
            throw new Exception("文件超过 256MB");
        }
        java.io.InputStream in = h.getInputStream();
        java.io.OutputStream os = new java.io.FileOutputStream(tmp);
        byte[] buf = new byte[32768];
        long total = 0;
        int n;
        while ((n = in.read(buf)) > 0) {
            os.write(buf, 0, n);
            total += n;
            if (total > 256L * 1024 * 1024) {
                os.close();
                in.close();
                h.disconnect();
                tmp.delete();
                throw new Exception("下载超过 256MB");
            }
        }
        os.close();
        in.close();
        h.disconnect();
        return tmp;
    }

    public static String assetPath(String path) {
        if (path == null) {
            return "";
        }
        if (path.startsWith("kqpg/")) {
            return "official/pkgs/" + path.substring(5);
        }
        return path;
    }

    public File stageAsset(String path) throws Exception {
        if (path == null || path.length() == 0) {
            throw new Exception("内置程序路径为空");
        }
        path = assetPath(path);
        File tmp = new File(Paths.tmp(c), "asset-" + System.currentTimeMillis() + ".kqpg");
        InputStream in = null;
        FileOutputStream os = null;
        try {
            in = c.getAssets().open(path);
            os = new FileOutputStream(tmp);
            byte[] b = new byte[32768];
            long total = 0;
            int n;
            while ((n = in.read(b)) > 0) {
                os.write(b, 0, n);
                total += n;
                if (total > 256L * 1024 * 1024) {
                    throw new Exception("内置程序超过 256MB");
                }
            }
            os.flush();
            return tmp;
        } catch (java.io.IOException e) {
            tmp.delete();
            throw new Exception("内置程序缺失：" + path);
        } finally {
            try {
                if (os != null) {
                    os.close();
                }
            } catch (Throwable ignored) {
            }
            try {
                if (in != null) {
                    in.close();
                }
            } catch (Throwable ignored) {
            }
        }
    }

    public Preview preview(File zip) throws Exception {
        if (zip == null || !zip.exists()) {
            throw new Exception("安装包不存在");
        }
        ZipFile zf = new ZipFile(zip);
        try {
            String manName = findManifest(zf);
            if (manName == null) {
                throw new Exception("包内缺少 manifest.json（必须放在压缩包根目录）");
            }
            ZipEntry me = zf.getEntry(manName);
            if (me.getSize() > 256 * 1024) {
                throw new Exception("manifest.json 过大");
            }
            String json = readAll(zf.getInputStream(me));
            Parser.Result pr = Parser.parse(json);
            Preview pv = new Preview();
            pv.spec = pr.spec;
            pv.size = zip.length();
            Spec oldSpec = db.get(pr.spec.id);
            pv.update = oldSpec != null;
            pv.sig = Sign.verify(zip, pr.spec);
            pv.sigCode = Sign.decide(oldSpec, pv.sig);
            pv.sigNote = Sign.explain(pv.sigCode, oldSpec, pv.sig);
            for (String k : pr.spec.perms) {
                PermDef d = Catalog.byKey(k);
                if (d != null && d.level >= 2) {
                    pv.high++;
                }
            }
            return pv;
        } finally {
            zf.close();
        }
    }

    public Result installUri(Uri uri) throws Exception {
        File tmp = new File(Paths.tmp(c), "import_" + System.currentTimeMillis() + ".kqpg");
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

    public Result installUrl(String url) throws Exception {
        File tmp = stageUrl(url);
        try {
            return install(tmp);
        } finally {
            tmp.delete();
        }
    }

    public File exportPackage(String pkg) throws Exception {
        Spec s = db.get(pkg);
        if (s == null || s.dir == null) {
            throw new Exception("程序不存在");
        }
        File outDir = new File(c.getExternalFilesDir(null), "export");
        outDir.mkdirs();
        File out = new File(outDir, pkg + "-" + s.version + ".kqpg");
        java.util.zip.ZipOutputStream zo = new java.util.zip.ZipOutputStream(new java.io.BufferedOutputStream(new java.io.FileOutputStream(out)));
        try {
            zip(new File(s.dir), new File(s.dir), zo);
        } finally {
            zo.close();
        }
        return out;
    }

    public void uninstall(String pkg) {
        Spec s = db.get(pkg);
        if (s != null && s.dir != null) {
            rm(new File(s.dir));
        }
        db.remove(pkg);
        rm(Paths.dataPath(c, pkg));
        rm(Paths.cachePath(c, pkg));
        db.appKvClear(pkg);
        db.put("wclear:" + pkg, "1");
    }

    public long dataSize(String pkg) {
        return size(dataDir(pkg));
    }

    public long cacheSize(String pkg) {
        return size(Paths.cachePath(c, pkg));
    }

    public void clearData(String pkg) {
        File d = dataDir(pkg);
        File[] cs = d.listFiles();
        if (cs != null) {
            for (File x : cs) {
                rm(x);
            }
        }
        rm(Paths.cachePath(c, pkg));
        db.put("wclear:" + pkg, "1");
    }

    public void clearCache(String pkg) {
        rm(Paths.cachePath(c, pkg));
        db.put("wclear:" + pkg, "1");
    }

    public File exportData(String pkg) throws Exception {
        File src = dataDir(pkg);
        if (!src.exists()) {
            src.mkdirs();
        }
        File outDir = new File(c.getExternalFilesDir(null), "export");
        outDir.mkdirs();
        File out = new File(outDir, pkg + "-" + System.currentTimeMillis() + ".zip");
        java.util.zip.ZipOutputStream zo = new java.util.zip.ZipOutputStream(new java.io.BufferedOutputStream(new java.io.FileOutputStream(out)));
        try {
            zip(src, src, zo);
        } finally {
            zo.close();
        }
        return out;
    }

    private void zip(File base, File f, java.util.zip.ZipOutputStream zo) throws Exception {
        File[] cs = f.listFiles();
        if (cs == null) {
            return;
        }
        byte[] buf = new byte[8192];
        for (File x : cs) {
            if (x.isDirectory()) {
                zip(base, x, zo);
                continue;
            }
            String name = base.toURI().relativize(x.toURI()).getPath();
            zo.putNextEntry(new java.util.zip.ZipEntry(name));
            java.io.FileInputStream in = new java.io.FileInputStream(x);
            int n;
            while ((n = in.read(buf)) > 0) {
                zo.write(buf, 0, n);
            }
            in.close();
            zo.closeEntry();
        }
    }

    public static long size(File f) {
        if (f == null || !f.exists()) {
            return 0;
        }
        if (f.isFile()) {
            return f.length();
        }
        long s = 0;
        File[] cs = f.listFiles();
        if (cs != null) {
            for (File x : cs) {
                s += size(x);
            }
        }
        return s;
    }

    public List<Spec> list() {
        return db.apps();
    }

    public boolean isKqpg(File f) {
        if (f == null || !f.isFile() || f.length() < 64) {
            return false;
        }
        ZipFile zf = null;
        try {
            zf = new ZipFile(f);
            return findManifest(zf) != null;
        } catch (Throwable t) {
            return false;
        } finally {
            if (zf != null) {
                try {
                    zf.close();
                } catch (Throwable ignored) {
                }
            }
        }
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
