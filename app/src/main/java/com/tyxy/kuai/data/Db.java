package com.tyxy.kuai.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Db extends SQLiteOpenHelper {

    private static final String NAME = "kq.db";
    private static int logWrites;
    private static final int VER = 2;

    public Db(Context c) {
        super(c, NAME, null, VER);
    }

    @Override
    public void onCreate(SQLiteDatabase d) {
        d.execSQL("CREATE TABLE apps(pkg TEXT PRIMARY KEY,name TEXT,author TEXT,ver TEXT,vcode INTEGER,type TEXT,entry TEXT,icon TEXT,size INTEGER,sha TEXT,manifest TEXT,installed INTEGER,enabled INTEGER,lastrun INTEGER,dir TEXT)");
        d.execSQL("CREATE TABLE perm(pkg TEXT,key TEXT,granted INTEGER,ts INTEGER,PRIMARY KEY(pkg,key))");
        d.execSQL("CREATE TABLE log(id INTEGER PRIMARY KEY AUTOINCREMENT,pkg TEXT,key TEXT,act TEXT,detail TEXT,ts INTEGER)");
        d.execSQL("CREATE TABLE kv(k TEXT PRIMARY KEY,v TEXT)");
        d.execSQL("CREATE INDEX idx_log_ts ON log(ts)");
        d.execSQL("CREATE TABLE appkv(pkg TEXT,k TEXT,v TEXT,ts INTEGER,PRIMARY KEY(pkg,k))");
    }

    @Override
    public void onUpgrade(SQLiteDatabase d, int o, int n) {
        if (o < 2) {
            d.execSQL("CREATE TABLE IF NOT EXISTS appkv(pkg TEXT,k TEXT,v TEXT,ts INTEGER,PRIMARY KEY(pkg,k))");
        }
    }

    public void save(Spec s) {
        ContentValues v = new ContentValues();
        v.put("pkg", s.id);
        v.put("name", s.name);
        v.put("author", s.author);
        v.put("ver", s.version);
        v.put("vcode", s.vcode);
        v.put("type", s.type);
        v.put("entry", s.entry);
        v.put("icon", s.icon);
        v.put("size", s.size);
        v.put("sha", s.sha);
        v.put("manifest", s.raw);
        v.put("installed", s.installed);
        v.put("enabled", s.enabled ? 1 : 0);
        v.put("lastrun", s.lastRun);
        v.put("dir", s.dir);

        getWritableDatabase().insertWithOnConflict("apps", null, v, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public void setEnabled(String pkg, boolean on) {
        ContentValues v = new ContentValues();
        v.put("enabled", on ? 1 : 0);
        getWritableDatabase().update("apps", v, "pkg=?", new String[]{pkg});
    }

    public void touch(String pkg, long t) {
        ContentValues v = new ContentValues();
        v.put("lastrun", t);
        getWritableDatabase().update("apps", v, "pkg=?", new String[]{pkg});
    }

    public void remove(String pkg) {
        SQLiteDatabase d = getWritableDatabase();
        d.delete("apps", "pkg=?", new String[]{pkg});
        d.delete("perm", "pkg=?", new String[]{pkg});
        d.delete("appkv", "pkg=?", new String[]{pkg});
    }

    public List<Spec> apps() {
        List<Spec> out = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery("SELECT pkg,name,author,ver,vcode,type,entry,icon,size,sha,manifest,installed,enabled,lastrun,dir FROM apps ORDER BY installed DESC", null);
        while (c.moveToNext()) {
            out.add(read(c));
        }
        c.close();
        return out;
    }

    public Spec get(String pkg) {
        Cursor c = getReadableDatabase().rawQuery("SELECT pkg,name,author,ver,vcode,type,entry,icon,size,sha,manifest,installed,enabled,lastrun,dir FROM apps WHERE pkg=?", new String[]{pkg});
        Spec s = null;
        if (c.moveToNext()) {
            s = read(c);
        }
        c.close();
        return s;
    }

    private Spec read(Cursor c) {
        Spec s = new Spec();
        s.id = c.getString(0);
        s.name = c.getString(1);
        s.author = c.getString(2);
        s.version = c.getString(3);
        s.vcode = c.getInt(4);
        s.type = c.getString(5);
        s.entry = c.getString(6);
        s.icon = c.getString(7);
        s.size = c.getLong(8);
        s.sha = c.getString(9);
        s.raw = c.getString(10);
        Parser.reparse(s);
        s.installed = c.getLong(11);
        s.enabled = c.getInt(12) == 1;
        s.lastRun = c.getLong(13);
        s.dir = c.getString(14);
        return s;
    }

    public void setGrant(String pkg, String key, boolean on) {
        ContentValues v = new ContentValues();
        v.put("pkg", pkg);
        v.put("key", key);
        v.put("granted", on ? 1 : 0);
        v.put("ts", System.currentTimeMillis());
        getWritableDatabase().insertWithOnConflict("perm", null, v, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public boolean granted(String pkg, String key) {
        Cursor c = getReadableDatabase().rawQuery("SELECT granted FROM perm WHERE pkg=? AND key=?", new String[]{pkg, key});
        boolean g = false;
        if (c.moveToNext()) {
            g = c.getInt(0) == 1;
        }
        c.close();
        return g;
    }

    public Boolean grantOf(String pkg, String key) {
        Cursor c = getReadableDatabase().rawQuery("SELECT granted FROM perm WHERE pkg=? AND key=?", new String[]{pkg, key});
        Boolean g = null;
        if (c.moveToNext()) {
            g = c.getInt(0) == 1;
        }
        c.close();
        return g;
    }

    public Map<String, Boolean> grants(String pkg) {
        Map<String, Boolean> m = new HashMap<>();
        Cursor c = getReadableDatabase().rawQuery("SELECT key,granted FROM perm WHERE pkg=?", new String[]{pkg});
        while (c.moveToNext()) {
            m.put(c.getString(0), c.getInt(1) == 1);
        }
        c.close();
        return m;
    }

    public int grantCount(String pkg) {
        Cursor c = getReadableDatabase().rawQuery("SELECT COUNT(*) FROM perm WHERE pkg=? AND granted=1", new String[]{pkg});
        int n = 0;
        if (c.moveToNext()) {
            n = c.getInt(0);
        }
        c.close();
        return n;
    }

    public void log(String pkg, String key, String act, String detail) {
        ContentValues v = new ContentValues();
        v.put("pkg", pkg);
        v.put("key", key);
        v.put("act", act);
        v.put("detail", detail);
        v.put("ts", System.currentTimeMillis());
        getWritableDatabase().insert("log", null, v);
        if (++logWrites % 50 == 0) {
            getWritableDatabase().execSQL("DELETE FROM log WHERE id NOT IN (SELECT id FROM log ORDER BY id DESC LIMIT 2000)");
        }
    }

    public List<String> logs(String pkg, int limit) {
        List<String> out = new ArrayList<>();
        String sql = pkg == null
                ? "SELECT ts,pkg,key,act,detail FROM log ORDER BY id DESC LIMIT " + limit
                : "SELECT ts,pkg,key,act,detail FROM log WHERE pkg='" + pkg.replace("'", "") + "' ORDER BY id DESC LIMIT " + limit;
        Cursor c = getReadableDatabase().rawQuery(sql, null);
        while (c.moveToNext()) {
            out.add(c.getLong(0) + "|" + c.getString(1) + "|" + c.getString(2) + "|" + c.getString(3) + "|" + c.getString(4));
        }
        c.close();
        return out;
    }

    public List<String> logsLike(int limit, String act) {
        List<String> out = new ArrayList<>();
        String where = act == null || act.length() == 0 ? "" : " WHERE act='" + act.replace("'", "") + "'";
        Cursor c = getReadableDatabase().rawQuery("SELECT ts,pkg,key,act,detail FROM log" + where + " ORDER BY id DESC LIMIT " + limit, null);
        while (c.moveToNext()) {
            out.add(c.getLong(0) + "|" + c.getString(1) + "|" + c.getString(2) + "|" + c.getString(3) + "|" + c.getString(4));
        }
        c.close();
        return out;
    }

    public java.util.List<String> logsFilter(int limit, String minLevel, String pkg, String q) {
        java.util.List<String> out = new ArrayList<>();
        StringBuilder sql = new StringBuilder("SELECT ts,pkg,key,act,detail FROM log WHERE 1=1");
        java.util.List<String> args = new ArrayList<>();
        if ("debug".equals(minLevel)) {
            sql.append("");
        } else if ("warn".equals(minLevel)) {
            sql.append(" AND act IN ('warn','error','deny','crash')");
        } else if ("error".equals(minLevel)) {
            sql.append(" AND act IN ('error','crash')");
        } else {
            sql.append(" AND act <> 'debug'");
        }
        if (pkg != null && pkg.length() > 0) {
            sql.append(" AND pkg=?");
            args.add(pkg);
        }
        if (q != null && q.trim().length() > 0) {
            sql.append(" AND (detail LIKE ? OR key LIKE ? OR pkg LIKE ?)");
            String like = "%" + q.trim() + "%";
            args.add(like);
            args.add(like);
            args.add(like);
        }
        sql.append(" ORDER BY id DESC LIMIT ").append(limit);
        Cursor c = getReadableDatabase().rawQuery(sql.toString(), args.toArray(new String[0]));
        while (c.moveToNext()) {
            out.add(c.getLong(0) + "|" + c.getString(1) + "|" + c.getString(2) + "|" + c.getString(3) + "|" + c.getString(4));
        }
        c.close();
        return out;
    }

    public int logCount() {
        Cursor c = getReadableDatabase().rawQuery("SELECT COUNT(1) FROM log", null);
        int n = c.moveToNext() ? c.getInt(0) : 0;
        c.close();
        return n;
    }

    public void logClear(String pkg) {
        if (pkg == null || pkg.length() == 0) {
            getWritableDatabase().execSQL("DELETE FROM log");
            return;
        }
        getWritableDatabase().delete("log", "pkg=?", new String[]{pkg});
    }

    public String kv(String k, String def) {
        Cursor c = getReadableDatabase().rawQuery("SELECT v FROM kv WHERE k=?", new String[]{k});
        String v = def;
        if (c.moveToNext()) {
            v = c.getString(0);
        }
        c.close();
        return v;
    }

    public java.util.Map<String, String> kvPrefix(String prefix) {
        java.util.Map<String, String> out = new java.util.HashMap<>();
        Cursor c = getReadableDatabase().rawQuery("SELECT k,v FROM kv WHERE k LIKE ?", new String[]{prefix + "%"});
        while (c.moveToNext()) {
            out.put(c.getString(0), c.getString(1));
        }
        c.close();
        return out;
    }

    public void kvDel(String k) {
        getWritableDatabase().delete("kv", "k=?", new String[]{k});
    }

    public int kvDelPrefix(String prefix) {
        return getWritableDatabase().delete("kv", "k LIKE ?", new String[]{prefix + "%"});
    }

    public String appKvGet(String pkg, String k) {
        Cursor c = getReadableDatabase().rawQuery("SELECT v FROM appkv WHERE pkg=? AND k=?", new String[]{pkg, k});
        String v = null;
        if (c.moveToNext()) {
            v = c.getString(0);
        }
        c.close();
        return v;
    }

    public void appKvSet(String pkg, String k, String v) {
        ContentValues cv = new ContentValues();
        cv.put("pkg", pkg);
        cv.put("k", k);
        cv.put("v", v);
        cv.put("ts", System.currentTimeMillis());
        getWritableDatabase().insertWithOnConflict("appkv", null, cv, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public void appKvDel(String pkg, String k) {
        getWritableDatabase().delete("appkv", "pkg=? AND k=?", new String[]{pkg, k});
    }

    public int appKvClear(String pkg) {
        return getWritableDatabase().delete("appkv", "pkg=?", new String[]{pkg});
    }

    public java.util.List<String> appKvKeys(String pkg) {
        java.util.List<String> out = new ArrayList<>();
        Cursor c = getReadableDatabase().rawQuery("SELECT k FROM appkv WHERE pkg=? ORDER BY k", new String[]{pkg});
        while (c.moveToNext()) {
            out.add(c.getString(0));
        }
        c.close();
        return out;
    }

    public java.util.Map<String, String> appKvAll(String pkg) {
        java.util.LinkedHashMap<String, String> out = new java.util.LinkedHashMap<>();
        Cursor c = getReadableDatabase().rawQuery("SELECT k,v FROM appkv WHERE pkg=? ORDER BY k", new String[]{pkg});
        while (c.moveToNext()) {
            out.put(c.getString(0), c.getString(1));
        }
        c.close();
        return out;
    }

    public long appKvBytes(String pkg) {
        Cursor c = getReadableDatabase().rawQuery("SELECT COALESCE(SUM(LENGTH(v)),0) FROM appkv WHERE pkg=?", new String[]{pkg});
        long n = 0;
        if (c.moveToNext()) {
            n = c.getLong(0);
        }
        c.close();
        return n;
    }

    public long appKvTime(String pkg) {
        Cursor c = getReadableDatabase().rawQuery("SELECT COALESCE(MAX(ts),0) FROM appkv WHERE pkg=?", new String[]{pkg});
        long n = 0;
        if (c.moveToNext()) {
            n = c.getLong(0);
        }
        c.close();
        return n;
    }

    public int appKvCount(String pkg) {
        Cursor c = getReadableDatabase().rawQuery("SELECT COUNT(1) FROM appkv WHERE pkg=?", new String[]{pkg});
        int n = 0;
        if (c.moveToNext()) {
            n = c.getInt(0);
        }
        c.close();
        return n;
    }

    public void put(String k, String v) {
        ContentValues cv = new ContentValues();
        cv.put("k", k);
        cv.put("v", v);
        getWritableDatabase().insertWithOnConflict("kv", null, cv, SQLiteDatabase.CONFLICT_REPLACE);
    }
}
