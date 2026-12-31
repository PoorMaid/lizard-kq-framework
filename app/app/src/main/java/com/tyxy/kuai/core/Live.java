package com.tyxy.kuai.core;

import com.tyxy.kuai.KqApp;

import java.util.ArrayList;
import java.util.List;

public abstract class Live<T> {

    public interface Watch {
        void on();
    }

    private final List<Watch> watch = new ArrayList<Watch>();
    private volatile T value;
    private volatile int done;
    private volatile int total;
    private volatile boolean busy;
    private volatile long at;
    protected volatile long maxAge = 20000L;

    public T value() {
        return value;
    }

    public boolean ready() {
        return value != null;
    }

    public long at() {
        return at;
    }

    public int done() {
        return done;
    }

    public int total() {
        return total;
    }

    public boolean busy() {
        return busy;
    }

    public String progress() {
        if (total <= 0) {
            return busy ? "正在检测" : "尚未检测";
        }
        return done + "/" + total;
    }

    public void watch(Watch w) {
        if (w == null) {
            return;
        }
        synchronized (watch) {
            if (!watch.contains(w)) {
                watch.add(w);
            }
        }
    }

    public void unwatch(Watch w) {
        if (w == null) {
            return;
        }
        synchronized (watch) {
            watch.remove(w);
        }
    }

    public void invalidate() {
        value = null;
        at = 0;
        done = 0;
        total = 0;
    }

    protected abstract T load() throws Throwable;

    protected final void publish(final T partial, final int d, final int t) {
        done = d;
        total = t;
        if (partial != null) {
            value = partial;
        }
        Task.ui(new Runnable() {
            @Override
            public void run() {
                fire();
            }
        });
    }

    public void refresh() {
        refresh(false);
    }

    public final void refresh(boolean force) {
        if (busy) {
            return;
        }
        if (!force && value != null && System.currentTimeMillis() - at < maxAge) {
            return;
        }
        busy = true;
        if (value == null) {
            done = 0;
            total = 0;
        }
        Task.serial(new Runnable() {
            @Override
            public void run() {
                T v = null;
                try {
                    v = load();
                } catch (Throwable t) {
                    KqApp.crash(t, "状态加载");
                }
                final T fv = v;
                final long now = System.currentTimeMillis();
                Task.ui(new Runnable() {
                    @Override
                    public void run() {
                        busy = false;
                        if (fv != null) {
                            value = fv;
                            at = now;
                        }
                        fire();
                    }
                });
            }
        });
    }

    private void fire() {
        List<Watch> copy;
        synchronized (watch) {
            copy = new ArrayList<Watch>(watch);
        }
        for (Watch w : copy) {
            try {
                w.on();
            } catch (Throwable t) {
                KqApp.crash(t, "状态回调");
            }
        }
    }
}
