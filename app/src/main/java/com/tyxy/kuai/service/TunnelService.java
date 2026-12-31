package com.tyxy.kuai.service;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.net.VpnService;
import android.os.Build;
import android.os.ParcelFileDescriptor;

import com.tyxy.kuai.MainActivity;
import com.tyxy.kuai.perm.KqError;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

public class TunnelService extends VpnService {

    private static volatile TunnelService inst;
    private static volatile ParcelFileDescriptor tun;
    private static volatile JSONObject cfg;
    private static volatile CountDownLatch latch;
    private static volatile String err;
    private static volatile int rxFd = -1;

    public static boolean prepared(Context c) {
        try {
            return VpnService.prepare(c) == null;
        } catch (Throwable t) {
            return false;
        }
    }

    public static Intent consent(Context c) {
        try {
            return VpnService.prepare(c);
        } catch (Throwable t) {
            return null;
        }
    }

    public static JSONObject status() {
        try {
            JSONObject o = new JSONObject();
            o.put("active", tun != null);
            o.put("fd", tun == null ? -1 : tun.getFd());
            o.put("config", cfg == null ? new JSONObject() : cfg);
            o.put("error", err == null ? "" : err);
            return o;
        } catch (Exception e) {
            return new JSONObject();
        }
    }

    public static JSONObject open(Context c, JSONObject a) throws Exception {
        if (VpnService.prepare(c) != null) {
            throw new KqError("需要先在「设置 · VPN 隧道授权」中允许框架创建 VPN");
        }
        if (tun != null && tun.getFd() >= 0) {
            JSONObject o = status();
            o.put("reused", true);
            return o;
        }
        cfg = a;
        err = null;
        latch = new CountDownLatch(1);
        Intent i = new Intent(c, TunnelService.class);
        i.setAction("kq.start");
        c.startService(i);
        boolean ok = latch.await(15, TimeUnit.SECONDS);
        JSONObject o = status();
        if (!ok || tun == null) {
            throw new KqError("隧道建立失败：" + (err == null ? "超时" : err));
        }
        o.put("reused", false);
        return o;
    }

    public static void close() {
        try {
            if (tun != null) {
                tun.close();
            }
        } catch (Throwable ignored) {
        }
        tun = null;
        cfg = null;
        if (inst != null) {
            inst.stopSelf();
        }
    }

    @Override
    public int onStartCommand(Intent i, int flags, int startId) {
        inst = this;
        startForeground(9911, note());
        build();
        if (latch != null) {
            latch.countDown();
        }
        return START_STICKY;
    }

    private Notification note() {
        String ch = "kq_tunnel";
        NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(new NotificationChannel(ch, "VPN 隧道", NotificationManager.IMPORTANCE_LOW));
        }
        Intent i = new Intent(this, MainActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        PendingIntent pi = PendingIntent.getActivity(this, 0, i, Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0);
        Notification.Builder b = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(this, ch) : new Notification.Builder(this);
        b.setSmallIcon(android.R.drawable.ic_lock_lock);
        b.setContentTitle("快程序隧道运行中");
        b.setContentText("有快程序正在使用 VPN 权限");
        b.setContentIntent(pi);
        b.setOngoing(true);
        return b.build();
    }

    private void build() {
        try {
            JSONObject a = cfg == null ? new JSONObject() : cfg;
            Builder b = new Builder();
            b.setSession(a.optString("session", "蜥蜴快程序框架"));
            b.setMtu(a.optInt("mtu", 1500));
            String addr = a.optString("addr", "10.8.0.2/32");
            int slash = addr.indexOf('/');
            b.addAddress(slash > 0 ? addr.substring(0, slash) : addr, slash > 0 ? Integer.parseInt(addr.substring(slash + 1)) : 32);
            JSONArray routes = a.optJSONArray("routes");
            List<String> rs = new ArrayList<>();
            if (routes != null) {
                for (int i = 0; i < routes.length(); i++) {
                    rs.add(routes.optString(i));
                }
            }
            if (rs.isEmpty()) {
                rs.add("0.0.0.0/0");
            }
            for (String r : rs) {
                addRoute(b, r);
            }
            JSONArray dns = a.optJSONArray("dns");
            if (dns != null) {
                for (int i = 0; i < dns.length(); i++) {
                    b.addDnsServer(dns.optString(i));
                }
            }
            JSONArray allowed = a.optJSONArray("allowed");
            if (allowed != null) {
                for (int i = 0; i < allowed.length(); i++) {
                    try {
                        b.addAllowedApplication(allowed.optString(i));
                    } catch (Throwable ignored) {
                    }
                }
            }
            JSONArray blocked = a.optJSONArray("blocked");
            if (blocked != null) {
                for (int i = 0; i < blocked.length(); i++) {
                    try {
                        b.addDisallowedApplication(blocked.optString(i));
                    } catch (Throwable ignored) {
                    }
                }
            }
            if (Build.VERSION.SDK_INT >= 29) {
                b.setMetered(a.optBoolean("metered", false));
            }
            if (Build.VERSION.SDK_INT >= 21) {
                b.setBlocking(a.optBoolean("blocking", false));
            }
            tun = b.establish();
            if (tun == null) {
                err = "系统拒绝建立隧道";
            }
        } catch (Throwable t) {
            err = String.valueOf(t.getMessage());
        }
    }

    private void addRoute(Builder b, String r) {
        try {
            String s = r.trim();
            int slash = s.indexOf('/');
            if (slash < 0) {
                b.addRoute(s, 32);
            } else {
                b.addRoute(s.substring(0, slash), Integer.parseInt(s.substring(slash + 1)));
            }
        } catch (Throwable ignored) {
        }
    }

    @Override
    public void onRevoke() {
        super.onRevoke();
        close();
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        try {
            if (tun != null) {
                tun.close();
            }
        } catch (Throwable ignored) {
        }
        tun = null;
        inst = null;
    }
}
