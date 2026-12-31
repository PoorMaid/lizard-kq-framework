package com.tyxy.kuai.perm;

import android.content.Context;

import com.tyxy.kuai.data.Db;
import com.tyxy.kuai.data.Spec;
import com.tyxy.kuai.perm.HostPerms;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class Gate {

    private final Context c;
    private final Db db;
    private static final java.util.Map<String, Boolean> MEMO = new java.util.concurrent.ConcurrentHashMap<String, Boolean>();
    private static volatile long memoAt;
    private static final long MEMO_TTL = 4000L;

    public Gate(Context c, Db db) {
        this.c = c;
        this.db = db;
    }

    private static void memoRefresh() {
        long now = System.currentTimeMillis();
        if (now - memoAt > MEMO_TTL) {
            MEMO.clear();
            memoAt = now;
        }
    }

    public void invalidate(String pkg) {
        if (pkg == null || pkg.length() == 0) {
            MEMO.clear();
            return;
        }
        String p = pkg + "|";
        java.util.Iterator<String> it = MEMO.keySet().iterator();
        while (it.hasNext()) {
            if (it.next().startsWith(p)) {
                it.remove();
            }
        }
    }

    public boolean host(String key) {
        memoRefresh();
        String id = "#|" + key;
        Boolean hit = MEMO.get(id);
        if (hit != null) {
            return hit.booleanValue();
        }
        PermDef d = Catalog.byKey(key);
        boolean v = d != null && Snap.sure(c, d);
        MEMO.put(id, v);
        return v;
    }

    public boolean app(String pkg, String key) {
        memoRefresh();
        String id = pkg + "|" + key;
        Boolean hit = MEMO.get(id);
        if (hit != null) {
            return hit.booleanValue();
        }
        boolean v = compute(pkg, key);
        MEMO.put(id, v);
        return v;
    }

    private boolean compute(String pkg, String key) {
        Boolean rec = db.grantOf(pkg, key);
        if (rec != null) {
            return rec.booleanValue() && host(key);
        }
        if (Catalog.basic(key)) {
            return host(key);
        }
        return trusted(pkg) && host(key);
    }

    private boolean usableHost(String key) {
        PermDef d = Catalog.byKey(key);
        if (d == null) {
            return false;
        }
        return Snap.sure(c, d);
    }

    public boolean trusted(String pkg) {
        memoRefresh();
        String id = "t|" + pkg;
        Boolean hit = MEMO.get(id);
        if (hit != null) {
            return hit.booleanValue();
        }
        boolean v = "1".equals(db.kv("trust:" + pkg, "0"));
        MEMO.put(id, v);
        return v;
    }

    public void setTrust(String pkg, boolean on) {
        db.put("trust:" + pkg, on ? "1" : "0");
        invalidate(pkg);
        audit(pkg, "trust", on ? "grant" : "revoke", on ? "信任此应用" : "取消信任");
    }

    public java.util.List<String> trust(Spec s) {
        java.util.List<String> blocked = new java.util.ArrayList<>();
        for (PermDef d : Catalog.all()) {
            if (!Snap.sure(c, d)) {
                blocked.add(d.key);
                continue;
            }
            set(s.id, d.key, true);
        }
        setTrust(s.id, true);
        return blocked;
    }

    public boolean granted(String pkg, String key) {
        return app(pkg, key) && host(key);
    }

    public void need(String pkg, String key) throws KqError {
        PermDef d = Catalog.byKey(key);
        if (d == null) {
            throw new KqError(key, "未知权限 " + key);
        }
        if (d.android == null && d.priv == null && d.special == null) {
            return;
        }
        if (!app(pkg, key)) {
            audit(pkg, key, "deny", "快程序未获得授权");
            com.tyxy.kuai.core.Notice.miss(pkg, key, "「" + d.name + "」未开启，相关功能与数据保存会失败");
            throw new KqError(key, "「" + d.name + "」未对该快程序开启，请到权限中心打开");
        }
        if (!PermApi.usable(c, d)) {
            audit(pkg, key, "deny", "本机不支持");
            throw new KqError(key, "本机不支持「" + d.name + "」：" + PermApi.why(d));
        }
        if (!host(key)) {
            audit(pkg, key, "deny", "宿主未获得系统权限");
            com.tyxy.kuai.core.Notice.miss(pkg, key, "框架本体缺少「" + d.name + "」授权，相关功能会失败");
            throw new KqError(key, "宿主未获得「" + d.name + "」，请先在权限中心授权给框架本体");
        }
    }

    public boolean can(String pkg, String key) {
        return granted(pkg, key);
    }

    public void set(String pkg, String key, boolean on) {
        db.setGrant(pkg, key, on);
        invalidate(pkg);
        audit(pkg, key, on ? "grant" : "revoke", "");
    }

    public Map<String, Boolean> map(String pkg) {
        return db.grants(pkg);
    }

    public int count(String pkg) {
        int n = 0;
        for (PermDef d : Catalog.all()) {
            if (app(pkg, d.key)) {
                n++;
            }
        }
        return n;
    }

    public int countUsable(String pkg) {
        int n = 0;
        for (PermDef d : Catalog.all()) {
            if (app(pkg, d.key) && PermApi.usable(c, d)) {
                n++;
            }
        }
        return n;
    }

    public void applySuggest(Spec s) {
        for (String k : s.suggest) {
            if (Catalog.byKey(k) != null) {
                set(s.id, k, true);
            }
        }
    }

    public java.util.List<String> oneTap(Spec s) {
        return trust(s);
    }

    public void grantAll(Spec s, boolean onlyLow) {
        for (String k : s.perms) {
            PermDef d = Catalog.byKey(k);
            if (d == null) {
                continue;
            }
            if (onlyLow && d.level >= 2) {
                continue;
            }
            set(s.id, k, true);
        }
    }

    public void fixBasic() {
        try {
            if ("1".equals(db.kv("mig:basic", "0"))) {
                return;
            }
            for (Spec s : com.tyxy.kuai.KqApp.app.installer.list()) {
                if (s == null) {
                    continue;
                }
                for (String k : Catalog.basicKeys()) {
                    if (Boolean.FALSE.equals(db.grantOf(s.id, k))) {
                        db.setGrant(s.id, k, true);
                    }
                }
            }
            db.put("mig:basic", "1");
            invalidate(null);
        } catch (Throwable ignored) {
        }
    }

    public void seedDefaults(String pkg) {
        for (String k : Catalog.basicKeys()) {
            if (db.grantOf(pkg, k) == null) {
                db.setGrant(pkg, k, true);
            }
        }
        invalidate(pkg);
    }

    public void revokeAll(String pkg) {
        for (String k : new ArrayList<>(db.grants(pkg).keySet())) {
            set(pkg, k, Catalog.basic(k));
        }
        setTrust(pkg, false);
        seedDefaults(pkg);
    }

    public List<String> denied(Spec s) {
        List<String> out = new ArrayList<>();
        for (String k : s.perms) {
            if (!granted(s.id, k)) {
                out.add(k);
            }
        }
        return out;
    }

    public void audit(String pkg, String key, String act, String detail) {
        try {
            com.tyxy.kuai.data.Logs.fromAudit(pkg, key, act, detail);
        } catch (Throwable ignored) {
        }
    }
}
