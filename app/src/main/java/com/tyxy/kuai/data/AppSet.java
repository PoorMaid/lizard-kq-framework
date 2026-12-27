package com.tyxy.kuai.data;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

public class AppSet {

    public static final int MAX_ITEMS = 60;

    public static class Item {
        public File file;
        public String path;
        public Installer.Preview pv;
        public boolean on = true;
        public String error = "";
    }

    public static List<String> names(File zip) {
        List<String> out = new ArrayList<>();
        ZipFile zf = null;
        try {
            zf = new ZipFile(zip);
            Enumeration<? extends ZipEntry> en = zf.entries();
            while (en.hasMoreElements()) {
                ZipEntry e = en.nextElement();
                if (e.isDirectory()) {
                    continue;
                }
                String n = e.getName();
                if (n.startsWith("__MACOSX/") || n.contains("/.")) {
                    continue;
                }
                if (n.toLowerCase().endsWith(".kqpg")) {
                    out.add(n);
                    if (out.size() >= MAX_ITEMS) {
                        break;
                    }
                }
            }
        } catch (Throwable ignored) {
        } finally {
            close(zf);
        }
        return out;
    }

    public static boolean hasRootManifest(File zip) {
        ZipFile zf = null;
        try {
            zf = new ZipFile(zip);
            return zf.getEntry("manifest.json") != null;
        } catch (Throwable t) {
            return false;
        } finally {
            close(zf);
        }
    }

    public static boolean isSet(File zip) {
        return !hasRootManifest(zip) && !names(zip).isEmpty();
    }

    public static List<Item> scan(File zip, Installer inst) {
        List<Item> out = new ArrayList<>();
        ZipFile zf = null;
        try {
            zf = new ZipFile(zip);
            Enumeration<? extends ZipEntry> en = zf.entries();
            while (en.hasMoreElements()) {
                ZipEntry e = en.nextElement();
                if (e.isDirectory()) {
                    continue;
                }
                String n = e.getName();
                if (n.startsWith("__MACOSX/") || n.contains("/.")) {
                    continue;
                }
                if (!n.toLowerCase().endsWith(".kqpg")) {
                    continue;
                }
                Item it = new Item();
                it.path = n;
                try {
                    it.file = extract(zf, e);
                    it.pv = inst.preview(it.file);
                } catch (Throwable t) {
                    it.error = (t.getMessage() == null ? "无法读取" : t.getMessage());
                    if (it.file != null) {
                        it.file.delete();
                        it.file = null;
                    }
                }
                out.add(it);
                if (out.size() >= MAX_ITEMS) {
                    break;
                }
            }
        } catch (Throwable ignored) {
        } finally {
            close(zf);
        }
        return out;
    }

    public static File extract(ZipFile zf, ZipEntry e) throws Exception {
        String base = e.getName();
        int i = base.lastIndexOf('/');
        if (i >= 0) {
            base = base.substring(i + 1);
        }
        File dir = new File(com.tyxy.kuai.KqApp.app.getCacheDir(), "bundle");
        if (!dir.exists()) {
            dir.mkdirs();
        }
        File out = new File(dir, System.currentTimeMillis() + "_" + base);
        InputStream in = zf.getInputStream(e);
        FileOutputStream fo = new FileOutputStream(out);
        byte[] buf = new byte[8192];
        long total = 0;
        int r;
        while ((r = in.read(buf)) > 0) {
            total += r;
            if (total > 256L * 1024 * 1024) {
                throw new Exception("单个包超过 256MB");
            }
            fo.write(buf, 0, r);
        }
        try {
            fo.close();
            in.close();
        } catch (Throwable ignored) {
        }
        return out;
    }

    private static void close(ZipFile zf) {
        if (zf != null) {
            try {
                zf.close();
            } catch (Throwable ignored) {
            }
        }
    }
}
