package com.tyxy.kuai.runtime;

import android.content.Context;

import com.tyxy.kuai.KqApp;
import com.tyxy.kuai.data.Logs;
import com.tyxy.kuai.data.Reg;
import com.tyxy.kuai.data.Spec;

import java.util.List;

public class AutoStart {

    public static int sweep(Context c, String why) {
        if (c == null) {
            return 0;
        }
        int n = 0;
        try {
            if (KqApp.app == null) {
                return 0;
            }
            List<Spec> list = KqApp.app.installer.list();
            for (int i = 0; i < list.size(); i++) {
                Spec s = list.get(i);
                if (!eligible(s)) {
                    continue;
                }
                if (ProgramService.running(s.id)) {
                    continue;
                }
                ProgramService.start(c, s, why);
                n++;
            }
        } catch (Throwable t) {
            Logs.write(Logs.ERROR, Logs.S_SYS, "", "自启失败：" + t.getMessage());
        }
        return n;
    }

    public static boolean eligible(Spec s) {
        if (s == null || !s.enabled || s.ui) {
            return false;
        }
        if (!Reg.autostart(s.id) || Reg.hidden(s.id)) {
            return false;
        }
        try {
            return KqApp.app == null || KqApp.app.gate.granted(s.id, "cap.boot");
        } catch (Throwable t) {
            return false;
        }
    }

    public static List<Spec> list() {
        List<Spec> out = new java.util.ArrayList<>();
        try {
            for (Spec s : KqApp.app.installer.list()) {
                if (eligible(s)) {
                    out.add(s);
                }
            }
        } catch (Throwable ignored) {
        }
        return out;
    }
}
