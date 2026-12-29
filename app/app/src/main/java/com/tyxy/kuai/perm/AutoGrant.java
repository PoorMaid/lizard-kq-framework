package com.tyxy.kuai.perm;

import android.content.Context;

import com.tyxy.kuai.KqApp;
import com.tyxy.kuai.priv.Priv;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class AutoGrant {

    public interface Cb {
        void done(String report, int before, int after);
    }

    public interface One {
        void done(boolean ok, String msg);
    }

    private static final String[] CHANNELS = {"root", "shizuku", "dhizuku"};

    public static String[] label() {
        return new String[]{"Root", "Shizuku", "Dhizuku"};
    }

    public static boolean channelReady(String via) {
        if (via.equals("root")) {
            return Priv.rootReady();
        }
        if (via.equals("shizuku")) {
            return Priv.szGranted();
        }
        if (via.equals("dhizuku")) {
            return Priv.dzGranted();
        }
        return false;
    }

    public static boolean anyReady() {
        for (String v : CHANNELS) {
            if (channelReady(v)) {
                return true;
            }
        }
        return false;
    }

    public static void applyOne(final PermDef d, final One cb) {
        final Context c = KqApp.app;
        com.tyxy.kuai.core.Task.exec(new Runnable() {
            @Override
            public void run() {
                if (d == null) {
                    done(cb, false, "未知权限");
                    return;
                }
                if (HostPerms.granted(c, d)) {
                    done(cb, true, d.name + " 已经是开启状态");
                    return;
                }
                for (String via : CHANNELS) {
                    if (!channelReady(via)) {
                        continue;
                    }
                    if (apply(c, via, d)) {
                        done(cb, true, "已通过 " + name(via) + " 授予：" + d.name);
                        return;
                    }
                }
                done(cb, false, "特权通道没能授予「" + d.name + "」，这个开关只能手动到系统设置里开");
            }
        });
    }

    private static void done(final One cb, final boolean ok, final String msg) {
        com.tyxy.kuai.core.Task.ui(new Runnable() {
            @Override
            public void run() {
                if (cb != null) {
                    cb.done(ok, msg);
                }
            }
        });
    }

    public static int missCount(Context c) {
        int n = 0;
        for (PermDef d : Catalog.all()) {
            if (PermApi.usable(c, d) && !HostPerms.granted(c, d)) {
                n++;
            }
        }
        return n;
    }

    public static List<PermDef> missing(Context c) {
        List<PermDef> out = new ArrayList<>();
        for (PermDef d : Catalog.all()) {
            if (PermApi.usable(c, d) && !HostPerms.granted(c, d)) {
                out.add(d);
            }
        }
        return out;
    }

    public static void run(Cb cb) {
        final Context c = KqApp.app;
        final int before = grantedCount(c);
        final StringBuilder log = new StringBuilder();
        Runnable job = new Runnable() {
            @Override
            public void run() {
                List<PermDef> left = missing(c);
                if (left.isEmpty()) {
                    finish(cb, log.toString() + "没有缺的权限，已经全开。\n", before, before);
                    return;
                }
                for (String via : CHANNELS) {
                    if (left.isEmpty()) {
                        break;
                    }
                    if (!channelReady(via)) {
                        log.append(name(via)).append("：不可用，跳过\n");
                        continue;
                    }
                    int done = 0;
                    List<PermDef> still = new ArrayList<>();
                    for (PermDef d : left) {
                        if (apply(c, via, d)) {
                            done++;
                        } else {
                            still.add(d);
                        }
                    }
                    log.append(name(via)).append("：新增 ").append(done).append(" 项");
                    if (!still.isEmpty()) {
                        log.append("，还剩 ").append(still.size()).append(" 项");
                    }
                    log.append('\n');
                    left = still;
                }
                for (PermDef d : left) {
                    if (d.special != null) {
                        log.append("需手动确认：").append(d.name).append("（").append(PermApi.label(d.special)).append("）\n");
                    } else if (d.priv != null) {
                        log.append("需手动授权：").append(d.name).append('\n');
                    } else {
                        log.append("未拿到：").append(d.name).append("（需在系统弹窗里点允许）\n");
                    }
                }
                finish(cb, log.toString(), before, grantedCount(c));
            }
        };
        com.tyxy.kuai.core.Task.exec(job);
    }

    private static void finish(Cb cb, String report, int before, int after) {
        final String r = report;
        final int b = before;
        final int a = after;
        com.tyxy.kuai.core.Task.ui(new Runnable() {
            @Override
            public void run() {
                if (cb != null) {
                    cb.done(r, b, a);
                }
            }
        });
    }

    private static String name(String via) {
        if (via.equals("root")) {
            return "Root";
        }
        if (via.equals("shizuku")) {
            return "Shizuku";
        }
        return "Dhizuku";
    }

    private static int grantedCount(Context c) {
        int n = 0;
        for (PermDef d : Catalog.all()) {
            if (PermApi.usable(c, d) && HostPerms.granted(c, d)) {
                n++;
            }
        }
        return n;
    }

    private static boolean apply(Context c, String via, PermDef d) {
        if (HostPerms.granted(c, d)) {
            return true;
        }
        String pkg = c.getPackageName();
        boolean touched = false;
        for (String p : PermApi.grantPerms(d)) {
            if (!PermApi.changeable(c, p)) {
                continue;
            }
            exec(via, "pm grant " + pkg + " " + p);
            touched = true;
        }
        if (d.special != null) {
            if (specialCmd(c, via, d.special)) {
                touched = true;
            }
            String op = PermApi.op(d.special);
            if (op != null) {
                exec(via, "appops set " + pkg + " " + op + " allow");
                touched = true;
            }
        }
        if (d.priv != null) {
            return HostPerms.granted(c, d);
        }
        if (!touched) {
            return false;
        }
        return HostPerms.granted(c, d);
    }

    private static boolean specialCmd(Context c, String via, String key) {
        String pkg = c.getPackageName();
        if (key.equals("battery")) {
            exec(via, "cmd deviceidle whitelist +" + pkg);
            return true;
        }
        if (key.equals("alarm")) {
            exec(via, "appops set " + pkg + " SCHEDULE_EXACT_ALARM allow");
            return true;
        }
        if (key.equals("accessibility")) {
            String comp = pkg + "/" + com.tyxy.kuai.service.KqA11y.class.getName();
            Priv.R r = exec(via, "settings get secure enabled_accessibility_services");
            String cur = r.code == 0 && r.out != null ? r.out.trim() : "";
            if (cur.equals("null")) {
                cur = "";
            }
            if (!cur.contains(comp)) {
                String nv = cur.length() == 0 ? comp : cur + ":" + comp;
                exec(via, "settings put secure enabled_accessibility_services " + nv);
            }
            exec(via, "settings put secure accessibility_enabled 1");
            return true;
        }
        if (key.equals("device_admin")) {
            exec(via, "dpm set-active-admin " + pkg + "/" + com.tyxy.kuai.service.KqAdmin.class.getName());
            return true;
        }
        return false;
    }

    private static Priv.R exec(String via, String cmd) {
        try {
            if (via.equals("root")) {
                return Priv.runRoot(cmd, 20000);
            }
            if (via.equals("shizuku")) {
                return Priv.runShizuku(cmd, 20000);
            }
            return Priv.runDhizuku(cmd, 20000);
        } catch (Throwable t) {
            Priv.R r = new Priv.R();
            r.code = -1;
            r.err = String.valueOf(t.getMessage());
            return r;
        }
    }

    public static Map<String, Integer> snapshot(Context c) {
        Map<String, Integer> m = new LinkedHashMap<>();
        for (String g : Catalog.groups()) {
            int on = 0;
            int total = 0;
            for (PermDef d : Catalog.group(g)) {
                if (!PermApi.usable(c, d)) {
                    continue;
                }
                total++;
                if (HostPerms.granted(c, d)) {
                    on++;
                }
            }
            m.put(g, on * 1000 + total);
        }
        return m;
    }
}
