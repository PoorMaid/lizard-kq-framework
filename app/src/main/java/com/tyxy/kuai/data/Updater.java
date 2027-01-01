package com.tyxy.kuai.data;

import com.tyxy.kuai.KqApp;

import java.util.ArrayList;
import java.io.File;
import java.util.List;

public final class Updater {

    public interface Cb {
        void at(int index, int total, String name, boolean ok, String msg);

        void done(int ok, int fail, int skipped, boolean stopped);
    }

    private static volatile boolean stop;
    public static volatile String lastReport = "";

    private Updater() {
    }

    public static void cancel() {
        stop = true;
    }

    public static List<Source.Entry> pending(List<Source.Entry> items) {
        List<Source.Entry> out = new ArrayList<>();
        if (items == null) {
            return out;
        }
        for (Source.Entry e : items) {
            if (e == null) {
                continue;
            }
            if (KqApp.app.db.get(e.pkg) != null && e.vcode > com.tyxy.kuai.data.Source.hostVcode(e)) {
                out.add(e);
            }
        }
        return out;
    }


    public static List<Source.Entry> actionable(List<Source.Entry> items) {
        List<Source.Entry> out = new ArrayList<>();
        if (items == null) {
            return out;
        }
        for (Source.Entry e : items) {
            if (e == null) {
                continue;
            }
            if (KqApp.app.db.get(e.pkg) == null || e.vcode > com.tyxy.kuai.data.Source.hostVcode(e)) {
                out.add(e);
            }
        }
        return out;
    }

    public static List<Source.Entry> missing(List<Source.Entry> items) {
        List<Source.Entry> out = new ArrayList<>();
        if (items == null) {
            return out;
        }
        for (Source.Entry e : items) {
            if (e == null) {
                continue;
            }
            if (KqApp.app.db.get(e.pkg) == null) {
                out.add(e);
            }
        }
        return out;
    }

    public static void installAll(final List<Source.Entry> list, final Cb cb) {
        final List<Source.Entry> todo = actionable(list);
        final int total = todo.size();
        if (total == 0) {
            if (cb != null) {
                cb.done(0, 0, 0, false);
            }
            return;
        }
        stop = false;
        lastReport = "";
        com.tyxy.kuai.core.Task.io(new Runnable() {
            @Override
            public void run() {
                int ok = 0;
                int fail = 0;
                int idx = 0;
                boolean stopped = false;
                for (Source.Entry e : todo) {
                    if (stop) {
                        stopped = true;
                        break;
                    }
                    idx++;
                    String msg = "";
                    boolean good = false;
                    try {
                        File f = Source.download(e);
                        KqApp.app.installer.install(f, true);
                        good = true;
                    } catch (Throwable t) {
                        msg = t.getMessage() == null ? "安装失败" : t.getMessage();
                    }
                    if (good) {
                        ok++;
                    } else {
                        fail++;
                        lastReport = lastReport + e.name + "：" + msg + "\n";
                        Logs.write(Logs.WARN, Logs.S_SYS, e.pkg, "整源安装失败：" + msg);
                    }
                    final boolean fg = good;
                    final String fm = msg;
                    final int fi = idx;
                    final String fn = e.name;
                    if (cb != null) {
                        com.tyxy.kuai.core.Task.ui(new Runnable() {
                            @Override
                            public void run() {
                                cb.at(fi, total, fn, fg, fm);
                            }
                        });
                    }
                }
                final int fok = ok;
                final int ffail = fail;
                final boolean fstop = stopped;
                if (cb != null) {
                    com.tyxy.kuai.core.Task.ui(new Runnable() {
                        @Override
                        public void run() {
                            cb.done(fok, ffail, 0, fstop);
                        }
                    });
                }
            }
        });
    }

    public static void run(final List<Source.Entry> list, final Cb cb) {
        final List<Source.Entry> todo = pending(list);
        final int total = todo.size();
        if (total == 0) {
            if (cb != null) {
                cb.done(0, 0, 0, false);
            }
            return;
        }
        stop = false;
        lastReport = "";
        com.tyxy.kuai.core.Task.io(new Runnable() {
            @Override
            public void run() {
                int ok = 0;
                int fail = 0;
                int idx = 0;
                boolean stopped = false;
                for (Source.Entry e : todo) {
                    if (stop) {
                        stopped = true;
                        break;
                    }
                    idx++;
                    String msg = "";
                    boolean good = false;
                    try {
                        File f = Source.download(e);
                        KqApp.app.installer.install(f, true);
                        good = true;
                    } catch (Throwable t) {
                        msg = t.getMessage() == null ? "安装失败" : t.getMessage();
                    }
                    if (good) {
                        ok++;
                    } else {
                        fail++;
                        if (msg.length() == 0) {
                            msg = "来源没有可用地址";
                        }
                        lastReport = lastReport + e.name + "：" + msg + "\n";
                    }
                    final boolean fg = good;
                    final String fm = msg;
                    final int fi = idx;
                    final String fn = e.name;
                    if (cb != null) {
                        com.tyxy.kuai.core.Task.ui(new Runnable() {
                            @Override
                            public void run() {
                                cb.at(fi, total, fn, fg, fm);
                            }
                        });
                    }
                }
                final int fok = ok;
                final int ffail = fail;
                final boolean fstop = stopped;
                if (cb != null) {
                    com.tyxy.kuai.core.Task.ui(new Runnable() {
                        @Override
                        public void run() {
                            cb.done(fok, ffail, 0, fstop);
                        }
                    });
                }
            }
        });
    }
}
