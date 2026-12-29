package com.tyxy.kuai.perm;

public class KqError extends Exception {
    public String key;

    public KqError(String msg) {
        super(msg);
    }

    public KqError(String key, String msg) {
        super(msg);
        this.key = key;
    }
}
