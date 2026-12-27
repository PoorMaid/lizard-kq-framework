package com.tyxy.kuai.perm;

import java.util.ArrayList;
import java.util.List;

public class PermDef {
    public String key;
    public String name;
    public String group;
    public int level;
    public String[] android;
    public String special;
    public String desc;
    public String priv;
    public List<String> deps = new ArrayList<>();

    public PermDef(String key, String name, String group, int level, String desc) {
        this.key = key;
        this.name = name;
        this.group = group;
        this.level = level;
        this.desc = desc;
    }

    public PermDef and(String... p) {
        android = p;
        return this;
    }

    public PermDef sp(String s) {
        special = s;
        return this;
    }

    public PermDef pv(String p) {
        priv = p;
        return this;
    }

    public String levelName() {
        if (level >= 3) {
            return "特权";
        }
        if (level == 2) {
            return "高危";
        }
        if (level == 1) {
            return "敏感";
        }
        return "普通";
    }
}
