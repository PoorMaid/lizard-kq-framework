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
import com.tyxy.kuai.data.Reg;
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

    private boolean fg = true;
    private boolean tracked = false;

    public static final int REQ_FILE = 7301;
    public static final String SUFFIX = ".kq.local/";

    private Spec spec;
    private WebView web;
    private TextView errBar;
    private boolean recoverShown;
    private Runnable errHide;
    private Bridge bridge;
    private ProgressBar bar;
    private DevPanel dev;
    private String origin = "https://kq.local/";
    private android.webkit.ValueCallback<Uri[]> fileCb;
    private FrameLayout box;
    private FrameLayout.LayoutParams webLp;
    private FrameLayout.LayoutParams errLp;
    private FrameLayout.LayoutParams barLp;
    private View failView;
    private boolean dead;
    private boolean closing;
    private int revives;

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
        if (!spec.enabled) {
            toast("该快程序已被停用");
            finish();
            return;
        }
        if (!tracked) {
            tracked = true;
            Reg.open(spec.id);
        }
        if (web == null) {
            build();
        }
    }

    @Override
    protected void onStart() {
        super.onStart();
        fg = true;
    }

    @Override
    protected void onStop() {
        super.onStop();
        fg = false;
        if (!tracked || spec == null) {
            return;
        }
        final String id = spec.id;
        int mode = Reg.bg(id);
        if (mode == Reg.BG_DENY) {
            com.tyxy.kuai.core.Task.ui(new Runnable() {
                @Override
                public void run() {
                    if (fg) {
                        return;
                    }
                    Reg.close(id);
                    finish();
                }
            }, 800);
            return;
        }
        if (mode == Reg.BG_ALLOW) {
            return;
        }
        com.tyxy.kuai.core.Task.ui(new Runnable() {
            @Override
            public void run() {
                if (fg) {
                    return;
                }
                long d = Reg.close(id);
                Logs.write(Logs.INFO, Logs.S_SYS, id, "智能后台：5 分钟未回前台，已结束" + (d > 0 ? "，本次 " + Reg.dur(d) : ""));
                finish();
            }
        }, 300000);
    }

    private void build() {
        origin = originOf(spec.id);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.addView(bar());
        box = new FrameLayout(this);
        webLp = new FrameLayout.LayoutParams(-1, -1);
        web = createWeb();
        box.addView(web, webLp);
        box.setPadding(0, 0, 0, navH);
        FrameLayout.LayoutParams elp = new FrameLayout.LayoutParams(-2, -2);
        elp.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        elp.topMargin = T.dp(this, 8);
        elp.leftMargin = T.dp(this, 14);
        elp.rightMargin = T.dp(this, 14);
        errBar = T.text(this, "", 10f, 0xFFFFE7EC, false);
        errBar.setMaxLines(3);
        errBar.setEllipsize(android.text.TextUtils.TruncateAt.END);
        errBar.setLineSpacing(T.dp(this, 2), 1f);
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
        errLp = elp;
        box.addView(errBar, errLp);
        dev = DevPanel.maybeAttach(this, box, web, spec.id);
        bar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        bar.setMax(100);
        FrameLayout.LayoutParams blp = new FrameLayout.LayoutParams(-1, T.dp(this, 2));
        blp.gravity = Gravity.TOP;
        barLp = blp;
        box.addView(bar, barLp);
        col.addView(box, new LinearLayout.LayoutParams(-1, 0, 1f));
        page(col, false);
        load();
    }

    private void load() {
        if (web == null) {
            return;
        }
        try {
            hideFail();
            web.loadUrl(target());
        } catch (Throwable t) {
            fail("无法打开页面：" + t.getMessage());
        }
    }

    private void rebuild() {
        if (box == null || spec == null || closing || isFinishing()) {
            return;
        }
        if (dev != null) {
            try {
                dev.destroy();
            } catch (Throwable ignored) {
            }
            dev = null;
        }
        WebView old = web;
        try {
            if (old != null) {
                old.stopLoading();
                old.loadUrl("about:blank");
                old.destroy();
            }
        } catch (Throwable ignored) {
        }
        box.removeAllViews();
        web = createWeb();
        box.addView(web, webLp);
        if (errBar != null && errLp != null) {
            box.addView(errBar, errLp);
        }
        if (bar != null && barLp != null) {
            box.addView(bar, barLp);
        }
        dev = DevPanel.maybeAttach(this, box, web, spec.id);
        load();
    }

    private void renderGone(final WebView v, boolean crashed) {
        dead = true;
        revives++;
        Logs.write(crashed ? Logs.ERROR : Logs.WARN, Logs.S_WEB, spec == null ? "" : spec.id,
                crashed ? "渲染进程崩溃（第 " + revives + " 次），页面已失去响应" : "渲染进程被系统回收（第 " + revives + " 次）");
        if (!WebGuard.revive(this, spec == null ? "" : spec.id, revives - 1)) {
            fail("页面连续崩溃，已停止自动恢复。可以返回列表后再进入，或查看运行日志定位原因。");
            return;
        }
        if (box == null) {
            return;
        }
        box.postDelayed(new Runnable() {
            @Override
            public void run() {
                try {
                    if (web == v) {
                        rebuild();
                    }
                } catch (Throwable t) {
                    fail("页面恢复失败：" + t.getMessage());
                }
            }
        }, 320);
    }

    private void fail(String msg) {
        if (box == null) {
            return;
        }
        final String pkg = spec == null ? "" : spec.id;
        Logs.write(Logs.ERROR, Logs.S_WEB, pkg, "页面不可用：" + msg);
        dead = true;
        hideFail();
        failView = WebGuard.errorPage(this, "页面加载失败", msg, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                retry();
            }
        });
        box.addView(failView, new FrameLayout.LayoutParams(-1, -1));
        if (bar != null) {
            bar.setVisibility(View.GONE);
        }
        if (spec != null && !recoverShown) {
            int n = com.tyxy.kuai.data.Recover.fail(pkg);
            if (com.tyxy.kuai.data.Recover.shouldPrompt(pkg, n)) {
                recoverShown = true;
                com.tyxy.kuai.data.Recover.prompt(this, spec, new Runnable() {
                    @Override
                    public void run() {
                        recoverShown = false;
                        retry();
                    }
                });
            }
        }
    }

    private void retry() {
        recoverShown = false;
        hideFail();
        if (dead) {
            dead = false;
            revives = 0;
            rebuild();
            return;
        }
        load();
    }

    private void hideFail() {
        if (failView != null && box != null) {
            box.removeView(failView);
            failView = null;
        }
    }

    private WebView createWeb() {
        final WebView w = new WebView(this);
        w.setBackgroundColor(0xFF05070C);
        WebGuard.base(w.getSettings());
        if (bridge == null) {
            bridge = new Bridge(this, spec.id);
        }
        bridge.bind(w);
        bridge.hook(new Bridge.Hook() {
            @Override
            public void err(String m) {
                showErr(m);
            }
        });
        w.addJavascriptInterface(bridge, Bridge.NAME);
        w.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView v, String url) {
                if (url == null) {
                    return false;
                }
                if (url.startsWith("https://kq.local/")) {
                    v.loadUrl(origin + pathOf(url));
                    return true;
                }
                if (internal(url)) {
                    return false;
                }
                if (spec.external() && (url.startsWith("http://") || url.startsWith("https://"))) {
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
                if (!dead && spec != null) {
                    com.tyxy.kuai.data.Recover.ok(spec.id);
                    if (spec.external() && url != null && (url.startsWith("http://") || url.startsWith("https://"))) {
                        com.tyxy.kuai.data.Reg.notePage(spec.id, url);
                    }
                }
                revives = 0;
                dead = false;
                try {
                    WebGuard.inject(v, spec == null ? "" : spec.id, spec == null ? "" : spec.inject);
                    if (spec != null && "1".equals(KqApp.app.db.kv("wclear:" + spec.id, ""))) {
                        v.evaluateJavascript("try{localStorage.clear();sessionStorage.clear();}catch(e){}", null);
                        KqApp.app.db.put("wclear:" + spec.id, "");
                    }
                } catch (Throwable ignored) {
                }
            }

            @android.annotation.TargetApi(23)
            @Override
            public void onReceivedError(WebView v, WebResourceRequest r, android.webkit.WebResourceError e) {
                if (r == null || !r.isForMainFrame()) {
                    return;
                }
                fail(WebGuard.describe(e == null ? 0 : e.getErrorCode(), e == null ? "" : String.valueOf(e.getDescription())));
            }

            @Override
            public void onReceivedError(WebView v, int code, String desc, String url) {
                if (url == null || url.startsWith("about:")) {
                    return;
                }
                fail(WebGuard.describe(code, desc));
            }

            @Override
            public void onReceivedSslError(WebView v, android.webkit.SslErrorHandler handler, android.net.http.SslError error) {
                Logs.write(Logs.ERROR, Logs.S_WEB, spec == null ? "" : spec.id, "证书校验失败，已拒绝加载：" + (error == null ? "" : error.getUrl()));
                if (handler != null) {
                    handler.cancel();
                }
                fail("服务器证书校验不通过，已停止加载。若这是可信站点，请联系站点维护方更新证书。");
            }

            @android.annotation.TargetApi(26)
            @Override
            public boolean onRenderProcessGone(WebView v, android.webkit.RenderProcessGoneDetail d) {
                renderGone(v, d == null || d.didCrash());
                return true;
            }
        });
        w.setDownloadListener(new android.webkit.DownloadListener() {
            @Override
            public void onDownloadStart(String url, String ua, String cd, String mime, long len) {
                download(url, mime);
            }
        });
        w.setWebChromeClient(new WebChromeClient() {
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
                Logs.write(lv, Logs.S_CONSOLE, spec == null ? "" : spec.id, m.message() + where);
                return true;
            }
        });
        return w;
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
        return WebFiles.open(this, spec == null ? "" : spec.id, path);
    }

    private String target() {
        String page = Reg.startPage(spec.id);
        if (page != null && (page.startsWith("http://") || page.startsWith("https://"))) {
            return page;
        }
        if (spec.external()) {
            if (page != null && (page.startsWith("http://") || page.startsWith("https://"))) {
                return page;
            }
            return spec.target();
        }
        String p = page != null && page.length() > 0 ? page : spec.entry;
        return originOf(spec.id) + p;
    }

    private String mime(String n) {
        return WebFiles.mime(n);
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
        closing = true;
        if (tracked && spec != null) {
            Reg.close(spec.id);
        }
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
