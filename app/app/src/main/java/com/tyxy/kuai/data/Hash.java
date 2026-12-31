package com.tyxy.kuai.data;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.security.MessageDigest;

public final class Hash {

    private Hash() {
    }

    public static String hex(byte[] b) {
        if (b == null) {
            return "";
        }
        StringBuilder s = new StringBuilder(b.length * 2);
        for (int i = 0; i < b.length; i++) {
            int v = b[i] & 0xFF;
            if (v < 16) {
                s.append('0');
            }
            s.append(Integer.toHexString(v));
        }
        return s.toString();
    }

    public static String bytes(byte[] data) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return hex(md.digest(data == null ? new byte[0] : data));
        } catch (Throwable t) {
            return "";
        }
    }

    public static String stream(InputStream in) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        byte[] b = new byte[32768];
        int n;
        while ((n = in.read(b)) > 0) {
            md.update(b, 0, n);
        }
        return hex(md.digest());
    }

    public static String file(File f) throws Exception {
        if (f == null || !f.isFile()) {
            return "";
        }
        FileInputStream in = new FileInputStream(f);
        try {
            return stream(in);
        } finally {
            try {
                in.close();
            } catch (Throwable ignored) {
            }
        }
    }
}
