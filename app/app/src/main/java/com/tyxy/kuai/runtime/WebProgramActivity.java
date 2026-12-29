package com.tyxy.kuai.runtime;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.ConsoleMessage;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import com.tyxy.kuai.DetailActivity;
import com.tyxy.kuai.KqApp;
import com.tyxy.kuai.data.Logs;
import com.tyxy.kuai.data.Spec;
import com.tyxy.kuai.ui.GlassBg;
import com.tyxy.kuai.ui.KqAct;
import com.tyxy.kuai.ui.T;
import com.tyxy.kuai.ui.U;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

public class WebProgramActivity extends KqAct {

    public static final int REQ_FILE = 7301;
    public static final String SUFFIX = ".kq.local/";

    private Spec spec;
    private WebView web;
    private TextView errBar;
    private Runnable errHide;
    private Bridge bridge;
    private ProgressBar bar;
    private DevPanel dev;
    private String origin = "https://kq.local/";
    private android.webkit.ValueCallback<Uri[]> fileCb;

    public static String hostOf(String id) {
        String s = id == null ? "" : id.toLowerCase();
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < s.length() && b.length() < 40; i++) {
            char c = s.charAt(i);
            if ((c >= 'a' && c <= 'z') || (c >= '0' && c <= '9')) {
                b.append(c);
            } else {
                b.append('-');
            }
        }
        String h = b.toString();
        if (h.length() > 0 && h.charAt(0) != '-') {
            return h;
        }
        return "app" + h;
    }

    public static String originOf(String id) {
        return "https://" + hostOf(id) + SUFFIX;
    }

    public static boolean internal(String url) {
        if (url == null) {
            return false;
        }
        if (url.startsWith("kq://") || url.startsWith("https://kq.local/")) {
            return true;
        }
        return url.startsWith("https://") && url.indexOf(SUFFIX) > 8;
    }

    public static String pathOf(String url) {
        if (url == null) {
            return "";
        }
        if (url.startsWith("https://kq.local/")) {
            return url.substring("https://kq.local/".length());
        }
        int i = url.indexOf(SUFFIX);
        return i < 0 ? "" : url.substring(i + SUFFIX.length());
    }

    public static String fileNameOf(String path) {
        String p = path == null ? "" : path;
        int q = p.indexOf('?');
        if (q >= 0) {
            p = p.substring(0, q);
        }
        int h = p.indexOf('#');
        if (h >= 0) {
            p = p.substring(0, h);
        }
        while (p.startsWith("/")) {
            p = p.substring(1);
        }
        int s = p.lastIndexOf('/');
        return s >= 0 ? p.substring(s + 1) : p;
    }

    @Override
    public void onBackPressed() {
        if (web != null && web.canGoBack()) {
            web.goBack();
            return;
        }
        super.onBackPressed();
    }

    @Override
    protected void onResume() {
        super.onResume();
        String pkg = getIntent().getStringExtra("pkg");
        if (pkg == null) {
            finish();
            return;
        }
        spec = KqApp.app.db.get(pkg);
        if (spec == null) {
            toast("快程序不存在");
            finish();
            return;
        }
        if (web == null) {
            build();
        }
    }

    private void build() {
        origin = originOf(spec.id);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.addView(bar());
        FrameLayout box = new FrameLayout(this);
        web = new WebView(this);
        web.setBackgroundColor(0xFF05070C);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);
        s.setLoadWithOverviewMode(false);
        s.setUseWideViewPort(true);
        s.setSupportZoom(false);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setCacheMode(WebSettings.LOAD_NO_CACHE);
        if (Build.VERSION.SDK_INT >= 21) {
            s.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);
        }
        if (bridge == null) {
            bridge = new Bridge(this, spec.id);
        }
        bridge.bind(web);
        bridge.hook(new Bridge.Hook() {
            @Override
            public void err(String m) {
                showErr(m);
            }
        });
        web.addJavascriptInterface(bridge, Bridge.NAME);
        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView v, String url) {
                if (url == null) {
                    return false;
                }
                if (url.startsWith("https://kq.local/")) {
                    web.loadUrl(origin + pathOf(url));
                    return true;
                }
                if (internal(url)) {
                    return false;
                }
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
                } catch (Throwable ignored) {
                }
                return true;
            }

            @Override
            public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) {
                String url = r.getUrl().toString();
                if (internal(url)) {
                    return file(pathOf(url));
                }
                return null;
            }

            @Override
            public WebResourceResponse shouldInterceptRequest(WebView v, String url) {
                if (internal(url)) {
                    return file(pathOf(url));
                }
                return null;
            }

            @Override
            public void onPageFinished(WebView v, String url) {
                try {
                    v.evaluateJavascript(Bridge.SHIM, null);
                    v.evaluateJavascript("window.__kqArg=" + org.json.JSONObject.quote(com.tyxy.kuai.runtime.KqArg.get()) + ";", null);
                    if ("1".equals(KqApp.app.db.kv("wclear:" + spec.id, ""))) {
                        v.evaluateJavascript("try{localStorage.clear();sessionStorage.clear();}catch(e){}", null);
                        KqApp.app.db.put("wclear:" + spec.id, "");
                    }
                } catch (Throwable ignored) {
                }
            }
        });
        web.setDownloadListener(new android.webkit.DownloadListener() {
            @Override
            public void onDownloadStart(String url, String ua, String cd, String mime, long len) {
                download(url, mime);
            }
        });
        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView v, android.webkit.ValueCallback<Uri[]> cb, FileChooserParams p) {
                if (fileCb != null) {
                    fileCb.onReceiveValue(null);
                }
                fileCb = cb;
                try {
                    startActivityForResult(p.createIntent(), REQ_FILE);
                    return true;
                } catch (Throwable t) {
                    fileCb = null;
                    toast("无法打开文件选择器：" + t.getMessage());
                    return false;
                }
            }

            @Override
            public void onProgressChanged(WebView v, int p) {
                if (bar != null) {
                    bar.setProgress(p);
                    bar.setVisibility(p >= 100 ? View.GONE : View.VISIBLE);
                }
            }

            @Override
            public boolean onConsoleMessage(ConsoleMessage m) {
                if (m == null) {
                    return true;
                }
                int lv = Logs.INFO;
                if (m.messageLevel() == ConsoleMessage.MessageLevel.DEBUG || m.messageLevel() == ConsoleMessage.MessageLevel.TIP) {
                    lv = Logs.DEBUG;
                } else if (m.messageLevel() == ConsoleMessage.MessageLevel.WARNING) {
                    lv = Logs.WARN;
                } else if (m.messageLevel() == ConsoleMessage.MessageLevel.ERROR) {
                    lv = Logs.ERROR;
                }
                String where = "";
                if (m.sourceId() != null && m.sourceId().length() > 0) {
                    where = "  (" + pathOf(m.sourceId()) + ":" + m.lineNumber() + ")";
                }
                Logs.write(lv, Logs.S_CONSOLE, spec.id, m.message() + where);
                return true;
            }
        });
        web.loadUrl(origin + spec.entry);
        box.setPadding(0, 0, 0, navH);
        box.addView(web, new FrameLayout.LayoutParams(-1, -1));
        FrameLayout.LayoutParams elp = new FrameLayout.LayoutParams(-2, -2);
        elp.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        elp.topMargin = T.dp(this, 8);
        elp.leftMargin = T.dp(this, 14);
        elp.rightMargin = T.dp(this, 14);
        errBar = T.text(this, "", 10.5f, 0xFFFFE7EC, true);
        errBar.setSingleLine(true);
        errBar.setEllipsize(android.text.TextUtils.TruncateAt.END);
        errBar.setPadding(T.dp(this, 12), T.dp(this, 7), T.dp(this, 12), T.dp(this, 7));
        GlassBg eg = GlassBg.accent(0xFFFF5D7E);
        eg.radius = T.dp(this, 12);
        errBar.setBackground(eg);
        errBar.setVisibility(View.GONE);
        errBar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                detail();
            }
        });
        box.addView(errBar, elp);
        dev = DevPanel.maybeAttach(this, box, web, spec.id);
        bar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        bar.setMax(100);
        FrameLayout.LayoutParams blp = new FrameLayout.LayoutParams(-1, T.dp(this, 2));
        blp.gravity = Gravity.TOP;
        box.addView(bar, blp);
        col.addView(box, new LinearLayout.LayoutParams(-1, 0, 1f));
        page(col, false);
    }

    private void showErr(String m) {
        if (errBar == null || m == null) {
            return;
        }
        errBar.setText("脚本异常 · " + m);
        errBar.setTag(m);
        errBar.setVisibility(View.VISIBLE);
        if (errHide != null) {
            errBar.removeCallbacks(errHide);
        }
        errHide = new Runnable() {
            @Override
            public void run() {
                if (errBar != null) {
                    errBar.setVisibility(View.GONE);
                }
            }
        };
        errBar.postDelayed(errHide, 6000);
    }

    private void detail() {
        if (errBar == null) {
            return;
        }
        Object t = errBar.getTag();
        String m = t == null ? errBar.getText().toString() : String.valueOf(t);
        try {
            android.app.AlertDialog d = new android.app.AlertDialog.Builder(this)
                    .setTitle("脚本异常详情")
                    .setMessage(m)
                    .setPositiveButton("知道了", null)
                    .create();
            d.show();
        } catch (Throwable ignored) {
        }
    }

    private View bar() {
        LinearLayout b = new LinearLayout(this);
        b.setOrientation(LinearLayout.HORIZONTAL);
        b.setGravity(Gravity.CENTER_VERTICAL);
        b.setPadding(T.dp(this, 12), barH + T.dp(this, 8), T.dp(this, 12), T.dp(this, 8));
        TextView back = T.text(this, "←", 22, T.TEXT, false);
        back.setGravity(Gravity.CENTER);
        back.setLayoutParams(new LinearLayout.LayoutParams(T.dp(this, 36), T.dp(this, 36)));
        back.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                onBackPressed();
            }
        });
        b.addView(back);
        View icon = U.appIcon(this, spec.iconPath(), spec.name, 26);
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(T.dp(this, 26), T.dp(this, 26));
        ilp.leftMargin = T.dp(this, 6);
        b.addView(icon, ilp);
        TextView name = T.text(this, spec.name, 15.5f, T.TEXT, true);
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(0, -2, 1f);
        nlp.leftMargin = T.dp(this, 9);
        b.addView(name, nlp);
        TextView info = T.text(this, "⋯", 20, T.DIM, true);
        info.setGravity(Gravity.CENTER);
        info.setLayoutParams(new LinearLayout.LayoutParams(T.dp(this, 34), T.dp(this, 34)));
        info.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                open(DetailActivity.class, spec.id);
            }
        });
        b.addView(info);
        TextView re = T.text(this, "⟳", 17, T.DIM, true);
        re.setGravity(Gravity.CENTER);
        re.setLayoutParams(new LinearLayout.LayoutParams(T.dp(this, 34), T.dp(this, 34)));
        re.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (web != null) {
                    web.reload();
                }
            }
        });
        b.addView(re);
        return b;
    }

    private WebResourceResponse file(String path) {
        try {
            int q = path.indexOf('?');
            if (q >= 0) {
                path = path.substring(0, q);
            }
            int h = path.indexOf('#');
            if (h >= 0) {
                path = path.substring(0, h);
            }
            try {
                path = java.net.URLDecoder.decode(path, "UTF-8");
            } catch (Throwable ignored) {
            }
            if (path.indexOf('\0') >= 0 || path.contains("..") || path.indexOf('\\') >= 0) {
                return null;
            }
            while (path.startsWith("/")) {
                path = path.substring(1);
            }
            File dir = new File(spec.dir);
            File f = new File(dir, path);
            String base = dir.getCanonicalPath();
            if (!f.getCanonicalPath().startsWith(base)) {
                return null;
            }
            if (f.isDirectory()) {
                File i = new File(f, "index.html");
                if (i.isFile()) {
                    f = i;
                } else {
                    f = new File(spec.dir, spec.entry);
                }
            } else if (!f.isFile()) {
                String name = f.getName();
                File i = new File(f.getParentFile() == null ? dir : f.getParentFile(), "index.html");
                if (name.length() == 0 && i.isFile()) {
                    f = i;
                } else if (name.indexOf('.') < 0 && i.isFile()) {
                    f = i;
                } else if (name.indexOf('.') < 0) {
                    f = new File(spec.dir, spec.entry);
                }
            }
            if (!f.isFile()) {
                return new WebResourceResponse("text/plain", "utf-8", (InputStream) new java.io.ByteArrayInputStream("404".getBytes("UTF-8")));
            }
            String mime = mime(f.getName());
            Map<String, String> hd = new HashMap<>();
            hd.put("Access-Control-Allow-Origin", "*");
            hd.put("Cache-Control", "no-store");
            InputStream in = new FileInputStream(f);
            WebResourceResponse r = new WebResourceResponse(mime, "utf-8", in);
            if (Build.VERSION.SDK_INT >= 21) {
                r.setResponseHeaders(hd);
            }
            return r;
        } catch (Throwable t) {
            return null;
        }
    }

    private String mime(String n) {
        String s = n.toLowerCase();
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

    private void download(String url, String mime) {
        if (url == null) {
            return;
        }
        if (!internal(url)) {
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
            } catch (Throwable ignored) {
            }
            return;
        }
        String path = pathOf(url);
        int q = path.indexOf('?');
        if (q >= 0) {
            path = path.substring(0, q);
        }
        try {
            path = java.net.URLDecoder.decode(path, "UTF-8");
        } catch (Throwable ignored) {
        }
        File src = new File(spec.dir, path);
        if (!src.isFile()) {
            toast("找不到要保存的文件");
            return;
        }
        String name = src.getName();
        if (name.length() == 0) {
            name = "程序文件";
        }
        try {
            File shared = com.tyxy.kuai.data.Paths.shared(this);
            if (!shared.exists()) {
                shared.mkdirs();
            }
            File out = new File(shared, name);
            for (int i = 1; out.exists() && i < 999; i++) {
                out = new File(shared, i + "_" + name);
            }
            FileInputStream in = new FileInputStream(src);
            FileOutputStream os = new FileOutputStream(out);
            byte[] b = new byte[32768];
            int n;
            while ((n = in.read(b)) > 0) {
                os.write(b, 0, n);
            }
            os.flush();
            os.close();
            in.close();
            toast("已保存到 " + out.getAbsolutePath());
            Logs.write(Logs.INFO, Logs.S_WEB, spec.id, "下载 " + name + " → " + out.getAbsolutePath());
        } catch (Throwable t) {
            toast("保存失败：" + t.getMessage());
        }
    }

    @Override
    protected void onActivityResult(int code, int res, Intent data) {
        if (code == REQ_FILE && fileCb != null) {
            Uri[] out = null;
            if (res == RESULT_OK && data != null) {
                if (data.getClipData() != null) {
                    int n = data.getClipData().getItemCount();
                    out = new Uri[n];
                    for (int i = 0; i < n; i++) {
                        out[i] = data.getClipData().getItemAt(i).getUri();
                    }
                } else if (data.getData() != null) {
                    out = new Uri[]{data.getData()};
                }
            }
            fileCb.onReceiveValue(out);
            fileCb = null;
            return;
        }
        super.onActivityResult(code, res, data);
        Bridge.onResult(code, res, data);
    }

    @Override
    protected void onDestroy() {
        if (dev != null) {
            dev.destroy();
        }
        if (web != null) {
            try {
                web.destroy();
            } catch (Throwable ignored) {
            }
        }
        super.onDestroy();
    }
}
