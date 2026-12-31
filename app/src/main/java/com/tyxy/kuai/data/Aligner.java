package com.tyxy.kuai.data;

import com.tyxy.kuai.KqApp;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public final class Aligner {

    public static final long GAP = 6L * 3600 * 1000;

    private static volatile boolean busy;

    private Aligner() {
    }

    public static long at() {
        try {
            return Reg.num("align:at");
        } catch (Throwable t) {
            return 0;
        }
    }

    public static int last() {
        try {
            return (int) Reg.num("align:n");
        } catch (Throwable t) {
            return 0;
        }
    }

    public static boolean due() {
        return System.currentTimeMillis() - at() >= GAP;
    }

    public static void auto() {
        if (busy || !due()) {
            return;
        }
        busy = true;
        com.tyxy.kuai.core.Task.io(new Runnable() {
            @Override
            public void run() {
                try {
                    sweep();
                } catch (Throwable ignored) {
                } finally {
                    busy = false;
                }
            }
        });
    }

    private static void sweep() {
        Source.State st = Source.cached(KqApp.app);
        List<Source.Entry> only = new ArrayList<>();
        for (Source.Entry e : st.items) {
            if (e != null && e.builtin) {
                only.add(e);
            }
        }
        List<Source.Entry> todo = Updater.pending(only);
        int ok = 0;
        for (Source.Entry e : todo) {
            boolean good = false;
            for (String u : e.urls()) {
                try {
                    KqApp.app.installer.installUrl(u);
                    good = true;
                    break;
                } catch (Throwable t) {
                }
            }
            if (good) {
                ok++;
                try {
                    Logs.fromAudit(e.pkg, "", "align", "内置官方源对齐到 " + e.version);
                } catch (Throwable ignored) {
                }
            }
        }
        Reg.put("align:at", String.valueOf(System.currentTimeMillis()));
        Reg.put("align:n", String.valueOf(ok));
    }

    public static List<Source.Entry> sorted(List<Source.Entry> items) {
        List<Source.Entry> out = new ArrayList<>(items);
        Collections.sort(out, new Comparator<Source.Entry>() {
            @Override
            public int compare(Source.Entry a, Source.Entry b) {
                int x = rank(a == null ? null : a.category);
                int y = rank(b == null ? null : b.category);
                if (x != y) {
                    return x < y ? -1 : 1;
                }
                String p = a == null ? "" : a.category;
                String q = b == null ? "" : b.category;
                int r = p.compareTo(q);
                if (r != 0) {
                    return r;
                }
                return (a == null ? "" : a.name).compareTo(b == null ? "" : b.name);
            }
        });
        return out;
    }

    private static int rank(String c) {
        if (c == null) {
            return 90;
        }
        String[] order = {"工具", "效率", "生活", "健康", "教育", "开发", "设计", "系统", "安全"};
        for (int i = 0; i < order.length; i++) {
            if (order[i].equals(c)) {
                return i;
            }
        }
        return 50;
    }
}
