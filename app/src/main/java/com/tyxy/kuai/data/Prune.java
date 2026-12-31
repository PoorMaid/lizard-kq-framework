package com.tyxy.kuai.data;

import android.content.Context;

import com.tyxy.kuai.KqApp;
import com.tyxy.kuai.perm.Catalog;
import com.tyxy.kuai.perm.PermDef;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class Prune {

    public static final int DEFAULT_DAYS = 14;
    public static final int HIGH = 3;

    public static boolean enabled() {
        try {
            return !"0".equals(KqApp.app.db.kv("prune:on", "1"));
        } catch (Throwable t) {
            return true;
        }
    }

    public static void setEnabled(boolean on) {
        Reg.put("prune:on", on ? "1" : "0");
    }

    public static int days() {
        long d = Reg.num("prune:days");
        if (d <= 0) {
            return DEFAULT_DAYS;
        }
        return (int) Math.max(1, Math.min(365, d));
    }

    public static void setDays(int d) {
        Reg.put("prune:days", String.valueOf(Math.max(1, Math.min(365, d))));
    }

    public static long lastAt() {
        return Reg.num("prune:at");
    }

    public static int lastCount() {
        return (int) Reg.num("prune:count");
    }

    public static String lastText() {
        long at = lastAt();
        if (at <= 0) {
            return "尚未执行";
        }
        int n = lastCount();
        return Reg.clock(at) + (n > 0 ? (" 收回 " + n + " 项") : " 无需收回");
    }

    public static JSONArray history() {
        JSONArray arr = new JSONArray();
        try {
            String s = KqApp.app.db.kv("prune:log", "[]");
            JSONArray old = new JSONArray(s);
            for (int i = 0; i < old.length(); i++) {
                arr.put(old.opt(i));
            }
        } catch (Throwable ignored) {
        }
        return arr;
    }

    public static void run(Context c, final String why) {
        if (!enabled()) {
            return;
        }
        long now = System.currentTimeMillis();
        long at = lastAt();
        if (at > 0 && now - at < 20L * 3600 * 1000 && !"手动".equals(why)) {
            return;
        }
        final long days = days() * 86400000L;
        List<JSONObject> done = new ArrayList<JSONObject>();
        try {
            for (Spec s : KqApp.app.installer.list()) {
                if (s == null || !s.enabled) {
                    continue;
                }
                long ref = s.lastRun > 0 ? s.lastRun : s.installed;
                if (ref <= 0 || now - ref < days) {
                    continue;
                }
                Map<String, Boolean> m = KqApp.app.gate.map(s.id);
                int n = 0;
                for (String k : new ArrayList<String>(m.keySet())) {
                    if (!Boolean.TRUE.equals(m.get(k))) {
                        continue;
                    }
                    PermDef d = Catalog.byKey(k);
                    if (d == null || d.level < HIGH) {
                        continue;
                    }
                    KqApp.app.gate.set(s.id, k, false);
                    n++;
                }
                if (n > 0) {
                    JSONObject o = new JSONObject();
                    o.put("pkg", s.id);
                    o.put("name", s.name);
                    o.put("count", n);
                    o.put("at", now);
                    o.put("reason", "超过 " + (days / 86400000L) + " 天未运行");
                    done.add(o);
                    try {
                        Logs.fromAudit(s.id, "", "revoke", "闲置自动收回 " + n + " 项高危权限（" + why + "）");
                    } catch (Throwable ignored) {
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        JSONArray log = new JSONArray();
        for (JSONObject o : done) {
            log.put(o);
        }
        JSONArray old = history();
        for (int i = 0; i < old.length() && log.length() < 20; i++) {
            log.put(old.opt(i));
        }
        Reg.put("prune:log", log.toString());
        Reg.put("prune:at", String.valueOf(now));
        Reg.put("prune:count", String.valueOf(done.size()));
    }
}
