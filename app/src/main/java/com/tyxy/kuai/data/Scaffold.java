package com.tyxy.kuai.data;

import android.content.Context;
import android.content.res.AssetManager;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

public class Scaffold {

    public static final String TPL = "devkit/templates";
    public static final String BLANK = "blank";

    public static class Kind {
        public String id;
        public String label;
        public String desc;
        public boolean blank;
    }

    public static class Result {
        public Spec spec;
        public boolean suggested;
        public List<String> warn = new ArrayList<>();
    }

    private final Context c;
    private final Installer inst;

    public Scaffold(Context c, Installer inst) {
        this.c = c;
        this.inst = inst;
    }

    public List<Kind> kinds() {
        List<Kind> l = new ArrayList<>();
        Kind blank = new Kind();
        blank.id = BLANK;
        blank.blank = true;
        blank.label = "空白网页";
        blank.desc = "一张干净页面，从零开始写";
        l.add(blank);
        try {
            String[] ds = c.getAssets().list(TPL);
            if (ds != null) {
                for (String d : ds) {
                    if (d.equals(BLANK)) {
                        continue;
                    }
                    try {
                        JSONObject o = new JSONObject(text(TPL + "/" + d + "/manifest.json"));
                        if (!"web".equalsIgnoreCase(o.optString("type", "web"))) {
                            continue;
                        }
                        Kind k = new Kind();
                        k.id = d;
                        k.label = o.optString("name", d);
                        k.desc = o.optString("desc", "");
                        l.add(k);
                    } catch (Throwable ignored) {
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        return l;
    }

    public String freePkg(String name) {
        String base = suggestPkg(name);
        String p = base;
        int i = 2;
        while (inst.has(p)) {
            p = base + i;
            i++;
        }
        return p;
    }

    public static String suggestPkg(String name) {
        String s = name == null ? "" : name.toLowerCase();
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if ((ch >= 'a' && ch <= 'z') || (ch >= '0' && ch <= '9')) {
                b.append(ch);
            } else if (b.length() > 0 && b.charAt(b.length() - 1) != '.') {
                b.append('.');
            }
        }
        String tail = b.toString().replaceAll("^\\.+", "").replaceAll("\\.+$", "").replaceAll("\\.{2,}", ".");
        if (tail.length() < 2 || !Character.isLetter(tail.charAt(0))) {
            tail = "app" + Integer.toHexString((name == null ? "" : name).hashCode());
        }
        if (tail.length() > 24) {
            tail = tail.substring(0, 24);
        }
        return "com.tyxy.kq." + tail;
    }

    public Kind kind(String id) {
        for (Kind k : kinds()) {
            if (k.id.equals(id)) {
                return k;
            }
        }
        return null;
    }

    public Result create(String kind, String pkg, String name, String author) throws Exception {
        String kp = kind == null ? "" : kind.trim();
        String pp = pkg == null ? "" : pkg.trim();
        String np = name == null ? "" : name.trim();
        String ap = author == null ? "" : author.trim();
        if (!Parser.idOk(pp)) {
            throw new Exception("包名要字母开头、4-64 位，只能用字母、数字、下划线和点，例如 com.tyxy.kq.mine");
        }
        if (np.length() == 0) {
            throw new Exception("给程序起个名字");
        }
        if (np.length() > 24) {
            throw new Exception("名字最多 24 个字");
        }
        if (inst.has(pp)) {
            throw new Exception("包名 " + pp + " 已经被占用，换一个");
        }
        Kind k = kind(kp);
        if (k == null) {
            throw new Exception("模板不存在：" + kp);
        }
        File dir = Paths.versionDir(c, pp, 1);
        if (!dir.mkdirs()) {
            throw new Exception("无法创建程序目录");
        }
        try {
            if (k.blank) {
                blank(dir, pp, np, ap);
            } else {
                if (!copy(TPL + "/" + kp, dir)) {
                    throw new Exception("模板文件缺失，重新安装框架或从开发套件里找 templates/" + kp);
                }
            }
            File man = new File(dir, "manifest.json");
            JSONObject o = new JSONObject(read(man));
            o.put("id", pp);
            o.put("name", np);
            o.put("author", ap.length() == 0 ? "未署名" : ap);
            o.put("version", "1.0.0");
            o.put("versionCode", 1);
            o.remove("sig");
            write(man, o.toString(2) + "\n");
            Installer.Result ir = inst.registerDir(dir);
            Result r = new Result();
            r.spec = ir.spec;
            r.warn = ir.warn;
            r.suggested = applySuggest(ir.spec);
            return r;
        } catch (Throwable t) {
            Installer.rm(dir);
            if (t instanceof Exception) {
                throw (Exception) t;
            }
            throw new Exception(String.valueOf(t.getMessage()));
        }
    }

    private boolean applySuggest(Spec s) {
        try {
            com.tyxy.kuai.perm.Gate g = com.tyxy.kuai.KqApp.app.gate;
            if (g == null || s.suggest.isEmpty()) {
                return false;
            }
            g.applySuggest(s);
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    private void blank(File dir, String pkg, String name, String author) throws Exception {
        File www = new File(dir, "www");
        if (!www.mkdirs()) {
            throw new Exception("无法创建 www 目录");
        }
        write(new File(dir, "manifest.json"), Parser.template());
        String html = blankHtml(name);
        write(new File(www, "index.html"), html);
        File res = new File(dir, "res");
        if (res.mkdirs()) {
            try {
                byte[] icon = bytes(TPL + "/web/res/icon.png");
                write(new File(res, "icon.png"), icon);
            } catch (Throwable ignored) {
                res.delete();
            }
        }
    }

    private static String blankHtml(String name) {
        String n = name == null ? "" : name;
        StringBuilder b = new StringBuilder();
        b.append("<!DOCTYPE html>\n<html lang=\"zh-CN\">\n<head>\n<meta charset=\"utf-8\">\n");
        b.append("<meta name=\"viewport\" content=\"width=device-width,initial-scale=1,viewport-fit=cover\">\n");
        b.append("<title>").append(n).append("</title>\n<style>\n");
        b.append("*{box-sizing:border-box}\n");
        b.append("body{margin:0;min-height:100vh;background:#0a1412;color:#e8f5f1;");
        b.append("font:15px/1.7 -apple-system,\"PingFang SC\",\"Microsoft YaHei\",sans-serif;\n");
        b.append("display:flex;align-items:center;justify-content:center;padding:24px}\n");
        b.append("main{width:100%;max-width:420px}\n");
        b.append("h1{font-size:22px;margin:0 0 6px}\n");
        b.append("p{color:#7fa89c;font-size:13px;margin:0 0 18px}\n");
        b.append("button{width:100%;padding:14px;border:0;border-radius:16px;font-size:15px;\n");
        b.append("color:#04120f;background:linear-gradient(180deg,#4fe0b0,#2ec49a);font-weight:600}\n");
        b.append("code{color:#4fe0b0}\n");
        b.append("</style>\n</head>\n<body>\n<main>\n");
        b.append("<h1>").append(n).append("</h1>\n");
        b.append("<p id=\"sub\">页面已可运行，修改 <code>www/index.html</code> 即可替换为自定义内容。</p>\n");
        b.append("<button id=\"hi\">点我试试框架接口</button>\n");
        b.append("</main>\n<script>\n");
        b.append("(function(){\n");
        b.append("  function ready(fn){\n");
        b.append("    var n=0;\n");
        b.append("    var t=setInterval(function(){\n");
        b.append("      if(window.kq&&window.kq.call){clearInterval(t);fn(window.kq);}\n");
        b.append("      else if(++n>100){clearInterval(t);}\n");
        b.append("    },50);\n");
        b.append("  }\n");
        b.append("  ready(function(k){\n");
        b.append("    k.info().then(function(i){\n");
        b.append("      document.getElementById('sub').textContent=i.name+' · v'+i.version+' · '+i.id;\n");
        b.append("    }).catch(function(){ });\n");
        b.append("    document.getElementById('hi').addEventListener('click',function(){\n");
        b.append("      k.toast('框架接口通了');\n");
        b.append("    });\n");
        b.append("  });\n");
        b.append("})();\n");
        b.append("</script>\n</body>\n</html>\n");
        return b.toString();
    }

    private boolean copy(String assetDir, File to) {
        try {
            String[] list = c.getAssets().list(assetDir);
            if (list == null || list.length == 0) {
                return false;
            }
            if (!to.exists() && !to.mkdirs()) {
                return false;
            }
            for (String n : list) {
                String ap = assetDir + "/" + n;
                File f = new File(to, n);
                String[] sub = c.getAssets().list(ap);
                if (sub != null && sub.length > 0) {
                    if (!copy(ap, f)) {
                        return false;
                    }
                } else {
                    write(f, bytes(ap));
                }
            }
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    private String text(String assetPath) throws Exception {
        return new String(bytes(assetPath), "UTF-8");
    }

    private byte[] bytes(String assetPath) throws Exception {
        AssetManager am = c.getAssets();
        InputStream in = am.open(assetPath);
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) {
            bo.write(buf, 0, n);
        }
        in.close();
        return bo.toByteArray();
    }

    private static String read(File f) throws Exception {
        java.io.FileInputStream in = new java.io.FileInputStream(f);
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) {
            bo.write(buf, 0, n);
        }
        in.close();
        return new String(bo.toByteArray(), "UTF-8");
    }

    private static void write(File f, byte[] b) throws Exception {
        File p = f.getParentFile();
        if (p != null && !p.exists()) {
            p.mkdirs();
        }
        FileOutputStream os = new FileOutputStream(f);
        os.write(b);
        os.close();
    }

    private static void write(File f, String s) throws Exception {
        write(f, s.getBytes("UTF-8"));
    }
}
