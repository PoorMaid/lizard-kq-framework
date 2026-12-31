package com.tyxy.kuai.runtime.api;

import android.content.Context;
import android.os.Environment;

import com.tyxy.kuai.KqApp;
import com.tyxy.kuai.data.Installer;
import com.tyxy.kuai.perm.KqError;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;

public class DataApi {

    public static final long QUOTA = 268435456L;
    public static final long WRITE_MAX = 33554432L;
    public static final int KV_MAX_KEYS = 256;
    public static final int KV_MAX_KEY_LEN = 128;
    public static final int KV_MAX_VALUE = 1048576;

    public interface Access {
        void need(String key) throws KqError;
    }

    private final Context c;
    private final String pkg;
    private final Access host;

    public DataApi(Context c, String pkg, Access host) {
        this.c = c.getApplicationContext();
        this.pkg = pkg;
        this.host = host;
    }

    public String pkg() {
        return pkg;
    }

    public Object on(String api, JSONObject a) throws Exception {
        if (api.equals("file.size")) {
            host.need("cap.file_app");
            return sizeOf(a);
        }
        if (api.equals("file.list")) {
            return list(a);
        }
        if (api.equals("file.read")) {
            return read(a);
        }
        if (api.equals("file.write")) {
            write(a);
            return new JSONObject().put("ok", true);
        }
        if (api.equals("file.delete")) {
            del(a);
            return new JSONObject().put("ok", true);
        }
        if (api.equals("file.exists")) {
            return new JSONObject().put("exists", resolve(a).exists());
        }
        if (api.equals("file.mkdir")) {
            host.need("cap.file_app");
            resolve(a).mkdirs();
            return new JSONObject().put("ok", true);
        }
        if (api.equals("kv.get")) {
            host.need("cap.file_app");
            String key = a.optString("key", "");
            String v = KqApp.app.db.appKvGet(pkg, key);
            JSONObject o = new JSONObject();
            o.put("has", v != null);
            o.put("v", v == null ? JSONObject.NULL : v);
            return o;
        }
        if (api.equals("kv.set")) {
            host.need("cap.file_app");
            String key = a.optString("key", "");
            if (key.length() == 0) {
                throw new KqError("键名不能为空");
            }
            if (key.length() > KV_MAX_KEY_LEN) {
                throw new KqError("键名最长 " + KV_MAX_KEY_LEN + " 个字符");
            }
            String v = a.isNull("value") ? "" : a.optString("value", "");
            if (v.getBytes("UTF-8").length > KV_MAX_VALUE) {
                throw new KqError("单个键最长 1MB，更大的内容用 file.write 写入文件");
            }
            if (KqApp.app.db.appKvCount(pkg) >= KV_MAX_KEYS && KqApp.app.db.appKvGet(pkg, key) == null) {
                throw new KqError("键数量已达上限 " + KV_MAX_KEYS + " 个，先删除不用的键");
            }
            KqApp.app.db.appKvSet(pkg, key, v);
            return new JSONObject().put("ok", true);
        }
        if (api.equals("kv.del")) {
            host.need("cap.file_app");
            KqApp.app.db.appKvDel(pkg, a.optString("key", ""));
            return new JSONObject().put("ok", true);
        }
        if (api.equals("kv.keys")) {
            JSONObject o = new JSONObject();
            o.put("keys", new JSONArray(KqApp.app.db.appKvKeys(pkg)));
            return o;
        }
        if (api.equals("kv.all")) {
            java.util.Map<String, String> all = KqApp.app.db.appKvAll(pkg);
            JSONObject data = new JSONObject();
            for (java.util.Map.Entry<String, String> e : all.entrySet()) {
                data.put(e.getKey(), e.getValue());
            }
            JSONObject o = new JSONObject();
            o.put("data", data);
            o.put("keys", all.size());
            return o;
        }
        if (api.equals("kv.clear")) {
            host.need("cap.file_app");
            JSONObject o = new JSONObject();
            o.put("removed", KqApp.app.db.appKvClear(pkg));
            return o;
        }
        if (api.equals("kv.size")) {
            JSONObject o = new JSONObject();
            o.put("bytes", KqApp.app.db.appKvBytes(pkg));
            o.put("keys", KqApp.app.db.appKvCount(pkg));
            return o;
        }
        return null;
    }

    String scope(JSONObject a) {
        return a.optString("scope", "app");
    }

    public File resolve(JSONObject a) throws Exception {
        String s = a.optString("path", "");
        String sc = scope(a);
        File base;
        if (sc.equals("shared")) {
            host.need("sys.storage");
            base = Environment.getExternalStorageDirectory();
        } else {
            host.need("cap.file_app");
            if (sc.equals("cache")) {
                base = com.tyxy.kuai.KqApp.app.store.cacheDir(pkg);
            } else if (sc.equals("store")) {
                base = com.tyxy.kuai.KqApp.app.store.shareDir();
            } else {
                base = KqApp.app.installer.dataDir(pkg);
            }
        }
        File f = s.startsWith("/") ? new File(s) : new File(base, s);
        String basePath = base.getCanonicalPath();
        String cp = f.getCanonicalPath();
        if (!cp.equals(basePath) && !cp.startsWith(basePath + File.separator)) {
            throw new KqError("路径越界：" + s);
        }
        return f;
    }

    private JSONObject sizeOf(JSONObject a) throws Exception {
        File f = resolve(a);
        File root = KqApp.app.installer.dataDir(pkg);
        long used = Installer.size(root);
        long self = f.isFile() ? f.length() : 0;
        JSONObject o = new JSONObject();
        o.put("path", f.getAbsolutePath());
        o.put("exists", f.exists());
        o.put("size", self);
        o.put("app", used);
        o.put("quota", QUOTA);
        o.put("free", Math.max(0L, QUOTA - used));
        return o;
    }

    private JSONObject list(JSONObject a) throws Exception {
        File f = resolve(a);
        if (!f.exists()) {
            throw new KqError("文件不存在：" + f.getName());
        }
        if (!f.isDirectory()) {
            throw new KqError("这不是目录：" + f.getName());
        }
        JSONArray arr = new JSONArray();
        File[] cs = f.listFiles();
        if (cs != null) {
            java.util.Arrays.sort(cs, new java.util.Comparator<File>() {
                @Override
                public int compare(File x, File y) {
                    if (x.isDirectory() != y.isDirectory()) {
                        return x.isDirectory() ? -1 : 1;
                    }
                    return x.getName().compareToIgnoreCase(y.getName());
                }
            });
            for (File x : cs) {
                JSONObject o = new JSONObject();
                o.put("name", x.getName());
                o.put("dir", x.isDirectory());
                o.put("size", x.isDirectory() ? 0 : x.length());
                o.put("time", x.lastModified());
                arr.put(o);
            }
        }
        return new JSONObject().put("path", f.getAbsolutePath()).put("count", arr.length()).put("items", arr);
    }

    private JSONObject read(JSONObject a) throws Exception {
        File f = resolve(a);
        if (!f.exists()) {
            throw new KqError("文件不存在：" + f.getName());
        }
        if (f.isDirectory()) {
            throw new KqError("这是一个目录，用 list 查看里面的内容");
        }
        long total = f.length();
        long cap = com.tyxy.kuai.core.Prefs.readCap();
        long off = Math.max(0, a.optLong("offset", 0));
        if (off > total) {
            off = total;
        }
        if (a.optBoolean("meta", false)) {
            JSONObject m = new JSONObject();
            m.put("size", total);
            m.put("total", total);
            m.put("offset", off);
            m.put("cap", cap);
            m.put("big", com.tyxy.kuai.core.Prefs.bigRead());
            return m;
        }
        long want = a.has("length") ? a.optLong("length", 0) : (total - off);
        if (want <= 0) {
            want = total - off;
        }
        if (want > cap) {
            throw new KqError("单次最多读 " + (cap / 1024 / 1024) + "MB，本次要读 " + (want / 1024 / 1024) + "MB：用 offset/length 分段读，或到「设置」打开解除单次读取上限");
        }
        int len = (int) Math.min(want, total - off);
        byte[] b = new byte[len];
        java.io.RandomAccessFile raf = new java.io.RandomAccessFile(f, "r");
        raf.seek(off);
        int got = 0;
        while (got < len) {
            int n = raf.read(b, got, len - got);
            if (n <= 0) {
                break;
            }
            got += n;
        }
        raf.close();
        if (got < len) {
            byte[] t = new byte[got];
            System.arraycopy(b, 0, t, 0, got);
            b = t;
        }
        JSONObject o = new JSONObject();
        o.put("size", b.length);
        o.put("total", total);
        o.put("offset", off);
        o.put("cap", cap);
        o.put("base64", android.util.Base64.encodeToString(b, android.util.Base64.NO_WRAP));
        if (b.length <= 2 * 1024 * 1024) {
            o.put("text", new String(b, "UTF-8"));
        } else {
            o.put("text", "");
            o.put("noText", true);
        }
        return o;
    }

    private void write(JSONObject a) throws Exception {
        File f = resolve(a);
        if (f.isDirectory()) {
            throw new KqError("这是一个目录，不能直接写入：" + f.getName());
        }
        byte[] data;
        if (a.has("base64")) {
            data = android.util.Base64.decode(a.optString("base64", ""), android.util.Base64.NO_WRAP);
        } else {
            data = a.optString("data", "").getBytes("UTF-8");
        }
        if (data.length > WRITE_MAX) {
            throw new KqError("单次写入超过 32MB，请分块写入");
        }
        File p = f.getParentFile();
        if (p != null && !p.exists()) {
            p.mkdirs();
        }
        boolean append = a.optBoolean("append", false);
        if (!scope(a).equals("shared") && !append) {
            long used = Installer.size(KqApp.app.installer.dataDir(pkg)) - (f.isFile() ? f.length() : 0);
            if (used + data.length > QUOTA) {
                throw new KqError("程序数据空间已满（上限 256MB），请先清理数据");
            }
        }
        if (append) {
            FileOutputStream os = new FileOutputStream(f, true);
            os.write(data);
            os.flush();
            os.close();
        } else {
            File tmp = new File(f.getPath() + ".kqtmp");
            FileOutputStream os = new FileOutputStream(tmp, false);
            os.write(data);
            os.flush();
            os.close();
            if (!tmp.renameTo(f)) {
                tmp.delete();
                FileOutputStream os2 = new FileOutputStream(f, false);
                os2.write(data);
                os2.flush();
                os2.close();
            }
        }
        KqApp.app.gate.audit(pkg, "cap.file_app", "write", f.getAbsolutePath() + " " + data.length + "B");
    }

    private void del(JSONObject a) throws Exception {
        File f = resolve(a);
        if (scope(a).equals("shared")) {
            host.need("cap.file_delete");
        }
        Installer.rm(f);
        KqApp.app.gate.audit(pkg, "cap.file_delete", "delete", f.getAbsolutePath());
    }

    public JSONObject usage() throws Exception {
        File root = KqApp.app.installer.dataDir(pkg);
        long used = Installer.size(root);
        JSONObject o = new JSONObject();
        o.put("app", used);
        o.put("quota", QUOTA);
        o.put("free", Math.max(0L, QUOTA - used));
        o.put("keys", KqApp.app.db.appKvCount(pkg));
        o.put("kvBytes", KqApp.app.db.appKvBytes(pkg));
        o.put("kvAt", KqApp.app.db.appKvTime(pkg));
        return o;
    }
}
