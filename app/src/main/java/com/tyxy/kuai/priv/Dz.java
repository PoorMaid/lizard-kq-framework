package com.tyxy.kuai.priv;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Handler;
import android.os.Looper;

import com.rosan.dhizuku.api.Dhizuku;
import com.rosan.dhizuku.api.DhizukuRequestPermissionListener;

import java.io.File;

public class Dz {

    public static final String PKG = "com.rosan.dhizuku";
    public static final String PKG2 = "com.hamondev.shevery";

    private static final String[] ENV = {
            "PATH=/sbin:/system/sbin:/system/bin:/system/xbin:/vendor/bin:/data/adb/magisk",
            "HOME=/",
            "TMPDIR=/data/local/tmp",
            "ANDROID_DATA=/data",
            "ANDROID_ROOT=/system",
            "ANDROID_STORAGE=/storage",
            "LANG=en_US.UTF-8"
    };

    public static boolean installed(Context c) {
        PackageManager pm = c.getPackageManager();
        try {
            pm.getPackageInfo(PKG, 0);
            return true;
        } catch (Throwable ignored) {
        }
        try {
            pm.getPackageInfo(PKG2, 0);
            return true;
        } catch (Throwable ignored) {
        }
        return false;
    }

    public static boolean init(Context c) {
        try {
            if (Dhizuku.isInitialized()) {
                return true;
            }
        } catch (Throwable ignored) {
        }
        try {
            return Dhizuku.init(c);
        } catch (Throwable t) {
            return false;
        }
    }

    public static boolean ready() {
        try {
            return Dhizuku.isInitialized();
        } catch (Throwable t) {
            return false;
        }
    }

    public static boolean granted() {
        try {
            return Dhizuku.isPermissionGranted();
        } catch (Throwable t) {
            return false;
        }
    }

    public static String version() {
        try {
            String v = Dhizuku.getVersionName();
            return v == null ? "" : v;
        } catch (Throwable t) {
            return "";
        }
    }

    public static String text(Context c) {
        boolean inst = installed(c);
        if (granted()) {
            String v = version();
            return "已授权 · 设备所有者" + (v.length() == 0 ? "" : (" v" + v));
        }
        if (ready()) {
            return "服务已连上 · 待授权";
        }
        if (inst) {
            return "已安装 · 还没设为设备所有者";
        }
        return "未安装 Dhizuku";
    }

    public static boolean open(Context c) {
        try {
            Intent i = c.getPackageManager().getLaunchIntentForPackage(PKG);
            if (i == null) {
                i = c.getPackageManager().getLaunchIntentForPackage(PKG2);
            }
            if (i == null) {
                return false;
            }
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            c.startActivity(i);
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    public static void request(final Activity a, final Priv.Cb cb) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                boolean ok = false;
                String msg;
                try {
                    ok = init(a);
                    if (!ok) {
                        open(a);
                        msg = "连不上 Dhizuku：请确认它已经设为设备所有者并正在运行";
                    } else if (granted()) {
                        ok = true;
                        msg = "Dhizuku 已授权";
                    } else {
                        final Object lock = new Object();
                        final int[] res = new int[]{Integer.MIN_VALUE};
                        final String[] thrown = new String[]{""};
                        DhizukuRequestPermissionListener li = new DhizukuRequestPermissionListener() {
                            @Override
                            public void onRequestPermission(int grant) {
                                synchronized (lock) {
                                    res[0] = grant;
                                    lock.notifyAll();
                                }
                            }
                        };
                        new Handler(Looper.getMainLooper()).post(new Runnable() {
                            @Override
                            public void run() {
                                try {
                                    Dhizuku.requestPermission(li);
                                } catch (Throwable t) {
                                    thrown[0] = t.getClass().getSimpleName() + " " + t.getMessage();
                                    synchronized (lock) {
                                        lock.notifyAll();
                                    }
                                }
                            }
                        });
                        synchronized (lock) {
                            if (res[0] == Integer.MIN_VALUE) {
                                lock.wait(25000L);
                            }
                        }
                        ok = granted();
                        if (ok) {
                            msg = "授权成功";
                        } else if (thrown[0].length() > 0) {
                            msg = "请求发不出去：" + thrown[0];
                        } else if (res[0] == PackageManager.PERMISSION_DENIED) {
                            msg = "你点了拒绝，去 Dhizuku 里删掉本应用记录再试";
                        } else {
                            msg = "没等到结果，去 Dhizuku 授权列表里手动勾选本应用";
                        }
                    }
                } catch (Throwable t) {
                    msg = "Dhizuku 异常：" + t.getClass().getSimpleName() + " " + (t.getMessage() == null ? "" : t.getMessage());
                }
                final boolean fok = ok;
                final String fm = msg;
                new Handler(Looper.getMainLooper()).post(new Runnable() {
                    @Override
                    public void run() {
                        cb.done(fok, fm);
                    }
                });
            }
        }, "kq-dz").start();
    }

    public static Process process(String cmd) throws Exception {
        if (!granted()) {
            throw new IllegalStateException("Dhizuku 未授权");
        }
        Process p = Dhizuku.newProcess(new String[]{"/system/bin/sh", "-c", cmd}, ENV, new File("/"));
        if (p == null) {
            throw new IllegalStateException("Dhizuku 返回空进程");
        }
        return p;
    }
}
