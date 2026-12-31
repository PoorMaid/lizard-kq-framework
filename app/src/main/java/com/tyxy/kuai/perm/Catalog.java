package com.tyxy.kuai.perm;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class Catalog {

    public static final String G_NET = "网络与通信";
    public static final String G_FILE = "文件与存储";
    public static final String G_APP = "应用管理";
    public static final String G_SYS = "设备与系统";
    public static final String G_PRIV = "隐私数据";
    public static final String G_UI = "界面与交互";
    public static final String G_ROOT = "特权通道";

    private static final List<PermDef> ALL = new ArrayList<>();
    private static final Map<String, PermDef> MAP = new LinkedHashMap<>();
    private static final List<String> GROUPS = new ArrayList<>();

    static {
        GROUPS.add(G_NET);
        GROUPS.add(G_FILE);
        GROUPS.add(G_APP);
        GROUPS.add(G_SYS);
        GROUPS.add(G_PRIV);
        GROUPS.add(G_UI);
        GROUPS.add(G_ROOT);

        add(new PermDef("cap.net", "网络请求", G_NET, 0, "允许快程序发起 HTTP/HTTPS 请求并读取响应"));
        add(new PermDef("cap.socket", "原始套接字", G_NET, 1, "允许建立 TCP/UDP 连接、自定义端口收发"));
        add(new PermDef("cap.net_state", "网络状态", G_NET, 0, "读取当前联网方式、IP、信号强度").and("android.permission.ACCESS_NETWORK_STATE"));
        add(new PermDef("sys.wifi", "WiFi 控制", G_NET, 1, "读取 WiFi 名称、开关 WiFi、扫描热点").and("android.permission.ACCESS_WIFI_STATE", "android.permission.CHANGE_WIFI_STATE"));
        add(new PermDef("sys.bluetooth", "蓝牙", G_NET, 1, "扫描与连接蓝牙设备").and("android.permission.BLUETOOTH_CONNECT", "android.permission.BLUETOOTH_SCAN"));
        add(new PermDef("sys.nfc", "NFC", G_NET, 1, "读写 NFC 标签").and("android.permission.NFC"));

        add(new PermDef("cap.file_app", "私有目录", G_FILE, 0, "读写本快程序自己的数据目录，互相隔离"));
        add(new PermDef("sys.storage", "共享存储", G_FILE, 1, "读写手机公共存储中的文件与媒体").and("android.permission.READ_EXTERNAL_STORAGE", "android.permission.WRITE_EXTERNAL_STORAGE", "android.permission.READ_MEDIA_IMAGES", "android.permission.READ_MEDIA_VIDEO", "android.permission.READ_MEDIA_AUDIO"));
        add(new PermDef("sys.storage_all", "所有文件访问", G_FILE, 2, "访问 Android/data、obb 等受限目录").and("android.permission.MANAGE_EXTERNAL_STORAGE").sp("storage_all"));
        add(new PermDef("cap.file_delete", "删除文件", G_FILE, 2, "删除共享存储中的文件与目录"));

        add(new PermDef("cap.app_list", "应用列表", G_APP, 1, "读取已安装应用、包名、版本、图标").and("android.permission.QUERY_ALL_PACKAGES"));
        add(new PermDef("sys.install", "安装应用", G_APP, 2, "调用系统安装器安装 APK 或快程序").and("android.permission.REQUEST_INSTALL_PACKAGES").sp("install"));
        add(new PermDef("cap.app_uninstall", "卸载应用", G_APP, 2, "请求卸载其它应用").and("android.permission.REQUEST_DELETE_PACKAGES"));
        add(new PermDef("cap.app_stop", "强行停止应用", G_APP, 2, "结束其它应用进程，需特权通道"));
        add(new PermDef("sys.usage", "使用情况", G_APP, 2, "读取应用使用时长与前台状态").and("android.permission.PACKAGE_USAGE_STATS").sp("usage"));
        add(new PermDef("cap.link", "应用互联", G_APP, 1, "打开其它快程序并传递参数，可附带 JSON 数据；目标程序通过 program.args 读取来源与数据"));

        add(new PermDef("cap.sysinfo", "系统信息", G_SYS, 0, "机型、系统版本、CPU、内存、存储、电量"));
        add(new PermDef("cap.settings", "打开系统设置", G_SYS, 0, "跳转到系统的设置页面"));
        add(new PermDef("sys.write_settings", "修改系统设置", G_SYS, 2, "修改亮度、音量、息屏时间等系统参数").and("android.permission.WRITE_SETTINGS").sp("write_settings"));
        add(new PermDef("sys.overlay", "悬浮窗", G_SYS, 2, "在其他应用上层显示内容").and("android.permission.SYSTEM_ALERT_WINDOW").sp("overlay"));
        add(new PermDef("sys.accessibility", "无障碍服务", G_SYS, 3, "模拟点击、读取屏幕内容").sp("accessibility"));
        add(new PermDef("sys.device_admin", "设备管理员", G_SYS, 3, "锁屏、清空数据等设备管理能力").sp("device_admin"));
        add(new PermDef("sys.alarm", "精确闹钟", G_SYS, 1, "按时触发提醒与定时任务").and("android.permission.SCHEDULE_EXACT_ALARM").sp("alarm"));
        add(new PermDef("sys.battery", "忽略电池优化", G_SYS, 1, "后台长期保活不被系统清理").and("android.permission.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS").sp("battery"));
        add(new PermDef("sys.boot", "开机自启", G_SYS, 1, "设备开机后自动运行").and("android.permission.RECEIVE_BOOT_COMPLETED"));
        add(new PermDef("cap.boot", "程序自启动", G_SYS, 2, "本快程序在设备开机后自动启动，无界面程序会直接转入后台；关闭则开机不拉起"));
        add(new PermDef("sys.wallpaper", "设置壁纸", G_SYS, 1, "更换桌面壁纸").and("android.permission.SET_WALLPAPER"));
        add(new PermDef("cap.keepawake", "保持唤醒", G_SYS, 1, "阻止设备休眠").and("android.permission.WAKE_LOCK"));
        add(new PermDef("sys.logs", "读取日志", G_SYS, 3, "读取系统 logcat 输出").and("android.permission.READ_LOGS"));

        add(new PermDef("sys.camera", "相机", G_PRIV, 2, "拍照与录像").and("android.permission.CAMERA"));
        add(new PermDef("sys.mic", "麦克风", G_PRIV, 2, "录音与语音输入").and("android.permission.RECORD_AUDIO"));
        add(new PermDef("sys.location", "定位", G_PRIV, 2, "获取当前经纬度").and("android.permission.ACCESS_FINE_LOCATION", "android.permission.ACCESS_COARSE_LOCATION"));
        add(new PermDef("sys.location_bg", "后台定位", G_PRIV, 3, "应用不在前台时持续获取位置").and("android.permission.ACCESS_BACKGROUND_LOCATION"));
        add(new PermDef("sys.contacts", "通讯录", G_PRIV, 2, "读取与修改联系人").and("android.permission.READ_CONTACTS", "android.permission.WRITE_CONTACTS"));
        add(new PermDef("sys.sms", "短信", G_PRIV, 2, "读取与发送短信").and("android.permission.READ_SMS", "android.permission.SEND_SMS", "android.permission.RECEIVE_SMS"));
        add(new PermDef("sys.call", "拨打电话", G_PRIV, 2, "直接拨号与读取通话状态").and("android.permission.CALL_PHONE", "android.permission.READ_PHONE_STATE"));
        add(new PermDef("sys.calllog", "通话记录", G_PRIV, 2, "读取通话记录").and("android.permission.READ_CALL_LOG"));
        add(new PermDef("sys.calendar", "日历", G_PRIV, 1, "读取与写入日历事件").and("android.permission.READ_CALENDAR", "android.permission.WRITE_CALENDAR"));
        add(new PermDef("sys.sensors", "身体传感器", G_PRIV, 1, "读取心率等身体数据").and("android.permission.BODY_SENSORS"));
        add(new PermDef("sys.activity", "活动识别", G_PRIV, 1, "识别走路、跑步等运动状态").and("android.permission.ACTIVITY_RECOGNITION"));
        add(new PermDef("sys.accounts", "账户列表", G_PRIV, 2, "读取设备上的账户信息").and("android.permission.GET_ACCOUNTS"));

        add(new PermDef("cap.ui", "界面与通知", G_UI, 0, "弹出提示、对话框、发送通知").and("android.permission.POST_NOTIFICATIONS"));
        add(new PermDef("cap.clip_read", "读取剪贴板", G_UI, 1, "读取剪贴板里的内容"));
        add(new PermDef("cap.clip_write", "写入剪贴板", G_UI, 0, "把文本复制到剪贴板"));
        add(new PermDef("cap.vibrate", "震动", G_UI, 0, "触发震动反馈").and("android.permission.VIBRATE"));
        add(new PermDef("cap.screen", "屏幕信息", G_UI, 0, "读取分辨率、亮度、方向、深色模式"));
        add(new PermDef("cap.statusbar", "展开状态栏", G_UI, 1, "拉下通知栏").and("android.permission.EXPAND_STATUS_BAR"));
        add(new PermDef("cap.shortcut", "创建快捷方式", G_UI, 1, "把快程序添加到桌面，点图标直接打开"));
        add(new PermDef("cap.camera", "拍照读图", G_PRIV, 2, "调起系统相机拍照并拿到图片文件").and("android.permission.CAMERA"));
        add(new PermDef("cap.record", "读取屏幕", G_PRIV, 3, "通过系统录屏授权抓取当前屏幕画面"));
        add(new PermDef("cap.a11y", "无障碍操作", G_SYS, 3, "模拟返回/主页/点击/输入，读取界面文字").sp("accessibility"));

        add(new PermDef("cap.shell_app", "命令·应用身份", G_ROOT, 2, "以普通应用 uid 执行 shell 命令"));
        add(new PermDef("cap.shell_shell", "命令·Shell 身份", G_ROOT, 3, "通过 Shizuku/Shevery 以 shell 身份执行命令").pv("shizuku"));
        add(new PermDef("cap.shell_root", "命令·Root 身份", G_ROOT, 3, "通过 su 以 root 身份执行命令").pv("root"));
        add(new PermDef("cap.pkg_priv", "特权应用操作", G_ROOT, 3, "静默安装卸载、禁用组件、授予权限").pv("any"));
        add(new PermDef("cap.vpn", "VPN 隧道", G_ROOT, 3, "创建并持有系统 VPN 隧道，读写原始数据包"));
    }

    private static void add(PermDef d) {
        ALL.add(d);
        MAP.put(d.key, d);
    }

    public static List<PermDef> all() {
        return new ArrayList<>(ALL);
    }

    public static int count() {
        return ALL.size();
    }

    public static List<String> groups() {
        return GROUPS;
    }

    public static List<PermDef> group(String g) {
        List<PermDef> out = new ArrayList<>();
        for (PermDef d : ALL) {
            if (d.group.equals(g)) {
                out.add(d);
            }
        }
        return out;
    }

    public static boolean basic(String key) {
        if (key == null) {
            return false;
        }
        PermDef d = byKey(key);
        if (d == null) {
            return false;
        }
        if (d.level <= 0) {
            return true;
        }
        return "cap.link".equals(key);
    }

    public static java.util.List<String> basicKeys() {
        java.util.List<String> out = new java.util.ArrayList<String>();
        for (PermDef d : all()) {
            if (basic(d.key)) {
                out.add(d.key);
            }
        }
        return out;
    }

    public static PermDef byKey(String k) {
        return MAP.get(k);
    }

    public static List<String> androidDangerous() {
        List<String> out = new ArrayList<>();
        for (PermDef d : ALL) {
            if (d.android == null) {
                continue;
            }
            for (String a : d.android) {
                if (a.equals("android.permission.READ_MEDIA_IMAGES") || a.equals("android.permission.READ_MEDIA_VIDEO") || a.equals("android.permission.READ_MEDIA_AUDIO")) {
                    continue;
                }
                if (!out.contains(a)) {
                    out.add(a);
                }
            }
        }
        return out;
    }
}
