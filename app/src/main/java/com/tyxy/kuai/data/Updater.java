package com.tyxy.kuai.data;

import com.tyxy.kuai.KqApp;

import java.util.ArrayList;
import java.util.List;

public final class Updater {

    public interface Cb {
        void at(int index, int total, String name, boolean ok, String msg);

        void done(int ok, int fail, int skipped, boolean stopped);
    }

    private static volatile boolean stop;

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
            Spec s = KqApp.app.db.get(e.pkg);
            if (s != null && e.vcode > s.vcode) {
                out.add(e);
            }
        }
        return out;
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
                    List<String> urls = e.urls();
                    for (String u : urls) {
                        try {
                            KqApp.app.installer.installUrl(u);
                            good = true;
                            msg = "";
                            break;
                        } catch (Throwable t) {
                            msg = t.getMessage() == null ? "安装失败" : t.getMessage();
                        }
                    }
                    if (good) {
                        ok++;
                    } else {
                        fail++;
                        if (msg.length() == 0) {
                            msg = "来源没有可用地址";
                        }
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
