package com.tyxy.kuai.runtime;

import android.content.Context;
import android.os.Build;
import android.webkit.WebResourceResponse;

import com.tyxy.kuai.KqApp;
import com.tyxy.kuai.data.Spec;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

public class WebFiles {

    private WebFiles() {
    }

    public static WebResourceResponse open(Context c, String pkg, String path) {
        try {
            Spec spec = KqApp.app.db.get(pkg);
            if (spec == null || spec.dir == null) {
                return null;
            }
            String p = clean(path);
            if (p == null) {
                return null;
            }
            File dir = new File(spec.dir);
            File f = new File(dir, p);
            String base = dir.getCanonicalPath();
            String canon = f.getCanonicalPath();
            if (!canon.equals(base) && !canon.startsWith(base + File.separator)) {
                return null;
            }
            f = resolve(spec, dir, f);
            if (!f.isFile()) {
                return new WebResourceResponse("text/plain", "utf-8", (InputStream) new ByteArrayInputStream("404".getBytes("UTF-8")));
            }
            Map<String, String> hd = new HashMap<>();
            hd.put("Access-Control-Allow-Origin", "*");
            hd.put("Cache-Control", "no-store");
            String mn = mime(f.getName());
            InputStream in;
            if ("text/html".equals(mn) && f.length() < 4194304L) {
                byte[] raw = read(f);
                String html = new String(raw, "UTF-8");
                in = new ByteArrayInputStream(injectShim(html).getBytes("UTF-8"));
            } else {
                in = new FileInputStream(f);
            }
            WebResourceResponse r = new WebResourceResponse(mn, "utf-8", in);
            if (Build.VERSION.SDK_INT >= 21) {
                r.setResponseHeaders(hd);
            }
            return r;
        } catch (Throwable t) {
            return null;
        }
    }

    private static byte[] read(File f) throws Exception {
        java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
        FileInputStream in = new FileInputStream(f);
        byte[] buf = new byte[16384];
        int n;
        while ((n = in.read(buf)) > 0) {
            out.write(buf, 0, n);
        }
        in.close();
        return out.toByteArray();
    }

    static String injectShim(String html) {
        if (html == null || html.length() == 0) {
            return "";
        }
        if (html.contains("window.kq=api")) {
            return html;
        }
        String tag = "<script>" + Bridge.SHIM + "</script>";
        String low = html.toLowerCase();
        int i = low.indexOf("<head");
        if (i >= 0) {
            int gt = html.indexOf('>', i);
            if (gt > 0) {
                return html.substring(0, gt + 1) + tag + html.substring(gt + 1);
            }
        }
        i = low.indexOf("<html");
        if (i >= 0) {
            int gt = html.indexOf('>', i);
            if (gt > 0) {
                return html.substring(0, gt + 1) + tag + html.substring(gt + 1);
            }
        }
        return tag + html;
    }

    private static File resolve(Spec spec, File dir, File f) {
        if (f.isDirectory()) {
            File i = new File(f, "index.html");
            if (i.isFile()) {
                return i;
            }
            return new File(spec.dir, spec.entry == null || spec.entry.length() == 0 ? "index.html" : spec.entry);
        }
        if (f.isFile()) {
            return f;
        }
        String name = f.getName();
        File parent = f.getParentFile() == null ? dir : f.getParentFile();
        File i = new File(parent, "index.html");
        if (name.length() == 0 && i.isFile()) {
            return i;
        }
        if (name.indexOf('.') < 0 && i.isFile()) {
            return i;
        }
        if (name.indexOf('.') < 0) {
            return new File(spec.dir, spec.entry == null || spec.entry.length() == 0 ? "index.html" : spec.entry);
        }
        return f;
    }

    public static String clean(String path) {
        String p = path == null ? "" : path;
        int q = p.indexOf('?');
        if (q >= 0) {
            p = p.substring(0, q);
        }
        int h = p.indexOf('#');
        if (h >= 0) {
            p = p.substring(0, h);
        }
        try {
            p = java.net.URLDecoder.decode(p, "UTF-8");
        } catch (Throwable ignored) {
        }
        if (p.indexOf('\0') >= 0 || p.contains("..") || p.indexOf('\\') >= 0) {
            return null;
        }
        while (p.startsWith("/")) {
            p = p.substring(1);
        }
        return p;
    }

    public static String mime(String n) {
        String s = n == null ? "" : n.toLowerCase();
        if (s.endsWith(".html") || s.endsWith(".htm")) {
            return "text/html";
        }
        if (s.endsWith(".js") || s.endsWith(".mjs")) {
            return "application/javascript";
        }
        if (s.endsWith(".css")) {
            return "text/css";
        }
        if (s.endsWith(".json")) {
            return "application/json";
        }
        if (s.endsWith(".png")) {
            return "image/png";
        }
        if (s.endsWith(".jpg") || s.endsWith(".jpeg")) {
            return "image/jpeg";
        }
        if (s.endsWith(".svg")) {
            return "image/svg+xml";
        }
        if (s.endsWith(".webp")) {
            return "image/webp";
        }
        if (s.endsWith(".gif")) {
            return "image/gif";
        }
        if (s.endsWith(".woff2")) {
            return "font/woff2";
        }
        if (s.endsWith(".woff")) {
            return "font/woff";
        }
        if (s.endsWith(".ttf")) {
            return "font/ttf";
        }
        if (s.endsWith(".mp3")) {
            return "audio/mpeg";
        }
        if (s.endsWith(".mp4")) {
            return "video/mp4";
        }
        if (s.endsWith(".wasm")) {
            return "application/wasm";
        }
        if (s.endsWith(".txt") || s.endsWith(".md") || s.endsWith(".log")) {
            return "text/plain";
        }
        if (s.endsWith(".csv")) {
            return "text/csv";
        }
        if (s.endsWith(".xml")) {
            return "text/xml";
        }
        if (s.endsWith(".webmanifest") || s.endsWith(".webapp")) {
            return "application/manifest+json";
        }
        if (s.endsWith(".webm")) {
            return "video/webm";
        }
        if (s.endsWith(".wav")) {
            return "audio/wav";
        }
        if (s.endsWith(".ogg") || s.endsWith(".opus")) {
            return "audio/ogg";
        }
        if (s.endsWith(".ico")) {
            return "image/x-icon";
        }
        if (s.endsWith(".otf")) {
            return "font/otf";
        }
        if (s.endsWith(".pdf")) {
            return "application/pdf";
        }
        return "application/octet-stream";
    }
}
