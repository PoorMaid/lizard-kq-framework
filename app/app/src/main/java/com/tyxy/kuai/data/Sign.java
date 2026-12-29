package com.tyxy.kuai.data;

import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.Signature;

import java.io.File;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

public final class Sign {

    public static final int V = 1;

    private static final Map<String, String> KEYS = new LinkedHashMap<>();

    static {
        KEYS.put("kq1", "3f9b1c7d58a24e06b7d9c2f4a8e10d6b5c3a97f2e4d8b016a5c7e9f2b3d4c5a6");
    }

    public static final String APP_CERT = "4d7efb6da2d5cc9657d6d27546e889dedd1a20aa6a51cd5c702be2434be099a8";

    public static class State {
        public boolean present;
        public boolean valid;
        public String key = "";
        public String hash = "";
        public String reason = "";

        public String label() {
            if (!present) {
                return "未签名";
            }
            if (!valid) {
                return "签名无效";
            }
            return "已签名 · " + key;
        }

        public String detail() {
            if (!present) {
                return "这个包没有签名，框架不会校验它，也不拦跨来源更新。想要防改版，用开发套件里的 kq-sign.py 签一次。";
            }
            if (!valid) {
                return reason;
            }
            return "签名通过，" + key + " · " + shortHash(hash);
        }

        private static String shortHash(String h) {
            return h == null || h.length() < 12 ? h : h.substring(0, 12);
        }
    }

    public static final int PASS = 0;
    public static final int FIRST_SIGNED = 1;
    public static final int SAME = 2;
    public static final int MISMATCH = 3;
    public static final int UNSIGNED_LATER = 4;

    public static class Mismatch extends Exception {
        public final State st;
        public final Spec old;

        public Mismatch(String m, State st, Spec old) {
            super(m);
            this.st = st;
            this.old = old;
        }
    }

    private static List<String> manifestPerms(Spec s) {
        List<String> l = new ArrayList<>();
        if (s.raw != null && s.raw.length() > 0) {
            try {
                org.json.JSONArray a = new org.json.JSONObject(s.raw).optJSONArray("permissions");
                if (a != null) {
                    for (int i = 0; i < a.length(); i++) {
                        String k = a.optString(i, "").trim();
                        if (k.length() > 0) {
                            l.add(k);
                        }
                    }
                    return l;
                }
            } catch (Throwable ignored) {
            }
        }
        l.addAll(s.perms);
        return l;
    }

    public static boolean known(String key) {
        return key != null && KEYS.containsKey(key);
    }

    public static String canonical(File zip, Spec s) throws Exception {
        List<String> lines = new ArrayList<>();
        ZipFile zf = new ZipFile(zip);
        try {
            Enumeration<? extends ZipEntry> en = zf.entries();
            while (en.hasMoreElements()) {
                ZipEntry e = en.nextElement();
                if (e.isDirectory()) {
                    continue;
                }
                String n = e.getName();
                if (n.equals("manifest.json") || n.endsWith("/manifest.json")) {
                    continue;
                }
                InputStream in = zf.getInputStream(e);
                MessageDigest md = MessageDigest.getInstance("SHA-256");
                byte[] buf = new byte[32768];
                int r;
                while ((r = in.read(buf)) > 0) {
                    md.update(buf, 0, r);
                }
                in.close();
                lines.add(n + "|" + hex(md.digest()));
            }
        } finally {
            zf.close();
        }
        Collections.sort(lines);
        List<String> perms = manifestPerms(s);
        Collections.sort(perms);
        StringBuilder b = new StringBuilder();
        b.append("kqp-sig/").append(V).append('\n');
        b.append("id=").append(s.id).append('\n');
        b.append("version=").append(s.version).append('\n');
        b.append("vcode=").append(s.vcode).append('\n');
        b.append("type=").append(s.type).append('\n');
        b.append("entry=").append(s.entry).append('\n');
        b.append("perms=").append(join(perms)).append('\n');
        b.append("files=").append(lines.size()).append('\n');
        for (String l : lines) {
            b.append(l).append('\n');
        }
        return b.toString();
    }

    public static State verify(File zip, Spec s) {
        State st = new State();
        st.present = s.sigHash != null && s.sigHash.length() > 0;
        st.key = s.sigKey == null ? "" : s.sigKey;
        st.hash = s.sigHash == null ? "" : s.sigHash.toLowerCase();
        if (!st.present) {
            return st;
        }
        if (s.sigVer != V) {
            st.reason = "签名版本 " + s.sigVer + " 不是框架支持的 " + V;
            return st;
        }
        if (!known(st.key)) {
            st.reason = "签名用了框架不认识的密钥 " + st.key;
            return st;
        }
        try {
            String h = hmac(canonical(zip, s), KEYS.get(st.key));
            if (h.equalsIgnoreCase(st.hash)) {
                st.valid = true;
                st.hash = h;
            } else {
                st.reason = "签名对不上：包内文件被改动过，或签名不是用这把密钥生成的";
            }
        } catch (Throwable t) {
            st.reason = "算签名时出错：" + t.getMessage();
        }
        return st;
    }

    public static int decide(Spec old, State st) {
        boolean oldSigned = old != null && old.sigHash != null && old.sigHash.length() > 0;
        if (!st.present) {
            return oldSigned ? UNSIGNED_LATER : FIRST_SIGNED;
        }
        if (!st.valid) {
            return MISMATCH;
        }
        if (old == null) {
            return FIRST_SIGNED;
        }
        if (!oldSigned) {
            return FIRST_SIGNED;
        }
        if (st.hash.equalsIgnoreCase(old.sigHash) && st.key.equals(old.sigKey)) {
            return SAME;
        }
        return MISMATCH;
    }

    public static String explain(int code, Spec old, State st) {
        if (code == UNSIGNED_LATER) {
            return "已安装的版本带有签名，这个新版本没有签名。\n继续更新会失去签名校验保护，之后任何改动过的包都会被当成正常更新。";
        }
        if (code == MISMATCH) {
            if (!st.present) {
                return "新版本没有签名，但已装版本是「已签名 · " + (old == null ? "" : old.sigKey) + "」。\n\n这可能是被人去掉签名的改版，也可能是盗版、魔改或带病毒的包。";
            }
            return "签名不一致：已装的是「" + (old == null ? "" : "已签名 · " + old.sigKey) + "」，新包是「" + st.label() + "」。\n\n同一个快程序换了签名，通常意味着它被第三方重新打包，可能是盗版、魔改或病毒程序。继续安装会删掉旧程序本体。";
        }
        if (code == FIRST_SIGNED && old != null) {
            return "这个新版本带了签名，装上之后，后续版本都必须用同一把密钥签名才能直接更新。";
        }
        return "";
    }

    public static String selfCert(Context c) {
        try {
            PackageManager pm = c.getPackageManager();
            PackageInfo pi;
            if (android.os.Build.VERSION.SDK_INT >= 28) {
                pi = pm.getPackageInfo(c.getPackageName(), PackageManager.GET_SIGNING_CERTIFICATES);
                if (pi.signingInfo == null) {
                    return "";
                }
                Signature[] arr = pi.signingInfo.getApkContentsSigners();
                return arr == null || arr.length == 0 ? "" : sha256(arr[0].toByteArray());
            }
            pi = pm.getPackageInfo(c.getPackageName(), PackageManager.GET_SIGNATURES);
            Signature[] arr = pi.signatures;
            return arr == null || arr.length == 0 ? "" : sha256(arr[0].toByteArray());
        } catch (Throwable t) {
            return "";
        }
    }

    public static boolean selfOfficial(Context c) {
        String s = selfCert(c);
        return s.length() == 0 || s.equalsIgnoreCase(APP_CERT);
    }

    private static String hmac(String msg, String key) throws Exception {
        Mac m = Mac.getInstance("HmacSHA256");
        m.init(new SecretKeySpec(key.getBytes("UTF-8"), "HmacSHA256"));
        return hex(m.doFinal(msg.getBytes("UTF-8")));
    }

    public static String hmacHex(String msg, String key) {
        try {
            return hmac(msg, key);
        } catch (Throwable t) {
            return "";
        }
    }

    private static String sha256(byte[] b) {
        try {
            return hex(MessageDigest.getInstance("SHA-256").digest(b));
        } catch (Throwable t) {
            return "";
        }
    }

    private static String join(List<String> l) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < l.size(); i++) {
            if (i > 0) {
                b.append(',');
            }
            b.append(l.get(i));
        }
        return b.toString();
    }

    public static String hex(byte[] b) {
        StringBuilder s = new StringBuilder();
        for (byte x : b) {
            s.append(Character.forDigit((x >> 4) & 0xF, 16));
            s.append(Character.forDigit(x & 0xF, 16));
        }
        return s.toString();
    }
}
