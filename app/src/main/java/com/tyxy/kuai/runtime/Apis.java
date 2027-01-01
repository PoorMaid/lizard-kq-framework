package com.tyxy.kuai.runtime;

public final class Apis {

    private Apis() {
    }

    public static final String[] ALL = new String[]{
        "a11y.action",
        "a11y.click",
        "a11y.dump",
        "a11y.input",
        "a11y.open",
        "a11y.status",
        "app.appop",
        "app.appops",
        "app.clear",
        "app.components",
        "app.export",
        "app.freeze",
        "app.has",
        "app.info",
        "app.install",
        "app.installed",
        "app.list",
        "app.stop",
        "app.uninstall",
        "camera.capture",
        "dev.accounts",
        "dev.alarm",
        "dev.awake",
        "dev.boot",
        "dev.bt",
        "dev.calendar",
        "dev.call",
        "dev.calllog",
        "dev.contacts",
        "dev.loc",
        "dev.lock",
        "dev.logcat",
        "dev.net_state",
        "dev.nfc",
        "dev.overlay",
        "dev.screen",
        "dev.sensor",
        "dev.settings",
        "dev.settings_get",
        "dev.sms",
        "dev.usage",
        "dev.wallpaper",
        "dev.wifi",
        "file.delete",
        "file.exists",
        "file.list",
        "file.mkdir",
        "file.read",
        "file.size",
        "file.write",
        "hash.sha256",
        "kv.all",
        "kv.clear",
        "kv.del",
        "kv.get",
        "kv.keys",
        "kv.set",
        "kv.size",
        "log.clear",
        "log.tail",
        "log.write",
        "net.http",
        "net.socket",
        "perm.levels",
        "perm.state",
        "program.args",
        "program.bg",
        "program.info",
        "program.link",
        "program.linkable",
        "program.list",
        "program.open",
        "runtime.state",
        "screen.capture",
        "shell.exec",
        "shortcut.add",
        "store.usage",
        "sync.state",
        "sys.apis",
        "sys.env",
        "sys.erreport",
        "sys.info",
        "sys.mode",
        "sys.open",
        "ui.clip.get",
        "ui.clip.set",
        "ui.notify",
        "ui.notify.cancel",
        "ui.notify.pending",
        "ui.statusbar",
        "ui.toast",
        "ui.vibrate",
        "vpn.close",
        "vpn.open",
        "vpn.status",
    };

    public static String suggest(String bad) {
        if (bad == null || bad.length() == 0) {
            return "";
        }
        String best = "";
        int bd = 99;
        for (String n : ALL) {
            int d = dist(bad, n);
            if (d < bd) {
                bd = d;
                best = n;
            }
        }
        return bd <= 3 ? best : "";
    }

    private static int dist(String a, String b) {
        int[] p = new int[b.length() + 1];
        int[] c = new int[b.length() + 1];
        for (int j = 0; j <= b.length(); j++) {
            p[j] = j;
        }
        for (int i = 1; i <= a.length(); i++) {
            c[0] = i;
            for (int j = 1; j <= b.length(); j++) {
                int cost = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                int m = p[j] + 1;
                if (c[j - 1] + 1 < m) {
                    m = c[j - 1] + 1;
                }
                if (p[j - 1] + cost < m) {
                    m = p[j - 1] + cost;
                }
                c[j] = m;
            }
            int[] t = p;
            p = c;
            c = t;
        }
        return p[b.length()];
    }
}
