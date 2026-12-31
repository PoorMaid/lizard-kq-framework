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

    public Gate(Context c, Db db) {
        this.c = c;
        this.db = db;
    }

    public boolean host(String key) {
        PermDef d = Catalog.byKey(key);
        return d != null && Snap.sure(c, d);
    }

    public boolean app(String pkg, String key) {
        Boolean rec = db.grantOf(pkg, key);
        if (rec != null) {
            return rec.booleanValue() && usableHost(key);
        }
        if (Catalog.basic(key)) {
            return usableHost(key);
        }
        return trusted(pkg) && usableHost(key);
    }

    private boolean usableHost(String key) {
        PermDef d = Catalog.byKey(key);
        if (d == null) {
            return false;
        }
        return Snap.sure(c, d);
    }

    public boolean trusted(String pkg) {
        return "1".equals(db.kv("trust:" + pkg, "0"));
    }

    public void setTrust(String pkg, boolean on) {
        db.put("trust:" + pkg, on ? "1" : "0");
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
        } catch (Throwable ignored) {
        }
    }

    public void seedDefaults(String pkg) {
        for (String k : Catalog.basicKeys()) {
            if (db.grantOf(pkg, k) == null) {
                db.setGrant(pkg, k, true);
            }
        }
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
