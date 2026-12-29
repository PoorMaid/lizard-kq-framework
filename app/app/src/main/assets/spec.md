# 快程序规范 kqp/1（框架 2.3.0）

蜥蜴快程序框架（Lizard Quick Program Framework）是一个运行快程序的宿主：快程序以压缩包形式安装，运行在框架提供的容器里，所有能力都要先经过框架的权限中心。

## 0. 2.3.0 变更摘要

- **每程序一个虚拟域名**：网页程序从统一 `https://kq.local/` 改为 `https://<程序 id 改写>.kq.local/`（id 小写、非 `a-z0-9` 变 `-`，开头是 `-` 就补 `app`）。cookie、localStorage、IndexedDB 按域隔离，两个程序不会互相覆盖；老的 `https://kq.local/…` 跳转时自动换到新域。
- **页面里能选文件、也能下载**：`<input type="file">` 可用（框架接了系统文件选择器，多选也行）；`<a download>` 指向自己目录的文件会复制到手机公共存储根并提示保存路径，重名加 `1_` 前缀，不覆盖用户旧文件。
- **数据配额**：每个程序的 `app` 数据目录上限 256MB，写满报「程序数据空间已满（上限 256MB），请先清理数据」；新增 `file.size`（`kq.quota()`）查询 `{size,app,quota,free}`。
- **写入更安全**：单次写入上限 32MB（超了按 8MB 一片 `append:true` 接着写）；覆盖写改为先写 `xxx.kqtmp` 再改名，进程被杀不会留下半个坏文件；`shared` 与 `append` 不受 256MB 配额限制。
- **清数据连网页存储一起清**：卸载、清除数据、清理缓存都会清掉该程序域下的 localStorage / sessionStorage 与 `cache/pg/<包名>`，正式存档要放在 `app` 档文件里。
- **签名降级只警告不拦死**：已装版本有签名、新包没签名时提示「继续更新会失去签名校验保护」，用户点「仍然更新」即可；签名对不上的包仍然拦下。

## 0.1 1.6.0 起的新约定

- **双层权限仍然成立且更严格**：宿主没有从系统拿到的权限，快程序这边一律无法开启；授予框架本体的权限和授予每个快程序的权限是两套独立记录，互不代签。
- **一键 = 信任此应用**：详情页的「信任此应用 · 全部权限一键给」不看 manifest 声明，把宿主已持有的全部权限一次性授给该程序；之后宿主再补上某项权限，该程序也自动获得。详情页会显示「信任中」标记，「全部关闭」会同时取消信任。
- **按权限反查**：权限中心点任意一条权限，可以勾选「这一项给哪些快程序」，这是按权限维度的批量授权。
- **本程序的提权通道**：详情页独立卡片列出 Root / Shizuku / Dhizuku 三条通道的宿主状态与本程序开关，可一键把提权能力授给当前程序。
- **渲染兜底**：宿主页面渲染失败不再闪退，会显示错误卡并可重试；连续两次异常启动会自动进入稳定模式（关掉部分动画与模糊）。
- **数据管理**：详情页可查看数据占用、清除数据、导出数据、导出 .kqpg；安装页支持从链接安装；我的页可检查更新。
- **开发套件**：安装页可以「导出完整开发套件」，用系统文件选择器挑一个目录，框架会把教程、manifest 规范、接口大全、常见问题、web/native 两个模板工程、六个官方示例源码和编译用的 kq-sdk.jar 打成一个 zip 写进去。拿到这个 zip 就能独立开发，不必再回来要文件。
- **安装预检**：导入包或从链接安装时，先解析 manifest 并列出名称、标识、版本、类型、体积、声明权限数与高危项数，确认后才真正解包。
- **原生接口补齐**：`dev.*` 一整套设备能力接口（网络状态、WiFi、蓝牙、定位、传感器、账户、日历、联系人、短信、拨号、通话记录、使用情况、壁纸、唤醒锁、闹钟、日志、系统设置、NFC、悬浮窗、锁屏、屏幕信息、开机状态）全部可用，权限见接口大全。
- **程序互调**：`program.open {id, arg}` 可直接拉起另一个快程序并把参数传进去，被调方用 `app.info().arg` 或 `kq.launchArg()` 读取。
- **崩溃可见**：崩溃写入沙盒内 crash.txt，并在「我的 → 崩溃记录」里可直接查看与清空。

## 1. 包格式

`.kqpg` 就是一个普通 zip（扩展名也可用 `.zip`），根目录必须包含 `manifest.json`：

```
我的快程序.kqpg
├── manifest.json        必需，UTF-8 JSON
├── res/icon.png         图标，manifest.icon 指向这里
├── www/index.html       入口页面（type=web）
├── www/app.js           其它资源，随便放
└── classes.dex          原生快程序的代码（type=native）
```

- 不允许出现 `..` 或绝对路径，解包总大小上限 512MB。
- 图标建议 256×256 PNG，透明圆角自己画好。
- 装同一 id 更高 versionCode 的包视为升级，低版本会被拒绝。

## 2. manifest.json 字段

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `spec` | string | 是 | 规范版本，当前为 `kqp/1` |
| `id` | string | 是 | 唯一标识，字母开头，4-64 位字母/数字/下划线/点 |
| `name` | string | 是 | 显示名称，建议 ≤ 12 字 |
| `version` | string | 否 | 版本名，默认 1.0.0 |
| `versionCode` | int | 是 | 升级比较用，必须单调递增 |
| `author` | string | 否 | 作者 |
| `desc` | string | 否 | 一句话简介 |
| `category` | string | 否 | 分类标签，如 工具/效率 |
| `icon` | string | 否 | 图标在包内的相对路径 |
| `type` | string | 是 | `web` 或 `native` |
| `entry` | string | 是 | web 填入口 html 路径；native 填入口类全名 |
| `window` | object | 否 | `orientation` / `theme` / `immersive` |
| `permissions` | array | 否 | 声明需要的权限键，未声明的键不会被授予 |
| `suggest` | array | 否 | 安装后「按建议开启」使用的权限子集 |
| `minHost` | int | 否 | 需要的框架版本下限，当前为 1 |
| `homepage` | string | 否 | 程序主页 |
| `sig` | object | 否 | 签名，`{v:1,key:"kq1",h:"64位十六进制"}`。签了就锁签名更新，详见《05-签名与发布》 |

示例：

```json
{
  "spec": "kqp/1",
  "id": "com.tyxy.demo",
  "name": "我的快程序",
  "version": "1.0.0",
  "versionCode": 1,
  "author": "你的名字",
  "desc": "一句话介绍",
  "category": "工具",
  "icon": "res/icon.png",
  "type": "web",
  "entry": "www/index.html",
  "window": {"orientation": "portrait", "theme": "dark", "immersive": true},
  "permissions": ["cap.net", "cap.file_app", "cap.ui"],
  "suggest": ["cap.net"],
  "minHost": 1
}
```

## 3. 权限清单

权限分两层：**宿主先向系统申请**（系统权限），再**按快程序单独放行**（框架授权）。两层都打开，快程序才真正拿到能力。

- 普通：不涉及系统敏感能力，开启即可用。
- 敏感：涉及个人信息或系统状态，建议按需开启。
- 高危：可能影响其它应用或系统设置，开启前会二次确认。
- 特权：需要 Root 或 Shizuku，能力最大。

### 网络与通信

| 权限键 | 名称 | 级别 | 说明 |
| --- | --- | --- | --- |
| `cap.net` | 网络请求 | 普通 | 允许快程序发起 HTTP/HTTPS 请求并读取响应 |
| `cap.socket` | 原始套接字 | 敏感 | 允许建立 TCP/UDP 连接、自定义端口收发 |
| `cap.net_state` | 网络状态 | 普通 | 读取当前联网方式、IP、信号强度 |
| `sys.wifi` | WiFi 控制 | 敏感 | 读取 WiFi 名称、开关 WiFi、扫描热点 |
| `sys.bluetooth` | 蓝牙 | 敏感 | 扫描与连接蓝牙设备 |
| `sys.nfc` | NFC | 敏感 | 读写 NFC 标签 |

### 文件与存储

| 权限键 | 名称 | 级别 | 说明 |
| --- | --- | --- | --- |
| `cap.file_app` | 私有目录 | 普通 | 读写本快程序自己的数据目录，互相隔离 |
| `sys.storage` | 共享存储 | 敏感 | 读写手机公共存储中的文件与媒体 |
| `sys.storage_all` | 所有文件访问 | 高危 | 访问 Android/data、obb 等受限目录 |
| `cap.file_delete` | 删除文件 | 高危 | 删除共享存储中的文件与目录 |

### 应用管理

| 权限键 | 名称 | 级别 | 说明 |
| --- | --- | --- | --- |
| `cap.app_list` | 应用列表 | 敏感 | 读取已安装应用、包名、版本、图标 |
| `sys.install` | 安装应用 | 高危 | 调用系统安装器安装 APK 或快程序 |
| `cap.app_uninstall` | 卸载应用 | 高危 | 请求卸载其它应用 |
| `cap.app_stop` | 强行停止应用 | 高危 | 结束其它应用进程，需特权通道 |
| `sys.usage` | 使用情况 | 高危 | 读取应用使用时长与前台状态 |

### 设备与系统

| 权限键 | 名称 | 级别 | 说明 |
| --- | --- | --- | --- |
| `cap.sysinfo` | 系统信息 | 普通 | 机型、系统版本、CPU、内存、存储、电量 |
| `cap.settings` | 打开系统设置 | 普通 | 跳转到系统的设置页面 |
| `sys.write_settings` | 修改系统设置 | 高危 | 修改亮度、音量、息屏时间等系统参数 |
| `sys.overlay` | 悬浮窗 | 高危 | 在其他应用上层显示内容 |
| `sys.accessibility` | 无障碍服务 | 特权 | 启用系统的「快程序无障碍通道」服务 |
| `sys.device_admin` | 设备管理员 | 特权 | 锁屏、清空数据等设备管理能力 |
| `sys.alarm` | 精确闹钟 | 敏感 | 按时触发提醒与定时任务 |
| `sys.battery` | 忽略电池优化 | 敏感 | 后台长期保活不被系统清理 |
| `sys.boot` | 开机自启 | 敏感 | 设备开机后自动运行 |
| `sys.wallpaper` | 设置壁纸 | 敏感 | 更换桌面壁纸 |
| `cap.keepawake` | 保持唤醒 | 敏感 | 阻止设备休眠 |
| `sys.logs` | 读取日志 | 特权 | 读取系统 logcat 输出 |

### 隐私数据

| 权限键 | 名称 | 级别 | 说明 |
| --- | --- | --- | --- |
| `sys.camera` | 相机 | 高危 | 拍照与录像 |
| `sys.mic` | 麦克风 | 高危 | 录音与语音输入 |
| `sys.location` | 定位 | 高危 | 获取当前经纬度 |
| `sys.location_bg` | 后台定位 | 特权 | 应用不在前台时持续获取位置 |
| `sys.contacts` | 通讯录 | 高危 | 读取与修改联系人 |
| `sys.sms` | 短信 | 高危 | 读取与发送短信 |
| `sys.call` | 拨打电话 | 高危 | 直接拨号与读取通话状态 |
| `sys.calllog` | 通话记录 | 高危 | 读取通话记录 |
| `sys.calendar` | 日历 | 敏感 | 读取与写入日历事件 |
| `sys.sensors` | 身体传感器 | 敏感 | 读取心率等身体数据 |
| `sys.activity` | 活动识别 | 敏感 | 识别走路、跑步等运动状态 |
| `sys.accounts` | 账户列表 | 高危 | 读取设备上的账户信息 |

### 界面与交互

| 权限键 | 名称 | 级别 | 说明 |
| --- | --- | --- | --- |
| `cap.ui` | 界面与通知 | 普通 | 弹出提示、对话框、发送通知 |
| `cap.clip_read` | 读取剪贴板 | 敏感 | 读取剪贴板里的内容 |
| `cap.clip_write` | 写入剪贴板 | 普通 | 把文本复制到剪贴板 |
| `cap.vibrate` | 震动 | 普通 | 触发震动反馈 |
| `cap.screen` | 屏幕信息 | 普通 | 读取分辨率、亮度、方向、深色模式 |
| `cap.statusbar` | 展开状态栏 | 敏感 | 拉下通知栏 |
| `cap.shortcut` | 创建快捷方式 | 敏感 | 把快程序添加到桌面，点图标直接打开 |
| `cap.camera` | 拍照读图 | 高危 | 调起系统相机拍照并拿到图片文件 |
| `cap.record` | 读取屏幕 | 特权 | 通过系统录屏授权抓取当前屏幕画面 |
| `cap.a11y` | 无障碍操作 | 特权 | 模拟返回/主页/点击/输入，读取界面文字 |

### 特权通道

| 权限键 | 名称 | 级别 | 说明 |
| --- | --- | --- | --- |
| `cap.shell_app` | 命令·应用身份 | 高危 | 以普通应用 uid 执行 shell 命令 |
| `cap.shell_shell` | 命令·Shell 身份 | 特权 | 通过 Shizuku/Shevery 以 shell 身份执行命令 |
| `cap.shell_root` | 命令·Root 身份 | 特权 | 通过 su 以 root 身份执行命令 |
| `cap.pkg_priv` | 特权应用操作 | 特权 | 静默安装卸载、禁用组件、授予权限 |
| `cap.vpn` | VPN 隧道 | 特权 | 创建并持有系统 VPN 隧道，读写原始数据包 |

## 4. 权限调用规则

1. 快程序只能在 `permissions` 里声明过的键申请授权，声明之外的键即使被用户打开也不会生效。
2. 每次调用接口都会实时校验「快程序授权 + 宿主授权」，任意一层没开就抛错，错误会原样返回给快程序。
3. 用户随时可以在权限中心关闭某一项，关闭后下一次调用立即失效，无需重启。
4. 所有授权、拒绝、写文件、执行命令都会写入运行日志，可在「我的 - 运行日志」查看。

## 5. Web 快程序接口（window.kq）

Web 快程序运行在自己的虚拟域名 `https://<程序 id 改写>.kq.local/` 里（`https://kq.local/` 仍然兼容），框架注入 `window.kq`：

```js
const info = await kq.info();
const r = await kq.exec('id', 'root');
await kq.toast('你好');
const res = await kq.http('https://example.com/api', {method:'POST', body:'a=1'});
```

| 方法 | 参数 | 返回 | 所需权限 |
| --- | --- | --- | --- |
| `kq.info()` | - | 程序信息与已授权列表 | 无 |
| `kq.sys()` | - | 机型/系统/内存/特权状态 | `cap.sysinfo` |
| `kq.toast(text)` | string | - | `cap.ui` |
| `kq.notify(title,text)` | string | - | `cap.ui` |
| `kq.vibrate(ms)` | int | - | `cap.vibrate` |
| `kq.clip()` / `kq.clip(text)` | string | 剪贴板内容 | `cap.clip_read` / `cap.clip_write` |
| `kq.setting(target)` | wifi/蓝牙/app/display/sound/storage/battery/dev | - | `cap.settings` |
| `kq.list(path,scope)` | scope: app/shared | 目录项 | `cap.file_app` / `sys.storage` |
| `kq.read(path,scope)` | - | `{text,base64,size}` | 同上 |
| `kq.write(path,data,scope)` | - | - | 同上 |
| `kq.rm(path,scope)` | - | - | `cap.file_delete`（共享目录） |
| `kq.http(url,opt)` | method/headers/body/timeout | `{code,text,base64,headers}` | `cap.net` |
| `kq.socket(host,port,data)` | - | `{text,base64,size}` | `cap.socket` |
| `kq.apps(filter)` | - | 应用数组 | `cap.app_list` |
| `kq.call('app.stop',{pkg})` | - | `{code,out,err,via}` | `cap.app_stop` |
| `kq.call('app.uninstall',{pkg})` | - | - | `cap.app_uninstall` |
| `kq.exec(cmd,via)` | via: auto/root/shizuku/app | `{code,out,err,via}` | `cap.shell_*` |
| `kq.vpn(cfg)` | addr/routes/dns/mtu/allowed | `{fd,active}` | `cap.vpn` |
| `kq.sha256(text)` | - | hex | 无 |
| `kq.shortcut()` | - | `{msg}` 创建桌面快捷方式 | `cap.shortcut` |
| `kq.camera()` | - | `{path}` 拍照后的图片路径 | `cap.camera` + `sys.camera` |
| `kq.screen()` | - | `{path}` 当前屏幕截图路径 | `cap.record` |
| `kq.a11y()` | - | `{ready}` 无障碍通道是否已连接 | `cap.a11y` |
| `kq.back()` / `kq.home()` / `kq.recents()` / `kq.panel()` | - | `{ok}` 全局操作 | `cap.a11y` |
| `kq.click(text)` | string | `{ok}` 点击文字匹配的控件 | `cap.a11y` |
| `kq.input(text)` | string | `{ok}` 给当前输入框填字 | `cap.a11y` |
| `kq.ui()` | - | `{text}` 当前界面文字与坐标树 | `cap.a11y` |

所有方法都返回 Promise，失败时 reject 一个 `Error`，`e.data.err` 是框架给的中文原因。

## 6. 原生快程序

`type: native` 的快程序把代码打进 `classes.dex`，入口类实现 `com.tyxy.kuai.sdk.IKqProgram`：

```java
public class MyProgram implements IKqProgram {
    public View onCreate(Context c, KqContext k) {
        TextView t = new TextView(c);
        t.setText("Hello 快程序");
        return t;
    }
    public void onResume() {}
    public void onPause() {}
    public void onDestroy() {}
}
```

`KqContext` 提供 `exec`、`read`、`write`、`toast`、`call(api, json)` 等同步方法，内部走同一套权限校验。

原生快程序与宿主**同进程同权限**，可以直接调用完整 Android API，因此只应安装可信来源的包；Web 快程序才是隔离沙箱，推荐优先使用。

## 7. 运行与安全边界

- Web 快程序只能读自己安装目录里的静态资源，禁止 `file://` 直接访问磁盘。
- 私有目录按 `id` 隔离，删掉快程序时数据目录一并删除。
- 框架不联网、不上传任何数据，日志只存在本机 SQLite。
- 特权通道（Root / Shizuku / Dhizuku）只用于「命令执行」与设备所有者类权限，普通权限仍逐项授权。
- 无障碍通道是一个真实的 `AccessibilityService`（快程序无障碍通道），必须在系统设置里手动开启；开启后仍要按快程序逐项放行 `cap.a11y`。
- 读取屏幕使用系统 `MediaProjection`，每次都要经过系统授权弹窗，抓一帧就结束，不会长期后台录屏。
- 快捷方式由系统桌面确认添加，框架只发起请求。
- 签名是自研对称签名（HMAC-SHA256 覆盖全部文件与关键字段）：算不对的包直接拒绝安装；已签名程序的更新必须同签名，换签名会弹「可能是盗版/魔改/病毒」并可选卸载重装。签名机制、密钥替换与它的能力边界见《05-签名与发布》。
