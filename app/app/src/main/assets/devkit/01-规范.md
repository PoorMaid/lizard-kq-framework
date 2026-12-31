# 快程序规范 kqp/1（框架 2.7.0）

蜥蜴快程序框架（Lizard Quick Program Framework）是一个运行快程序的宿主：快程序以压缩包形式安装，运行在框架提供的容器里，所有能力都要先经过框架的权限中心。

## 0. 2.7.0 变更摘要

- **渐进渲染**：权限中心、权限矩阵不再一次性阻塞等待全部状态，进入即出骨架，检测到一项显示一项，顶部实时给出 `已检测 n/总数`；同一份状态只检测一次，页面之间共享。
- **状态快照**：`perm.Snap` 统一承接宿主权限状态，20 秒内复用、跨页共享；外部设置变化导致的授权增减会写入运行日志（`perm:<key>`，动作 `grant` / `revoke`），便于追溯。
- **启动预热**：框架启动后 0.7 秒在后台预热一次状态，进入权限页即可直接看到结果。
- **文案统一为产品口径**：安装页、示例程序集、开发者区、特权说明、异常提示全部改为面向使用者的中性表述，不再出现仅对特定使用者有意义的内容。
- **异常文案本地化**：系统设置页缺失、权限被拒、服务断开等异常统一为中文说明，不再向界面输出英文异常原文。

## 0.1 2.6.0 变更摘要

- **页面自愈**：网页程序的渲染进程被系统杀掉或崩溃时，框架自动重建页面（同一页面最多 2 次），并把崩溃写进运行日志；主文档加载失败显示可重试的错误页，证书校验失败的站点直接拒绝加载，不再留一片白屏。
- **官方应用源**：新增应用源（索引 JSON）。一个来源列出多个程序，字段包括 `pkg`、`name`、`version`、`vcode`、`size`、`sha256`、`url`、`mirror`、`category`、`note`。框架比对已装版本，下载后先校验 SHA-256 与大小，多地址依次回退，索引本地缓存 6 小时，拉取失败时回落到上次缓存。
- **运行状态中心**：一个页面看全部后台快程序——运行时长、启动时刻、后台策略，可单独停止或全部停止，并直接跳到该程序的运行日志。
- **安装流程统一**：文件、链接、应用源、应用集共用同一套预检（签名状态、版本、声明权限数量、大小），开发者不需要为不同入口写不同提示。
- **接口扩到 71 个**：新增 `program.bg`（按 id 启动或停止无界面程序的后台实例，启动需要该程序的 `cap.boot`）与 `runtime.state`（后台运行快照）。
- **收口与清理**：`Installer.installUrl` 复用 `stageUrl`，下载只留一份实现；清零使用统计时同时清理历史小时桶；`Db` 增加按键与前缀删除。

## 0.2 2.5.0 变更摘要

- **无界面程序可并发**：框架后台服务改为多实例宿主，多个 `ui:false` 程序可以同时常驻，互不挤占；常驻通知合并显示「N 个无界面快程序在后台运行」，并提供「全部停止」。
- **开机自启与随框架自启**：新增程序级权限 `cap.boot`（程序自启动）。开启后，设备开机完成或用户打开本框架时，符合条件的无界面程序会自动转入后台。已停用、已隐藏、未授予 `cap.boot` 的程序不会被拉起。
- **统计口径固定为框架内快程序**：使用情况只统计本框架内的快程序在前台的时间，不再读取系统应用数据；新增「今日时段分布」按小时展示集中使用时段。
- **日志体系**：日志支持按程序单独设定等级（跟随全局 / 调试 / 信息 / 警告 / 错误），落库改为异步批量写入，不再占用界面线程；`log.write`、`log.tail`、`log.clear` 与调试面板沿用。
- **崩溃归档**：未捕获异常按时间归档到 `files/crash/`（最多 20 份，含线程名、设备信息、完整堆栈与原因链），框架不再只保留一份崩溃文本。
- **诊断报告**：一键汇总设备、特权通道、权限矩阵、程序清单、崩溃归档与最近错误，可复制或导出为文本，供开发者排查。
- **权限矩阵自检**：新增 `perm/Matrix`，把 55 项权限按「系统权限 / 系统设置页 / 特权通道 / 框架能力」归类并核对清单声明；新增综合接口 `perm.state` 一次返回全部权限的机制与授予状态。

## 0.3 2.4.0 变更摘要

- **无界面快程序**：manifest 新增 `ui: false`。这类程序没有窗口，由框架以后台前台服务承载，适合插件、常驻服务、被别的程序调用的工具；用户在列表里点它只是把它转到后台并弹一条常驻通知，通知上可以直接停止。
- **网址型快程序**：`url` 字段（或 `entry` 直接写 `http(s)://…`）声明一个外部网址，框架直接把该网址当作主页面加载，不再要求包内有 html；这类程序仍然可以调 `window.kq`。
- **页面注入**：manifest 新增 `inject`（一段 JS 字符串），每次页面加载完成后在该程序自己的页面里执行，用来补齐第三方站点没有的能力。
- **后台策略按程序分档**：智能（默认，切后台保活 5 分钟）、始终允许、禁止后台，三档写在本机设置里，程序自己改不了。
- **启动页可指定**：可以给某个程序指定启动时直接进入的页面（包内相对路径或外部网址），相当于绕开它的开屏页。
- **逐程序进入密码与账号**：可给单个程序设进入密码，或要求账号 + 密码登录；两者都只存加盐哈希。另有「隐私密码」，进隐私中心要验。
- **隐藏**：程序可从列表隐藏，只在「我的 → 隐私中心」里能看到并恢复，搜索也搜不到。
- **使用统计**：按程序记录前台时长，提供占比饼图、最近 7 天条形图与明细；另有「系统应用」页读取系统使用情况（需系统授权）。
- **数据与存储三分**：程序本体（解压目录，不可清理，只能卸载）/ 私有数据（`app` 档，随「清除数据」一起清）/ 缓存（`cache` 档，可单独清）。
- **内存与清理页**：展示系统内存、框架与各程序缓存占用，一键清缓存并尽力整理后台。

## 0.4 2.3.0 变更摘要

- **每程序一个虚拟域名**：网页程序从统一 `https://kq.local/` 改为 `https://<程序 id 改写>.kq.local/`（id 小写、非 `a-z0-9` 变 `-`，开头是 `-` 就补 `app`）。cookie、localStorage、IndexedDB 按域隔离，两个程序不会互相覆盖；老的 `https://kq.local/…` 跳转时自动换到新域。
- **页面里能选文件、也能下载**：`<input type="file">` 可用（框架接了系统文件选择器，多选也行）；`<a download>` 指向自己目录的文件会复制到手机公共存储根并提示保存路径，重名加 `1_` 前缀，不覆盖用户旧文件。
- **数据配额**：每个程序的 `app` 数据目录上限 256MB，写满报「程序数据空间已满（上限 256MB），请先清理数据」；新增 `file.size`（`kq.quota()`）查询 `{size,app,quota,free}`。
- **写入更安全**：单次写入上限 32MB（超了按 8MB 一片 `append:true` 接着写）；覆盖写改为先写 `xxx.kqtmp` 再改名，进程被杀不会留下半个坏文件；`shared` 与 `append` 不受 256MB 配额限制。
- **清数据连网页存储一起清**：卸载、清除数据、清理缓存都会清掉该程序域下的 localStorage / sessionStorage 与 `cache/pg/<包名>`，正式存档要放在 `app` 档文件里。
- **签名降级只警告不拦死**：已装版本有签名、新包没签名时提示「继续更新会失去签名校验保护」，用户点「仍然更新」即可；签名对不上的包仍然拦下。

## 0.5 1.6.0 起的新约定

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
