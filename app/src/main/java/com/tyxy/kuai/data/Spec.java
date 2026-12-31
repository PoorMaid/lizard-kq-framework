package com.tyxy.kuai.data;

import java.util.ArrayList;
import java.util.List;

public class Spec {
    public String spec = "kqp/1";
    public String id;
    public String name;
    public String version = "1.0.0";
    public int vcode = 1;
    public String author = "";
    public String desc = "";
    public String icon = "";
    public String type = "web";
    public String entry = "";
    public String url = "";
    public String inject = "";
    public boolean ui = true;
    public String orientation = "portrait";
    public String theme = "dark";
    public boolean immersive = true;
    public List<String> perms = new ArrayList<>();
    public List<String> suggest = new ArrayList<>();
    public int minHost = 1;
    public String homepage = "";
    public String category = "";
    public String raw = "";
    public long size;
    public String sha = "";
    public long installed;
    public boolean enabled = true;
    public long lastRun;
    public String dir = "";
    public int sigVer;
    public String sigKey = "";
    public String sigHash = "";

    public boolean external() {
        if (url != null && (url.startsWith("http://") || url.startsWith("https://"))) {
            return true;
        }
        return entry != null && (entry.startsWith("http://") || entry.startsWith("https://"));
    }

    public String target() {
        if (url != null && url.length() > 0) {
            return url;
        }
        return entry;
    }

    public boolean signed() {
        return sigHash != null && sigHash.length() > 0;
    }

    public String iconPath() {
        if (icon == null || icon.length() == 0) {
            return "";
        }
        return dir + "/" + icon;
    }
}
