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
        return d != null && HostPerms.granted(c, d);
    }

    public boolean app(String pkg, String key) {
        if (db.granted(pkg, key)) {
            return true;
        }
        return trusted(pkg) && host(key);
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
            if (!HostPerms.granted(c, d)) {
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
            throw new KqError(key, "「" + d.name + "」未对该快程序开启，请到权限中心打开");
        }
        if (!PermApi.usable(c, d)) {
            audit(pkg, key, "deny", "本机不支持");
            throw new KqError(key, "本机不支持「" + d.name + "」：" + PermApi.why(d));
        }
        if (!host(key)) {
            audit(pkg, key, "deny", "宿主未获得系统权限");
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
        Map<String, Boolean> m = db.grants(pkg);
        for (String k : m.keySet()) {
            if (m.get(k)) {
                n++;
            }
        }
        return n;
    }

    public int countUsable(String pkg) {
        int n = 0;
        Map<String, Boolean> m = db.grants(pkg);
        for (String k : m.keySet()) {
            if (m.get(k) && host(k)) {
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

    public void revokeAll(String pkg) {
        for (String k : new ArrayList<>(db.grants(pkg).keySet())) {
            set(pkg, k, false);
        }
        setTrust(pkg, false);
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
