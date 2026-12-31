package com.tyxy.kuai.core;

import android.widget.Toast;

import com.tyxy.kuai.KqApp;

import java.util.HashMap;
import java.util.Map;

public class Notice {

    private static final Map<String, Long> LAST = new HashMap<String, Long>();

    public static void miss(final String pkg, final String key, final String msg) {
        if (pkg == null || key == null || msg == null) {
            return;
        }
        long now = System.currentTimeMillis();
        String id = pkg + "|" + key;
        synchronized (LAST) {
            Long at = LAST.get(id);
            if (at != null && now - at < 60000L) {
                return;
            }
            LAST.put(id, now);
            if (LAST.size() > 200) {
                java.util.Iterator<java.util.Map.Entry<String, Long>> it = LAST.entrySet().iterator();
                while (it.hasNext()) {
                    if (now - it.next().getValue() >= 60000L) {
                        it.remove();
                    }
                }
                if (LAST.size() > 200) {
                    LAST.clear();
                }
            }
        }
        Task.ui(new Runnable() {
            @Override
            public void run() {
                try {
                    Toast.makeText(KqApp.app, msg, Toast.LENGTH_LONG).show();
                } catch (Throwable ignored) {
                }
            }
        });
    }
}
