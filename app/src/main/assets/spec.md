# 快程序规范 kqp/1（框架 2.19.0）

蜥蜴快程序框架（Lizard Quick Program Framework）是一个运行快程序的宿主：快程序以压缩包形式安装，运行在框架提供的容器里，所有能力都要先经过框架的权限中心。

## 0. 2.19.0 变更摘要

- 程序侧存储初始化收口：`store()` 直接给出默认值副本，程序在 `load()` 完成前读数据不再拿到 null；`load()` 之前发生的保存会挂起，等加载完成后补写一次，不丢数据。kit 系 `settings` / `docStore` 同步修。
- 组件管理补齐：应用级冻结与解冻、卸载、AppOps 列表逐项切换、共享库查看、运行中筛选，以及列表长按多选后批量停用 / 启用 / 停止运行。
- 云端同步加固：请求失败与 5xx 自动重试三次；上传前比对云端备份时间戳，发现别处更新则先提示再决定是否覆盖；下载后按云端记录的长度校验完整性。
- 内置源索引与包内 manifest 增加内存缓存，重复进入应用源页不再重复解析 70 多个压缩包。
- 官方程序集 70 → 72，新增白噪音与记账本。

## 0.1 2.18.0 变更摘要

- 应用源支持整源批量安装：官方源与自填源卡片上都有「安装全部 N」，只装未装的项，可中途取消，失败项逐条列出原因。
- 快程序启动页面改为包内扫描选择：自动列出包内全部 `.html` 页面并标注默认入口，另有「恢复默认」；外部程序仍填网址。
- 通知升级为带交互的本机通知：分程序独立通道、优先级、常驻、进度、大文本、正文点击回到程序、按钮回传、输入框回传（`ui.notify` / `ui.notify.pending` / `ui.notify.cancel`）。
- 新增常驻巡检 `KqBeat`：每 15 分钟检查一次「常驻 + 允许自启动」的程序，掉线自动拉起；通知回应时若程序未运行也会拉起并把事件留给它。
- 官方程序集扩到 70 款，新增摩斯电码、幸运转盘、分账助手、屏幕尺子。
- 修复 kit 系程序图表容器兼容（容器节点自动补 canvas），脚本异常提示条改为最多三行、不再挤成一行省略。

## 0.1 2.16.0 变更摘要

- 官方程序集扩到 66 款，新增呼吸训练、平板支撑、决策骰子、标识生成。
- 内置来源改为「按实际包扫描」，索引只作补充，往 assets/official/pkgs 放包即出现在列表。
- 存储页每行显示最近写入时间，并可对单个程序做数据自检。
- 官方自动对齐只在非计费网络、非低电时进行。
- file.* 与 kv.* 数据域独立成 runtime/api/DataApi，接口总数保持 84。

## 0.1 2.15.0 变更摘要

- **官方程序集 62 款**：新增菜谱、热量记录、生日提醒、用药提醒、渐变生成、配色方案、Cron 解析、URL 解析、随机抽签、几何计算、数独，分类补上「设计」。
- **桥在脚本执行前就位**：宿主返回 HTML 时把 `window.kq` 内联通入 `<head>`，模块脚本第一行就能调用，不再依赖页面加载完成后的注入时机。
- **程序侧保存改为并行双写**：`kv.set` 与 `file.write` 同时进行，任一成功即视为保存成功；桥等待最长 6 秒，超时按失败处理并提示，不再把「调用不到桥」当成写成功。
- **私有目录恒可用**：`cap.file_app` 属框架内能力，不经系统权限判定，本程序数据目录读写始终可用。
- **存储可查**：存储管理页按程序列出数据大小、键值条数与缓存大小，保存失败会同时写警告日志并弹提示。
- **应用源可搜索筛选**：全部 / 可更新 / 已安装三项切换，搜索覆盖名称、标识、分类与说明。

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
| `entry` | string | 是（有 `url` 时可省） | web 填入口 html 路径或 `http(s)://` 网址；native 填入口类全名 |
| `url` | string | 否 | 网址型快程序的主页面，`http(s)://` 开头；填了它就不再要求包内有 html |
| `ui` | boolean | 否 | 默认 `true`；填 `false` 表示无界面程序，由框架的后台服务承载，不进容器 |
| `inject` | string | 否 | 一段 JS，页面每次加载完成后在本程序页面内执行 |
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

无界面 + 网址型的组合示例（一个只做后台轮询、但带一个设置页面的插件）：

```json
{
  "spec": "kqp/1",
  "id": "com.tyxy.poller",
  "name": "后台轮询器",
  "version": "1.0.0",
  "versionCode": 1,
  "type": "web",
  "ui": false,
  "url": "https://example.com/panel",
  "inject": "document.body && (document.body.dataset.kq='1')",
  "permissions": ["cap.net", "cap.file_app"],
  "minHost": 1
}
```

`ui: false` 的程序不显示窗口，写页面也没人看；它的价值在于 `window.kq` / `KqContext.call` 那条通道——别的程序用 `program.open` 拉起它，它就能在后台持续干活。需要给用户看东西时，请在同一个包里另写一个有界面的程序，或者把状态推到通知（`sys.notify`）。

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
| `kq.notify(title,text)` | 字符串简写，等价 `ui.notify` 的 title/text | - | `cap.ui` |
| `kq.call('ui.notify',opt)` | 见「5.1 通知」 | - | `cap.ui` |
| `kq.call('ui.notify.pending')` | - | `{event}` 取走一条通知回应 | `cap.ui` |
| `kq.call('ui.notify.cancel',{id})` | id 与发通知时一致 | - | `cap.ui` |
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

### 5.1 通知（ui.notify）

```js
await kq.call('ui.notify', {
  id: 'msg-1',
  title: '新消息',
  text: '阿狸：晚上一起吃饭吗',
  priority: 'high',
  ongoing: true,
  progress: 40,
  big: true,
  input: { id: 'reply', label: '回复', placeholder: '输入内容' },
  actions: [{ id: 'ok', label: '收到' }, { id: 'later', label: '稍后', text: '稍后提醒' }]
});
```

| 字段 | 说明 |
| --- | --- |
| `id` | 同一 id 覆盖同一条通知；不同 id 各自独立 |
| `title` / `text` | 标题缺省用程序名，`text` 超过 60 字自动转大文本 |
| `priority` | `high` / `low`，决定通道重要级与是否显示角标 |
| `ongoing` | 常驻通知，不可左右划掉，需 `ui.notify.cancel` 撤销 |
| `progress` | `0-100` 显示进度条，传 `-1` 显示不定进度 |
| `when` | 自定义时间戳，缺省为发送时刻 |
| `input` | 通知上的输入框，用户提交后由 `ui.notify.pending` 取回 |
| `actions` | 通知上的按钮，`text` 字段表示点了就把这段文字作为回传内容 |

每个程序使用独立通知通道 `kq_<程序 id>`，可在系统设置里单独调开关与声音；通知的正文点击会直接回到该程序。

程序接收回应两种方式：监听 `window.kqNotify(ev)`（框架在程序存活时直接投递，`ev` 为 `{pkg,action,text,at}`），或轮询 `ui.notify.pending` 取走未读的一条。原生通知没有滑条控件，可交互控件是按钮与输入框，数值调节请在程序界面内完成。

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

`ui: false` 的原生程序同样可以存在：框架不建 Activity，而是把入口类实例化在后台服务里，只调 `onCreate / onResume / onPause / onDestroy`，`onCreate` 返回的 View 不会被挂到任何窗口。这类程序适合做纯逻辑的插件，不要在 `onCreate` 里做必须依附窗口的事（例如 `Dialog.show`、`requestFocus`）。

## 7. 运行与安全边界

- Web 快程序只能读自己安装目录里的静态资源，禁止 `file://` 直接访问磁盘。
- 私有目录按 `id` 隔离，删掉快程序时数据目录一并删除。
- 框架不联网、不上传任何数据，日志只存在本机 SQLite。
- 特权通道（Root / Shizuku / Dhizuku）只用于「命令执行」与设备所有者类权限，普通权限仍逐项授权。
- 无障碍通道是一个真实的 `AccessibilityService`（快程序无障碍通道），必须在系统设置里手动开启；开启后仍要按快程序逐项放行 `cap.a11y`。
- 读取屏幕使用系统 `MediaProjection`，每次都要经过系统授权弹窗，抓一帧就结束，不会长期后台录屏。
- 快捷方式由系统桌面确认添加，框架只发起请求。
- 签名是自研对称签名（HMAC-SHA256 覆盖全部文件与关键字段）：算不对的包直接拒绝安装；已签名程序的更新必须同签名，换签名会弹「可能是盗版/魔改/病毒」并可选卸载重装。签名机制、密钥替换与它的能力边界见《05-签名与发布》。
- 后台策略、隐藏、进入密码、程序账号、启动页、隐私密码都保存在**框架**的本地设置里（`kq.db` 的 `kv` 表），快程序既读不到也改不了；密码只存「盐 + SHA-256」，框架自身也拿不回原文。
- 隐藏与密码只是界面层的门禁，程序文件没有被加密。能拿到手机文件系统的人仍然可以直接读文件，别把真正的机密只放在 `app` 档里当成加密存储。
- 使用统计只记录「进入前台到离开」的时间段，单段超过 6 小时视为误记不计；数据只在本机。
- 内存页能如实清掉的只有本框架与各快程序的缓存；其它应用的内存归系统管，框架只做「结束后台无界面程序 + 请求系统回收」，不会假装清了多少。
