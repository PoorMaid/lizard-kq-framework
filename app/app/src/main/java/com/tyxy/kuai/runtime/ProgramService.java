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
import android.os.IBinder;
import android.view.View;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import com.tyxy.kuai.KqApp;
import com.tyxy.kuai.data.Paths;
import com.tyxy.kuai.data.Reg;
import com.tyxy.kuai.data.Spec;
import com.tyxy.kuai.sdk.IKqProgram;
import com.tyxy.kuai.sdk.KqContext;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import dalvik.system.DexClassLoader;

public class ProgramService extends Service {

    public static final String ACTION_START = "com.tyxy.kuai.BG_START";
    public static final String ACTION_STOP = "com.tyxy.kuai.BG_STOP";
    private static final String CH = "kq_bg";
    private static final int NID = 4100;

    private static final Map<String, ProgramService> LIVE = new HashMap<>();

    private String pkg;
    private Spec spec;
    private WebView web;
    private Bridge bridge;
    private IKqProgram prog;
    private View view;
    private String reason;

    public static boolean running(String id) {
        return id != null && LIVE.containsKey(id);
    }

    public static List<String> ids() {
        return new ArrayList<>(LIVE.keySet());
    }

    public static int count() {
        return LIVE.size();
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
                com.tyxy.kuai.data.Logs.write(com.tyxy.kuai.data.Logs.ERROR, com.tyxy.kuai.data.Logs.S_SYS, s.id, "后台启动失败：" + t.getMessage());
            }
        }
    }

    public static void stop(Context c, String id) {
        if (c == null || id == null) {
            return;
        }
        Intent i = new Intent(c, ProgramService.class);
        i.setAction(ACTION_STOP);
        i.putExtra("pkg", id);
        try {
            c.startService(i);
        } catch (Throwable ignored) {
        }
    }

    @Override
    public IBinder onBind(Intent i) {
        return null;
    }

    @Override
    public void onCreate() {
        super.onCreate();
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
            if (id == null || id.equals(pkg)) {
                close("手动停止");
                stopSelf();
            }
            return START_NOT_STICKY;
        }
        if (id == null) {
            stopSelf();
            return START_NOT_STICKY;
        }
        if (pkg != null && !pkg.equals(id)) {
            close("切换程序");
        }
        pkg = id;
        reason = it.getStringExtra("reason");
        spec = KqApp.app.db.get(pkg);
        if (spec == null) {
            stopSelf();
            return START_NOT_STICKY;
        }
        try {
            startForeground(NID, note("「" + spec.name + "」在后台运行", true));
        } catch (Throwable t) {
            com.tyxy.kuai.data.Logs.write(com.tyxy.kuai.data.Logs.ERROR, com.tyxy.kuai.data.Logs.S_SYS, pkg, "前台通知失败：" + t.getMessage());
        }
        if (!LIVE.containsKey(pkg)) {
            LIVE.put(pkg, this);
            Reg.open(pkg);
            build();
        }
        return START_STICKY;
    }

    private void build() {
        com.tyxy.kuai.data.Logs.write(com.tyxy.kuai.data.Logs.INFO, com.tyxy.kuai.data.Logs.S_SYS, pkg, "无界面模式启动" + (reason == null || reason.length() == 0 ? "" : "（" + reason + "）"));
        if (spec.type.equals("native")) {
            buildNative();
        } else {
            buildWeb();
        }
    }

    private void buildNative() {
        try {
            File dir = new File(spec.dir);
            DexClassLoader cl = new DexClassLoader(new File(dir, "classes.dex").getAbsolutePath(), dir.getAbsolutePath(), null, getClassLoader());
            Class<?> k = cl.loadClass(spec.entry);
            IKqProgram p = (IKqProgram) k.newInstance();
            KqContext ctx = new KqContext(spec.id, spec.name, spec.dir, KqApp.app.installer.dataDir(spec.id).getAbsolutePath(), new KqContext.Caller() {
                @Override
                public String call(String api, String json) throws Exception {
                    Object r = new Api(ProgramService.this, pkg).call(api == null ? "" : api, new org.json.JSONObject(json));
                    return r == null ? "" : r.toString();
                }
            });
            view = p.onCreate(this, ctx);
            prog = p;
        } catch (Throwable t) {
            com.tyxy.kuai.data.Logs.write(com.tyxy.kuai.data.Logs.ERROR, com.tyxy.kuai.data.Logs.S_SYS, pkg, "无界面程序加载失败：" + t.getClass().getSimpleName() + "：" + t.getMessage());
        }
    }

    private void buildWeb() {
        try {
            web = new WebView(this);
            web.setBackgroundColor(Color.TRANSPARENT);
            WebSettings s = web.getSettings();
            s.setJavaScriptEnabled(true);
            s.setDomStorageEnabled(true);
            s.setDatabaseEnabled(true);
            s.setAllowFileAccess(false);
            s.setAllowContentAccess(false);
            s.setUseWideViewPort(true);
            s.setLoadWithOverviewMode(false);
            s.setMediaPlaybackRequiresUserGesture(false);
            s.setCacheMode(WebSettings.LOAD_NO_CACHE);
            if (Build.VERSION.SDK_INT >= 21) {
                s.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);
            }
            bridge = new Bridge(this, spec.id);
            bridge.bind(web);
            bridge.hook(new Bridge.Hook() {
                @Override
                public void err(String m) {
                    com.tyxy.kuai.data.Logs.write(com.tyxy.kuai.data.Logs.ERROR, com.tyxy.kuai.data.Logs.S_CONSOLE, pkg, m);
                }
            });
            web.addJavascriptInterface(bridge, Bridge.NAME);
            web.setWebViewClient(new WebViewClient() {
                @Override
                public boolean shouldOverrideUrlLoading(WebView v, String url) {
                    return false;
                }

                @Override
                public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) {
                    String url = r.getUrl().toString();
                    if (WebProgramActivity.internal(url)) {
                        return WebFiles.open(ProgramService.this, pkg, WebProgramActivity.pathOf(url));
                    }
                    return null;
                }

                @Override
                public void onPageFinished(WebView v, String url) {
                    inject(v);
                }
            });
            web.loadUrl(target());
        } catch (Throwable t) {
            com.tyxy.kuai.data.Logs.write(com.tyxy.kuai.data.Logs.ERROR, com.tyxy.kuai.data.Logs.S_SYS, pkg, "无界面网页加载失败：" + t.getMessage());
        }
    }

    private String target() {
        String page = Reg.startPage(pkg);
        if (spec.external()) {
            if (page != null && page.startsWith("http")) {
                return page;
            }
            return spec.target();
        }
        String path = page != null && page.length() > 0 ? page : spec.entry;
        return WebProgramActivity.originOf(pkg) + path;
    }

    private void inject(WebView v) {
        try {
            v.evaluateJavascript(Bridge.SHIM, null);
            v.evaluateJavascript("window.__kqArg=" + org.json.JSONObject.quote(KqArg.get()) + ";", null);
            if (spec.inject != null && spec.inject.trim().length() > 0) {
                v.evaluateJavascript(spec.inject, null);
            }
        } catch (Throwable ignored) {
        }
    }

    private void close(String why) {
        if (pkg == null) {
            return;
        }
        String id = pkg;
        pkg = null;
        LIVE.remove(id);
        long d = Reg.close(id);
        com.tyxy.kuai.data.Logs.write(com.tyxy.kuai.data.Logs.INFO, com.tyxy.kuai.data.Logs.S_SYS, id, "无界面程序结束（" + why + "）" + (d > 0 ? "，本次运行 " + Reg.dur(d) : ""));
        try {
            if (prog != null) {
                prog.onPause();
            }
        } catch (Throwable ignored) {
        }
        try {
            if (prog != null) {
                prog.onDestroy();
            }
        } catch (Throwable ignored) {
        }
        try {
            if (web != null) {
                web.stopLoading();
                web.loadUrl("about:blank");
                web.destroy();
            }
        } catch (Throwable ignored) {
        }
        prog = null;
        web = null;
        view = null;
        bridge = null;
    }

    @Override
    public void onDestroy() {
        close("收到结束指令");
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
        if (spec != null && Reg.bg(spec.id) != Reg.BG_ALLOW) {
            close("任务被划掉");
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

    private Notification note(String text, boolean stoppable) {
        Notification.Builder b;
        if (Build.VERSION.SDK_INT >= 26) {
            b = new Notification.Builder(this, CH);
        } else {
            b = new Notification.Builder(this);
        }
        b.setContentTitle("蜥蜴快程序框架");
        b.setContentText(text);
        b.setSmallIcon(android.R.drawable.stat_notify_sync);
        b.setOngoing(true);
        b.setOnlyAlertOnce(true);
        if (stoppable) {
            Intent i = new Intent(this, ProgramService.class);
            i.setAction(ACTION_STOP);
            i.putExtra("pkg", pkg);
            int fl = Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE : PendingIntent.FLAG_UPDATE_CURRENT;
            b.addAction(new Notification.Action.Builder(android.R.drawable.ic_menu_close_clear_cancel, "停止", PendingIntent.getService(this, pkg == null ? 0 : pkg.hashCode(), i, fl)).build());
        }
        return b.build();
    }
}
