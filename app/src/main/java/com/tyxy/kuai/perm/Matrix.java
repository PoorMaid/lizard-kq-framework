package com.tyxy.kuai.perm;

import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class Matrix {

    public static String mechanism(PermDef d) {
        if (d == null) {
            return "未知";
        }
        if (d.android != null && d.android.length > 0) {
            return "系统权限";
        }
        if (d.special != null && d.special.length() > 0) {
            return "系统设置页";
        }
        if (d.priv != null && d.priv.length() > 0) {
            return "特权通道";
        }
        return "框架能力";
    }

    public static Set<String> declared(Context c) {
        Set<String> out = new HashSet<>();
        try {
            PackageInfo pi = c.getPackageManager().getPackageInfo(c.getPackageName(), PackageManager.GET_PERMISSIONS);
            if (pi.requestedPermissions != null) {
                for (String s : pi.requestedPermissions) {
                    out.add(s);
                }
            }
        } catch (Throwable ignored) {
        }
        return out;
    }

    public static List<String> audit(Context c) {
        List<String> out = new ArrayList<>();
        Set<String> decl = declared(c);
        int ok = 0;
        for (PermDef d : Catalog.all()) {
            String m = mechanism(d);
            boolean good = true;
            String why = "";
            if ("系统权限".equals(m)) {
                for (String a : d.android) {
                    if (!decl.contains(a)) {
                        good = false;
                        why = "清单未声明 " + a;
                        break;
                    }
                }
            } else if ("系统设置页".equals(m)) {
                if (!HostPerms.special(c, d.special)) {
                    good = true;
                }
            }
            if (good) {
                ok++;
            } else {
                out.add(d.key + "  " + d.name + " · " + why);
            }
        }
        List<String> lines = new ArrayList<>();
        lines.add("权限矩阵：共 " + Catalog.all().size() + " 项，可用 " + ok + " 项，问题 " + out.size() + " 项");
        if (out.isEmpty()) {
            lines.add("全部权限都有可用机制（系统权限、系统设置页、特权通道或框架能力）");
        } else {
            lines.addAll(out);
        }
        return lines;
    }
}
