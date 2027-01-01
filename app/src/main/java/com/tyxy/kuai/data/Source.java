package com.tyxy.kuai.data;

import android.content.Context;

import com.tyxy.kuai.KqApp;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public final class Source {

    public static final long MAX_BYTES = 2L * 1024 * 1024;
    public static final String BUILTIN = "asset://official/index.json";
    public static final long STALE_MS = 6L * 3600 * 1000;

    public static class Entry {
        public String pkg = "";
        public String name = "";
        public String version = "1.0.0";
        public int vcode = 1;
        public long size;
        public String sha = "";
        public String url = "";
        public String note = "";
        public String category = "";
        public String author = "";
        public String from = "";
        public boolean builtin;
        public final List<String> mirror = new ArrayList<>();

        public List<String> urls() {
            List<String> out = new ArrayList<>();
            if (url != null && url.length() > 0) {
                out.add(url);
            }
            for (int i = 0; i < mirror.size(); i++) {
                String m = mirror.get(i);
                if (m != null && m.length() > 0 && !out.contains(m)) {
                    out.add(m);
                }
            }
            return out;
        }

        public String sizeText() {
            if (size <= 0) {
                return "";
            }
            if (size < 1024) {
                return size + " B";
            }
            if (size < 1024 * 1024) {
                return (size / 1024) + " KB";
            }
            return String.format(java.util.Locale.US, "%.1f MB", size / 1048576.0);
        }
    }

    public static class Src {
        public String url = "";
        public String name = "";
        public String updated = "";
        public String note = "";
        public boolean ok;
        public String err = "";
        public int count;
        public long at;
        public long fetched;
        public boolean builtin;
        public final List<Entry> items = new ArrayList<>();

        public String label() {
            return name == null || name.length() == 0 ? url : name;
        }
    }

    public static class State {
        public final List<Src> sources = new ArrayList<>();
        public final List<Entry> items = new ArrayList<>();
        public int failed;
        public long at;

        public String updatedText() {
            if (at <= 0) {
                return "尚未刷新";
            }
            return Reg.clock(at);
        }
    }

    private Source() {
    }

    public static boolean builtin(String url) {
        return url != null && url.startsWith("asset://");
    }

    public static List<String> all(Context c) {
        List<String> out = new ArrayList<String>();
        out.add(BUILTIN);
        List<String> user = Reg.sources();
        for (int i = 0; i < user.size(); i++) {
            String u = user.get(i);
            if (u != null && u.length() > 0 && !out.contains(u)) {
                out.add(u);
            }
        }
        return out;
    }

    public static File dir(Context c) {
        File d = new File(c.getFilesDir(), "source");
        if (!d.exists()) {
            d.mkdirs();
        }
        return d;
    }

    public static File cache(Context c, String url) {
        return new File(dir(c), Hash.bytes((url == null ? "" : url).getBytes()) + ".json");
    }

    public static State cached(Context c) {
        State st = new State();
        List<String> urls = all(c);
        for (int i = 0; i < urls.size(); i++) {
            Src s = new Src();
            s.url = urls.get(i);
            s.builtin = builtin(s.url);
            try {
                String json = s.builtin ? fetch(s.url) : read(cache(c, s.url));
                if (json == null || json.length() == 0) {
                    s.err = "尚未拉取";
                    st.failed++;
                    st.sources.add(s);
                    continue;
                }
                fill(s, json);
                s.ok = true;
                s.fetched = cache(c, s.url).lastModified();
                for (int k = 0; k < s.items.size(); k++) {
                    st.items.add(s.items.get(k));
                }
            } catch (Throwable t) {
                s.err = t.getMessage() == null ? "解析失败" : t.getMessage();
                st.failed++;
            }
            st.sources.add(s);
        }
        st.at = Reg.num("src:at");
        return st;
    }

    public static State refresh(Context c) {
        State st = new State();
        List<String> urls = all(c);
        long now = System.currentTimeMillis();
        for (int i = 0; i < urls.size(); i++) {
            Src s = new Src();
            s.url = urls.get(i);
            s.builtin = builtin(s.url);
            File f = cache(c, s.url);
            boolean fresh = !s.builtin && f.isFile() && now - f.lastModified() < STALE_MS;
            try {
                String json;
                if (s.builtin) {
                    json = fetch(s.url);
                    s.fetched = now;
                } else if (fresh) {
                    json = read(f);
                } else {
                    json = fetch(s.url);
                    write(f, json);
                }
                fill(s, json);
                s.ok = true;
                s.fetched = f.lastModified();
                for (int k = 0; k < s.items.size(); k++) {
                    st.items.add(s.items.get(k));
                }
            } catch (Throwable t) {
                String cache = (!s.builtin && f.isFile()) ? read(f) : null;
                s.err = t.getMessage() == null ? "拉取失败" : t.getMessage();
                if (cache != null && cache.length() > 0) {
                    try {
                        fill(s, cache);
                        s.ok = true;
                        s.err = s.err + "（显示上次缓存）";
                        s.fetched = f.lastModified();
                        for (int k = 0; k < s.items.size(); k++) {
                            st.items.add(s.items.get(k));
                        }
                    } catch (Throwable ignored) {
                    }
                }
                if (!s.ok) {
                    st.failed++;
                }
            }
            st.sources.add(s);
        }
        st.at = now;
        Reg.put("src:at", String.valueOf(now));
        List<Entry> ordered = Aligner.sorted(st.items);
        st.items.clear();
        st.items.addAll(ordered);
        return st;
    }

    private static void fill(Src s, String json) throws Exception {
        JSONObject o = new JSONObject(json);
        s.name = o.optString("name", s.url);
        s.updated = o.optString("updated", "");
        s.note = o.optString("note", "");
        JSONArray arr = o.optJSONArray("items");
        if (arr == null) {
            throw new Exception("索引缺少 items 数组");
        }
        for (int i = 0; i < arr.length(); i++) {
            JSONObject it = arr.optJSONObject(i);
            if (it == null) {
                continue;
            }
            Entry e = new Entry();
            e.pkg = it.optString("pkg", it.optString("id", ""));
            e.name = it.optString("name", e.pkg);
            e.version = it.optString("version", "1.0.0");
            e.vcode = it.optInt("vcode", 1);
            e.size = it.optLong("size", 0);
            e.sha = it.optString("sha256", "").trim();
            e.url = it.optString("url", "").trim();
            e.note = it.optString("note", "");
            e.category = it.optString("category", "");
            e.author = it.optString("author", "");
            e.from = s.url;
            e.builtin = s.builtin;
            JSONArray m = it.optJSONArray("mirror");
            if (m != null) {
                for (int k = 0; k < m.length(); k++) {
                    String u = m.optString(k, "");
                    if (u.length() > 0) {
                        e.mirror.add(u);
                    }
                }
            }
            if (e.pkg.length() == 0 || e.urls().isEmpty()) {
                continue;
            }
            s.items.add(e);
            s.count++;
        }
        scanBuiltin(s);
    }

    private static void scanBuiltin(Src s) {
        if (!s.builtin) {
            return;
        }
        java.util.HashSet<String> have = new java.util.HashSet<String>();
        for (int i = 0; i < s.items.size(); i++) {
            have.add(s.items.get(i).pkg);
        }
        String[] names;
        try {
            names = KqApp.app.getAssets().list("official/pkgs");
        } catch (Throwable t) {
            return;
        }
        if (names == null) {
            return;
        }
        java.util.Arrays.sort(names);
        for (int i = 0; i < names.length; i++) {
            String n = names[i];
            if (!n.endsWith(".kqpg")) {
                continue;
            }
            String pkg = n.substring(0, n.length() - 5);
            if (have.contains(pkg)) {
                continue;
            }
            Entry e = manifestOf("official/pkgs/" + n, pkg);
            if (e == null) {
                continue;
            }
            e.from = s.url;
            e.builtin = true;
            s.items.add(e);
            s.count++;
        }
    }

    private static final java.util.Map<String, Entry> MAN_CACHE = new java.util.concurrent.ConcurrentHashMap<String, Entry>();

    private static Entry copyOf(Entry e) {
        if (e == null) {
            return null;
        }
        Entry n = new Entry();
        n.pkg = e.pkg;
        n.name = e.name;
        n.version = e.version;
        n.vcode = e.vcode;
        n.category = e.category;
        n.author = e.author;
        n.note = e.note;
        n.url = e.url;
        n.size = e.size;
        n.sha = e.sha;
        n.from = e.from;
        n.builtin = e.builtin;
        return n;
    }

    private static Entry manifestOf(String asset, String pkg) {
        Entry hit = MAN_CACHE.get(asset);
        if (hit != null) {
            return copyOf(hit);
        }
        Entry got = manifestRead(asset, pkg);
        if (got != null) {
            MAN_CACHE.put(asset, copyOf(got));
        }
        return got;
    }

    private static Entry manifestRead(String asset, String pkg) {
        java.util.zip.ZipInputStream z = null;
        try {
            z = new java.util.zip.ZipInputStream(KqApp.app.getAssets().open(asset));
            java.util.zip.ZipEntry en;
            while ((en = z.getNextEntry()) != null) {
                if (!en.getName().endsWith("manifest.json")) {
                    continue;
                }
                java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
                byte[] b = new byte[8192];
                int k;
                while ((k = z.read(b)) > 0) {
                    bo.write(b, 0, k);
                }
                JSONObject it = new JSONObject(bo.toString("UTF-8"));
                Entry e = new Entry();
                e.pkg = it.optString("pkg", it.optString("id", pkg));
                e.name = it.optString("name", e.pkg);
                e.version = it.optString("version", "1.0.0");
                e.vcode = it.optInt("versionCode", it.optInt("vcode", 1));
                e.category = it.optString("category", "");
                e.author = it.optString("author", "");
                e.note = it.optString("desc", it.optString("note", ""));
                e.url = "asset://" + asset;
                return e;
            }
        } catch (Throwable t) {
        } finally {
            if (z != null) {
                try {
                    z.close();
                } catch (Throwable ignored) {
                }
            }
        }
        return null;
    }


    public static int hostVcode(Entry e) {
        if (e == null) {
            return 0;
        }
        Spec s = KqApp.app.db.get(e.pkg);
        if (s == null) {
            return 0;
        }
        String t = rawManifest(s);
        if (t.length() > 0) {
            try {
                int v = new JSONObject(t).optInt("versionCode", 0);
                if (v > 0) {
                    return v;
                }
            } catch (Throwable ignored) {
            }
        }
        return s.vcode;
    }

    public static String hostVersion(Entry e) {
        if (e == null) {
            return "";
        }
        Spec s = KqApp.app.db.get(e.pkg);
        if (s == null) {
            return "";
        }
        String t = rawManifest(s);
        if (t.length() > 0) {
            try {
                String v = new JSONObject(t).optString("version", "");
                if (v.length() > 0) {
                    return v;
                }
            } catch (Throwable ignored) {
            }
        }
        return s.version;
    }

    private static String rawManifest(Spec s) {
        if (s == null || s.dir == null) {
            return "";
        }
        java.io.File f = new java.io.File(s.dir, "manifest.json");
        if (!f.exists() || f.length() > 262144) {
            return "";
        }
        java.io.FileInputStream in = null;
        try {
            in = new java.io.FileInputStream(f);
            byte[] b = new byte[(int) f.length()];
            int off = 0;
            while (off < b.length) {
                int n = in.read(b, off, b.length - off);
                if (n < 0) {
                    break;
                }
                off += n;
            }
            return new String(b, 0, off, "UTF-8");
        } catch (Throwable t) {
            return "";
        } finally {
            try {
                if (in != null) {
                    in.close();
                }
            } catch (Throwable ignored) {
            }
        }
    }

    public static String status(Entry e) {
        if (e == null) {
            return "";
        }
        Spec s = KqApp.app.db.get(e.pkg);
        if (s == null) {
            return "未安装";
        }
        int hv = hostVcode(e);
        String hvs = hostVersion(e);
        if (e.vcode > hv) {
            return "已装 " + hvs + " · 可更新至 " + e.version;
        }
        if (e.vcode == hv) {
            return "已是最新";
        }
        return "已装 " + hvs + " · 高于来源";
    }

    public static boolean installed(Entry e) {
        return e != null && KqApp.app.db.get(e.pkg) != null;
    }

    public static File download(Entry e) throws Exception {
        List<String> urls = e.urls();
        StringBuilder err = new StringBuilder();
        for (int i = 0; i < urls.size(); i++) {
            File f = null;
            try {
                f = builtin(urls.get(i)) ? KqApp.app.installer.stageAsset(urls.get(i).substring("asset://".length())) : KqApp.app.installer.stageUrl(urls.get(i));
                if (e.sha.length() > 0) {
                    String got = Hash.file(f);
                    if (!got.equalsIgnoreCase(e.sha)) {
                        f.delete();
                        err.append("· ").append(i + 1).append(" 号地址指纹不一致\n");
                        continue;
                    }
                }
                if (e.size > 0 && f.length() != e.size) {
                    err.append("· ").append(i + 1).append(" 号地址大小不一致（").append(f.length()).append(" 字节）\n");
                    f.delete();
                    continue;
                }
                return f;
            } catch (Throwable t) {
                if (f != null) {
                    f.delete();
                }
                err.append("· ").append(i + 1).append(" 号地址：").append(t.getMessage() == null ? "下载失败" : t.getMessage()).append('\n');
            }
        }
        throw new Exception(err.length() == 0 ? "没有可用地址" : err.toString().trim());
    }

    private static final java.util.Map<String, String> INDEX_CACHE = new java.util.concurrent.ConcurrentHashMap<String, String>();
    private static final java.util.Map<String, Long> INDEX_AT = new java.util.concurrent.ConcurrentHashMap<String, Long>();

    public static void dropCaches() {
        MAN_CACHE.clear();
        INDEX_CACHE.clear();
        INDEX_AT.clear();
    }

    private static String fetch(String url) throws Exception {
        if (builtin(url)) {
            Long at = INDEX_AT.get(url);
            String memo = INDEX_CACHE.get(url);
            if (memo != null && at != null && System.currentTimeMillis() - at < 60000L) {
                return memo;
            }
            String path = Installer.assetPath(url.substring("asset://".length()));
            InputStream in = null;
            try {
                in = KqApp.app.getAssets().open(path);
                ByteArrayOutputStream os = new ByteArrayOutputStream();
                byte[] b = new byte[16384];
                int n;
                while ((n = in.read(b)) > 0) {
                    os.write(b, 0, n);
                    if (os.size() > MAX_BYTES) {
                        throw new Exception("索引超过 2MB");
                    }
                }
                String txt = new String(os.toByteArray(), "UTF-8");
                INDEX_CACHE.put(url, txt);
                INDEX_AT.put(url, System.currentTimeMillis());
                return txt;
            } catch (java.io.IOException e) {
                throw new Exception("内置源缺失：" + path);
            } finally {
                try {
                    if (in != null) {
                        in.close();
                    }
                } catch (Throwable ignored) {
                }
            }
        }
        if (url == null || !(url.startsWith("http://") || url.startsWith("https://"))) {
            throw new Exception("只支持 http/https 来源");
        }
        HttpURLConnection h = (HttpURLConnection) new URL(url).openConnection();
        h.setConnectTimeout(12000);
        h.setReadTimeout(20000);
        h.setInstanceFollowRedirects(true);
        h.setRequestProperty("Accept", "application/json");
        h.setRequestProperty("User-Agent", "LizardKqFramework/" + KqApp.VERSION);
        try {
            int code = h.getResponseCode();
            if (code != 200) {
                throw new Exception("HTTP " + code);
            }
            InputStream in = h.getInputStream();
            ByteArrayOutputStream os = new ByteArrayOutputStream();
            byte[] b = new byte[16384];
            int n;
            long total = 0;
            while ((n = in.read(b)) > 0) {
                total += n;
                if (total > MAX_BYTES) {
                    throw new Exception("索引超过 2MB");
                }
                os.write(b, 0, n);
            }
            in.close();
            String s = new String(os.toByteArray(), "UTF-8");
            if (s.trim().length() == 0) {
                throw new Exception("索引内容为空");
            }
            return s;
        } finally {
            try {
                h.disconnect();
            } catch (Throwable ignored) {
            }
        }
    }

    private static String read(File f) {
        try {
            if (f == null || !f.isFile()) {
                return null;
            }
            FileInputStream in = new FileInputStream(f);
            ByteArrayOutputStream os = new ByteArrayOutputStream();
            byte[] b = new byte[16384];
            int n;
            while ((n = in.read(b)) > 0) {
                os.write(b, 0, n);
            }
            in.close();
            return new String(os.toByteArray(), "UTF-8");
        } catch (Throwable t) {
            return null;
        }
    }

    private static void write(File f, String s) {
        try {
            FileOutputStream os = new FileOutputStream(f);
            os.write(s.getBytes("UTF-8"));
            os.flush();
            os.close();
            f.setLastModified(System.currentTimeMillis());
        } catch (Throwable ignored) {
        }
    }

    public static void clearCache(Context c) {
        File[] fs = dir(c).listFiles();
        if (fs == null) {
            return;
        }
        for (int i = 0; i < fs.length; i++) {
            fs[i].delete();
        }
        Reg.put("src:at", "0");
    }
}
