package com.tyxy.kuai.data;

import com.tyxy.kuai.perm.Catalog;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class Parser {

    public static class Result {
        public Spec spec;
        public List<String> warn = new ArrayList<>();
        public List<String> unknown = new ArrayList<>();
    }

    public static Result parse(String json) throws Exception {
        JSONObject o;
        try {
            o = new JSONObject(json);
        } catch (Throwable t) {
            throw new Exception("manifest.json 不是合法 JSON：" + t.getMessage());
        }
        Result r = new Result();
        Spec s = new Spec();
        s.raw = json;
        s.spec = o.optString("spec", "kqp/1");
        if (!s.spec.startsWith("kqp/")) {
            throw new Exception("spec 字段必须是 kqp/1 形式，当前为 " + s.spec);
        }
        s.id = o.optString("id", "").trim();
        if (!idOk(s.id)) {
            throw new Exception("id 非法：需字母开头，4-64 位，仅字母数字下划线与点");
        }
        s.name = o.optString("name", "").trim();
        if (s.name.length() == 0) {
            throw new Exception("缺少 name（应用名）");
        }
        if (s.name.length() > 24) {
            r.warn.add("name 超过 24 字，界面会截断显示");
        }
        s.version = o.optString("version", "1.0.0");
        s.vcode = o.optInt("versionCode", 1);
        s.author = o.optString("author", "未署名");
        s.desc = o.optString("desc", o.optString("description", ""));
        s.icon = o.optString("icon", "");
        s.type = o.optString("type", "web").toLowerCase();
        if (!s.type.equals("web") && !s.type.equals("native")) {
            throw new Exception("type 仅支持 web 或 native");
        }
        s.entry = o.optString("entry", "").trim();
        s.url = o.optString("url", "").trim();
        s.inject = o.optString("inject", "");
        s.ui = o.optBoolean("ui", true);
        if (s.entry.length() == 0 && s.url.length() == 0) {
            throw new Exception("缺少 entry（web 填页面路径或网址，native 填入口类名）");
        }
        if (s.entry.length() > 0 && s.url.length() == 0 && (s.entry.startsWith("http://") || s.entry.startsWith("https://"))) {
            s.url = s.entry;
            s.entry = "";
        }
        if (s.type.equals("native") && s.url.length() > 0) {
            throw new Exception("原生快程序不能用 url 字段，入口请用 entry 填类名");
        }
        JSONObject win = o.optJSONObject("window");
        if (win != null) {
            s.orientation = win.optString("orientation", "portrait");
            s.theme = win.optString("theme", "dark");
            s.immersive = win.optBoolean("immersive", true);
        }
        s.minHost = o.optInt("minHost", 1);
        s.homepage = o.optString("homepage", "");
        s.category = o.optString("category", "");
        JSONArray ps = o.optJSONArray("permissions");
        if (ps != null) {
            for (int i = 0; i < ps.length(); i++) {
                String k = ps.optString(i, "").trim();
                if (k.length() == 0 || s.perms.contains(k)) {
                    continue;
                }
                if (Catalog.byKey(k) == null) {
                    r.unknown.add(k);
                } else {
                    s.perms.add(k);
                }
            }
        }
        JSONObject sig = o.optJSONObject("sig");
        if (sig != null) {
            s.sigVer = sig.optInt("v", 0);
            s.sigKey = sig.optString("key", "");
            s.sigHash = sig.optString("h", "");
            if (s.sigHash.length() > 0 && !s.sigHash.matches("[0-9a-fA-F]{64}")) {
                r.warn.add("sig.h 不是 64 位十六进制，签名会被判无效");
            }
        }
        JSONArray sg = o.optJSONArray("suggest");
        if (sg != null) {
            for (int i = 0; i < sg.length(); i++) {
                String k = sg.optString(i, "").trim();
                if (Catalog.byKey(k) != null && !s.suggest.contains(k)) {
                    s.suggest.add(k);
                }
            }
        }
        if (r.unknown.size() > 0) {
            r.warn.add("忽略未知权限：" + join(r.unknown));
        }
        if (s.type.equals("native")) {
            r.warn.add("原生快程序与宿主同进程同权限，请只安装可信来源");
        }
        r.spec = s;
        return r;
    }

    public static boolean idOk(String id) {
        return id != null && id.matches("[a-zA-Z][a-zA-Z0-9_.]{3,63}");
    }

    public static String template() {
        StringBuilder b = new StringBuilder();
        b.append("{\n");
        b.append("  \"spec\": \"kqp/1\",\n");
        b.append("  \"id\": \"com.tyxy.demo\",\n");
        b.append("  \"name\": \"我的快程序\",\n");
        b.append("  \"version\": \"1.0.0\",\n");
        b.append("  \"versionCode\": 1,\n");
        b.append("  \"author\": \"你的名字\",\n");
        b.append("  \"desc\": \"一句话介绍这个快程序\",\n");
        b.append("  \"category\": \"工具\",\n");
        b.append("  \"icon\": \"res/icon.png\",\n");
        b.append("  \"type\": \"web\",\n");
        b.append("  \"entry\": \"www/index.html\",\n");
        b.append("  \"window\": {\"orientation\": \"portrait\", \"theme\": \"dark\", \"immersive\": true},\n");
        b.append("  \"permissions\": [\"cap.net\", \"cap.file_app\", \"cap.ui\"],\n");
        b.append("  \"suggest\": [\"cap.net\", \"cap.file_app\"],\n");
        b.append("  \"minHost\": 1,\n");
        b.append("  \"homepage\": \"\"\n");
        b.append("}\n");
        return b.toString();
    }

    private static String join(List<String> l) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < l.size(); i++) {
            if (i > 0) {
                b.append("、");
            }
            b.append(l.get(i));
        }
        return b.toString();
    }

    public static void reparse(Spec s) {
        if (s == null || s.raw == null || s.raw.length() == 0) {
            return;
        }
        try {
            org.json.JSONObject o = new org.json.JSONObject(s.raw);
            s.desc = o.optString("desc", s.desc);
            s.category = o.optString("category", s.category);
            if (s.author == null || s.author.length() == 0) {
                s.author = o.optString("author", "");
            }
            s.minHost = o.optInt("minHost", 1);
            s.homepage = o.optString("homepage", s.homepage);
            s.url = o.optString("url", s.url);
            s.inject = o.optString("inject", s.inject);
            s.ui = o.optBoolean("ui", s.ui);
            if (s.entry != null && (s.entry.startsWith("http://") || s.entry.startsWith("https://")) && (s.url == null || s.url.length() == 0)) {
                s.url = s.entry;
                s.entry = "";
            }
            s.perms.clear();
            s.suggest.clear();
            org.json.JSONArray ps = o.optJSONArray("permissions");
            if (ps != null) {
                for (int i = 0; i < ps.length(); i++) {
                    String k = ps.optString(i, "").trim();
                    if (k.length() > 0 && Catalog.byKey(k) != null && !s.perms.contains(k)) {
                        s.perms.add(k);
                    }
                }
            }
            org.json.JSONArray sg = o.optJSONArray("suggest");
            if (sg != null) {
                for (int i = 0; i < sg.length(); i++) {
                    String k = sg.optString(i, "").trim();
                    if (k.length() > 0 && Catalog.byKey(k) != null && !s.suggest.contains(k)) {
                        s.suggest.add(k);
                    }
                }
            }
            org.json.JSONObject sig = o.optJSONObject("sig");
            if (sig != null) {
                s.sigVer = sig.optInt("v", 0);
                s.sigKey = sig.optString("key", "");
                s.sigHash = sig.optString("h", "");
            }
            org.json.JSONObject win = o.optJSONObject("window");
            if (win != null) {
                s.orientation = win.optString("orientation", s.orientation);
                s.theme = win.optString("theme", s.theme);
                s.immersive = win.optBoolean("immersive", s.immersive);
            }
        } catch (Throwable ignored) {
        }
    }
}
