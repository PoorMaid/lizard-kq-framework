package com.tyxy.kuai.runtime;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import com.tyxy.kuai.core.Task;
import com.tyxy.kuai.data.Logs;

public class BootReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(final Context c, Intent it) {
        String action = it == null ? "" : it.getAction();
        if (!Intent.ACTION_BOOT_COMPLETED.equals(action)
                && !"android.intent.action.QUICKBOOT_POWERON".equals(action)
                && !"com.htc.intent.action.QUICKBOOT_POWERON".equals(action)) {
            return;
        }
        final PendingResult pr = goAsync();
        Task.io(new Runnable() {
            @Override
            public void run() {
                try {
                    int n = AutoStart.sweep(c, "开机自启");
                    if (n > 0) {
                        Logs.write(Logs.INFO, Logs.S_SYS, "", "开机自启已拉起 " + n + " 个无界面程序");
                    }
                } catch (Throwable t) {
                    Logs.write(Logs.ERROR, Logs.S_SYS, "", "开机自启失败：" + t.getMessage());
                } finally {
                    try {
                        pr.finish();
                    } catch (Throwable ignored) {
                    }
                }
            }
        });
    }
}
