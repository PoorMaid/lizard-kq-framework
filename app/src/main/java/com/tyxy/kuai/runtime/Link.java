package com.tyxy.kuai.runtime;

import android.content.Context;
import android.content.Intent;

import com.tyxy.kuai.KqApp;
import com.tyxy.kuai.ProgramRouterActivity;
import com.tyxy.kuai.data.Reg;
import com.tyxy.kuai.data.Spec;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class Link {

    public static final int MAX_DATA = 64 * 1024;

    private Link() {
    }

    public static List<Spec> targets() {
        List<Spec> out = new ArrayList<Spec>();
        try {
            for (Spec s : KqApp.app.installer.list()) {
                if (s == null || !s.enabled) {
                    continue;
                }
                if (Reg.hidden(s.id)) {
                    continue;
                }
                if (!Reg.linkable(s.id)) {
                    continue;
                }
                out.add(s);
            }
        } catch (Throwable ignored) {
        }
        return out;
    }

    public static JSONObject brief(Context c, Spec s, String self) {
        JSONObject o = new JSONObject();
        try {
            o.put("pkg", s.id);
            o.put("name", s.name);
            o.put("version", s.version);
            o.put("vcode", s.vcode);
            o.put("type", s.type);
            o.put("ui", s.ui);
            o.put("desc", s.desc == null ? "" : s.desc);
            o.put("category", s.category == null ? "" : s.category);
            o.put("self", s.id.equals(self));
        } catch (Throwable ignored) {
        }
        return o;
    }

    public static JSONArray list(Context c, String self) {
        JSONArray arr = new JSONArray();
        for (Spec s : targets()) {
            arr.put(brief(c, s, self));
        }
        return arr;
    }

    public static Spec find(String pkg) {
        if (pkg == null || pkg.length() == 0) {
            return null;
        }
        try {
            return KqApp.app.db.get(pkg);
        } catch (Throwable t) {
            return null;
        }
    }

    public static JSONObject info(Context c, String pkg, String self) throws Exception {
        Spec s = find(pkg);
        if (s == null) {
            throw new Exception("没有安装这个快程序：" + pkg);
        }
        JSONObject o = brief(c, s, self);
        try {
            o.put("hidden", Reg.hidden(s.id));
            o.put("enabled", s.enabled);
            o.put("running", ProgramService.running(s.id));
            o.put("bg", Reg.bg(s.id));
            o.put("autostart", Reg.autostart(s.id));
            o.put("linkable", Reg.linkable(s.id));
            JSONArray perms = new JSONArray();
            if (s.perms != null) {
                for (String k : s.perms) {
                    perms.put(k);
                }
            }
            o.put("perms", perms);
            o.put("permCount", perms.length());
        } catch (Throwable ignored) {
        }
        return o;
    }

    public static String dataText(JSONObject a) {
        if (a == null) {
            return "";
        }
        Object d = a.opt("data");
        if (d == null || d == JSONObject.NULL) {
            String s = a.optString("params", "");
            return s;
        }
        if (d instanceof String) {
            return (String) d;
        }
        if (d instanceof JSONObject) {
            return ((JSONObject) d).toString();
        }
        if (d instanceof JSONArray) {
            return ((JSONArray) d).toString();
        }
        return String.valueOf(d);
    }

    public static void open(Context c, String from, Spec target, String arg, String data) throws Exception {
        if (target == null) {
            throw new Exception("目标快程序不存在");
        }
        if (!target.enabled) {
            throw new Exception("目标快程序已停用：" + target.id);
        }
        if (!Reg.linkable(target.id)) {
            throw new Exception("目标快程序未开放互联：" + target.id);
        }
        if (data != null && data.length() > MAX_DATA) {
            throw new Exception("传递的数据超过 64KB，请改用文件或接口自行传输");
        }
        if (data != null && data.length() > 0 && !valid(data)) {
            throw new Exception("data 必须是 JSON 对象或字符串");
        }
        KqArg.set(target.id, arg, data == null ? "" : data, from == null ? "" : from);
        Intent i = new Intent(c, ProgramRouterActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        i.putExtra("pkg", target.id);
        i.putExtra("arg", arg == null ? "" : arg);
        i.putExtra("_kqLink", true);
        c.startActivity(i);
        try {
            com.tyxy.kuai.data.Logs.fromAudit(from == null ? "" : from, "cap.link", "link", target.id);
        } catch (Throwable ignored) {
        }
    }

    private static boolean valid(String data) {
        String t = data.trim();
        if (t.length() == 0) {
            return true;
        }
        if (t.startsWith("{") || t.startsWith("[")) {
            try {
                if (t.startsWith("{")) {
                    new JSONObject(t);
                } else {
                    new JSONArray(t);
                }
                return true;
            } catch (Throwable x) {
                return false;
            }
        }
        return true;
    }
}
