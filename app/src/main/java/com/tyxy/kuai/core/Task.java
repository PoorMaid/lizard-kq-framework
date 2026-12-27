package com.tyxy.kuai.core;

import android.os.Handler;
import android.os.Looper;

import com.tyxy.kuai.KqApp;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;

public class Task {

    private static final Handler UI = new Handler(Looper.getMainLooper());
    private static final ExecutorService IO = Executors.newFixedThreadPool(2, new ThreadFactory() {
        private int n;

        @Override
        public Thread newThread(Runnable r) {
            Thread t = new Thread(r, "kq-io-" + (++n));
            t.setDaemon(true);
            t.setPriority(Thread.NORM_PRIORITY - 1);
            return t;
        }
    });

    public static void io(Runnable r) {
        if (r == null) {
            return;
        }
        try {
            IO.execute(guard(r, "io"));
        } catch (Throwable t) {
            KqApp.crash(t, "线程池已满");
        }
    }

    public static void ui(Runnable r) {
        if (r == null) {
            return;
        }
        if (Looper.myLooper() == Looper.getMainLooper()) {
            guard(r, "ui").run();
            return;
        }
        UI.post(guard(r, "ui"));
    }

    public static void ui(Runnable r, long delayMs) {
        if (r == null) {
            return;
        }
        UI.postDelayed(guard(r, "ui"), Math.max(0, delayMs));
    }

    public static boolean main() {
        return Looper.myLooper() == Looper.getMainLooper();
    }

    private static Runnable guard(final Runnable r, final String where) {
        return new Runnable() {
            @Override
            public void run() {
                try {
                    r.run();
                } catch (Throwable t) {
                    KqApp.crash(t, "任务 " + where);
                }
            }
        };
    }
}
