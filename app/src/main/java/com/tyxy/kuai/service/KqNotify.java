package com.tyxy.kuai.service;

import android.app.RemoteInput;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;

import com.tyxy.kuai.KqApp;
import com.tyxy.kuai.data.Logs;
import com.tyxy.kuai.data.Reg;
import com.tyxy.kuai.data.Spec;
import com.tyxy.kuai.runtime.ProgramService;

import org.json.JSONObject;

public class KqNotify extends BroadcastReceiver {

    public static final String ACT = "com.tyxy.kuai.NOTIFY_ACTION";

    @Override
    public void onReceive(Context c, Intent i) {
        try {
            if (i == null || !ACT.equals(i.getAction())) {
                return;
            }
            String pkg = i.getStringExtra("pkg");
            String aid = i.getStringExtra("aid");
            String key = i.getStringExtra("key");
            String text = "";
            if (key == null || key.length() == 0) {
                text = i.getStringExtra("value") == null ? "" : i.getStringExtra("value");
            }
            if (key != null && key.length() > 0) {
                Bundle r = RemoteInput.getResultsFromIntent(i);
                if (r != null && r.getCharSequence(key) != null) {
                    text = r.getCharSequence(key).toString();
                }
            }
            JSONObject ev = new JSONObject();
            ev.put("pkg", pkg == null ? "" : pkg);
            ev.put("action", aid == null ? "" : aid);
            ev.put("text", text);
            ev.put("at", System.currentTimeMillis());
            boolean ok = ProgramService.deliver(pkg, ev);
            if (!ok) {
                Reg.put("notify:pending:" + pkg, ev.toString());
                wake(pkg);
            }
            Logs.write(Logs.INFO, Logs.S_SYS, pkg == null ? "" : pkg, "通知回应：" + (aid == null ? "" : aid) + (text.length() > 0 ? " · " + text : ""));
        } catch (Throwable t) {
            Logs.write(Logs.ERROR, Logs.S_SYS, "", "通知回应失败：" + t.getMessage());
        }
    }

    private void wake(String pkg) {
        try {
            if (pkg == null || pkg.length() == 0) {
                return;
            }
            Spec s = KqApp.app.db.get(pkg);
            if (s == null) {
                return;
            }
            ProgramService.start(KqApp.app, s, "通知回应");
        } catch (Throwable t) {
            Logs.write(Logs.DEBUG, Logs.S_SYS, pkg, "通知回应拉起程序未成功：" + t.getMessage());
        }
    }
}
