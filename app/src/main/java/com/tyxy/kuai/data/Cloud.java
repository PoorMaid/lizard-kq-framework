package com.tyxy.kuai.data;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.LinkedHashSet;
import java.util.Set;

public final class Cloud {

    public static final String K_TOK = "sync:tok";
    public static final String K_USER = "sync:user";
    public static final String K_REPO = "sync:repo";
    public static final String K_BRANCH = "sync:branch";
    public static final String K_AUTO = "sync:auto";
    public static final String K_AT = "sync:at";
    public static final String K_MODE = "sync:mode";
    public static final String K_LAST = "sync:last";
    public static final String K_SIZE = "sync:size";
    public static final String K_SHA = "sync:sha";
    public static final String K_TIP = "sync:tip";

    public static final String FILE = "kq-backup.zip";
    public static final String META = "kq-meta.json";
    public static final String DIR_ONE = "one";
    public static final String API = "https://api.github.com";

    private Cloud() {
    }

    public static class Cfg {
        public String token = "";
        public String user = "";
        public String repo = "";
        public String branch = "main";

        public boolean ok() {
            return token.length() > 0 && user.length() > 0 && repo.length() > 0;
        }

        public String where() {
            return ok() ? user + "/" + repo + " · " + branch : "";
        }
    }

    public static Cfg cfg(Db db) {
        Cfg c = new Cfg();
        c.token = db.kv(K_TOK, "");
        c.user = db.kv(K_USER, "");
        c.repo = db.kv(K_REPO, "kq-backup");
        c.branch = db.kv(K_BRANCH, "main");
        if (c.branch.length() == 0) {
            c.branch = "main";
        }
        return c;
    }

    public static void save(Db db, String token, String user, String repo) {
        db.put(K_TOK, token == null ? "" : token);
        db.put(K_USER, user == null ? "" : user);
        db.put(K_REPO, repo == null || repo.length() == 0 ? "kq-backup" : repo);
        if (db.kv(K_BRANCH, "main").length() == 0) {
            db.put(K_BRANCH, "main");
        }
    }

    public static void clear(Db db) {
        db.put(K_TOK, "");
        db.put(K_USER, "");
        db.put(K_AUTO, "0");
    }

    public static boolean auto(Db db) {
        return "1".equals(db.kv(K_AUTO, "0")) && cfg(db).ok();
    }

    public static int mode(Db db) {
        return "1".equals(db.kv(K_MODE, "0")) ? Store.REPLACE : Store.MERGE;
    }

    public static class Ans {
        public int code;
        public String body = "";

        public JSONObject json() {
            try {
                return new JSONObject(body);
            } catch (Throwable t) {
                return new JSONObject();
            }
        }
    }

    public static class Conflict extends Exception {
        public String at = "";
        public long size;

        Conflict(String m) {
            super(m);
        }
    }

    private static Ans req(String url, String method, String body, String token) throws Exception {
        Exception last = null;
        for (int i = 0; i < 3; i++) {
            try {
                Ans a = once(url, method, body, token);
                if (a.code >= 500 && i < 2) {
                    last = new Exception(err(a));
                    Thread.sleep(800L * (i + 1));
                    continue;
                }
                return a;
            } catch (Exception e) {
                last = e;
                if (i >= 2) {
                    break;
                }
                Thread.sleep(800L * (i + 1));
            }
        }
        if (last != null) {
            throw last;
        }
        throw new Exception("请求失败");
    }

    private static Ans once(String url, String method, String body, String token) throws Exception {
        HttpURLConnection h = (HttpURLConnection) new URL(url).openConnection();
        h.setConnectTimeout(20000);
        h.setReadTimeout(90000);
        h.setRequestMethod(method);
        h.setRequestProperty("Accept", "application/vnd.github+json");
        h.setRequestProperty("X-GitHub-Api-Version", "2022-11-28");
        h.setRequestProperty("User-Agent", "lizard-kq-framework");
        if (token != null && token.length() > 0) {
            h.setRequestProperty("Authorization", "Bearer " + token);
        }
        if (body != null) {
            h.setDoOutput(true);
            h.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            OutputStream os = h.getOutputStream();
            os.write(body.getBytes("UTF-8"));
            os.close();
        }
        Ans a = new Ans();
        try {
            a.code = h.getResponseCode();
        } catch (Throwable t) {
            throw new Exception("连不上 GitHub：" + t.getMessage());
        }
        InputStream in = null;
        try {
            in = a.code >= 400 ? h.getErrorStream() : h.getInputStream();
        } catch (Throwable ignored) {
        }
        if (in != null) {
            java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int r;
            while ((r = in.read(buf)) > 0) {
                bo.write(buf, 0, r);
            }
            in.close();
            a.body = new String(bo.toByteArray(), "UTF-8");
        }
        return a;
    }

    private static String err(Ans a) {
        String m = "";
        try {
            m = a.json().optString("message", "");
        } catch (Throwable ignored) {
        }
        if (a.code == 401) {
            return "凭证无效或已过期（401）";
        }
        if (a.code == 403) {
            return "没有权限或被限流（403）" + (m.length() > 0 ? "：" + m : "");
        }
        if (a.code == 404) {
            return "仓库或文件不存在（404）" + (m.length() > 0 ? "：" + m : "");
        }
        if (a.code == 422) {
            return "请求被拒绝（422）" + (m.length() > 0 ? "：" + m : "");
        }
        return "GitHub 返回 " + a.code + (m.length() > 0 ? "：" + m : "");
    }

    public static String login(String token) throws Exception {
        if (token == null || token.trim().length() == 0) {
            throw new Exception("先填访问令牌");
        }
        Ans a = req(API + "/user", "GET", null, token.trim());
        if (a.code != 200) {
            throw new Exception(err(a));
        }
        String u = a.json().optString("login", "");
        if (u.length() == 0) {
            throw new Exception("读不到账号名，检查令牌是否具备 read:user 权限");
        }
        return u;
    }

    public static boolean repoExists(String token, String user, String repo) throws Exception {
        Ans a = req(API + "/repos/" + user + "/" + repo, "GET", null, token);
        if (a.code == 200) {
            return true;
        }
        if (a.code == 404) {
            return false;
        }
        throw new Exception(err(a));
    }

    public static void createRepo(String token, String user, String repo) throws Exception {
        JSONObject o = new JSONObject();
        o.put("name", repo);
        o.put("private", true);
        o.put("auto_init", true);
        o.put("description", "蜥蜴快程序框架 数据备份");
        Ans a = req(API + "/user/repos", "POST", o.toString(), token);
        if (a.code != 201 && a.code != 422) {
            throw new Exception(err(a));
        }
    }

    public static void ensureRepo(String token, String user, String repo) throws Exception {
        if (repoExists(token, user, repo)) {
            return;
        }
        createRepo(token, user, repo);
        for (int i = 0; i < 8; i++) {
            Thread.sleep(1500);
            if (!repoExists(token, user, repo)) {
                continue;
            }
            try {
                headSha(token, user, repo, "main");
                return;
            } catch (Throwable ignored) {
            }
        }
        throw new Exception("仓库已创建但初始分支还没就绪，等十几秒再点一次连接即可");
    }

    private static String headSha(String token, String user, String repo, String branch) throws Exception {
        Ans a = req(API + "/repos/" + user + "/" + repo + "/git/ref/heads/" + branch, "GET", null, token);
        if (a.code == 404) {
            throw new Exception("仓库里没有 " + branch + " 分支，先在网页端建一个初始提交");
        }
        if (a.code != 200) {
            throw new Exception(err(a));
        }
        return a.json().optJSONObject("object").optString("sha", "");
    }

    public static class Stat {
        public long size;
        public String sha = "";
        public String at = "";
        public int items;
    }

    public static Stat remote(Db db) throws Exception {
        Stat st = new Stat();
        Cfg c = cfg(db);
        if (!c.ok()) {
            throw new Exception("还没连接账号");
        }
        String sha = contentSha(c, FILE);
        if (sha.length() == 0) {
            return st;
        }
        st.sha = sha;
        JSONObject m = meta(c);
        st.size = m.optLong("size", 0);
        st.at = m.optString("at", "");
        st.items = m.optInt("items", 0);
        return st;
    }

    private static String contentSha(Cfg c, String path) throws Exception {
        Ans a = req(API + "/repos/" + c.user + "/" + c.repo + "/contents/" + path + "?ref=" + c.branch, "GET", null, c.token);
        if (a.code == 404) {
            return "";
        }
        if (a.code != 200) {
            throw new Exception(err(a));
        }
        return a.json().optString("sha", "");
    }

    public static JSONObject meta(Cfg c) throws Exception {
        String sha = contentSha(c, META);
        if (sha.length() == 0) {
            return new JSONObject();
        }
        Ans a = req(API + "/repos/" + c.user + "/" + c.repo + "/git/blobs/" + sha, "GET", null, c.token);
        if (a.code != 200) {
            throw new Exception(err(a));
        }
        String b = a.json().optString("content", "").replace("\n", "").replace("\r", "");
        String json = new String(android.util.Base64.decode(b, android.util.Base64.DEFAULT), "UTF-8");
        return new JSONObject(json);
    }

    public static void upload(Db db, Context c, File file, String path, String message, String metaJson) throws Exception {
        upload(db, c, file, path, message, metaJson, true);
    }

    public static void upload(Db db, Context c, File file, String path, String message, String metaJson, boolean force) throws Exception {
        Cfg cf = cfg(db);
        if (!cf.ok()) {
            throw new Exception("还没连接账号");
        }
        if (file == null || !file.isFile()) {
            throw new Exception("本地备份文件不存在");
        }
        if (!force) {
            long mine = 0;
            try {
                mine = Long.parseLong(db.kv(K_AT, "0"));
            } catch (Throwable ignored) {
            }
            JSONObject m = meta(cf);
            long theirs = m.optLong("atMs", 0);
            if (theirs > 0 && mine > 0 && theirs > mine) {
                Conflict cfx = new Conflict("云端有更新的备份");
                cfx.at = m.optString("at", "");
                cfx.size = m.optLong("size", 0);
                throw cfx;
            }
        }
        String head = headSha(cf.token, cf.user, cf.repo, cf.branch);
        Ans a = req(API + "/repos/" + cf.user + "/" + cf.repo + "/git/commits/" + head, "GET", null, cf.token);
        if (a.code != 200) {
            throw new Exception(err(a));
        }
        String baseTree = a.json().optJSONObject("tree").optString("sha", "");
        String blob = putBlob(cf, file);
        JSONArray tree = new JSONArray();
        tree.put(item(path, blob));
        if (metaJson != null) {
            File mf = new File(c.getCacheDir(), "kq-meta.json");
            FileOutputStream fo = new FileOutputStream(mf);
            fo.write(metaJson.getBytes("UTF-8"));
            fo.close();
            String mb = putBlob(cf, mf);
            tree.put(item(META, mb));
        }
        JSONObject t = new JSONObject();
        t.put("base_tree", baseTree);
        t.put("tree", tree);
        Ans ta = req(API + "/repos/" + cf.user + "/" + cf.repo + "/git/trees", "POST", t.toString(), cf.token);
        if (ta.code != 201) {
            throw new Exception(err(ta));
        }
        String newTree = ta.json().optString("sha", "");
        JSONObject cm = new JSONObject();
        cm.put("message", message);
        cm.put("tree", newTree);
        JSONArray par = new JSONArray();
        par.put(head);
        cm.put("parents", par);
        Ans ca = req(API + "/repos/" + cf.user + "/" + cf.repo + "/git/commits", "POST", cm.toString(), cf.token);
        if (ca.code != 201) {
            throw new Exception(err(ca));
        }
        String commit = ca.json().optString("sha", "");
        JSONObject rf = new JSONObject();
        rf.put("sha", commit);
        rf.put("force", true);
        Ans ra = req(API + "/repos/" + cf.user + "/" + cf.repo + "/git/refs/heads/" + cf.branch, "PATCH", rf.toString(), cf.token);
        if (ra.code != 200) {
            throw new Exception(err(ra));
        }
        db.put(K_LAST, now());
        db.put(K_AT, String.valueOf(System.currentTimeMillis()));
        db.put(K_SIZE, String.valueOf(file.length()));
        db.put(K_SHA, blob);
    }

    private static JSONObject item(String path, String blob) throws Exception {
        JSONObject o = new JSONObject();
        o.put("path", path);
        o.put("mode", "100644");
        o.put("type", "blob");
        o.put("sha", blob);
        return o;
    }

    private static String putBlob(Cfg c, File f) throws Exception {
        byte[] data = new byte[(int) f.length()];
        java.io.FileInputStream in = new java.io.FileInputStream(f);
        int off = 0;
        while (off < data.length) {
            int r = in.read(data, off, data.length - off);
            if (r <= 0) {
                break;
            }
            off += r;
        }
        in.close();
        String b64 = android.util.Base64.encodeToString(data, android.util.Base64.NO_WRAP);
        JSONObject o = new JSONObject();
        o.put("content", b64);
        o.put("encoding", "base64");
        Ans a = req(API + "/repos/" + c.user + "/" + c.repo + "/git/blobs", "POST", o.toString(), c.token);
        if (a.code != 201) {
            throw new Exception(err(a));
        }
        return a.json().optString("sha", "");
    }

    public static File download(Context ctx, Db db, String path, String name) throws Exception {
        Cfg c = cfg(db);
        if (!c.ok()) {
            throw new Exception("还没连接账号");
        }
        String sha = contentSha(c, path);
        if (sha.length() == 0) {
            throw new Exception("云端没有这个备份：" + path);
        }
        Ans a = req(API + "/repos/" + c.user + "/" + c.repo + "/git/blobs/" + sha, "GET", null, c.token);
        if (a.code != 200) {
            throw new Exception(err(a));
        }
        String b = a.json().optString("content", "").replace("\n", "").replace("\r", "");
        if (b.length() == 0) {
            throw new Exception("云端文件内容为空");
        }
        byte[] data = android.util.Base64.decode(b, android.util.Base64.DEFAULT);
        try {
            JSONObject m = meta(c);
            long want = m.optLong("size", 0);
            if (want > 0 && data.length != want) {
                throw new Exception("下载不完整：本地 " + data.length + " 字节，云端记录 " + want + " 字节");
            }
        } catch (Conflict e) {
            throw e;
        } catch (Exception e) {
            if (e.getMessage() != null && e.getMessage().startsWith("下载不完整")) {
                throw e;
            }
        }
        File dir = Paths.tmp(ctx);
        if (!dir.exists()) {
            dir.mkdirs();
        }
        File out = new File(dir, name);
        FileOutputStream fo = new FileOutputStream(out);
        fo.write(data);
        fo.close();
        return out;
    }

    public static Set<String> listOne(Db db) throws Exception {
        Set<String> set = new LinkedHashSet<>();
        Cfg c = cfg(db);
        if (!c.ok()) {
            throw new Exception("还没连接账号");
        }
        Ans a = req(API + "/repos/" + c.user + "/" + c.repo + "/contents/" + DIR_ONE + "?ref=" + c.branch, "GET", null, c.token);
        if (a.code == 404) {
            return set;
        }
        if (a.code != 200) {
            throw new Exception(err(a));
        }
        JSONArray arr = new JSONArray(a.body);
        for (int i = 0; i < arr.length(); i++) {
            String n = arr.optJSONObject(i) == null ? "" : arr.optJSONObject(i).optString("name", "");
            if (n.endsWith(".zip")) {
                set.add(n.substring(0, n.length() - 4));
            }
        }
        return set;
    }

    public static String now() {
        return new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.US).format(new java.util.Date());
    }


    public static long gapMs(Db db) {
        long h = 24;
        try {
            h = Long.parseLong(db.kv("sync:gap", "24"));
        } catch (Throwable ignored) {
        }
        return Math.max(1, h) * 3600L * 1000L;
    }

    public static long lastAt(Db db) {
        try {
            return Long.parseLong(db.kv(K_AT, "0"));
        } catch (Throwable t) {
            return 0;
        }
    }

    public static String autoRun(Context c, Db db, Store store) {
        Cfg cf = cfg(db);
        if (!cf.ok() || !auto(db)) {
            return "";
        }
        if (System.currentTimeMillis() - lastAt(db) < gapMs(db)) {
            return "";
        }
        try {
            File dir = Paths.tmp(c);
            if (!dir.exists()) {
                dir.mkdirs();
            }
            File f = new File(dir, "kq-auto.zip");
            store.snapshot(f, null, null);
            JSONObject o = new JSONObject();
            o.put("app", com.tyxy.kuai.KqApp.VERSION);
            o.put("at", now());
            o.put("size", f.length());
            o.put("items", db.apps().size());
            o.put("auto", true);
            upload(db, c, f, FILE, "自动备份 · " + now(), o.toString());
            db.log("", "sync", "auto", "自动上传 " + (f.length() / 1024) + " KB");
            return "ok";
        } catch (Throwable t) {
            db.log("", "sync", "auto", "自动上传失败：" + (t.getMessage() == null ? t.getClass().getSimpleName() : t.getMessage()));
            return "fail";
        }
    }

    public static String tip(Db db) {
        String last = db.kv(K_LAST, "");
        if (last.length() == 0) {
            return "尚未同步过";
        }
        long size = 0;
        try {
            size = Long.parseLong(db.kv(K_SIZE, "0"));
        } catch (Throwable ignored) {
        }
        return "上次同步 " + last + (size > 0 ? " · " + (size / 1024) + " KB" : "");
    }
}
