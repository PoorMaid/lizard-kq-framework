package com.tyxy.kuai.core;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.LruCache;

import java.io.File;

public class Img {

    private static final LruCache<String, Bitmap> CACHE = new LruCache<String, Bitmap>(8 * 1024 * 1024) {
        @Override
        protected int sizeOf(String k, Bitmap v) {
            return v == null ? 0 : v.getByteCount();
        }
    };

    public static Bitmap icon(String path, int targetPx) {
        if (path == null || path.length() == 0) {
            return null;
        }
        int px = Math.max(32, targetPx);
        String key = path + "@" + px;
        Bitmap c = CACHE.get(key);
        if (c != null && !c.isRecycled()) {
            return c;
        }
        try {
            File f = new File(path);
            if (!f.exists() || f.length() == 0) {
                return null;
            }
            BitmapFactory.Options probe = new BitmapFactory.Options();
            probe.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(path, probe);
            int sample = 1;
            int max = Math.max(probe.outWidth, probe.outHeight);
            while (max / sample > px * 2) {
                sample *= 2;
            }
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inSampleSize = sample;
            o.inPreferredConfig = Bitmap.Config.ARGB_8888;
            Bitmap b = BitmapFactory.decodeFile(path, o);
            if (b != null) {
                CACHE.put(key, b);
            }
            return b;
        } catch (Throwable t) {
            return null;
        }
    }

    public static void trim() {
        CACHE.evictAll();
    }
}
