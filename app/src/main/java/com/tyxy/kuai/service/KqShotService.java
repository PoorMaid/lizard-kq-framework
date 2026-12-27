package com.tyxy.kuai.service;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.graphics.Bitmap;
import android.graphics.PixelFormat;
import android.hardware.display.DisplayManager;
import android.hardware.display.VirtualDisplay;
import android.media.Image;
import android.media.ImageReader;
import android.media.projection.MediaProjection;
import android.media.projection.MediaProjectionManager;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.util.DisplayMetrics;
import android.view.WindowManager;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.ByteBuffer;

public class KqShotService extends Service {

    public interface Cb {
        void done(String path, String err);
    }

    private static volatile Cb callback;
    private static volatile int resultCode;
    private static volatile Intent resultData;

    public static int start(Context c, int code, Intent data, Cb cb) {
        callback = cb;
        resultCode = code;
        resultData = data;
        try {
            Intent i = new Intent(c, KqShotService.class);
            if (Build.VERSION.SDK_INT >= 26) {
                c.startForegroundService(i);
            } else {
                c.startService(i);
            }
            return 1;
        } catch (Throwable t) {
            callback = null;
            if (cb != null) {
                cb.done(null, "无法启动截图服务：" + t.getMessage());
            }
            return 0;
        }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        try {
            Notification.Builder b;
            if (Build.VERSION.SDK_INT >= 26) {
                NotificationChannel ch = new NotificationChannel("kq_shot", "屏幕读取", NotificationManager.IMPORTANCE_LOW);
                NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
                if (nm != null) {
                    nm.createNotificationChannel(ch);
                }
                b = new Notification.Builder(this, "kq_shot");
            } else {
                b = new Notification.Builder(this);
            }
            b.setSmallIcon(android.R.drawable.ic_menu_camera);
            b.setContentTitle("快程序正在读取屏幕");
            b.setContentText("读取一帧后自动结束");
            Notification n = b.build();
            if (Build.VERSION.SDK_INT >= 29) {
                startForeground(0x6B71, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION);
            } else {
                startForeground(0x6B71, n);
            }
        } catch (Throwable ignored) {
        }
        new Thread(new Runnable() {
            @Override
            public void run() {
                grab();
            }
        }, "kq-shot").start();
        return START_NOT_STICKY;
    }

    private void grab() {
        Cb cb = callback;
        MediaProjection mp = null;
        VirtualDisplay vd = null;
        ImageReader reader = null;
        String err = null;
        String path = null;
        try {
            if (resultData == null) {
                throw new IllegalStateException("没有录屏授权数据");
            }
            MediaProjectionManager mpm = (MediaProjectionManager) getSystemService(Context.MEDIA_PROJECTION_SERVICE);
            mp = mpm.getMediaProjection(resultCode, resultData);
            if (mp == null) {
                throw new IllegalStateException("系统没有返回录屏对象");
            }
            DisplayMetrics dm = new DisplayMetrics();
            WindowManager wm = (WindowManager) getSystemService(Context.WINDOW_SERVICE);
            wm.getDefaultDisplay().getRealMetrics(dm);
            int w = dm.widthPixels;
            int h = dm.heightPixels;
            int dpi = dm.densityDpi;
            reader = ImageReader.newInstance(w, h, PixelFormat.RGBA_8888, 2);
            vd = mp.createVirtualDisplay("kq-shot", w, h, dpi,
                    DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, reader.getSurface(), null, null);
            Image img = null;
            long end = System.currentTimeMillis() + 2000;
            while (System.currentTimeMillis() < end) {
                img = reader.acquireLatestImage();
                if (img != null) {
                    break;
                }
                Thread.sleep(60);
            }
            if (img == null) {
                throw new IllegalStateException("没等到画面帧");
            }
            Bitmap bm = toBitmap(img, w, h);
            img.close();
            File dir = new File(getCacheDir(), "screen");
            if (!dir.exists()) {
                dir.mkdirs();
            }
            File f = new File(dir, "shot-" + System.currentTimeMillis() + ".png");
            FileOutputStream os = new FileOutputStream(f);
            bm.compress(Bitmap.CompressFormat.PNG, 100, os);
            os.close();
            bm.recycle();
            path = f.getAbsolutePath();
        } catch (Throwable t) {
            err = t.getClass().getSimpleName() + "：" + (t.getMessage() == null ? "" : t.getMessage());
        } finally {
            if (vd != null) {
                try {
                    vd.release();
                } catch (Throwable ignored) {
                }
            }
            if (reader != null) {
                try {
                    reader.close();
                } catch (Throwable ignored) {
                }
            }
            if (mp != null) {
                try {
                    mp.stop();
                } catch (Throwable ignored) {
                }
            }
        }
        final String fp = path;
        final String fe = err;
        new Handler(Looper.getMainLooper()).post(new Runnable() {
            @Override
            public void run() {
                Cb c = callback;
                callback = null;
                resultData = null;
                if (c != null) {
                    c.done(fp, fe);
                }
                stopSelf();
            }
        });
    }

    private Bitmap toBitmap(Image img, int w, int h) {
        Image.Plane p = img.getPlanes()[0];
        ByteBuffer buf = p.getBuffer();
        int rowStride = p.getRowStride();
        int pixelStride = p.getPixelStride();
        Bitmap bm = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        int[] argb = new int[w * h];
        byte[] row = new byte[rowStride];
        for (int y = 0; y < h; y++) {
            buf.position(y * rowStride);
            buf.get(row, 0, Math.min(rowStride, buf.remaining()));
            for (int x = 0; x < w; x++) {
                int o = x * pixelStride;
                int r = row[o] & 0xFF;
                int g = row[o + 1] & 0xFF;
                int b = row[o + 2] & 0xFF;
                int a = pixelStride > 3 ? row[o + 3] & 0xFF : 255;
                argb[y * w + x] = (a << 24) | (r << 16) | (g << 8) | b;
            }
        }
        bm.setPixels(argb, 0, w, 0, 0, w, h);
        return bm;
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
