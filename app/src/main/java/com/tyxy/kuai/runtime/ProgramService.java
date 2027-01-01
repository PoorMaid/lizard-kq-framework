package com.tyxy.kuai.runtime;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.os.Build;
import dalvik.system.DexClassLoader;
import android.os.IBinder;
import android.view.View;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import com.tyxy.kuai.KqApp;
import com.tyxy.kuai.data.Logs;
import com.tyxy.kuai.data.Reg;
import com.tyxy.kuai.data.Spec;
import com.tyxy.kuai.sdk.IKqProgram;
import com.tyxy.kuai.sdk.KqContext;

import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ProgramService extends Service {

    public static final String ACTION_START = "com.tyxy.kuai.BG_START";
    public static final String ACTION_STOP = "com.tyxy.kuai.BG_STOP";
    private static final String CH = "kq_bg";
    private static final int NID = 4100;

    private static ProgramService inst;

    private final Map<String, Holder> run = new LinkedHashMap<>();

    public static class Holder {
        public String pkg;
        public Spec spec;
        public WebView web;
        public Bridge bridge;
        public IKqProgram prog;
        public View view;
        public long since;
    }

    public static class State {
        public String id = "";
        public String name = "";
        public String type = "web";
        public long since;
        public int bg = 0;
    }

    public static List<State> states() {
        List<State> out = new ArrayList<>();
        if (inst == null) {
            return out;
        }
        for (Holder h : inst.run.values()) {
            State st = new State();
            st.id = h.pkg;
            st.name = h.spec == null ? h.pkg : h.spec.name;
            st.type = h.spec == null ? "web" : h.spec.type;
            st.since = h.since;
            st.bg = Reg.bg(h.pkg);
            out.add(st);
        }
        return out;
    }

    public static boolean running(String id) {
        return inst != null && id != null && inst.run.containsKey(id);
    }

    public static List<String> ids() {
        return inst == null ? new ArrayList<String>() : new ArrayList<>(inst.run.keySet());
    }

    public static int count() {
        return inst == null ? 0 : inst.run.size();
    }

    public static void start(Context c, Spec s, String reason) {
        if (c == null || s == null) {
            return;
        }
        Intent i = new Intent(c, ProgramService.class);
        i.setAction(ACTION_START);
        i.putExtra("pkg", s.id);
        i.putExtra("reason", reason);
        try {
            if (Build.VERSION.SDK_INT >= 26) {
                c.startForegroundService(i);
            } else {
                c.startService(i);
            }
        } catch (Throwable t) {
            try {
                c.startService(i);
            } catch (Throwable ignored) {
                Logs.write(Logs.ERROR, Logs.S_SYS, s.id, "后台启动失败：" + t.getMessage());
            }
        }
    }

    public static void stop(Context c, String id) {
        if (c == null) {
            return;
        }
        Intent i = new Intent(c, ProgramService.class);
        i.setAction(ACTION_STOP);
        i.putExtra("pkg", id == null ? "" : id);
        try {
            c.startService(i);
        } catch (Throwable ignored) {
        }
    }

    public static void stopAll(Context c) {
        stop(c, "");
    }

    @Override
    public IBinder onBind(Intent i) {
        return null;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        inst = this;
        try {
            channel();
        } catch (Throwable ignored) {
        }
    }

    @Override
    public int onStartCommand(Intent it, int flags, int startId) {
        String action = it == null ? "" : it.getAction();
        String id = it == null ? null : it.getStringExtra("pkg");
        if (ACTION_STOP.equals(action)) {
            if (id == null || id.length() == 0) {
                List<String> all = ids();
                for (int i = 0; i < all.size(); i++) {
                    remove(all.get(i), "手动停止");
                }
                stopSelf();
                return START_NOT_STICKY;
            }
            remove(id, "手动停止");
            if (run.isEmpty()) {
                stopSelf();
            }
            return START_NOT_STICKY;
        }
        if (id == null || id.length() == 0) {
            if (run.isEmpty()) {
                stopSelf();
            }
            return START_NOT_STICKY;
        }
        Spec spec = KqApp.app.db.get(id);
        if (spec == null) {
            if (run.isEmpty()) {
                stopSelf();
            }
            return START_NOT_STICKY;
        }
        try {
            startForeground(NID, note());
        } catch (Throwable t) {
            Logs.write(Logs.ERROR, Logs.S_SYS, id, "前台通知失败：" + t.getMessage());
        }
        if (!run.containsKey(id)) {
            Holder h = new Holder();
            h.pkg = id;
            h.spec = spec;
            h.since = System.currentTimeMillis();
            run.put(id, h);
            Reg.open(id);
            build(h, it.getStringExtra("reason"));
            noteRefresh();
        }
        return START_STICKY;
    }

    private void build(Holder h, String reason) {
        Logs.write(Logs.INFO, Logs.S_SYS, h.pkg, "无界面模式启动（" + (reason == null || reason.length() == 0 ? "手动" : reason) + "）");
        if (h.spec.type.equals("native")) {
            buildNative(h);
        } else {
            buildWeb(h);
        }
    }

    private void buildNative(final Holder h) {
        try {
            File dir = new File(h.spec.dir);
            DexClassLoader cl = new DexClassLoader(new File(dir, "classes.dex").getAbsolutePath(), dir.getAbsolutePath(), null, getClassLoader());
            Class<?> k = cl.loadClass(h.spec.entry);
            IKqProgram p = (IKqProgram) k.newInstance();
            KqContext ctx = new KqContext(h.spec.id, h.spec.name, h.spec.dir, KqApp.app.installer.dataDir(h.spec.id).getAbsolutePath(), new KqContext.Caller() {
                @Override
                public String call(String api, String json) throws Exception {
                    Object r = new Api(ProgramService.this, h.pkg).call(api == null ? "" : api, new org.json.JSONObject(json));
                    return r == null ? "" : r.toString();
                }
            });
            h.view = p.onCreate(this, ctx);
            h.prog = p;
        } catch (Throwable t) {
            Logs.write(Logs.ERROR, Logs.S_SYS, h.pkg, "无界面程序加载失败：" + t.getClass().getSimpleName() + "：" + t.getMessage());
        }
    }

    private void buildWeb(final Holder h) {
        try {
            WebView web = new WebView(this);
            web.setBackgroundColor(Color.TRANSPARENT);
            WebGuard.base(web.getSettings());
            h.bridge = new Bridge(this, h.pkg);
            h.bridge.bind(web);
            h.bridge.hook(new Bridge.Hook() {
                @Override
                public void err(String m) {
                    Logs.write(Logs.ERROR, Logs.S_CONSOLE, h.pkg, m);
                }
            });
            web.addJavascriptInterface(h.bridge, Bridge.NAME);
            web.setWebViewClient(new WebViewClient() {
                @Override
                public boolean shouldOverrideUrlLoading(WebView v, String url) {
                    return false;
                }

                @Override
                public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) {
                    String url = r.getUrl().toString();
                    if (WebProgramActivity.internal(url)) {
                        return WebFiles.open(ProgramService.this, h.pkg, WebProgramActivity.pathOf(url));
                    }
                    return null;
                }

                @Override
                public void onPageFinished(WebView v, String url) {
                    inject(h, v);
                }

                @Override
                public void onReceivedError(WebView v, int code, String desc, String url) {
                    if (url == null || url.startsWith("about:")) {
                        return;
                    }
                    Logs.write(Logs.ERROR, Logs.S_WEB, h.pkg, "后台页面加载失败：" + WebGuard.describe(code, desc));
                }

                @android.annotation.TargetApi(23)
                @Override
                public void onReceivedError(WebView v, WebResourceRequest r, android.webkit.WebResourceError e) {
                    if (r == null || !r.isForMainFrame()) {
                        return;
                    }
                    Logs.write(Logs.ERROR, Logs.S_WEB, h.pkg, "后台页面加载失败：" + WebGuard.describe(e == null ? 0 : e.getErrorCode(), e == null ? "" : String.valueOf(e.getDescription())));
                }

                @Override
                public void onReceivedSslError(WebView v, android.webkit.SslErrorHandler handler, android.net.http.SslError error) {
                    Logs.write(Logs.ERROR, Logs.S_WEB, h.pkg, "后台页面证书校验失败，已拒绝：" + (error == null ? "" : error.getUrl()));
                    if (handler != null) {
                        handler.cancel();
                    }
                }

                @android.annotation.TargetApi(26)
                @Override
                public boolean onRenderProcessGone(WebView v, android.webkit.RenderProcessGoneDetail d) {
                    final String id = h.pkg;
                    Logs.write(Logs.ERROR, Logs.S_WEB, id, d == null || d.didCrash() ? "后台渲染进程崩溃，已结束该程序" : "后台渲染进程被系统回收，已结束该程序");
                    new android.os.Handler(getMainLooper()).postDelayed(new Runnable() {
                        @Override
                        public void run() {
                            remove(id, "渲染进程异常");
                            if (run.isEmpty()) {
                                stopSelf();
                            }
                        }
                    }, 200);
                    return true;
                }
            });
            h.web = web;
            web.loadUrl(target(h));
        } catch (Throwable t) {
            Logs.write(Logs.ERROR, Logs.S_SYS, h.pkg, "无界面网页加载失败：" + t.getMessage());
        }
    }

    public static boolean deliver(String pkg, org.json.JSONObject ev) {
        ProgramService s = inst;
        if (s == null || pkg == null || ev == null) {
            return false;
        }
        Holder h = s.run.get(pkg);
        if (h == null || h.web == null) {
            return false;
        }
        final String js = "try{window.kqNotify&&window.kqNotify(" + ev.toString() + ")}catch(e){}";
        final WebView v = h.web;
        com.tyxy.kuai.core.Task.ui(new Runnable() {
            @Override
            public void run() {
                try {
                    v.evaluateJavascript(js, null);
                } catch (Throwable ignored) {
                }
            }
        });
        return true;
    }

    public static boolean alive(String pkg) {
        return inst != null && pkg != null && inst.run.containsKey(pkg);
    }

    public static java.util.List<String> running() {
        java.util.List<String> out = new java.util.ArrayList<String>();
        if (inst != null) {
            out.addAll(inst.run.keySet());
        }
        return out;
    }

    private String target(Holder h) {
        String page = Reg.startPage(h.pkg);
        if (h.spec.external()) {
            if (page != null && page.startsWith("http")) {
                return page;
            }
            return h.spec.target();
        }
        String path = page != null && page.length() > 0 ? page : h.spec.entry;
        return WebProgramActivity.originOf(h.pkg) + path;
    }

    private void inject(Holder h, WebView v) {
        WebGuard.inject(v, h.pkg, h.spec.inject);
    }

    private void remove(String id, String why) {
        Holder h = run.remove(id);
        if (h == null) {
            return;
        }
        long d = Reg.close(id);
        Logs.write(Logs.INFO, Logs.S_SYS, id, "无界面程序结束（" + why + "）" + (d > 0 ? "，本次运行 " + Reg.dur(d) : ""));
        try {
            if (h.prog != null) {
                h.prog.onPause();
            }
        } catch (Throwable ignored) {
        }
        try {
            if (h.prog != null) {
                h.prog.onDestroy();
            }
        } catch (Throwable ignored) {
        }
        try {
            if (h.web != null) {
                h.web.stopLoading();
                h.web.loadUrl("about:blank");
                h.web.destroy();
            }
        } catch (Throwable ignored) {
        }
        h.prog = null;
        h.web = null;
        h.view = null;
        h.bridge = null;
    }

    @Override
    public void onDestroy() {
        List<String> all = ids();
        for (int i = 0; i < all.size(); i++) {
            remove(all.get(i), "服务结束");
        }
        inst = null;
        try {
            if (Build.VERSION.SDK_INT >= 24) {
                stopForeground(STOP_FOREGROUND_REMOVE);
            } else {
                stopForeground(true);
            }
        } catch (Throwable ignored) {
        }
        super.onDestroy();
    }

    @Override
    public void onTaskRemoved(Intent root) {
        List<String> all = ids();
        for (int i = 0; i < all.size(); i++) {
            String id = all.get(i);
            if (Reg.bg(id) != Reg.BG_ALLOW) {
                remove(id, "任务被划掉");
            }
        }
        if (run.isEmpty()) {
            stopSelf();
        }
        super.onTaskRemoved(root);
    }

    private void channel() {
        if (Build.VERSION.SDK_INT < 26) {
            return;
        }
        NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) {
            return;
        }
        NotificationChannel c = new NotificationChannel(CH, "后台快程序", NotificationManager.IMPORTANCE_LOW);
        c.setDescription("无主界面的快程序在后台运行时的常驻提示");
        c.setShowBadge(false);
        nm.createNotificationChannel(c);
    }

    private void noteRefresh() {
        try {
            NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null && !run.isEmpty()) {
                nm.notify(NID, note());
            }
        } catch (Throwable ignored) {
        }
    }

    private Notification note() {
        Notification.Builder b;
        if (Build.VERSION.SDK_INT >= 26) {
            b = new Notification.Builder(this, CH);
        } else {
            b = new Notification.Builder(this);
        }
        b.setContentTitle("蜥蜴快程序框架");
        b.setContentText(run.size() <= 1 ? oneName() + " 在后台运行" : run.size() + " 个无界面快程序在后台运行");
        b.setSmallIcon(android.R.drawable.stat_notify_sync);
        b.setOngoing(true);
        b.setOnlyAlertOnce(true);
        Intent open = new Intent(this, com.tyxy.kuai.MainActivity.class);
        open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        b.setContentIntent(PendingIntent.getActivity(this, 0, open, PendingIntent.FLAG_UPDATE_CURRENT));
        Intent stop = new Intent(this, ProgramService.class);
        stop.setAction(ACTION_STOP);
        stop.putExtra("pkg", "");
        PendingIntent pi = PendingIntent.getService(this, 2, stop, PendingIntent.FLAG_UPDATE_CURRENT);
        b.addAction(new Notification.Action.Builder(android.R.drawable.ic_menu_close_clear_cancel, "全部停止", pi).build());
        if (Build.VERSION.SDK_INT >= 16) {
            b.setStyle(new Notification.BigTextStyle().bigText(oneName() + " 在后台运行，点「全部停止」结束"));
        }
        return b.build();
    }

    private String oneName() {
        for (Holder h : run.values()) {
            return "「" + h.spec.name + "」";
        }
        return "快程序";
    }
}
