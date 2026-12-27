package com.tyxy.kuai.runtime;

import android.app.ActivityManager;
import android.app.AlarmManager;
import android.app.KeyguardManager;
import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.net.ConnectivityManager;
import android.net.NetworkCapabilities;
import android.net.NetworkInfo;
import android.net.Uri;
import android.net.wifi.WifiManager;
import android.nfc.NfcAdapter;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.provider.CalendarContract;
import android.provider.CallLog;
import android.provider.ContactsContract;
import android.provider.Settings;
import android.provider.Telephony;
import android.telephony.SmsManager;
import android.telephony.TelephonyManager;
import android.view.Gravity;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import com.tyxy.kuai.perm.Gate;

public class DevApi {

    public static final Object MISS = new Object();

    private static final java.util.Map<String, android.view.View> OVERLAYS = new java.util.HashMap<>();

    public static Object on(Api api, String name, JSONObject a, Context c, String pkg) throws Exception {
        if (name.equals("net_state")) {
            return netState(api, c);
        }
        if (name.equals("wifi")) {
            return wifi(api, c, a);
        }
        if (name.equals("bt")) {
            return bt(api, c);
        }
        if (name.equals("loc")) {
            return loc(api, c);
        }
        if (name.equals("sensor")) {
            return sensor(api, c, a);
        }
        if (name.equals("accounts")) {
            return accounts(api, c);
        }
        if (name.equals("calendar")) {
            return calendar(api, c, a);
        }
        if (name.equals("contacts")) {
            return contacts(api, c, a);
        }
        if (name.equals("sms")) {
            return sms(api, c, a, pkg);
        }
        if (name.equals("call")) {
            return call(api, c, a);
        }
        if (name.equals("calllog")) {
            return callLog(api, c, a);
        }
        if (name.equals("usage")) {
            return usage(api, c, a);
        }
        if (name.equals("wallpaper")) {
            return wallpaper(api, c, a);
        }
        if (name.equals("awake")) {
            return awake(api, c, a);
        }
        if (name.equals("alarm")) {
            return alarm(api, c, a, pkg);
        }
        if (name.equals("logcat")) {
            return logcat(api, a);
        }
        if (name.equals("settings")) {
            return settings(api, c, a);
        }
        if (name.equals("settings_get")) {
            return settingsGet(api, c, a);
        }
        if (name.equals("nfc")) {
            return nfc(api, c);
        }
        if (name.equals("overlay")) {
            return overlay(api, c, a, pkg);
        }
        if (name.equals("lock")) {
            return lock(api, c);
        }
        if (name.equals("screen")) {
            return screen(api, c);
        }
        if (name.equals("boot")) {
            return boot(api, c);
        }
        return MISS;
    }

    private static JSONObject netState(Api api, Context c) throws Exception {
        api.need("cap.net_state");
        JSONObject o = new JSONObject();
        ConnectivityManager cm = (ConnectivityManager) c.getSystemService(Context.CONNECTIVITY_SERVICE);
        String type = "none";
        boolean metered = false;
        if (cm != null) {
            if (Build.VERSION.SDK_INT >= 23) {
                NetworkCapabilities nc = cm.getNetworkCapabilities(cm.getActiveNetwork());
                if (nc != null) {
                    if (nc.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
                        type = "wifi";
                    } else if (nc.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) {
                        type = "mobile";
                    } else if (nc.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)) {
                        type = "ethernet";
                    } else {
                        type = "other";
                    }
                    metered = !nc.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED);
                }
            } else {
                NetworkInfo ni = cm.getActiveNetworkInfo();
                if (ni != null && ni.isConnected()) {
                    type = ni.getType() == ConnectivityManager.TYPE_WIFI ? "wifi" : "mobile";
                }
            }
        }
        o.put("type", type);
        o.put("metered", metered);
        o.put("online", !type.equals("none"));
        try {
            WifiManager wm = (WifiManager) c.getApplicationContext().getSystemService(Context.WIFI_SERVICE);
            if (wm != null) {
                o.put("wifiEnabled", wm.isWifiEnabled());
                String ssid = wm.getConnectionInfo() == null ? "" : wm.getConnectionInfo().getSSID();
                o.put("ssid", ssid == null ? "" : ssid.replace("\"", ""));
            }
        } catch (Throwable ignored) {
        }
        return o;
    }

    private static JSONObject wifi(Api api, Context c, JSONObject a) throws Exception {
        api.need("sys.wifi");
        JSONObject o = new JSONObject();
        WifiManager wm = (WifiManager) c.getApplicationContext().getSystemService(Context.WIFI_SERVICE);
        if (wm == null) {
            throw new Exception("本机没有 WiFi 能力");
        }
        String act = a.optString("action", "info");
        if (act.equals("set")) {
            boolean on = a.optBoolean("on", true);
            boolean ok = wm.setWifiEnabled(on);
            o.put("ok", ok);
            if (!ok) {
                o.put("hint", "Android 10 起普通应用不能直接开关 WiFi，需要特权通道或让用户在设置里操作");
            }
            return o;
        }
        o.put("enabled", wm.isWifiEnabled());
        JSONArray arr = new JSONArray();
        try {
            List<android.net.wifi.ScanResult> rs = wm.getScanResults();
            if (rs != null) {
                for (int i = 0; i < rs.size() && i < 30; i++) {
                    JSONObject r = new JSONObject();
                    r.put("ssid", rs.get(i).SSID == null ? "" : rs.get(i).SSID);
                    r.put("level", rs.get(i).level);
                    r.put("freq", rs.get(i).frequency);
                    arr.put(r);
                }
            }
        } catch (Throwable ignored) {
        }
        o.put("scan", arr);
        return o;
    }

    private static JSONObject bt(Api api, Context c) throws Exception {
        api.need("sys.bluetooth");
        JSONObject o = new JSONObject();
        android.bluetooth.BluetoothAdapter ad = android.bluetooth.BluetoothAdapter.getDefaultAdapter();
        if (ad == null) {
            o.put("supported", false);
            return o;
        }
        o.put("supported", true);
        o.put("enabled", ad.isEnabled());
        JSONArray arr = new JSONArray();
        try {
            java.util.Set<android.bluetooth.BluetoothDevice> set = ad.getBondedDevices();
            if (set != null) {
                for (android.bluetooth.BluetoothDevice d : set) {
                    JSONObject x = new JSONObject();
                    x.put("name", d.getName() == null ? "" : d.getName());
                    x.put("mac", d.getAddress());
                    arr.put(x);
                }
            }
        } catch (Throwable ignored) {
        }
        o.put("bonded", arr);
        return o;
    }

    private static JSONObject loc(Api api, Context c) throws Exception {
        api.need("sys.location");
        final android.location.LocationManager lm = (android.location.LocationManager) c.getSystemService(Context.LOCATION_SERVICE);
        if (lm == null) {
            throw new Exception("定位服务不可用");
        }
        final android.location.Location[] box = new android.location.Location[1];
        final CountDownLatch latch = new CountDownLatch(1);
        try {
            android.location.Location last = null;
            for (String p : lm.getProviders(true)) {
                android.location.Location l = lm.getLastKnownLocation(p);
                if (l != null && (last == null || l.getTime() > last.getTime())) {
                    last = l;
                }
            }
            box[0] = last;
        } catch (Throwable ignored) {
        }
        if (box[0] == null) {
            try {
                final CountDownLatch done = latch;
                final android.location.LocationListener lis = new android.location.LocationListener() {
                    @Override
                    public void onLocationChanged(android.location.Location l) {
                        box[0] = l;
                        done.countDown();
                    }

                    @Override
                    public void onStatusChanged(String p, int s, android.os.Bundle b) {
                    }

                    @Override
                    public void onProviderEnabled(String p) {
                    }

                    @Override
                    public void onProviderDisabled(String p) {
                    }
                };
                new Handler(Looper.getMainLooper()).post(new Runnable() {
                    @Override
                    public void run() {
                        try {
                            String p = lm.isProviderEnabled(android.location.LocationManager.GPS_PROVIDER)
                                    ? android.location.LocationManager.GPS_PROVIDER
                                    : android.location.LocationManager.NETWORK_PROVIDER;
                            lm.requestLocationUpdates(p, 0, 0, lis, Looper.getMainLooper());
                        } catch (Throwable ignored) {
                        }
                    }
                });
                latch.await(6, TimeUnit.SECONDS);
                lm.removeUpdates(lis);
            } catch (Throwable ignored) {
            }
        }
        JSONObject o = new JSONObject();
        if (box[0] == null) {
            o.put("ok", false);
            o.put("hint", "没有拿到定位，检查系统定位开关与权限");
            return o;
        }
        o.put("ok", true);
        o.put("lat", box[0].getLatitude());
        o.put("lng", box[0].getLongitude());
        o.put("acc", box[0].getAccuracy());
        o.put("ts", box[0].getTime());
        return o;
    }

    private static JSONObject sensor(Api api, Context c, JSONObject a) throws Exception {
        api.need("sys.sensors");
        SensorManager sm = (SensorManager) c.getSystemService(Context.SENSOR_SERVICE);
        if (sm == null) {
            throw new Exception("没有传感器服务");
        }
        JSONObject o = new JSONObject();
        if (a.optString("action", "list").equals("read")) {
            int type = a.optInt("type", Sensor.TYPE_ACCELEROMETER);
            Sensor s = sm.getDefaultSensor(type);
            if (s == null) {
                o.put("ok", false);
                o.put("hint", "本机没有这个传感器");
                return o;
            }
            final float[][] v = new float[1][];
            final CountDownLatch latch = new CountDownLatch(1);
            SensorEventListener l = new SensorEventListener() {
                @Override
                public void onSensorChanged(SensorEvent e) {
                    v[0] = e.values.clone();
                    latch.countDown();
                }

                @Override
                public void onAccuracyChanged(Sensor s2, int acc) {
                }
            };
            sm.registerListener(l, s, SensorManager.SENSOR_DELAY_UI);
            latch.await(3, TimeUnit.SECONDS);
            sm.unregisterListener(l);
            o.put("ok", v[0] != null);
            if (v[0] != null) {
                JSONArray arr = new JSONArray();
                for (float f : v[0]) {
                    arr.put((double) f);
                }
                o.put("values", arr);
            }
            return o;
        }
        JSONArray arr = new JSONArray();
        for (Sensor s : sm.getSensorList(Sensor.TYPE_ALL)) {
            JSONObject x = new JSONObject();
            x.put("name", s.getName());
            x.put("type", s.getType());
            x.put("vendor", s.getVendor());
            arr.put(x);
        }
        o.put("list", arr);
        return o;
    }

    private static JSONObject accounts(Api api, Context c) throws Exception {
        api.need("sys.accounts");
        android.accounts.AccountManager am = android.accounts.AccountManager.get(c);
        JSONArray arr = new JSONArray();
        android.accounts.Account[] as = am.getAccounts();
        if (as != null) {
            for (android.accounts.Account x : as) {
                JSONObject o = new JSONObject();
                o.put("name", x.name);
                o.put("type", x.type);
                arr.put(o);
            }
        }
        return new JSONObject().put("list", arr);
    }

    private static JSONObject calendar(Api api, Context c, JSONObject a) throws Exception {
        api.need("sys.calendar");
        ContentResolver r = c.getContentResolver();
        if (a.optString("action", "list").equals("add")) {
            long start = a.optLong("start", System.currentTimeMillis() + 3600000L);
            long end = a.optLong("end", start + 3600000L);
            ContentValues v = new ContentValues();
            v.put(CalendarContract.Events.DTSTART, start);
            v.put(CalendarContract.Events.DTEND, end);
            v.put(CalendarContract.Events.TITLE, a.optString("title", "快程序事件"));
            v.put(CalendarContract.Events.DESCRIPTION, a.optString("desc", ""));
            v.put(CalendarContract.Events.CALENDAR_ID, 1);
            v.put(CalendarContract.Events.EVENT_TIMEZONE, java.util.TimeZone.getDefault().getID());
            Uri u = r.insert(CalendarContract.Events.CONTENT_URI, v);
            return new JSONObject().put("id", u == null ? "" : u.toString());
        }
        JSONArray arr = new JSONArray();
        Cursor cur = r.query(CalendarContract.Events.CONTENT_URI,
                new String[]{CalendarContract.Events._ID, CalendarContract.Events.TITLE, CalendarContract.Events.DTSTART, CalendarContract.Events.DTEND},
                null, null, CalendarContract.Events.DTSTART + " DESC");
        if (cur != null) {
            while (cur.moveToNext() && arr.length() < 100) {
                JSONObject o = new JSONObject();
                o.put("id", cur.getString(0));
                o.put("title", cur.getString(1));
                o.put("start", cur.getLong(2));
                o.put("end", cur.getLong(3));
                arr.put(o);
            }
            cur.close();
        }
        return new JSONObject().put("list", arr);
    }

    private static JSONObject contacts(Api api, Context c, JSONObject a) throws Exception {
        api.need("sys.contacts");
        String q = a.optString("q", "");
        JSONArray arr = new JSONArray();
        Cursor cur = c.getContentResolver().query(ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                new String[]{ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME, ContactsContract.CommonDataKinds.Phone.NUMBER},
                q.length() == 0 ? null : ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " LIKE ?",
                q.length() == 0 ? null : new String[]{"%" + q + "%"}, null);
        if (cur != null) {
            while (cur.moveToNext() && arr.length() < 200) {
                JSONObject o = new JSONObject();
                o.put("name", cur.getString(0));
                o.put("number", cur.getString(1));
                arr.put(o);
            }
            cur.close();
        }
        return new JSONObject().put("list", arr);
    }

    private static JSONObject sms(Api api, Context c, JSONObject a, String pkg) throws Exception {
        String act = a.optString("action", "list");
        if (act.equals("send")) {
            api.need("sys.sms");
            String to = a.optString("to", "");
            String text = a.optString("text", "");
            if (to.length() == 0) {
                throw new Exception("缺少收件号码");
            }
            SmsManager sm = Build.VERSION.SDK_INT >= 31 ? c.getSystemService(SmsManager.class) : SmsManager.getDefault();
            if (sm == null) {
                throw new Exception("短信服务不可用");
            }
            sm.sendTextMessage(to, null, text, null, null);
            return new JSONObject().put("ok", true);
        }
        api.need("sys.sms");
        JSONArray arr = new JSONArray();
        Cursor cur = c.getContentResolver().query(Telephony.Sms.CONTENT_URI,
                new String[]{Telephony.Sms.ADDRESS, Telephony.Sms.BODY, Telephony.Sms.DATE},
                null, null, Telephony.Sms.DATE + " DESC");
        if (cur != null) {
            while (cur.moveToNext() && arr.length() < 100) {
                JSONObject o = new JSONObject();
                o.put("from", cur.getString(0));
                String body = cur.getString(1);
                o.put("text", body != null && body.length() > 300 ? body.substring(0, 300) : body);
                o.put("date", cur.getLong(2));
                arr.put(o);
            }
            cur.close();
        }
        return new JSONObject().put("list", arr);
    }

    private static JSONObject call(Api api, Context c, JSONObject a) throws Exception {
        api.need("sys.call");
        String to = a.optString("to", "");
        if (to.length() == 0) {
            throw new Exception("缺少号码");
        }
        Intent i = new Intent(a.optBoolean("direct", true) ? Intent.ACTION_CALL : Intent.ACTION_DIAL);
        i.setData(Uri.parse("tel:" + to));
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        c.startActivity(i);
        return new JSONObject().put("ok", true);
    }

    private static JSONObject callLog(Api api, Context c, JSONObject a) throws Exception {
        api.need("sys.calllog");
        JSONArray arr = new JSONArray();
        Cursor cur = c.getContentResolver().query(CallLog.Calls.CONTENT_URI,
                new String[]{CallLog.Calls.NUMBER, CallLog.Calls.TYPE, CallLog.Calls.DATE, CallLog.Calls.DURATION},
                null, null, CallLog.Calls.DATE + " DESC");
        if (cur != null) {
            while (cur.moveToNext() && arr.length() < 100) {
                JSONObject o = new JSONObject();
                o.put("number", cur.getString(0));
                o.put("type", cur.getInt(1));
                o.put("date", cur.getLong(2));
                o.put("duration", cur.getLong(3));
                arr.put(o);
            }
            cur.close();
        }
        return new JSONObject().put("list", arr);
    }

    private static JSONObject usage(Api api, Context c, JSONObject a) throws Exception {
        api.need("sys.usage");
        JSONArray arr = new JSONArray();
        android.app.usage.UsageStatsManager um = (android.app.usage.UsageStatsManager) c.getSystemService(Context.USAGE_STATS_SERVICE);
        if (um == null) {
            throw new Exception("没有使用情况服务");
        }
        long end = System.currentTimeMillis();
        long start = end - Math.max(60000L, a.optLong("ms", 86400000L));
        List<android.app.usage.UsageStats> list = um.queryUsageStats(android.app.usage.UsageStatsManager.INTERVAL_DAILY, start, end);
        if (list != null) {
            java.util.Collections.sort(list, new java.util.Comparator<android.app.usage.UsageStats>() {
                @Override
                public int compare(android.app.usage.UsageStats x, android.app.usage.UsageStats y) {
                    return Long.compare(y.getTotalTimeInForeground(), x.getTotalTimeInForeground());
                }
            });
            for (int i = 0; i < list.size() && i < 40; i++) {
                if (list.get(i).getTotalTimeInForeground() <= 0) {
                    continue;
                }
                JSONObject o = new JSONObject();
                o.put("pkg", list.get(i).getPackageName());
                o.put("ms", list.get(i).getTotalTimeInForeground());
                o.put("last", list.get(i).getLastTimeUsed());
                arr.put(o);
            }
        }
        return new JSONObject().put("list", arr);
    }

    private static JSONObject wallpaper(Api api, Context c, JSONObject a) throws Exception {
        api.need("sys.wallpaper");
        File f = api.resolve(a);
        if (!f.exists()) {
            throw new Exception("图片不存在");
        }
        android.app.WallpaperManager wm = android.app.WallpaperManager.getInstance(c);
        java.io.FileInputStream in = new java.io.FileInputStream(f);
        wm.setStream(in);
        in.close();
        return new JSONObject().put("ok", true);
    }

    private static JSONObject awake(Api api, Context c, JSONObject a) throws Exception {
        api.need("cap.keepawake");
        PowerManager pm = (PowerManager) c.getSystemService(Context.POWER_SERVICE);
        if (pm == null) {
            throw new Exception("没有电源服务");
        }
        long ms = Math.max(1000L, a.optLong("ms", 600000L));
        boolean screen = a.optBoolean("screen", false);
        PowerManager.WakeLock wl = pm.newWakeLock(screen ? PowerManager.SCREEN_BRIGHT_WAKE_LOCK | PowerManager.ACQUIRE_CAUSES_WAKEUP : PowerManager.PARTIAL_WAKE_LOCK, "kq:prog");
        wl.acquire(ms);
        return new JSONObject().put("ok", true).put("ms", ms);
    }

    private static JSONObject alarm(Api api, Context c, JSONObject a, String pkg) throws Exception {
        api.need("sys.alarm");
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am == null) {
            throw new Exception("没有闹钟服务");
        }
        long at = a.optLong("at", System.currentTimeMillis() + 60000L);
        String text = a.optString("text", "快程序提醒");
        Intent i = new Intent(c, com.tyxy.kuai.service.KqAlarm.class);
        i.putExtra("text", text);
        i.putExtra("pkg", pkg);
        int code = (int) (at % 100000);
        PendingIntent pi = PendingIntent.getBroadcast(c, code, i,
                PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0));
        try {
            if (Build.VERSION.SDK_INT >= 23) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
            } else {
                am.setExact(AlarmManager.RTC_WAKEUP, at, pi);
            }
        } catch (Throwable t) {
            am.set(AlarmManager.RTC_WAKEUP, at, pi);
        }
        return new JSONObject().put("ok", true).put("at", at);
    }

    private static JSONObject logcat(Api api, JSONObject a) throws Exception {
        api.need("sys.logs");
        int lines = Math.min(500, Math.max(20, a.optInt("lines", 200)));
        Process p = Runtime.getRuntime().exec(new String[]{"logcat", "-d", "-t", String.valueOf(lines)});
        BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream()));
        StringBuilder sb = new StringBuilder();
        String l;
        int n = 0;
        while ((l = r.readLine()) != null && n < lines) {
            sb.append(l).append('\n');
            n++;
        }
        r.close();
        String out = sb.toString();
        if (out.length() == 0) {
            return new JSONObject().put("text", "").put("hint", "系统没有给 logcat 输出，READ_LOGS 只对系统应用开放，可用特权通道执行 logcat");
        }
        return new JSONObject().put("text", out);
    }

    private static JSONObject settings(Api api, Context c, JSONObject a) throws Exception {
        api.need("sys.write_settings");
        String key = a.optString("key", "");
        String val = a.optString("value", "");
        if (key.equals("brightness")) {
            Settings.System.putInt(c.getContentResolver(), Settings.System.SCREEN_BRIGHTNESS, Math.max(0, Math.min(255, (int) Double.parseDouble(val))));
            return new JSONObject().put("ok", true);
        }
        if (key.equals("volume")) {
            android.media.AudioManager am = (android.media.AudioManager) c.getSystemService(Context.AUDIO_SERVICE);
            if (am == null) {
                throw new Exception("没有音频服务");
            }
            am.setStreamVolume(android.media.AudioManager.STREAM_MUSIC, (int) Double.parseDouble(val), 0);
            return new JSONObject().put("ok", true);
        }
        if (key.equals("screen_off_ms")) {
            Settings.System.putInt(c.getContentResolver(), Settings.System.SCREEN_OFF_TIMEOUT, (int) Double.parseDouble(val));
            return new JSONObject().put("ok", true);
        }
        if (key.equals("airplane")) {
            boolean on = val.equals("1") || val.equalsIgnoreCase("true");
            if (Build.VERSION.SDK_INT >= 17) {
                Settings.Global.putInt(c.getContentResolver(), Settings.Global.AIRPLANE_MODE_ON, on ? 1 : 0);
            }
            return new JSONObject().put("ok", true);
        }
        if (key.equals("pointer_location")) {
            Settings.System.putInt(c.getContentResolver(), "pointer_location", (val.equals("1") || val.equalsIgnoreCase("true")) ? 1 : 0);
            return new JSONObject().put("ok", true);
        }
        if (key.equals("show_touches")) {
            Settings.System.putInt(c.getContentResolver(), "show_touches", (val.equals("1") || val.equalsIgnoreCase("true")) ? 1 : 0);
            return new JSONObject().put("ok", true);
        }
        if (key.equals("window_animation_scale") || key.equals("transition_animation_scale") || key.equals("animator_duration_scale")) {
            Settings.Global.putFloat(c.getContentResolver(), key, Float.parseFloat(val));
            return new JSONObject().put("ok", true);
        }
        if (key.equals("debug_layout")) {
            Settings.Global.putInt(c.getContentResolver(), "debug.layout", (val.equals("1") || val.equalsIgnoreCase("true")) ? 1 : 0);
            return new JSONObject().put("ok", true);
        }
        if (key.equals("battery_ignore")) {
            Intent i = new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS);
            i.setData(Uri.parse("package:" + (val.length() == 0 ? c.getPackageName() : val)));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            c.startActivity(i);
            return new JSONObject().put("ok", true);
        }
        if (key.equals("auto_rotate")) {
            Settings.System.putInt(c.getContentResolver(), Settings.System.ACCELEROMETER_ROTATION, (val.equals("1") || val.equalsIgnoreCase("true")) ? 1 : 0);
            return new JSONObject().put("ok", true);
        }
        throw new Exception("未知设置项：" + key);
    }

    private static JSONObject settingsGet(Api api, Context c, JSONObject a) throws Exception {
        api.need("cap.settings");
        String key = a.optString("key", "");
        JSONObject o = new JSONObject();
        if (key.equals("brightness")) {
            o.put("value", String.valueOf(Settings.System.getInt(c.getContentResolver(), Settings.System.SCREEN_BRIGHTNESS, 0)));
            return o;
        }
        if (key.equals("screen_off_ms")) {
            o.put("value", String.valueOf(Settings.System.getInt(c.getContentResolver(), Settings.System.SCREEN_OFF_TIMEOUT, 0)));
            return o;
        }
        if (key.equals("auto_rotate")) {
            o.put("value", String.valueOf(Settings.System.getInt(c.getContentResolver(), Settings.System.ACCELEROMETER_ROTATION, 0)));
            return o;
        }
        if (key.equals("pointer_location")) {
            o.put("value", String.valueOf(Settings.System.getInt(c.getContentResolver(), "pointer_location", 0)));
            return o;
        }
        if (key.equals("show_touches")) {
            o.put("value", String.valueOf(Settings.System.getInt(c.getContentResolver(), "show_touches", 0)));
            return o;
        }
        if (key.equals("window_animation_scale")) {
            o.put("value", String.valueOf(Settings.Global.getFloat(c.getContentResolver(), "window_animation_scale", 1f)));
            return o;
        }
        if (key.equals("battery_ignore")) {
            PowerManager pm = (PowerManager) c.getSystemService(Context.POWER_SERVICE);
            o.put("value", pm != null && pm.isIgnoringBatteryOptimizations(c.getPackageName()) ? "1" : "0");
            return o;
        }
        throw new Exception("未知设置项：" + key);
    }

    private static JSONObject nfc(Api api, Context c) throws Exception {
        api.need("sys.nfc");
        NfcAdapter ad = NfcAdapter.getDefaultAdapter(c);
        JSONObject o = new JSONObject();
        o.put("supported", ad != null);
        o.put("enabled", ad != null && ad.isEnabled());
        return o;
    }

    private static JSONObject overlay(final Api api, final Context c, JSONObject a, final String pkg) throws Exception {
        api.need("sys.overlay");
        final String act = a.optString("action", "show");
        final String id = a.optString("id", "default");
        final String text = a.optString("text", "");
        final JSONObject out = new JSONObject();
        if (act.equals("close")) {
            final CountDownLatch latch = new CountDownLatch(1);
            new Handler(Looper.getMainLooper()).post(new Runnable() {
                @Override
                public void run() {
                    android.view.View v = OVERLAYS.remove(id);
                    if (v != null) {
                        try {
                            WindowManager wm = (WindowManager) c.getSystemService(Context.WINDOW_SERVICE);
                            wm.removeView(v);
                        } catch (Throwable ignored) {
                        }
                    }
                    latch.countDown();
                }
            });
            latch.await(2, TimeUnit.SECONDS);
            return new JSONObject().put("ok", true);
        }
        if (!Settings.canDrawOverlays(c)) {
            return new JSONObject().put("ok", false).put("hint", "悬浮窗权限未开启，请到「权限中心 → 悬浮窗」授权");
        }
        final CountDownLatch latch = new CountDownLatch(1);
        final String[] err = new String[1];
        new Handler(Looper.getMainLooper()).post(new Runnable() {
            @Override
            public void run() {
                try {
                    WindowManager wm = (WindowManager) c.getSystemService(Context.WINDOW_SERVICE);
                    android.view.View old = OVERLAYS.remove(id);
                    if (old != null) {
                        try {
                            wm.removeView(old);
                        } catch (Throwable ignored) {
                        }
                    }
                    LinearLayout box = new LinearLayout(c);
                    box.setPadding(28, 18, 28, 18);
                    android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
                    g.setColor(0xF00B1118);
                    g.setCornerRadius(26);
                    g.setStroke(2, 0x5534E3C4);
                    box.setBackground(g);
                    TextView t = new TextView(c);
                    t.setText(text);
                    t.setTextColor(0xFFEAF2FA);
                    t.setTextSize(12f);
                    box.addView(t);
                    WindowManager.LayoutParams lp = new WindowManager.LayoutParams();
                    lp.type = Build.VERSION.SDK_INT >= 26 ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY : WindowManager.LayoutParams.TYPE_PHONE;
                    lp.format = android.graphics.PixelFormat.TRANSLUCENT;
                    lp.flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL;
                    lp.gravity = Gravity.TOP | Gravity.START;
                    lp.x = 24;
                    lp.y = 160;
                    lp.width = WindowManager.LayoutParams.WRAP_CONTENT;
                    lp.height = WindowManager.LayoutParams.WRAP_CONTENT;
                    wm.addView(box, lp);
                    OVERLAYS.put(id, box);
                } catch (Throwable t) {
                    err[0] = t.getMessage() == null ? t.getClass().getSimpleName() : t.getMessage();
                }
                latch.countDown();
            }
        });
        latch.await(3, TimeUnit.SECONDS);
        if (err[0] != null) {
            return new JSONObject().put("ok", false).put("hint", err[0]);
        }
        return new JSONObject().put("ok", true).put("id", id);
    }

    private static JSONObject lock(Api api, Context c) throws Exception {
        api.need("sys.device_admin");
        DevicePolicyManager d = (DevicePolicyManager) c.getSystemService(Context.DEVICE_POLICY_SERVICE);
        ComponentName cn = new ComponentName(c, com.tyxy.kuai.service.KqAdmin.class);
        if (d == null || !d.isAdminActive(cn)) {
            return new JSONObject().put("ok", false).put("hint", "设备管理员未激活，请到「权限中心 → 设备管理员」授权");
        }
        d.lockNow();
        return new JSONObject().put("ok", true);
    }

    private static JSONObject screen(Api api, Context c) throws Exception {
        api.need("cap.screen");
        JSONObject o = new JSONObject();
        android.util.DisplayMetrics m = c.getResources().getDisplayMetrics();
        o.put("width", m.widthPixels);
        o.put("height", m.heightPixels);
        o.put("density", m.density);
        o.put("dpi", m.densityDpi);
        int rot = 0;
        try {
            rot = ((WindowManager) c.getSystemService(Context.WINDOW_SERVICE)).getDefaultDisplay().getRotation();
        } catch (Throwable ignored) {
        }
        o.put("rotation", rot);
        int mode = c.getResources().getConfiguration().uiMode & android.content.res.Configuration.UI_MODE_NIGHT_MASK;
        o.put("dark", mode == android.content.res.Configuration.UI_MODE_NIGHT_YES);
        o.put("sdk", Build.VERSION.SDK_INT);
        return o;
    }

    private static JSONObject boot(Api api, Context c) throws Exception {
        api.need("sys.boot");
        JSONObject o = new JSONObject();
        o.put("uptime", android.os.SystemClock.elapsedRealtime());
        o.put("since", System.currentTimeMillis() - android.os.SystemClock.elapsedRealtime());
        KeyguardManager km = (KeyguardManager) c.getSystemService(Context.KEYGUARD_SERVICE);
        o.put("locked", km != null && km.isKeyguardLocked());
        o.put("foregroundPkg", "");
        try {
            ActivityManager am = (ActivityManager) c.getSystemService(Context.ACTIVITY_SERVICE);
            if (am != null) {
                o.put("memClass", am.getMemoryClass());
                o.put("lowRam", am.isLowRamDevice());
            }
        } catch (Throwable ignored) {
        }
        return o;
    }
}
