package com.tyxy.kuai.perm;

import com.tyxy.kuai.KqApp;
import com.tyxy.kuai.core.Live;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Snap extends Live<Map<String, Boolean>> {

    private static final Snap ONE = new Snap();
    private static volatile Map<String, Boolean> LAST;

    public static Snap one() {
        return ONE;
    }

    public static boolean known() {
        return ONE.ready();
    }

    public static Boolean state(String key) {
        Map<String, Boolean> m = ONE.value();
        if (m == null) {
            return null;
        }
        return m.get(key);
    }

    public static boolean on(String key) {
        Boolean b = state(key);
        return b != null && b;
    }

    public static boolean sure(android.content.Context c, PermDef d) {
        if (d == null) {
            return false;
        }
        Boolean b = state(d.key);
        if (b != null) {
            return b.booleanValue();
        }
        try {
            return HostPerms.granted(c, d);
        } catch (Throwable t) {
            return false;
        }
    }

    public static int countOn(List<PermDef> defs) {
        int n = 0;
        if (defs == null) {
            return 0;
        }
        for (PermDef d : defs) {
            if (d != null && on(d.key)) {
                n++;
            }
        }
        return n;
    }

    public static List<PermDef> left(List<PermDef> defs) {
        List<PermDef> out = new ArrayList<PermDef>();
        if (defs == null) {
            return out;
        }
        for (PermDef d : defs) {
            if (d != null && !on(d.key)) {
                out.add(d);
            }
        }
        return out;
    }

    public static void reload() {
        ONE.invalidate();
        ONE.refresh(true);
    }

    public static void warm() {
        ONE.refresh(false);
    }

    public static String prog() {
        return ONE.progress();
    }

    public static String line() {
        if (!known()) {
            return ONE.busy() ? "正在检测系统授权 " + ONE.progress() : "尚未检测系统授权";
        }
        return "已检测 " + ONE.done() + "/" + ONE.total() + " 项";
    }

    private static void audit(Map<String, Boolean> now) {
        Map<String, Boolean> old = LAST;
        LAST = now;
        if (old == null) {
            return;
        }
        for (PermDef d : Catalog.all()) {
            if (d == null) {
                continue;
            }
            Boolean a = old.get(d.key);
            Boolean b = now.get(d.key);
            if (a == null || b == null || a.equals(b)) {
                continue;
            }
            try {
                com.tyxy.kuai.data.Logs.fromAudit("", d.key, b.booleanValue() ? "grant" : "revoke", d.name);
            } catch (Throwable ignored) {
            }
        }
    }

    @Override
    protected Map<String, Boolean> load() throws Throwable {
        List<PermDef> all = Catalog.all();
        int n = all.size();
        Map<String, Boolean> m = new HashMap<String, Boolean>();
        int i = 0;
        for (PermDef d : all) {
            boolean ok = false;
            try {
                ok = HostPerms.granted(KqApp.app, d);
            } catch (Throwable t) {
                ok = false;
            }
            m.put(d.key, ok);
            i++;
            if (i % 6 == 0 || i == n) {
                publish(new HashMap<String, Boolean>(m), i, n);
            }
        }
        audit(m);
        return m;
    }
}
