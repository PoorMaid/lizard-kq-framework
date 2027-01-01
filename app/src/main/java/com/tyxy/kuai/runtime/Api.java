package com.tyxy.kuai.runtime;

import android.accessibilityservice.AccessibilityService;
import android.app.Activity;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.PendingIntent;
import android.app.NotificationManager;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.ContentValues;
import android.media.projection.MediaProjectionManager;
import android.net.Uri;
import android.provider.MediaStore;
import android.os.Build;
import java.util.Locale;
import android.os.Environment;
import android.os.Vibrator;
import android.provider.Settings;

import com.tyxy.kuai.KqApp;
import com.tyxy.kuai.data.Spec;
import com.tyxy.kuai.data.Reg;
import com.tyxy.kuai.data.Installer;
import com.tyxy.kuai.perm.Catalog;
import com.tyxy.kuai.perm.Gate;
import com.tyxy.kuai.perm.KqError;
import com.tyxy.kuai.runtime.api.DataApi;
import com.tyxy.kuai.perm.PermDef;
import com.tyxy.kuai.priv.Priv;
import com.tyxy.kuai.service.KqA11y;
import com.tyxy.kuai.service.KqShotService;
import com.tyxy.kuai.service.TunnelService;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.URL;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.List;

public class Api implements DataApi.Access {

    private final Context c;
    private final String pkg;
    private final Gate gate;
    private final Installer inst;
    private final DataApi data;

    public Api(Context c, String pkg) {
        this.c = c.getApplicationContext();
        this.pkg = pkg;
        this.gate = KqApp.app.gate;
        this.inst = KqApp.app.installer;
        this.data = new DataApi(c, pkg, this);
    }

    public static final Object ASYNC = new Object();
    public static final long QUOTA = 268435456L;
    public static final long WRITE_MAX = 33554432L;

    public Object call(String api, JSONObject a) throws Exception {
        return call(api, a, null, null);
    }

    public Object call(String api, JSONObject a, Bridge bridge, String cbId) throws Exception {
        if (api == null || api.length() == 0 || api.equals("undefined") || api.equals("null")) {
            throw new KqError("接口名是空的（收到 " + api + "）：页面里多半调了不存在的 kq 方法，或这个程序的版本比框架旧，重新导入该程序即可");
        }
        api = api.trim();
        if (api.startsWith("dev.")) {
            Object r = DevApi.on(this, api.substring(4), a, c, pkg);
            if (r != DevApi.MISS) {
                return r;
            }
        }
        if (api.equals("program.open")) {
            need("cap.ui");
            return programOpen(a);
        }
        if (api.equals("program.list")) {
            return programList();
        }
        if (api.equals("program.link")) {
            need("cap.link");
            return programLink(a);
        }
        if (api.equals("program.linkable")) {
            return programLinkable();
        }
        if (api.equals("program.info")) {
            return programInfo(a);
        }
        if (api.equals("program.args")) {
            return programArgs();
        }
        if (api.equals("perm.levels")) {
            return permLevels();
        }
        if (api.equals("program.bg")) {
            return programBg(a);
        }
        if (api.equals("runtime.state")) {
            return runtimeState();
        }
        if (api.equals("a11y.status")) {
            need("cap.a11y");
            return new JSONObject().put("ready", KqA11y.ready()).put("service", KqA11y.ready() ? "已连接" : "未开启");
        }
        if (api.equals("a11y.action")) {
            need("cap.a11y");
            String w = a.optString("what", "back");
            int action = AccessibilityService.GLOBAL_ACTION_BACK;
            if (w.equals("home")) {
                action = AccessibilityService.GLOBAL_ACTION_HOME;
            } else if (w.equals("recents")) {
                action = AccessibilityService.GLOBAL_ACTION_RECENTS;
            } else if (w.equals("notifications")) {
                action = AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS;
            } else if (w.equals("quicksettings")) {
                action = AccessibilityService.GLOBAL_ACTION_QUICK_SETTINGS;
            } else if (w.equals("power")) {
                action = AccessibilityService.GLOBAL_ACTION_POWER_DIALOG;
            } else if (w.equals("lock")) {
                action = AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN;
            }
            boolean ok = KqA11y.global(action);
            gate.audit(pkg, "cap.a11y", "global", w + " -> " + ok);
            return new JSONObject().put("ok", ok);
        }
        if (api.equals("a11y.click")) {
            need("cap.a11y");
            String t = a.optString("text", "");
            boolean ok = KqA11y.clickText(t);
            gate.audit(pkg, "cap.a11y", "click", t + " -> " + ok);
            return new JSONObject().put("ok", ok);
        }
        if (api.equals("a11y.input")) {
            need("cap.a11y");
            boolean ok = KqA11y.setText(a.optString("text", ""));
            gate.audit(pkg, "cap.a11y", "input", "-> " + ok);
            return new JSONObject().put("ok", ok);
        }
        if (api.equals("a11y.dump")) {
            need("cap.a11y");
            return new JSONObject().put("text", KqA11y.dump());
        }
        if (api.equals("a11y.open")) {
            need("cap.a11y");
            openSetting("accessibility");
            return ret();
        }
        if (api.equals("camera.capture")) {
            need("cap.camera");
            need("sys.camera");
            return cameraCapture(bridge, cbId);
        }
        if (api.equals("screen.capture")) {
            need("cap.record");
            return screenCapture(bridge, cbId, a.optBoolean("b64", false));
        }
        if (api.equals("shortcut.add")) {
            need("cap.shortcut");
            if (bridge == null || bridge.act() == null) {
                throw new KqError("cap.shortcut", "无界面程序不能创建快捷方式，请在有界面的程序里调用");
            }
            Spec sp = KqApp.app.db.get(pkg);
            String name = sp == null ? "快程序" : sp.name;
            String icon = sp == null ? "" : sp.iconPath();
            String msg = Shortcuts.pin(bridge.act(), pkg, name, icon);
            gate.audit(pkg, "cap.shortcut", "pin", msg);
            return new JSONObject().put("msg", msg);
        }
        if (api.equals("app.info")) {
            return info();
        }
        if (api.equals("perm.state")) {
            return permState();
        }
        if (api.equals("sync.state")) {
            return syncState();
        }
        if (api.equals("ui.toast")) {
            need("cap.ui");
            final String text = a.optString("text", "");
            new android.os.Handler(android.os.Looper.getMainLooper()).post(new Runnable() {
                @Override
                public void run() {
                    android.widget.Toast.makeText(c, text, android.widget.Toast.LENGTH_SHORT).show();
                }
            });
            return ret();
        }
        if (api.equals("ui.notify")) {
            need("cap.ui");
            notify(a);
            return ret();
        }
        if (api.equals("ui.vibrate")) {
            need("cap.vibrate");
            vibrate(a.optInt("ms", 30));
            return ret();
        }
        if (api.equals("ui.clip.get")) {
            need("cap.clip_read");
            return new JSONObject().put("text", clipGet());
        }
        if (api.equals("ui.clip.set")) {
            need("cap.clip_write");
            clipSet(a.optString("text", ""));
            return ret();
        }
        if (api.equals("ui.notify.pending")) {
            need("cap.ui");
            String k = "notify:pending:" + pkg;
            String v = Reg.get(k, "");
            if (v.length() > 0) {
                Reg.put(k, "");
            }
            return new JSONObject().put("event", v.length() == 0 ? JSONObject.NULL : new JSONObject(v));
        }
        if (api.equals("ui.notify.cancel")) {
            need("cap.ui");
            NotificationManager nmx = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            String nid = a.optString("id", "");
            if (nmx != null) {
                nmx.cancel(Math.abs((pkg + nid).hashCode()));
            }
            return ret();
        }
        if (api.equals("ui.statusbar")) {
            need("cap.statusbar");
            expand();
            return ret();
        }
        if (api.equals("store.usage")) {
            need("cap.file_app");
            com.tyxy.kuai.data.Store st = com.tyxy.kuai.KqApp.app.store;
            return new JSONObject()
                    .put("data", com.tyxy.kuai.data.Store.size(st.dataDir(pkg)))
                    .put("cache", com.tyxy.kuai.data.Store.size(st.cacheDir(pkg)))
                    .put("free", st.free());
        }
        if (api.equals("sys.apis")) {
            JSONArray arr = new JSONArray();
            for (String n : com.tyxy.kuai.runtime.Apis.ALL) {
                arr.put(n);
            }
            return new JSONObject().put("apis", arr).put("count", arr.length());
        }
        if (api.equals("log.write")) {
            need("cap.file_app");
            com.tyxy.kuai.data.Logs.write(com.tyxy.kuai.data.Logs.levelOf(a.optString("level", "info")),
                    com.tyxy.kuai.data.Logs.S_API, pkg, a.optString("text", ""));
            return new JSONObject().put("ok", true);
        }
        if (api.equals("log.tail")) {
            need("cap.file_app");
            int limit = a.optInt("limit", 100);
            int lv = com.tyxy.kuai.data.Logs.levelOf(a.optString("level", "info"));
            JSONArray arr = new JSONArray();
            for (com.tyxy.kuai.data.Logs.Row r : com.tyxy.kuai.data.Logs.tail(limit, lv, pkg, a.optString("q", ""))) {
                arr.put(new JSONObject()
                        .put("ts", r.ts)
                        .put("time", com.tyxy.kuai.data.Logs.stamp(r.ts))
                        .put("level", com.tyxy.kuai.data.Logs.keyOf(r.level))
                        .put("source", r.source)
                        .put("pkg", r.pkg)
                        .put("text", r.text));
            }
            return new JSONObject().put("rows", arr).put("count", arr.length());
        }
        if (api.equals("log.clear")) {
            need("cap.file_app");
            com.tyxy.kuai.data.Logs.clearPkg(pkg);
            return new JSONObject().put("ok", true);
        }
        if (api.equals("sys.erreport")) {
            String m = a.optString("msg", "");
            if (m.length() > 0) {
                String cut = m.length() > 300 ? m.substring(0, 300) : m;
                com.tyxy.kuai.data.Logs.error(com.tyxy.kuai.data.Logs.S_WEB, pkg, cut);
                gate.audit(pkg, "web", "error", cut);
                if (bridge != null) {
                    bridge.showError("脚本错误 · " + cut);
                }
            }
            return new JSONObject().put("ok", true);
        }
        if (api.equals("sys.info")) {
            return sysInfo();
        }
        if (api.equals("sys.open")) {
            need("cap.settings");
            openSetting(a.optString("target", ""));
            return ret();
        }
        if (api.equals("sys.env")) {
            return com.tyxy.kuai.data.Env.json(c);
        }
        Object dataReply = data.on(api, a);
        if (dataReply != null) {
            return dataReply;
        }

        if (api.equals("net.http")) {
            need("cap.net");
            return http(a);
        }
        if (api.equals("net.socket")) {
            need("cap.socket");
            return sock(a);
        }
        if (api.equals("app.list")) {
            need("cap.app_list");
            return apps(a.optString("filter", ""));
        }
        if (api.equals("app.install")) {
            need("sys.install");
            installApk(a.optString("path", ""));
            return ret();
        }
        if (api.equals("app.uninstall")) {
            need("cap.app_uninstall");
            uninstallApk(a.optString("pkg", ""));
            return ret();
        }
        if (api.equals("app.stop")) {
            need("cap.app_stop");
            String p = a.optString("pkg", "");
            Priv.R r = Priv.exec("am force-stop " + p, null, 12000);
            return new JSONObject().put("code", r.code).put("out", r.out).put("err", r.err).put("via", r.via);
        }
        if (api.equals("app.has")) {
            return new JSONObject().put("has", hasPkg(a.optString("pkg", "")));
        }
        if (api.equals("app.installed")) {
            return installed(a);
        }
        if (api.equals("app.components")) {
            return components(a.optString("pkg", ""));
        }
        if (api.equals("app.appops")) {
            return appops(a.optString("pkg", ""));
        }
        if (api.equals("app.appop")) {
            need("cap.app_stop");
            return appop(a.optString("pkg", ""), a.optString("op", ""), a.optString("mode", "ignore"));
        }
        if (api.equals("app.freeze")) {
            need("cap.app_stop");
            boolean on = a.optBoolean("on", true);
            String p = a.optString("pkg", "");
            Priv.R r = Priv.exec(on ? "pm disable-user --user 0 " + p : "pm enable " + p, null, 15000);
            if (r.code == 0) {
                com.tyxy.kuai.data.Reg.put("sys:last", on ? "pm disable-user --user 0 " + p : "pm enable " + p);
            }
            return new JSONObject().put("code", r.code).put("out", r.out).put("err", r.err).put("via", r.via);
        }
        if (api.equals("app.clear")) {
            need("cap.app_stop");
            String p = a.optString("pkg", "");
            Priv.R r = Priv.exec("pm clear " + p, null, 20000);
            return new JSONObject().put("code", r.code).put("out", r.out).put("err", r.err).put("via", r.via);
        }
        if (api.equals("app.export")) {
            need("cap.file_app");
            return new JSONObject().put("path", exportApk(a.optString("pkg", "")));
        }
        if (api.equals("sys.mode")) {
            return new JSONObject().put("mode", Priv.rootReady() ? "root" : (Priv.szGranted() ? "shizuku" : "shell")).put("root", Priv.rootReady()).put("shizuku", Priv.szGranted());
        }
        if (api.equals("shell.exec")) {
            return shell(a);
        }
        if (api.equals("hash.sha256")) {
            return new JSONObject().put("hex", sha(a.optString("text", "")));
        }
        if (api.equals("vpn.open")) {
            need("cap.vpn");
            return TunnelService.open(c, a);
        }
        if (api.equals("vpn.close")) {
            need("cap.vpn");
            TunnelService.close();
            return ret();
        }
        if (api.equals("vpn.status")) {
            return TunnelService.status();
        }
        String near = com.tyxy.kuai.runtime.Apis.suggest(api);
        throw new KqError("未知接口 " + api + (near.length() == 0 ? "" : "，相近接口：" + near) + "（完整清单：kq.apis()）");
    }

    private Object cameraCapture(final Bridge b, final String cbId) throws Exception {
        if (b == null || !(b.act() instanceof Activity)) {
            throw new KqError("cap.camera", "需要从快程序界面里调用相机");
        }
        final Activity a = b.act();
        final CountDownLatch latch = new CountDownLatch(1);
        final String[] okp = {null};
        final String[] errs = {null};
        a.runOnUiThread(new Runnable() {
            @Override
            public void run() {
                Uri target = null;
                try {
                    File dir = com.tyxy.kuai.data.Paths.camera(c);
                    if (!dir.exists()) {
                        dir.mkdirs();
                    }
                    final File out = new File(dir, "cam-" + System.currentTimeMillis() + ".jpg");
                    if (Build.VERSION.SDK_INT >= 29) {
                        ContentValues v = new ContentValues();
                        v.put(MediaStore.Images.Media.DISPLAY_NAME, out.getName());
                        v.put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg");
                        target = c.getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, v);
                        if (target == null) {
                            throw new IllegalStateException("无法创建图片记录");
                        }
                    } else {
                        target = com.tyxy.kuai.service.KqFiles.uri(out);
                    }
                    Intent cap = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
                    cap.putExtra(MediaStore.EXTRA_OUTPUT, target);
                    cap.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    final Uri uri = target;
                    int code = Bridge.watch(new Bridge.Waiter() {
                        @Override
                        public void on(int c2, int res, Intent data) {
                            try {
                                if (res != Activity.RESULT_OK) {
                                    errs[0] = "已取消拍照";
                                } else {
                                    java.io.InputStream in = c.getContentResolver().openInputStream(uri);
                                    FileOutputStream os = new FileOutputStream(out);
                                    byte[] buf = new byte[8192];
                                    int n;
                                    while (in != null && (n = in.read(buf)) > 0) {
                                        os.write(buf, 0, n);
                                    }
                                    if (in != null) {
                                        in.close();
                                    }
                                    os.close();
                                    okp[0] = out.getAbsolutePath();
                                }
                            } catch (Throwable t) {
                                errs[0] = "读取照片失败：" + t.getMessage();
                            }
                            latch.countDown();
                        }
                    });
                    a.startActivityForResult(cap, code);
                } catch (Throwable t) {
                    errs[0] = "打不开相机：" + t.getMessage();
                    if (target != null) {
                        try {
                            c.getContentResolver().delete(target, null, null);
                        } catch (Throwable ignored) {
                        }
                    }
                    latch.countDown();
                }
            }
        });
        if (!latch.await(120, TimeUnit.SECONDS)) {
            errs[0] = "等待拍照超时";
        }
        reply(b, cbId, okp[0], errs[0]);
        return ASYNC;
    }

    private Object screenCapture(final Bridge b, final String cbId, final boolean b64) throws Exception {
        if (b == null || !(b.act() instanceof Activity)) {
            throw new KqError("cap.record", "需要从快程序界面里调用读屏");
        }
        final Activity a = b.act();
        final CountDownLatch latch = new CountDownLatch(1);
        final String[] okp = {null};
        final String[] errs = {null};
        a.runOnUiThread(new Runnable() {
            @Override
            public void run() {
                try {
                    final MediaProjectionManager mpm = (MediaProjectionManager) c.getSystemService(Context.MEDIA_PROJECTION_SERVICE);
                    if (mpm == null) {
                        errs[0] = "系统不支持录屏授权";
                        latch.countDown();
                        return;
                    }
                    Intent i = mpm.createScreenCaptureIntent();
                    int code = Bridge.watch(new Bridge.Waiter() {
                        @Override
                        public void on(int c2, int res, Intent data) {
                            if (res != Activity.RESULT_OK || data == null) {
                                errs[0] = "用户拒绝了屏幕读取授权";
                                latch.countDown();
                                return;
                            }
                            KqShotService.start(a, res, data, new KqShotService.Cb() {
                                @Override
                                public void done(String path, String err) {
                                    okp[0] = path;
                                    errs[0] = err;
                                    latch.countDown();
                                }
                            });
                        }
                    });
                    a.startActivityForResult(i, code);
                } catch (Throwable t) {
                    errs[0] = "读屏失败：" + t.getMessage();
                    latch.countDown();
                }
            }
        });
        if (!latch.await(45, TimeUnit.SECONDS)) {
            errs[0] = "等待屏幕授权超时";
        }
        if (okp[0] != null) {
            gate.audit(pkg, "cap.record", "capture", okp[0]);
        }
        if (okp[0] != null && b64) {
            try {
                File f = new File(okp[0]);
                byte[] d = new byte[(int) f.length()];
                FileInputStream in = new FileInputStream(f);
                int off = 0;
                while (off < d.length) {
                    int n = in.read(d, off, d.length - off);
                    if (n <= 0) {
                        break;
                    }
                    off += n;
                }
                in.close();
                JSONObject o = new JSONObject();
                o.put("path", okp[0]);
                o.put("base64", android.util.Base64.encodeToString(d, android.util.Base64.NO_WRAP));
                b.deliver(cbId, true, o.toString());
                return ASYNC;
            } catch (Throwable ignored) {
            }
        }
        reply(b, cbId, okp[0], errs[0]);
        return ASYNC;
    }

    private void reply(Bridge b, String cbId, String path, String err) {
        if (b == null || cbId == null) {
            return;
        }
        try {
            JSONObject o = new JSONObject();
            o.put("path", path == null ? "" : path);
            if (err != null) {
                o.put("err", err);
                b.deliver(cbId, false, o.toString());
            } else {
                b.deliver(cbId, true, o.toString());
            }
        } catch (Throwable ignored) {
        }
    }

    public boolean can(String key) {
        return gate.granted(pkg, key);
    }

    @Override
    public void need(String key) throws KqError {
        gate.need(pkg, key);
    }

    private JSONObject programLink(JSONObject a) throws Exception {
        String target = a.optString("target", "");
        if (target.length() == 0) {
            target = a.optString("pkg", "");
        }
        if (target.length() == 0) {
            throw new Exception("缺少目标快程序：target");
        }
        if (target.equals(pkg)) {
            throw new Exception("不能互联到自身：" + target);
        }
        Spec s = Link.find(target);
        if (s == null) {
            throw new Exception("没有安装这个快程序：" + target);
        }
        String data = Link.dataText(a);
        Link.open(c, pkg, s, a.optString("arg", ""), data);
        return new JSONObject().put("ok", true).put("pkg", s.id).put("name", s.name).put("bytes", data == null ? 0 : data.length());
    }

    private JSONObject programLinkable() throws Exception {
        return new JSONObject().put("list", Link.list(c, pkg)).put("count", Link.targets().size());
    }

    private JSONObject programInfo(JSONObject a) throws Exception {
        String target = a.optString("target", "");
        if (target.length() == 0) {
            target = a.optString("pkg", "");
        }
        if (target.length() == 0) {
            target = pkg;
        }
        return Link.info(c, target, pkg);
    }

    private JSONObject programArgs() throws Exception {
        return KqArg.info(pkg);
    }

    private JSONObject permLevels() throws Exception {
        JSONArray arr = new JSONArray();
        for (PermDef d : Catalog.all()) {
            JSONObject o = new JSONObject();
            o.put("key", d.key);
            o.put("name", d.name);
            o.put("group", d.group);
            o.put("level", d.level);
            o.put("levelName", d.levelName());
            o.put("desc", d.desc == null ? "" : d.desc);
            o.put("mechanism", com.tyxy.kuai.perm.Matrix.mechanism(d));
            o.put("granted", gate.granted(pkg, d.key));
            o.put("host", com.tyxy.kuai.perm.Snap.on(d.key));
            o.put("usable", com.tyxy.kuai.perm.PermApi.usable(c, d));
            arr.put(o);
        }
        return new JSONObject().put("list", arr).put("count", arr.length());
    }

    private JSONObject programOpen(JSONObject a) throws Exception {
        String id = a.optString("id", "");
        if (id.length() == 0) {
            throw new Exception("缺少快程序 id");
        }
        Spec s = KqApp.app.db.get(id);
        if (s == null) {
            throw new Exception("没有安装这个快程序：" + id);
        }
        if (!s.enabled) {
            throw new Exception("该快程序已被停用：" + id);
        }
        Link.open(c, pkg, s, a.optString("arg", ""), Link.dataText(a));
        return new JSONObject().put("ok", true).put("pkg", s.id);
    }

    private JSONObject programList() throws Exception {
        JSONArray arr = new JSONArray();
        java.util.List<Spec> ls = inst.list();
        for (Spec s : ls) {
            JSONObject o = new JSONObject();
            o.put("id", s.id);
            o.put("name", s.name);
            o.put("version", s.version);
            o.put("vcode", s.vcode);
            o.put("type", s.type);
            o.put("enabled", s.enabled);
            o.put("ui", s.ui);
            o.put("hidden", com.tyxy.kuai.data.Reg.hidden(s.id));
            o.put("bg", com.tyxy.kuai.data.Reg.bg(s.id));
            o.put("bgName", com.tyxy.kuai.data.Reg.bgName(com.tyxy.kuai.data.Reg.bg(s.id)));
            o.put("startUrl", com.tyxy.kuai.data.Reg.startPage(s.id));
            o.put("running", com.tyxy.kuai.runtime.ProgramService.running(s.id));
            o.put("autostart", com.tyxy.kuai.data.Reg.autostart(s.id));
            arr.put(o);
        }
        return new JSONObject().put("list", arr);
    }

    private JSONObject programBg(JSONObject a) throws Exception {
        String id = a.optString("id", pkg);
        String act = a.optString("action", "state");
        Spec s = KqApp.app.db.get(id);
        if (s == null) {
            throw new Exception("没有安装这个快程序：" + id);
        }
        if (!s.enabled) {
            throw new Exception("该快程序已被停用：" + id);
        }
        if (act.equals("start")) {
            if (s.ui) {
                throw new Exception("只有无界面程序可以转入后台：" + id);
            }
            if (!gate.granted(id, "cap.boot")) {
                throw new Exception("该快程序没有开启自启动权限（cap.boot）：" + id);
            }
            com.tyxy.kuai.runtime.ProgramService.start(c, s, "接口调用");
            return new JSONObject().put("ok", true).put("id", id).put("running", true);
        }
        if (act.equals("stop")) {
            com.tyxy.kuai.runtime.ProgramService.stop(c, id);
            return new JSONObject().put("ok", true).put("id", id).put("running", false);
        }
        return new JSONObject().put("ok", true).put("id", id).put("running", com.tyxy.kuai.runtime.ProgramService.running(id));
    }

    private JSONObject runtimeState() throws Exception {
        JSONArray arr = new JSONArray();
        java.util.List<com.tyxy.kuai.runtime.ProgramService.State> ls = com.tyxy.kuai.runtime.ProgramService.states();
        long now = System.currentTimeMillis();
        for (com.tyxy.kuai.runtime.ProgramService.State st : ls) {
            arr.put(new JSONObject()
                    .put("id", st.id)
                    .put("name", st.name)
                    .put("type", st.type)
                    .put("since", st.since)
                    .put("runningFor", st.since <= 0 ? 0 : Math.max(0, now - st.since))
                    .put("bg", st.bg)
                    .put("bgName", com.tyxy.kuai.data.Reg.bgName(st.bg)));
        }
        return new JSONObject()
                .put("count", ls.size())
                .put("at", now)
                .put("list", arr);
    }

    private JSONObject permState() throws Exception {
        JSONArray arr = new JSONArray();
        for (PermDef d : Catalog.all()) {
            arr.put(new JSONObject()
                    .put("key", d.key)
                    .put("name", d.name)
                    .put("group", d.group)
                    .put("level", d.level)
                    .put("mechanism", com.tyxy.kuai.perm.Matrix.mechanism(d))
                    .put("host", gate.host(d.key))
                    .put("granted", gate.granted(pkg, d.key)));
        }
        return new JSONObject().put("count", Catalog.count()).put("list", arr);
    }

    JSONObject ret() {
        return new JSONObject();
    }

    private JSONObject info() throws Exception {
        JSONObject o = new JSONObject();
        o.put("id", pkg);
        o.put("name", KqApp.app.db.get(pkg) != null ? KqApp.app.db.get(pkg).name : pkg);
        o.put("appDir", appDir().getAbsolutePath());
        o.put("dataDir", inst.dataDir(pkg).getAbsolutePath());
        o.put("sharedDir", Environment.getExternalStorageDirectory().getAbsolutePath());
        o.put("version", com.tyxy.kuai.KqApp.VERSION);
        o.put("arg", com.tyxy.kuai.runtime.KqArg.get(pkg));
        JSONArray arr = new JSONArray();
        for (PermDef d : Catalog.all()) {
            arr.put(new JSONObject().put("key", d.key).put("name", d.name).put("granted", gate.granted(pkg, d.key)));
        }
        o.put("perms", arr);
        return o;
    }

    public File appDir() {
        com.tyxy.kuai.data.Spec s = KqApp.app.db.get(pkg);
        return s != null && s.dir != null ? new File(s.dir) : com.tyxy.kuai.data.Paths.programDir(c, pkg);
    }

    private void notify(JSONObject a) throws Exception {
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) {
            throw new KqError("系统没有通知服务");
        }
        String nid = a.optString("id", "");
        String ch = "kq_" + pkg.replace('.', '_') + (nid.length() > 0 ? "_" + Math.abs(nid.hashCode()) : "");
        if (Build.VERSION.SDK_INT >= 26) {
            int imp = NotificationManager.IMPORTANCE_DEFAULT;
            String pri = a.optString("priority", "");
            if ("high".equals(pri)) {
                imp = NotificationManager.IMPORTANCE_HIGH;
            } else if ("low".equals(pri)) {
                imp = NotificationManager.IMPORTANCE_LOW;
            }
            NotificationChannel nc = new NotificationChannel(ch, programName(), imp);
            nc.setShowBadge(!"low".equals(pri));
            nm.createNotificationChannel(nc);
        }
        Notification.Builder b = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(c, ch) : new Notification.Builder(c);
        b.setSmallIcon(android.R.drawable.ic_dialog_info);
        b.setContentTitle(a.optString("title", programName()));
        String text = a.optString("text", "");
        b.setContentText(text);
        boolean ongoing = a.optBoolean("ongoing", false);
        b.setOngoing(ongoing);
        b.setOnlyAlertOnce(ongoing);
        if (a.has("progress")) {
            int pg = a.optInt("progress", -1);
            if (pg >= 0) {
                b.setProgress(100, Math.min(100, pg), false);
            } else {
                b.setProgress(0, 0, true);
            }
        }
        long when = a.optLong("when", 0);
        if (when > 0) {
            b.setWhen(when);
        }
        if (a.optBoolean("big", false) || text.length() > 60) {
            b.setStyle(new Notification.BigTextStyle().bigText(text));
        }
        int code = Math.abs((pkg + nid).hashCode());
        int flag = PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0);
        Intent open = new Intent(c, com.tyxy.kuai.ProgramRouterActivity.class);
        open.setAction(Intent.ACTION_VIEW);
        open.putExtra("pkg", pkg);
        if (nid.length() > 0) {
            open.putExtra("text", nid);
        }
        b.setContentIntent(PendingIntent.getActivity(c, code, open, flag));
        JSONObject input = a.optJSONObject("input");
        JSONArray acts = a.optJSONArray("actions");
        if (input != null) {
            String key = input.optString("key", "kqinput");
            String s1 = input.optString("placeholder", "在这里输入");
            String aid = input.optString("id", "input");
            Intent ri = new Intent(c, com.tyxy.kuai.service.KqNotify.class);
            ri.setAction(com.tyxy.kuai.service.KqNotify.ACT);
            ri.putExtra("pkg", pkg);
            ri.putExtra("aid", aid);
            ri.putExtra("key", key);
            android.app.RemoteInput remote = new android.app.RemoteInput.Builder(key).setLabel(s1).build();
            Notification.Action act = new Notification.Action.Builder(android.R.drawable.ic_menu_edit, input.optString("label", "回复"), PendingIntent.getBroadcast(c, code + 1, ri, flag))
                    .addRemoteInput(remote).build();
            b.addAction(act);
        }
        if (acts != null) {
            for (int i = 0; i < acts.length(); i++) {
                JSONObject o = acts.optJSONObject(i);
                if (o == null) {
                    continue;
                }
                Intent ai = new Intent(c, com.tyxy.kuai.service.KqNotify.class);
                ai.setAction(com.tyxy.kuai.service.KqNotify.ACT);
                ai.putExtra("pkg", pkg);
                ai.putExtra("aid", o.optString("id", o.optString("label", "a" + i)));
                String at = o.optString("text", "");
                if (at.length() > 0) {
                    ai.putExtra("key", "");
                    ai.putExtra("value", at);
                }
                Notification.Action na = new Notification.Action.Builder(android.R.drawable.ic_menu_send, o.optString("label", "操作"), PendingIntent.getBroadcast(c, code + 10 + i, ai, flag)).build();
                b.addAction(na);
            }
        }
        nm.notify(code, b.build());
        if (ongoing || nid.length() > 0) {
            Reg.put("notify:last:" + pkg, String.valueOf(code));
        }
    }

    private String programName() {
        try {
            Spec sp = KqApp.app.db.get(pkg);
            if (sp != null && sp.name != null && sp.name.length() > 0) {
                return sp.name;
            }
        } catch (Throwable t) {
        }
        return "快程序";
    }

    private void vibrate(int ms) {
        Vibrator v = (Vibrator) c.getSystemService(Context.VIBRATOR_SERVICE);
        if (v != null) {
            v.vibrate(Math.max(10, Math.min(2000, ms)));
        }
    }

    private String clipGet() {
        ClipboardManager cm = (ClipboardManager) c.getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm == null || !cm.hasPrimaryClip()) {
            return "";
        }
        ClipData d = cm.getPrimaryClip();
        if (d.getDescription().hasMimeType("text/plain") || d.getItemCount() > 0) {
            CharSequence s = d.getItemAt(0).coerceToText(c);
            return s == null ? "" : s.toString();
        }
        return "";
    }

    private void clipSet(String s) {
        ClipboardManager cm = (ClipboardManager) c.getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) {
            cm.setPrimaryClip(ClipData.newPlainText("kq", s));
        }
    }

    private void expand() {
        try {
            Object sb = c.getSystemService("statusbar");
            if (sb != null) {
                sb.getClass().getMethod("expandNotificationsPanel").invoke(sb);
            }
        } catch (Throwable ignored) {
        }
    }

    private JSONObject sysInfo() throws Exception {
        JSONObject o = new JSONObject();
        o.put("brand", Build.BRAND);
        o.put("model", Build.MODEL);
        o.put("manufacturer", Build.MANUFACTURER);
        o.put("android", Build.VERSION.RELEASE);
        o.put("sdk", Build.VERSION.SDK_INT);
        o.put("abi", Build.SUPPORTED_ABIS.length > 0 ? Build.SUPPORTED_ABIS[0] : "");
        o.put("cores", Runtime.getRuntime().availableProcessors());
        o.put("heapMb", Runtime.getRuntime().maxMemory() / 1048576);
        android.app.ActivityManager am = (android.app.ActivityManager) c.getSystemService(Context.ACTIVITY_SERVICE);
        if (am != null) {
            android.app.ActivityManager.MemoryInfo mi = new android.app.ActivityManager.MemoryInfo();
            am.getMemoryInfo(mi);
            o.put("memTotalMb", mi.totalMem / 1048576);
            o.put("memFreeMb", mi.availMem / 1048576);
            o.put("lowRam", am.isLowRamDevice());
        }
        o.put("root", Priv.rootReady());
        o.put("shizuku", Priv.szGranted());
        o.put("uid", android.os.Process.myUid());
        o.put("pkg", c.getPackageName());
        return o;
    }

    private void openSetting(String t) {
        String act = Settings.ACTION_SETTINGS;
        if (t.equals("wifi")) {
            act = Settings.ACTION_WIFI_SETTINGS;
        } else if (t.equals("bluetooth")) {
            act = Settings.ACTION_BLUETOOTH_SETTINGS;
        } else if (t.equals("app")) {
            act = Settings.ACTION_APPLICATION_SETTINGS;
        } else if (t.equals("display")) {
            act = Settings.ACTION_DISPLAY_SETTINGS;
        } else if (t.equals("sound")) {
            act = Settings.ACTION_SOUND_SETTINGS;
        } else if (t.equals("storage")) {
            act = Settings.ACTION_INTERNAL_STORAGE_SETTINGS;
        } else if (t.equals("battery")) {
            act = Settings.ACTION_BATTERY_SAVER_SETTINGS;
        } else if (t.equals("dev")) {
            act = Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS;
        } else if (t.equals("home")) {
            act = Settings.ACTION_HOME_SETTINGS;
        }
        try {
            Intent i = new Intent(act);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            c.startActivity(i);
        } catch (Throwable ignored) {
        }
    }

    public File resolve(JSONObject a) throws Exception {
        return data.resolve(a);
    }

    public DataApi data() {
        return data;
    }

    private JSONObject http(JSONObject a) throws Exception {
        String url = a.optString("url", "");
        if (url.length() == 0) {
            throw new KqError("缺少 url");
        }
        String method = a.optString("method", "GET").toUpperCase();
        HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
        conn.setConnectTimeout(a.optInt("connectTimeout", 12000));
        conn.setReadTimeout(a.optInt("timeout", 20000));
        conn.setRequestMethod(method);
        conn.setRequestProperty("User-Agent", "KqFramework/1.0");
        JSONObject hs = a.optJSONObject("headers");
        if (hs != null) {
            Iterator<String> it = hs.keys();
            while (it.hasNext()) {
                String k = it.next();
                conn.setRequestProperty(k, hs.optString(k));
            }
        }
        if (!method.equals("GET") && !method.equals("HEAD")) {
            conn.setDoOutput(true);
            byte[] body;
            if (a.has("base64")) {
                body = android.util.Base64.decode(a.optString("base64", ""), android.util.Base64.NO_WRAP);
            } else {
                body = a.optString("body", "").getBytes("UTF-8");
            }
            OutputStream os = conn.getOutputStream();
            os.write(body);
            os.close();
        }
        int code = conn.getResponseCode();
        InputStream in = code >= 400 ? conn.getErrorStream() : conn.getInputStream();
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        if (in != null) {
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) {
                bo.write(buf, 0, n);
                if (bo.size() > 8 * 1024 * 1024) {
                    break;
                }
            }
            in.close();
        }
        byte[] rb = bo.toByteArray();
        JSONObject o = new JSONObject();
        o.put("code", code);
        o.put("size", rb.length);
        o.put("text", new String(rb, "UTF-8"));
        o.put("base64", android.util.Base64.encodeToString(rb, android.util.Base64.NO_WRAP));
        JSONObject rh = new JSONObject();
        for (java.util.Map.Entry<String, List<String>> e : conn.getHeaderFields().entrySet()) {
            if (e.getKey() != null && e.getValue() != null && e.getValue().size() > 0) {
                rh.put(e.getKey(), e.getValue().get(0));
            }
        }
        o.put("headers", rh);
        conn.disconnect();
        gate.audit(pkg, "cap.net", "http", method + " " + url + " -> " + code);
        return o;
    }

    private JSONObject sock(JSONObject a) throws Exception {
        String host = a.optString("host", "");
        int port = a.optInt("port", 80);
        if (host.length() == 0) {
            throw new KqError("缺少 host");
        }
        Socket s = new Socket();
        s.connect(new InetSocketAddress(host, port), a.optInt("connectTimeout", 10000));
        s.setSoTimeout(a.optInt("timeout", 8000));
        if (a.has("data") || a.has("base64")) {
            byte[] out = a.has("base64")
                    ? android.util.Base64.decode(a.optString("base64", ""), android.util.Base64.NO_WRAP)
                    : a.optString("data", "").getBytes("UTF-8");
            s.getOutputStream().write(out);
            s.getOutputStream().flush();
        }
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        try {
            byte[] buf = new byte[4096];
            int n;
            while ((n = s.getInputStream().read(buf)) > 0) {
                bo.write(buf, 0, n);
                if (bo.size() > 2 * 1024 * 1024) {
                    break;
                }
            }
        } catch (Throwable ignored) {
        }
        s.close();
        byte[] rb = bo.toByteArray();
        return new JSONObject()
                .put("size", rb.length)
                .put("text", new String(rb, "UTF-8"))
                .put("base64", android.util.Base64.encodeToString(rb, android.util.Base64.NO_WRAP))
                .put("localPort", s.getLocalPort());
    }

    private JSONArray apps(String filter) throws Exception {
        PackageManager pm = c.getPackageManager();
        List<PackageInfo> ps = pm.getInstalledPackages(0);
        JSONArray arr = new JSONArray();
        String f = filter.toLowerCase();
        for (PackageInfo p : ps) {
            String label = String.valueOf(p.applicationInfo != null ? pm.getApplicationLabel(p.applicationInfo) : p.packageName);
            if (f.length() > 0 && !label.toLowerCase().contains(f) && !p.packageName.toLowerCase().contains(f)) {
                continue;
            }
            JSONObject o = new JSONObject();
            o.put("pkg", p.packageName);
            o.put("name", label);
            o.put("version", p.versionName);
            o.put("vcode", p.versionCode);
            o.put("system", (p.applicationInfo.flags & ApplicationInfo.FLAG_SYSTEM) != 0);
            o.put("enabled", p.applicationInfo.enabled);
            o.put("uid", p.applicationInfo.uid);
            arr.put(o);
        }
        return arr;
    }

    private void installApk(String path) throws Exception {
        File f = new File(path);
        if (!f.exists()) {
            f = resolve(new JSONObject().put("path", path).put("scope", "shared"));
        }
        if (!f.exists()) {
            throw new KqError("APK 不存在");
        }
        Uri u = com.tyxy.kuai.service.KqFiles.uri(f);
        Intent i = new Intent(Intent.ACTION_VIEW);
        i.setDataAndType(u, "application/vnd.android.package-archive");
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
        c.startActivity(i);
    }

    private void uninstallApk(String p) throws Exception {
        Intent i = new Intent(Intent.ACTION_DELETE, Uri.parse("package:" + p));
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        c.startActivity(i);
    }

    private JSONObject shell(JSONObject a) throws Exception {
        String cmd = a.optString("cmd", "");
        if (cmd.length() == 0) {
            throw new KqError("缺少 cmd");
        }
        String via = a.optString("via", "auto");
        if (via.equals("root")) {
            need("cap.shell_root");
        } else if (via.equals("shizuku")) {
            need("cap.shell_shell");
        } else if (via.equals("dhizuku")) {
            need("cap.shell_shell");
        } else if (via.equals("app")) {
            need("cap.shell_app");
        } else {
            via = null;
            if (!gate.granted(pkg, "cap.shell_root") && !gate.granted(pkg, "cap.shell_shell") && !gate.granted(pkg, "cap.shell_app")) {
                throw new KqError("cap.shell_root", "未获得任何命令执行权限");
            }
            if (gate.granted(pkg, "cap.shell_root") && Priv.rootReady()) {
                via = "root";
            } else if (gate.granted(pkg, "cap.shell_shell") && Priv.szGranted()) {
                via = "shizuku";
            } else if (gate.granted(pkg, "cap.shell_shell") && Priv.dzGranted()) {
                via = "dhizuku";
            } else if (gate.granted(pkg, "cap.shell_app")) {
                via = "app";
            } else {
                throw new KqError("cap.shell_root", "特权通道不可用，请在「特权通道」中授权 Root 或 Shizuku");
            }
        }
        Priv.R r = Priv.exec(cmd, via, a.optInt("timeout", 20000));
        gate.audit(pkg, "cap.shell_" + r.via, "exec", cmd + " -> " + r.code);
        return new JSONObject().put("code", r.code).put("out", r.out).put("err", r.err).put("via", r.via);
    }

    private String sha(String s) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        byte[] b = md.digest(s.getBytes("UTF-8"));
        StringBuilder sb = new StringBuilder();
        for (byte x : b) {
            sb.append(String.format("%02x", x));
        }
        return sb.toString();
    }

    public static List<String> split(String s) {
        List<String> l = new ArrayList<>();
        BufferedReader r = new BufferedReader(new java.io.StringReader(s == null ? "" : s));
        try {
            String line;
            while ((line = r.readLine()) != null) {
                if (line.trim().length() > 0) {
                    l.add(line.trim());
                }
            }
        } catch (Throwable ignored) {
        }
        return l;
    }

    private JSONObject syncState() throws Exception {
        com.tyxy.kuai.data.Cloud.Cfg cf = com.tyxy.kuai.data.Cloud.cfg(KqApp.app.db);
        JSONObject o = new JSONObject();
        o.put("connected", cf.ok());
        o.put("user", cf.user);
        o.put("repo", cf.repo);
        o.put("auto", com.tyxy.kuai.data.Cloud.auto(KqApp.app.db));
        o.put("last", KqApp.app.db.kv(com.tyxy.kuai.data.Cloud.K_LAST, ""));
        o.put("size", KqApp.app.db.kv(com.tyxy.kuai.data.Cloud.K_SIZE, "0"));
        o.put("gapHours", com.tyxy.kuai.data.Cloud.gapMs(KqApp.app.db) / 3600000L);
        return o;
    }

    private boolean hasPkg(String p) {
        if (p.length() == 0) {
            return false;
        }
        try {
            c.getPackageManager().getPackageInfo(p, 0);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private java.util.HashSet<String> liveSet() {
        java.util.HashSet<String> set = new java.util.HashSet<String>();
        try {
            android.app.ActivityManager am = (android.app.ActivityManager) c.getSystemService(Context.ACTIVITY_SERVICE);
            java.util.List<android.app.ActivityManager.RunningAppProcessInfo> ps = am.getRunningAppProcesses();
            if (ps != null) {
                for (android.app.ActivityManager.RunningAppProcessInfo pi : ps) {
                    if (pi.pkgList != null) {
                        for (String n : pi.pkgList) {
                            set.add(n);
                        }
                    }
                    if (pi.processName != null) {
                        int k = pi.processName.indexOf(':');
                        set.add(k > 0 ? pi.processName.substring(0, k) : pi.processName);
                    }
                }
            }
        } catch (Exception e) {
            com.tyxy.kuai.data.Logs.warn(com.tyxy.kuai.data.Logs.S_WEB, pkg, "读进程表失败 " + e.getMessage());
        }
        return set;
    }

    private JSONObject installed(JSONObject a) throws Exception {
        PackageManager pm = c.getPackageManager();
        String scope = a.optString("scope", "all").toLowerCase(Locale.US);
        String state = a.optString("state", "").toLowerCase(Locale.US);
        String q = a.optString("q", "").toLowerCase(Locale.US);
        boolean onlyRun = a.optBoolean("running", false);
        java.util.HashSet<String> live = (onlyRun || "running".equals(scope)) ? liveSet() : null;
        JSONArray arr = new JSONArray();
        for (PackageInfo p : pm.getInstalledPackages(0)) {
            if (p.applicationInfo == null) {
                continue;
            }
            boolean system = (p.applicationInfo.flags & ApplicationInfo.FLAG_SYSTEM) != 0;
            boolean enabled = p.applicationInfo.enabled;
            if ("user".equals(scope) && system) {
                continue;
            }
            if ("system".equals(scope) && !system) {
                continue;
            }
            if ("enabled".equals(state) && !enabled) {
                continue;
            }
            if ("disabled".equals(state) && enabled) {
                continue;
            }
            if (live != null && !live.contains(p.packageName)) {
                continue;
            }
            String label = String.valueOf(pm.getApplicationLabel(p.applicationInfo));
            if (q.length() > 0 && !label.toLowerCase(Locale.US).contains(q) && !p.packageName.toLowerCase(Locale.US).contains(q)) {
                continue;
            }
            long sz = 0;
            try {
                File f = new File(p.applicationInfo.sourceDir);
                sz = f.length();
            } catch (Exception e) {
            }
            JSONObject o = new JSONObject();
            o.put("pkg", p.packageName);
            o.put("name", label);
            o.put("version", p.versionName == null ? "" : p.versionName);
            o.put("vcode", Build.VERSION.SDK_INT >= 28 ? p.getLongVersionCode() : p.versionCode);
            o.put("system", system);
            o.put("enabled", enabled);
            o.put("uid", p.applicationInfo.uid);
            o.put("size", sz);
            o.put("running", live != null && live.contains(p.packageName));
            arr.put(o);
        }
        return new JSONObject().put("items", arr).put("count", arr.length());
    }

    private JSONObject components(String p) throws Exception {
        if (p.length() == 0) {
            throw new KqError("缺少 pkg");
        }
        int flags = PackageManager.GET_ACTIVITIES | PackageManager.GET_SERVICES | PackageManager.GET_RECEIVERS | PackageManager.GET_PROVIDERS;
        PackageInfo pi = c.getPackageManager().getPackageInfo(p, flags);
        JSONObject o = new JSONObject();
        JSONArray ac = new JSONArray();
        if (pi.activities != null) {
            for (android.content.pm.ActivityInfo i : pi.activities) {
                ac.put(compJson(i.name, i.exported, i.enabled, i.permission));
            }
        }
        JSONArray sv = new JSONArray();
        if (pi.services != null) {
            for (android.content.pm.ServiceInfo i : pi.services) {
                sv.put(compJson(i.name, i.exported, i.enabled, i.permission));
            }
        }
        JSONArray rc = new JSONArray();
        if (pi.receivers != null) {
            for (android.content.pm.ActivityInfo i : pi.receivers) {
                rc.put(compJson(i.name, i.exported, i.enabled, i.permission));
            }
        }
        JSONArray pv = new JSONArray();
        if (pi.providers != null) {
            for (android.content.pm.ProviderInfo i : pi.providers) {
                pv.put(compJson(i.name, i.exported, i.enabled, i.readPermission));
            }
        }
        o.put("activities", ac);
        o.put("services", sv);
        o.put("receivers", rc);
        o.put("providers", pv);
        o.put("total", ac.length() + sv.length() + rc.length() + pv.length());
        return o;
    }

    private JSONObject compJson(String name, boolean exported, boolean enabled, String perm) throws Exception {
        return new JSONObject().put("name", name).put("exported", exported).put("enabled", enabled).put("perm", perm == null ? "" : perm);
    }

    private JSONObject appops(String p) throws Exception {
        if (p.length() == 0) {
            throw new KqError("缺少 pkg");
        }
        Priv.R r = Priv.exec("appops get " + p, null, 15000);
        JSONArray arr = new JSONArray();
        String[] lines = (r.out == null ? "" : r.out).split("\n");
        for (String line : lines) {
            String t = line.trim();
            if (t.length() == 0 || t.startsWith("Uid") || t.startsWith("Package") || t.endsWith(":")) {
                continue;
            }
            int a2 = t.indexOf(':');
            String op;
            String mode;
            if (a2 > 0) {
                op = t.substring(0, a2).trim();
                String rest = t.substring(a2 + 1).trim();
                mode = rest.split(";")[0].trim();
                int sp = mode.indexOf(' ');
                if (sp > 0) {
                    mode = mode.substring(0, sp);
                }
            } else {
                String[] parts = t.split(";");
                if (parts.length < 2) {
                    continue;
                }
                op = parts[0].trim();
                mode = parts[1].trim();
            }
            if (op.length() == 0 || mode.length() == 0) {
                continue;
            }
            arr.put(new JSONObject().put("op", op).put("mode", mode));
        }
        return new JSONObject().put("items", arr).put("count", arr.length()).put("via", r.via).put("code", r.code);
    }

    private JSONObject appop(String p, String op, String mode) throws Exception {
        if (p.length() == 0 || op.length() == 0) {
            throw new KqError("缺少 pkg 或 op");
        }
        Priv.R r = Priv.exec("appops set " + p + " " + op + " " + mode, null, 12000);
        return new JSONObject().put("code", r.code).put("out", r.out).put("err", r.err).put("via", r.via);
    }

    private String exportApk(String p) throws Exception {
        if (p.length() == 0) {
            throw new KqError("缺少 pkg");
        }
        PackageInfo pi = c.getPackageManager().getPackageInfo(p, 0);
        File src = new File(pi.applicationInfo.sourceDir);
        File dir = new File(com.tyxy.kuai.data.Paths.shared(c), "导出的安装包");
        if (!dir.exists()) {
            dir.mkdirs();
        }
        File out = new File(dir, p + "-" + pi.versionName + ".apk");
        java.io.InputStream in = new java.io.FileInputStream(src);
        java.io.OutputStream os = new java.io.FileOutputStream(out);
        byte[] buf = new byte[65536];
        int n;
        while ((n = in.read(buf)) > 0) {
            os.write(buf, 0, n);
        }
        in.close();
        os.close();
        return out.getAbsolutePath();
    }
}
