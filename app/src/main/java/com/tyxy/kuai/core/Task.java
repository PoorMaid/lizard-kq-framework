package com.tyxy.kuai.core;

import android.os.Handler;
import android.os.Looper;

import com.tyxy.kuai.KqApp;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

public class Task {

    private static final Handler UI = new Handler(Looper.getMainLooper());
    private static final ExecutorService IO = pool(4, 192, "kq-io");
    private static final ExecutorService EXEC = pool(2, 48, "kq-exec");
    private static final ExecutorService SERIAL = pool(1, 256, "kq-ser");

    private static ExecutorService pool(final int threads, int queue, final String tag) {
        ThreadPoolExecutor p = new ThreadPoolExecutor(threads, threads, 30L, TimeUnit.SECONDS,
                new LinkedBlockingQueue<Runnable>(queue), new ThreadFactory() {
            private int n;

            @Override
            public Thread newThread(Runnable r) {
                Thread t = new Thread(r, tag + "-" + (++n));
                t.setDaemon(true);
                t.setPriority(Thread.NORM_PRIORITY - 1);
                return t;
            }
        }, new java.util.concurrent.RejectedExecutionHandler() {
            @Override
            public void rejectedExecution(Runnable r, ThreadPoolExecutor p) {
                try {
                    Thread t = new Thread(r, tag + "-over");
                    t.setDaemon(true);
                    t.setPriority(Thread.NORM_PRIORITY - 1);
                    t.start();
                } catch (Throwable ignored) {
                }
            }
        });
        p.allowCoreThreadTimeOut(true);
        return p;
    }

    public static void io(Runnable r) {
        submit(IO, r, "io");
    }

    public static void exec(Runnable r) {
        submit(EXEC, r, "exec");
    }

    public static void serial(Runnable r) {
        submit(SERIAL, r, "serial");
    }

    private static void submit(ExecutorService e, Runnable r, String where) {
        if (r == null) {
            return;
        }
        try {
            if (e.isShutdown()) {
                return;
            }
            e.execute(guard(r, where));
        } catch (Throwable t) {
            KqApp.crash(t, "任务池 " + where);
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

    public static Thread daemon(String name, Runnable r) {
        Thread t = new Thread(guard(r, "thread " + name), name);
        t.setDaemon(true);
        t.setPriority(Thread.NORM_PRIORITY - 1);
        try {
            t.start();
        } catch (Throwable x) {
            KqApp.crash(x, "线程 " + name);
        }
        return t;
    }

    public static boolean main() {
        return Looper.myLooper() == Looper.getMainLooper();
    }

    public static int queued() {
        try {
            return ((ThreadPoolExecutor) IO).getQueue().size()
                    + ((ThreadPoolExecutor) EXEC).getQueue().size()
                    + ((ThreadPoolExecutor) SERIAL).getQueue().size();
        } catch (Throwable t) {
            return -1;
        }
    }

    public static String stats() {
        try {
            ThreadPoolExecutor a = (ThreadPoolExecutor) IO;
            ThreadPoolExecutor b = (ThreadPoolExecutor) EXEC;
            ThreadPoolExecutor c = (ThreadPoolExecutor) SERIAL;
            return "io " + a.getActiveCount() + "/" + a.getPoolSize() + " 排队 " + a.getQueue().size()
                    + " · exec " + b.getActiveCount() + "/" + b.getPoolSize() + " 排队 " + b.getQueue().size()
                    + " · ser 排队 " + c.getQueue().size();
        } catch (Throwable t) {
            return "线程池不可用";
        }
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
