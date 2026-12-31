package com.tyxy.kuai.data;

import android.app.ActivityManager;
import android.content.Context;
import com.tyxy.kuai.KqApp;

import java.io.File;

public class Mem {

    public static class Info {
        public long totalMb;
        public long availMb;
        public long usedMb;
        public long javaMb;
        public long nativeMb;
        public boolean lowRam;

        public int usedPct() {
            return totalMb <= 0 ? 0 : (int) Math.round(usedMb * 100.0 / totalMb);
        }
    }

    public static class Result {
        public int killed;
        public long cacheFreed;
        public long beforeMb;
        public long afterMb;

        public String text() {
            StringBuilder b = new StringBuilder();
            b.append("清理完成：回收缓存 ").append(size(cacheFreed));
            if (killed > 0) {
                b.append("，结束后台程序 ").append(killed).append(" 个");
            }
            b.append("。\n可用内存 ").append(beforeMb).append(" MB → ").append(afterMb).append(" MB");
            return b.toString();
        }
    }

    public static Info info(Context c) {
        Info i = new Info();
        try {
            ActivityManager am = (ActivityManager) c.getSystemService(Context.ACTIVITY_SERVICE);
            if (am != null) {
                ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
                am.getMemoryInfo(mi);
                i.totalMb = mi.totalMem / 1048576;
                i.availMb = mi.availMem / 1048576;
                i.usedMb = Math.max(0, i.totalMb - i.availMb);
                i.lowRam = am.isLowRamDevice();
            }
            Runtime r = Runtime.getRuntime();
            i.javaMb = (r.totalMemory() - r.freeMemory()) / 1048576;
            i.nativeMb = android.os.Debug.getNativeHeapAllocatedSize() / 1048576;
        } catch (Throwable ignored) {
        }
        return i;
    }

    public static long[] disk(Context c) {
        long[] r = new long[]{0, 0, 0};
        try {
            r[0] = Installer.size(c.getCacheDir());
            r[1] = Installer.size(new File(c.getFilesDir(), "data"));
        } catch (Throwable ignored) {
        }
        for (Spec s : KqApp.app.installer.list()) {
            r[2] += KqApp.app.installer.cacheSize(s.id);
        }
        return r;
    }

    public static long cacheOfPrograms(Context c) {
        long sum = 0;
        for (Spec s : KqApp.app.installer.list()) {
            sum += KqApp.app.installer.cacheSize(s.id);
        }
        return sum;
    }

    public static Result clean(Context c, boolean killBackground) {
        Result r = new Result();
        r.beforeMb = info(c).availMb;
        try {
            long before = cacheOfPrograms(c) + Installer.size(c.getCacheDir());
            Installer.rm(c.getCacheDir());
            for (File f : safe(c.getExternalCacheDir())) {
                Installer.rm(f);
            }
            for (Spec s : KqApp.app.installer.list()) {
                if (Reg.bg(s.id) == Reg.BG_ALLOW) {
                    continue;
                }
                Installer.rm(Paths.cachePath(c, s.id));
            }
            long after = cacheOfPrograms(c) + Installer.size(c.getCacheDir());
            r.cacheFreed = Math.max(0, before - after);
        } catch (Throwable ignored) {
        }
        if (killBackground) {
            try {
                for (Spec s : KqApp.app.installer.list()) {
                    if (!s.enabled || Reg.hidden(s.id)) {
                        com.tyxy.kuai.runtime.ProgramService.stop(c, s.id);
                        r.killed++;
                    }
                }
            } catch (Throwable ignored) {
            }
        }
        try {
            System.gc();
        } catch (Throwable ignored) {
        }
        r.afterMb = info(c).availMb;
        return r;
    }

    private static File[] safe(File dir) {
        if (dir == null || !dir.exists()) {
            return new File[0];
        }
        File[] cs = dir.listFiles();
        return cs == null ? new File[0] : cs;
    }

    public static String size(long n) {
        if (n < 1024) {
            return n + " B";
        }
        if (n < 1048576) {
            return String.format(java.util.Locale.CHINA, "%.1f KB", n / 1024f);
        }
        if (n < 1073741824L) {
            return String.format(java.util.Locale.CHINA, "%.1f MB", n / 1048576f);
        }
        return String.format(java.util.Locale.CHINA, "%.2f GB", n / 1073741824f);
    }
}
