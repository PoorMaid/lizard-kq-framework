package com.tyxy.kuai.data;

import com.tyxy.kuai.KqApp;

import java.security.MessageDigest;
import java.security.SecureRandom;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class Reg {

    public static final int BG_SMART = 0;
    public static final int BG_ALLOW = 1;
    public static final int BG_DENY = 2;

    public static class Row {
        public String id;
        public String name;
        public long ms;
        public int pct;
    }

    private static Db db() {
        return KqApp.app.db;
    }

    public static String get(String k, String def) {
        try {
            String v = db().kv(k, def);
            return v == null ? def : v;
        } catch (Throwable t) {
            return def;
        }
    }

    public static void put(String k, String v) {
        set(k, v);
    }

    private static void set(String k, String v) {
        try {
            db().put(k, v == null ? "" : v);
        } catch (Throwable ignored) {
        }
    }

    public static long num(String k) {
        try {
            return Long.parseLong(get(k, "0").trim());
        } catch (Throwable t) {
            return 0;
        }
    }

    public static int bg(String id) {
        return (int) Math.max(0, Math.min(2, num("bg:" + id)));
    }

    public static void setBg(String id, int mode) {
        set("bg:" + id, String.valueOf(Math.max(0, Math.min(2, mode))));
    }

    public static String bgName(int mode) {
        if (mode == BG_ALLOW) {
            return "始终允许";
        }
        if (mode == BG_DENY) {
            return "禁止后台";
        }
        return "智能";
    }

    public static String bgHint(int mode) {
        if (mode == BG_ALLOW) {
            return "切到后台也不结束，适合常驻类程序；耗电会多一些";
        }
        if (mode == BG_DENY) {
            return "离开页面立刻结束，最省电，后台任务会被打断";
        }
        return "切到后台先保活 5 分钟，超时自动结束，兼顾省电与继续跑";
    }

    public static boolean hidden(String id) {
        return "1".equals(get("hide:" + id, ""));
    }

    public static void setHidden(String id, boolean v) {
        set("hide:" + id, v ? "1" : "");
    }

    public static boolean autostart(String id) {
        return "1".equals(get("boot:" + id, ""));
    }

    public static void setAutostart(String id, boolean v) {
        set("boot:" + id, v ? "1" : "");
    }

    public static boolean linkable(String id) {
        return !"0".equals(get("link:" + id, "1"));
    }

    public static void setLinkable(String id, boolean v) {
        set("link:" + id, v ? "1" : "0");
    }

    public static int logLevel(String id) {
        int v = -1;
        try {
            v = Integer.parseInt(get("loglv:" + id, "-1").trim());
        } catch (Throwable t) {
            v = -1;
        }
        return Math.max(-1, Math.min(3, v));
    }

    public static void setLogLevel(String id, int lv) {
        set("loglv:" + id, String.valueOf(Math.max(-1, Math.min(3, lv))));
    }

    public static String startPage(String id) {
        return get("start:" + id, "");
    }

    public static void setStartPage(String id, String page) {
        set("start:" + id, page == null ? "" : page);
    }

    public static boolean hasPw(String id) {
        return get("pw:" + id, "").length() > 0;
    }

    public static void setPw(String id, String plain) {
        if (plain == null || plain.length() == 0) {
            set("pw:" + id, "");
            return;
        }
        String salt = salt();
        set("pw:" + id, salt + "$" + hash(salt, plain));
    }

    public static boolean checkPw(String id, String plain) {
        String stored = get("pw:" + id, "");
        if (stored.length() == 0) {
            return true;
        }
        int i = stored.indexOf('$');
        if (i <= 0) {
            return false;
        }
        return hash(stored.substring(0, i), plain == null ? "" : plain).equals(stored.substring(i + 1));
    }

    public static String acc(String id) {
        return get("acc:" + id, "");
    }

    public static boolean hasAcc(String id) {
        return acc(id).length() > 0;
    }

    public static void setAcc(String id, String user, String plain) {
        if (user == null || user.length() == 0) {
            set("acc:" + id, "");
            set("accp:" + id, "");
            return;
        }
        String salt = salt();
        set("acc:" + id, user);
        set("accp:" + id, salt + "$" + hash(salt, plain == null ? "" : plain));
    }

    public static boolean checkAcc(String id, String user, String plain) {
        if (!acc(id).equals(user == null ? "" : user)) {
            return false;
        }
        String stored = get("accp:" + id, "");
        if (stored.length() == 0) {
            return true;
        }
        int i = stored.indexOf('$');
        if (i <= 0) {
            return false;
        }
        return hash(stored.substring(0, i), plain == null ? "" : plain).equals(stored.substring(i + 1));
    }

    public static void clearAuth(String id) {
        set("pw:" + id, "");
        set("acc:" + id, "");
        set("accp:" + id, "");
    }

    public static String ppw() {
        return get("ppw", "");
    }

    public static boolean hasPpw() {
        return ppw().length() > 0;
    }

    public static void setPpw(String plain) {
        if (plain == null || plain.length() == 0) {
            set("ppw", "");
            return;
        }
        String salt = salt();
        set("ppw", salt + "$" + hash(salt, plain));
    }

    public static boolean checkPpw(String plain) {
        String stored = ppw();
        if (stored.length() == 0) {
            return true;
        }
        int i = stored.indexOf('$');
        if (i <= 0) {
            return false;
        }
        return hash(stored.substring(0, i), plain == null ? "" : plain).equals(stored.substring(i + 1));
    }

    public static boolean unlocked() {
        return System.currentTimeMillis() - unlockedAt < 5 * 60 * 1000L;
    }

    private static long unlockedAt;

    public static void unlock() {
        unlockedAt = System.currentTimeMillis();
    }

    public static void lock() {
        unlockedAt = 0;
    }

    public static void open(String id) {
        if (id == null || id.length() == 0) {
            return;
        }
        if (num("sess:" + id) > 0) {
            return;
        }
        long now = System.currentTimeMillis();
        String d = day(now);
        if (num("f:" + id + ":" + d) <= 0) {
            set("f:" + id + ":" + d, String.valueOf(now));
        }
        set("l:" + id + ":" + d, String.valueOf(now));
        set("sess:" + id, String.valueOf(now));
    }

    public static long close(String id) {
        if (id == null || id.length() == 0) {
            return 0;
        }
        long from = num("sess:" + id);
        if (from <= 0) {
            return 0;
        }
        long now = System.currentTimeMillis();
        set("sess:" + id, "0");
        long d = now - from;
        if (d <= 0 || d > 6 * 60 * 60 * 1000L) {
            return 0;
        }
        add(id, d, now);
        return d;
    }

    private static void add(String id, long ms, long at) {
        String day = day(at);
        String k = "u:" + id + ":" + day;
        set(k, String.valueOf(num(k) + ms));
        set("ut:" + id, String.valueOf(num("ut:" + id) + ms));
        String hk = "h:" + id + ":" + day + ":" + hour(at);
        set(hk, String.valueOf(num(hk) + ms));
    }

    public static String hour(long at) {
        return new SimpleDateFormat("HH", Locale.CHINA).format(new Date(at));
    }

    public static long[] hours(String id, String day) {
        long[] out = new long[24];
        for (int i = 0; i < 24; i++) {
            out[i] = num("h:" + id + ":" + day + ":" + (i < 10 ? "0" + i : String.valueOf(i)));
        }
        return out;
    }

    public static long[] hoursToday() {
        long[] out = new long[24];
        String d = day(System.currentTimeMillis());
        java.util.Map<String, String> all = db().kvPrefix("h:");
        for (java.util.Map.Entry<String, String> e : all.entrySet()) {
            String k = e.getKey();
            String tail = ":" + d + ":";
            int i = k.lastIndexOf(tail);
            if (i <= 0) {
                continue;
            }
            String hs = k.substring(i + tail.length());
            int h = -1;
            try {
                h = Integer.parseInt(hs.trim());
            } catch (Throwable ignored) {
                h = -1;
            }
            if (h < 0 || h > 23) {
                continue;
            }
            try {
                out[h] += Long.parseLong(e.getValue() == null ? "0" : e.getValue().trim());
            } catch (Throwable ignored) {
            }
        }
        return out;
    }

    public static String hourHint(int h) {
        if (h < 6) {
            return "凌晨 " + h + " 点";
        }
        if (h < 12) {
            return "上午 " + h + " 点";
        }
        if (h < 18) {
            return "下午 " + h + " 点";
        }
        return "晚上 " + h + " 点";
    }

    public static long total(String id) {
        return num("ut:" + id);
    }

    public static long firstToday(String id) {
        return num("f:" + id + ":" + day(System.currentTimeMillis()));
    }

    public static long lastToday(String id) {
        return num("l:" + id + ":" + day(System.currentTimeMillis()));
    }

    public static String clock(long at) {
        if (at <= 0) {
            return "";
        }
        return new SimpleDateFormat("HH:mm", Locale.CHINA).format(new Date(at));
    }

    public static long today(String id) {
        return num("u:" + id + ":" + day(System.currentTimeMillis()));
    }

    public static long todayAll() {
        return dayTotal(day(System.currentTimeMillis()));
    }

    public static long dayTotal(String day) {
        long sum = 0;
        for (Spec s : KqApp.app.installer.list()) {
            sum += num("u:" + s.id + ":" + day);
        }
        return sum;
    }

    public static long all() {
        long sum = 0;
        for (Spec s : KqApp.app.installer.list()) {
            sum += total(s.id);
        }
        return sum;
    }

    public static String[] weekLabels() {
        String[] out = new String[7];
        SimpleDateFormat f = new SimpleDateFormat("MM/dd", Locale.CHINA);
        long now = System.currentTimeMillis();
        for (int i = 0; i < 7; i++) {
            out[i] = f.format(new Date(now - (6 - i) * 86400000L));
        }
        return out;
    }

    public static long[] week() {
        long[] out = new long[7];
        long now = System.currentTimeMillis();
        for (int i = 0; i < 7; i++) {
            out[i] = dayTotal(day(now - (6 - i) * 86400000L));
        }
        return out;
    }

    public static List<Row> board() {
        List<Row> rows = new ArrayList<>();
        long all = 0;
        for (Spec s : KqApp.app.installer.list()) {
            Row r = new Row();
            r.id = s.id;
            r.name = s.name == null ? s.id : s.name;
            r.ms = total(s.id);
            all += r.ms;
            rows.add(r);
        }
        Collections.sort(rows, new Comparator<Row>() {
            @Override
            public int compare(Row a, Row b) {
                if (a.ms == b.ms) {
                    return a.name.compareToIgnoreCase(b.name);
                }
                return a.ms > b.ms ? -1 : 1;
            }
        });
        for (Row r : rows) {
            r.pct = all <= 0 ? 0 : (int) Math.round(r.ms * 100.0 / all);
        }
        return rows;
    }

    public static void resetUsage() {
        for (Spec s : KqApp.app.installer.list()) {
            set("ut:" + s.id, "0");
            set("sess:" + s.id, "0");
            set("f:" + s.id + ":" + day(System.currentTimeMillis()), "0");
            set("l:" + s.id + ":" + day(System.currentTimeMillis()), "0");
            for (int i = 0; i < 7; i++) {
                set("u:" + s.id + ":" + day(System.currentTimeMillis() - i * 86400000L), "0");
            }
            for (int i = 0; i < 24; i++) {
                set("h:" + s.id + ":" + day(System.currentTimeMillis()) + ":" + (i < 10 ? "0" + i : String.valueOf(i)), "0");
            }
        }
        try {
            db().kvDelPrefix("h:");
        } catch (Throwable ignored) {
        }
    }

    public static String day(long at) {
        return new SimpleDateFormat("yyyyMMdd", Locale.CHINA).format(new Date(at));
    }

    public static String dur(long ms) {
        if (ms <= 0) {
            return "0 分钟";
        }
        long s = ms / 1000;
        if (s < 60) {
            return s + " 秒";
        }
        long m = s / 60;
        if (m < 60) {
            return m + " 分钟";
        }
        long h = m / 60;
        long mm = m % 60;
        if (h < 24) {
            return h + " 时 " + (mm > 0 ? mm + " 分" : "");
        }
        return (h / 24) + " 天 " + (h % 24) + " 时";
    }

    public static List<String> sources() {
        List<String> out = new ArrayList<>();
        String raw = get("srcs", "[]");
        try {
            org.json.JSONArray arr = new org.json.JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                String u = arr.optString(i, "").trim();
                if (u.length() > 0 && !out.contains(u)) {
                    out.add(u);
                }
            }
        } catch (Throwable ignored) {
        }
        return out;
    }

    public static boolean addSource(String url) {
        String u = url == null ? "" : url.trim();
        if (!u.startsWith("http://") && !u.startsWith("https://")) {
            return false;
        }
        List<String> list = sources();
        if (list.contains(u)) {
            return false;
        }
        list.add(u);
        saveSources(list);
        return true;
    }

    public static boolean removeSource(String url) {
        List<String> list = sources();
        boolean ok = list.remove(url);
        if (ok) {
            saveSources(list);
        }
        return ok;
    }

    private static void saveSources(List<String> list) {
        org.json.JSONArray arr = new org.json.JSONArray();
        for (int i = 0; i < list.size(); i++) {
            arr.put(list.get(i));
        }
        set("srcs", arr.toString());
    }

    private static String salt() {
        byte[] b = new byte[8];
        try {
            new SecureRandom().nextBytes(b);
        } catch (Throwable ignored) {
        }
        return hex(b);
    }

    private static String hash(String salt, String plain) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            md.update(salt.getBytes("UTF-8"));
            md.update("|".getBytes("UTF-8"));
            return hex(md.digest(plain.getBytes("UTF-8")));
        } catch (Throwable t) {
            return Integer.toHexString((salt + plain).hashCode());
        }
    }

    private static String hex(byte[] b) {
        StringBuilder s = new StringBuilder();
        for (byte x : b) {
            String h = Integer.toHexString(x & 0xFF);
            if (h.length() < 2) {
                s.append('0');
            }
            s.append(h);
        }
        return s.toString();
    }

    public static List<String> pages(String id) {
        List<String> out = new ArrayList<String>();
        String v = get("web:hist:" + id, "");
        if (v.length() == 0) {
            return out;
        }
        for (String line : v.split("\n")) {
            String t = line.trim();
            if (t.length() > 0 && !out.contains(t)) {
                out.add(t);
            }
        }
        return out;
    }

    public static void notePage(String id, String url) {
        String u = url == null ? "" : url.trim();
        if (u.length() == 0) {
            return;
        }
        List<String> list = pages(id);
        list.remove(u);
        list.add(0, u);
        while (list.size() > 8) {
            list.remove(list.size() - 1);
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) {
                sb.append('\n');
            }
            sb.append(list.get(i));
        }
        put("web:hist:" + id, sb.toString());
    }
}
