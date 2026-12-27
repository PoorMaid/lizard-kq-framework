package com.tyxy.kuai.runtime;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.drawable.Icon;
import android.net.Uri;
import android.os.Build;

import com.tyxy.kuai.ProgramRouterActivity;

import java.io.File;

public class Shortcuts {

    public static String pin(Activity a, String pkg, String name, String iconPath) {
        try {
            Intent target = new Intent(Intent.ACTION_VIEW);
            target.setClass(a, ProgramRouterActivity.class);
            target.putExtra("pkg", pkg);
            target.setData(Uri.parse("kqp://" + pkg));
            if (Build.VERSION.SDK_INT >= 26) {
                android.content.pm.ShortcutManager sm = (android.content.pm.ShortcutManager) a.getSystemService(Activity.SHORTCUT_SERVICE);
                if (sm == null) {
                    return "系统不支持快捷方式";
                }
                if (!sm.isRequestPinShortcutSupported()) {
                    return "当前桌面不支持自动添加，请手动长按图标";
                }
                android.content.pm.ShortcutInfo.Builder b = new android.content.pm.ShortcutInfo.Builder(a, "kq_" + pkg)
                        .setShortLabel(name == null || name.length() == 0 ? "快程序" : name)
                        .setLongLabel(name == null ? "" : name)
                        .setIntent(target);
                Icon icon = iconOf(a, iconPath);
                if (icon != null) {
                    b.setIcon(icon);
                }
                sm.requestPinShortcut(b.build(), null);
                return "已请求添加到桌面";
            }
            Intent add = new Intent("com.android.launcher.action.INSTALL_SHORTCUT");
            add.putExtra(Intent.EXTRA_SHORTCUT_INTENT, target);
            add.putExtra(Intent.EXTRA_SHORTCUT_NAME, name);
            add.putExtra("duplicate", false);
            Bitmap bm = load(iconPath);
            if (bm != null) {
                add.putExtra(Intent.EXTRA_SHORTCUT_ICON, bm);
            }
            a.sendBroadcast(add);
            return "已发送创建快捷方式请求";
        } catch (Throwable t) {
            return "创建失败：" + t.getClass().getSimpleName() + " " + t.getMessage();
        }
    }

    private static Icon iconOf(Activity a, String path) {
        Bitmap bm = load(path);
        if (bm != null) {
            return Icon.createWithBitmap(bm);
        }
        try {
            return Icon.createWithResource(a, a.getApplicationInfo().icon);
        } catch (Throwable t) {
            return null;
        }
    }

    private static Bitmap load(String path) {
        try {
            if (path != null && path.length() > 0) {
                File f = new File(path);
                if (f.exists()) {
                    BitmapFactory.Options o = new BitmapFactory.Options();
                    o.inSampleSize = 2;
                    return BitmapFactory.decodeFile(f.getAbsolutePath(), o);
                }
            }
        } catch (Throwable ignored) {
        }
        return null;
    }
}
