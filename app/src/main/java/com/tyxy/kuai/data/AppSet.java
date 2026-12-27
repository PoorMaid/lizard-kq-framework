package com.tyxy.kuai.data;

import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import java.security.MessageDigest;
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

    public static class Sig {
        public boolean present;
        public boolean valid;
        public String key = "";
        public String hash = "";
        public int count;
        public int members;
        public String reason = "";

        public String label() {
            if (!present) {
                return "集合未签名";
            }
            if (!valid) {
                return "集合签名异常";
            }
            return "集合已签名 · " + key;
        }
    }

    public static Sig verify(File zip) {
        Sig st = new Sig();
        ZipFile zf = null;
        try {
            zf = new ZipFile(zip);
            ZipEntry se = zf.getEntry("kq-set.json");
            JSONObject man = null;
            if (se != null) {
                st.present = true;
                man = new JSONObject(readAll(zf.getInputStream(se)));
                st.key = man.optString("key", "");
                st.hash = man.optString("h", "").toLowerCase();
                st.count = man.optInt("count", -1);
            }
            List<String> lines = new ArrayList<>();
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
                lines.add(n + "|" + sha256(zf.getInputStream(e)));
            }
            st.members = lines.size();
            if (!st.present) {
                return st;
            }
            if (!Sign.known(st.key)) {
                st.reason = "集合签名用了框架不认识的密钥 " + st.key;
                return st;
            }
            if (st.count != st.members) {
                st.reason = "集合清单声明 " + st.count + " 个包，实际 " + st.members + " 个，可能被增删过";
                return st;
            }
            java.util.Collections.sort(lines);
            StringBuilder b = new StringBuilder();
            b.append("kqp-set/1\n");
            b.append("count=").append(st.members).append('\n');
            for (String l : lines) {
                b.append(l).append('\n');
            }
            String h = Sign.hmacHex(b.toString(), st.key);
            if (h.equalsIgnoreCase(st.hash)) {
                st.valid = true;
                st.hash = h;
            } else {
                st.reason = "集合签名对不上：成员包被替换过，或这份集合不是用它声明的密钥签的";
            }
        } catch (Throwable t) {
            st.reason = "读集合签名时出错：" + (t.getMessage() == null ? "未知原因" : t.getMessage());
        } finally {
            close(zf);
        }
        return st;
    }

    private static String readAll(InputStream in) throws Exception {
        java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
        byte[] b = new byte[8192];
        int n;
        while ((n = in.read(b)) > 0) {
            bo.write(b, 0, n);
        }
        in.close();
        return new String(bo.toByteArray(), "UTF-8");
    }

    private static String sha256(InputStream in) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        byte[] b = new byte[32768];
        int n;
        while ((n = in.read(b)) > 0) {
            md.update(b, 0, n);
        }
        in.close();
        return Sign.hex(md.digest());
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
