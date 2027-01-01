package com.tyxy.kuai.service;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import com.tyxy.kuai.KqApp;
import com.tyxy.kuai.data.Logs;
import com.tyxy.kuai.data.Reg;
import com.tyxy.kuai.data.Spec;
import com.tyxy.kuai.runtime.ProgramService;

import java.util.List;

public class KqBeat extends BroadcastReceiver {

    public static final String ACT = "com.tyxy.kuai.BEAT";
    private static final long GAP = 15 * 60 * 1000L;

    @Override
    public void onReceive(Context c, Intent i) {
        try {
            revive();
        } catch (Throwable t) {
            Logs.write(Logs.ERROR, Logs.S_SYS, "", "后台巡检失败：" + t.getMessage());
        }
    }

    public static void schedule(Context c) {
        try {
            AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
            if (am == null) {
                return;
            }
            Intent i = new Intent(c, KqBeat.class);
            i.setAction(ACT);
            int flag = PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0);
            PendingIntent pi = PendingIntent.getBroadcast(c, 8801, i, flag);
            if (Build.VERSION.SDK_INT >= 23) {
                am.setInexactRepeating(AlarmManager.RTC_WAKEUP, System.currentTimeMillis() + GAP, GAP, pi);
            } else {
                am.setRepeating(AlarmManager.RTC_WAKEUP, System.currentTimeMillis() + GAP, GAP, pi);
            }
        } catch (Throwable ignored) {
        }
    }

    public static int revive() {
        int n = 0;
        List<Spec> all = KqApp.app.db.apps();
        for (Spec s : all) {
            if (s == null || s.id == null) {
                continue;
            }
            if (Reg.bg(s.id) != Reg.BG_ALLOW || !Reg.autostart(s.id)) {
                continue;
            }
            if (ProgramService.alive(s.id)) {
                continue;
            }
            ProgramService.start(KqApp.app, s, "巡检恢复");
            n++;
        }
        if (n > 0) {
            Logs.write(Logs.INFO, Logs.S_SYS, "", "巡检恢复了 " + n + " 个常驻程序");
        }
        return n;
    }
}
