package com.tyxy.kuai.runtime;

import android.accessibilityservice.AccessibilityService;
import android.app.Activity;
import android.app.Notification;
import android.app.NotificationChannel;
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
import android.os.Environment;
import android.os.Vibrator;
import android.provider.Settings;

import com.tyxy.kuai.KqApp;
import com.tyxy.kuai.data.Spec;
import com.tyxy.kuai.data.Installer;
import com.tyxy.kuai.perm.Catalog;
import com.tyxy.kuai.perm.Gate;
import com.tyxy.kuai.perm.KqError;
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

public class Api {

    private final Context c;
    private final String pkg;
    private final Gate gate;
    private final Installer inst;

    public Api(Context c, String pkg) {
        this.c = c.getApplicationContext();
        this.pkg = pkg;
        this.gate = KqApp.app.gate;
        this.inst = KqApp.app.installer;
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
        if (api.equals("file.size")) {
            need("cap.file_app");
            return sizeOf(a);
        }
        if (api.equals("file.list")) {
            return list(a);
        }
        if (api.equals("file.read")) {
            return read(a);
        }
        if (api.equals("kv.get")) {
            need("cap.file_app");
            String key = a.optString("key", "");
            String v = KqApp.app.db.appKvGet(pkg, key);
            JSONObject o = new JSONObject();
            o.put("has", v != null);
            o.put("v", v == null ? JSONObject.NULL : v);
            return o;
        }
        if (api.equals("kv.set")) {
            need("cap.file_app");
            String key = a.optString("key", "");
            if (key.length() == 0) {
                throw new KqError("键名不能为空");
            }
            if (key.length() > 128) {
                throw new KqError("键名最长 128 个字符");
            }
            String v = a.isNull("value") ? "" : a.optString("value", "");
            if (v.getBytes("UTF-8").length > 1048576) {
                throw new KqError("单个键最长 1MB，更大的内容用 file.write 写入文件");
            }
            if (KqApp.app.db.appKvCount(pkg) >= 256 && KqApp.app.db.appKvGet(pkg, key) == null) {
                throw new KqError("键数量已达上限 256 个，先删除不用的键");
            }
            KqApp.app.db.appKvSet(pkg, key, v);
            return ret();
        }
        if (api.equals("kv.del")) {
            need("cap.file_app");
            KqApp.app.db.appKvDel(pkg, a.optString("key", ""));
            return ret();
        }
        if (api.equals("kv.keys")) {
            JSONObject o = new JSONObject();
            o.put("keys", new JSONArray(KqApp.app.db.appKvKeys(pkg)));
            return o;
        }
        if (api.equals("kv.all")) {
            java.util.Map<String, String> all = KqApp.app.db.appKvAll(pkg);
            JSONObject data = new JSONObject();
            for (java.util.Map.Entry<String, String> e : all.entrySet()) {
                data.put(e.getKey(), e.getValue());
            }
            JSONObject o = new JSONObject();
            o.put("data", data);
            o.put("keys", all.size());
            return o;
        }
        if (api.equals("kv.clear")) {
            need("cap.file_app");
            JSONObject o = new JSONObject();
            o.put("removed", KqApp.app.db.appKvClear(pkg));
            return o;
        }
        if (api.equals("kv.size")) {
            JSONObject o = new JSONObject();
            o.put("bytes", KqApp.app.db.appKvBytes(pkg));
            o.put("keys", KqApp.app.db.appKvCount(pkg));
            return o;
        }
        if (api.equals("file.write")) {
            write(a);
            return ret();
        }
        if (api.equals("file.delete")) {
            del(a);
            return ret();
        }
        if (api.equals("file.exists")) {
            return new JSONObject().put("exists", resolve(a).exists());
        }
        if (api.equals("file.mkdir")) {
            need("cap.file_app");
            resolve(a).mkdirs();
            return ret();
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

    void need(String key) throws KqError {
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
        String id = "kq_" + pkg;
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel ch = new NotificationChannel(id, "快程序通知", NotificationManager.IMPORTANCE_DEFAULT);
            nm.createNotificationChannel(ch);
        }
        Notification.Builder b;
        if (Build.VERSION.SDK_INT >= 26) {
            b = new Notification.Builder(c, id);
        } else {
            b = new Notification.Builder(c);
        }
        b.setSmallIcon(android.R.drawable.ic_dialog_info);
        b.setContentTitle(a.optString("title", "快程序"));
        b.setContentText(a.optString("text", ""));
        b.setAutoCancel(true);
        nm.notify((int) (System.currentTimeMillis() % 100000), b.build());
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

    private String scope(JSONObject a) {
        return a.optString("scope", "app");
    }

    public File resolve(JSONObject a) throws Exception {
        String s = a.optString("path", "");
        String sc = scope(a);
        File base;
        if (sc.equals("shared")) {
            need("sys.storage");
            base = Environment.getExternalStorageDirectory();
        } else {
            need("cap.file_app");
            if (sc.equals("cache")) {
                base = com.tyxy.kuai.KqApp.app.store.cacheDir(pkg);
            } else if (sc.equals("store")) {
                base = com.tyxy.kuai.KqApp.app.store.shareDir();
            } else {
                base = inst.dataDir(pkg);
            }
        }
        File f = s.startsWith("/") ? new File(s) : new File(base, s);
        String basePath = base.getCanonicalPath();
        String cp = f.getCanonicalPath();
        if (!cp.equals(basePath) && !cp.startsWith(basePath + File.separator)) {
            throw new KqError("路径越界：" + s);
        }
        return f;
    }

    private JSONObject sizeOf(JSONObject a) throws Exception {
        File f = resolve(a);
        File root = inst.dataDir(pkg);
        long used = Installer.size(root);
        long self = f.isFile() ? f.length() : 0;
        JSONObject o = new JSONObject();
        o.put("path", f.getAbsolutePath());
        o.put("exists", f.exists());
        o.put("size", self);
        o.put("app", used);
        o.put("quota", QUOTA);
        o.put("free", Math.max(0L, QUOTA - used));
        return o;
    }

    private JSONObject list(JSONObject a) throws Exception {
        File f = resolve(a);
        if (!f.exists()) {
            throw new KqError("文件不存在：" + f.getName());
        }
        if (!f.isDirectory()) {
            throw new KqError("这不是目录：" + f.getName());
        }
        JSONArray arr = new JSONArray();
        File[] cs = f.listFiles();
        if (cs != null) {
            java.util.Arrays.sort(cs, new java.util.Comparator<File>() {
                @Override
                public int compare(File x, File y) {
                    if (x.isDirectory() != y.isDirectory()) {
                        return x.isDirectory() ? -1 : 1;
                    }
                    return x.getName().compareToIgnoreCase(y.getName());
                }
            });
            for (File x : cs) {
                JSONObject o = new JSONObject();
                o.put("name", x.getName());
                o.put("dir", x.isDirectory());
                o.put("size", x.isDirectory() ? 0 : x.length());
                o.put("time", x.lastModified());
                arr.put(o);
            }
        }
        return new JSONObject().put("path", f.getAbsolutePath()).put("count", arr.length()).put("items", arr);
    }

    private JSONObject read(JSONObject a) throws Exception {
        File f = resolve(a);
        if (!f.exists()) {
            throw new KqError("文件不存在：" + f.getName());
        }
        if (f.isDirectory()) {
            throw new KqError("这是一个目录，用 list 查看里面的内容");
        }
        long total = f.length();
        long cap = com.tyxy.kuai.core.Prefs.readCap();
        long off = Math.max(0, a.optLong("offset", 0));
        if (off > total) {
            off = total;
        }
        if (a.optBoolean("meta", false)) {
            JSONObject m = new JSONObject();
            m.put("size", total);
            m.put("total", total);
            m.put("offset", off);
            m.put("cap", cap);
            m.put("big", com.tyxy.kuai.core.Prefs.bigRead());
            return m;
        }
        long want = a.has("length") ? a.optLong("length", 0) : (total - off);
        if (want <= 0) {
            want = total - off;
        }
        if (want > cap) {
            throw new KqError("单次最多读 " + (cap / 1024 / 1024) + "MB，本次要读 " + (want / 1024 / 1024) + "MB：用 offset/length 分段读，或到「设置」打开解除单次读取上限");
        }
        int len = (int) Math.min(want, total - off);
        byte[] b = new byte[len];
        java.io.RandomAccessFile raf = new java.io.RandomAccessFile(f, "r");
        raf.seek(off);
        int got = 0;
        while (got < len) {
            int n = raf.read(b, got, len - got);
            if (n <= 0) {
                break;
            }
            got += n;
        }
        raf.close();
        if (got < len) {
            byte[] t = new byte[got];
            System.arraycopy(b, 0, t, 0, got);
            b = t;
        }
        JSONObject o = new JSONObject();
        o.put("size", b.length);
        o.put("total", total);
        o.put("offset", off);
        o.put("cap", cap);
        o.put("base64", android.util.Base64.encodeToString(b, android.util.Base64.NO_WRAP));
        if (b.length <= 2 * 1024 * 1024) {
            o.put("text", new String(b, "UTF-8"));
        } else {
            o.put("text", "");
            o.put("noText", true);
        }
        return o;
    }

    private void write(JSONObject a) throws Exception {
        File f = resolve(a);
        if (f.isDirectory()) {
            throw new KqError("这是一个目录，不能直接写入：" + f.getName());
        }
        byte[] data;
        if (a.has("base64")) {
            data = android.util.Base64.decode(a.optString("base64", ""), android.util.Base64.NO_WRAP);
        } else {
            data = a.optString("data", "").getBytes("UTF-8");
        }
        if (data.length > WRITE_MAX) {
            throw new KqError("单次写入超过 32MB，请分块写入");
        }
        File p = f.getParentFile();
        if (p != null && !p.exists()) {
            p.mkdirs();
        }
        boolean append = a.optBoolean("append", false);
        if (!scope(a).equals("shared") && !append) {
            long used = Installer.size(inst.dataDir(pkg)) - (f.isFile() ? f.length() : 0);
            if (used + data.length > QUOTA) {
                throw new KqError("程序数据空间已满（上限 256MB），请先清理数据");
            }
        }
        if (append) {
            FileOutputStream os = new FileOutputStream(f, true);
            os.write(data);
            os.flush();
            os.close();
        } else {
            File tmp = new File(f.getPath() + ".kqtmp");
            FileOutputStream os = new FileOutputStream(tmp, false);
            os.write(data);
            os.flush();
            os.close();
            if (!tmp.renameTo(f)) {
                tmp.delete();
                FileOutputStream os2 = new FileOutputStream(f, false);
                os2.write(data);
                os2.flush();
                os2.close();
            }
        }
        gate.audit(pkg, "cap.file_app", "write", f.getAbsolutePath() + " " + data.length + "B");
    }

    private void del(JSONObject a) throws Exception {
        File f = resolve(a);
        if (scope(a).equals("shared")) {
            need("cap.file_delete");
        }
        Installer.rm(f);
        gate.audit(pkg, "cap.file_delete", "delete", f.getAbsolutePath());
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
}
