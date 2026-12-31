# 打包与开发指南（框架 2.6.0）

框架「安装 → 导出完整开发套件」会写出一份自包含的 zip：教程、接口大全、模板工程、示例源码、kq-sdk.jar 都在里面。下面这份是速查版。

## 0. 线程规则（1.4.0 起强制）

原生快程序的入口在 **主线程** 被调用，`onCreate(Context, KqContext)` 可以直接创建 View、WebView、对话框。

- 不要在 `onCreate` 里做耗时操作，需要时自己开线程，回到主线程再改 UI。
- `kqContext.call()` 在主线程调用 `shell` / `http` / `socket` / `vpn` 这类阻塞接口会直接抛出异常（防止界面卡死与 ANR），这些调用请放到子线程。
- Web 型快程序不受影响，`kqNative.call` 本身返回 Promise。

## 1. 目录模板

```
my-app/
├── manifest.json
├── res/icon.png
└── www/index.html
```

打包（zip 根目录必须是 manifest.json 所在层）：

```bash
cd my-app && zip -r ../my-app.kqpg . -x ".*"
```

或直接：

```bash
zip -r my-app.kqpg manifest.json res www
```

## 2. 安装与调试

1. 把 `.kqpg` 传到手机，打开框架 →「安装」→「选择安装包」。
2. 安装后到「权限中心 → 按快程序授权」逐项打开需要的权限。
3. 运行后出错，去「程序详情 → 运行日志」看被拒绝的是哪一项权限。
4. 控制台输出会以 `console` 记录进日志，方便排查。

## 3. 原生快程序编译

```bash
javac -source 8 -target 8 -bootclasspath android.jar -cp kq-sdk.jar \
      -d out $(find src -name "*.java")
d8 --release --min-api 24 --lib android.jar --output dex $(find out -name "*.class")
```

把生成的 `dex/classes.dex` 放进包根目录，`manifest.json` 里 `type` 写 `native`、`entry` 写入口类全名。SDK 只提供接口，不要把 SDK 的 class 打进自己的 dex，否则会和宿主冲突。

## 4. 界面建议

- 快程序本体背景透明，框架的极光背景会透出来，玻璃卡片用 `rgba(255,255,255,.06)` + 1px 描边就很贴近宿主风格。
- 强调色：`#3BE3C2`（青）、`#7C7BFF`（紫）、`#FFB457`（橙）、`#FF5D7E`（红）。
- 字号：标题 15-18，正文 13，辅助 10-11.5。

## 5. 升级与回滚

- 升级必须提高 `versionCode`，同版本重装会覆盖安装目录并保留授权记录。
- 降级会被拒绝；要降级先卸载再装。
- 卸载会删除程序目录、数据目录与授权记录。

## 6. 常见错误

| 报错 | 原因 | 处理 |
| --- | --- | --- |
| 包内缺少 manifest.json | manifest 不在 zip 根目录 | 重新打包，检查层级 |
| 入口页面不存在 | entry 路径和实际文件不一致 | 核对大小写与路径 |
| 缺少 classes.dex | native 包没打包 dex | 用 d8 生成后放进根目录 |
| 未知权限 xxx | 权限键拼错 | 对照规范第 3 节 |
| 未对该快程序开启 | 只开了宿主权限 | 去权限中心给该程序单独打开 |
| 宿主未获得 | 框架本体没有系统权限 | 在权限中心点「一键申请危险权限」 |


## 无界面程序与后台运行（2.4.0）

`ui: false` 的程序没有窗口，框架用前台服务承载它，通知栏里会有一条常驻提示，点「停止」就结束。要点：

- 不要在 `onCreate` 里做依赖窗口的事（弹窗、拿焦点、量尺寸），返回的 View 会被丢弃。
- 它靠 `window.kq`／`KqContext.call` 干活，常见用法是定时读写文件、轮询网络、给别的程序供数据。
- 想让它被别的程序拉起：用 `program.open {id: "com.tyxy.poller"}`，框架会把参数写进 `kq.launchArg()` 再启动它。
- 后台策略由用户在「运行管理」里定，程序无法覆盖：**禁止后台**会在用户离开后立刻结束，**智能**最多再活 5 分钟，**始终允许**一直活着直到用户停止或系统回收。
- 没界面就别指望用户能点你：任何需要「让用户看见」的结果，请走 `sys.notify` 发通知，或在同一个包里再放一个有界面的程序。

## 开机自启与随框架自启（2.5.0）

无界面程序（`ui: false`）可以申请 `cap.boot`（程序自启动）。权限通过后，满足以下全部条件时框架会在两处自动拉起：设备开机完成（`BOOT_COMPLETED`），以及用户打开本框架时。

- 程序处于启用状态，且未被隐藏到隐私中心；
- 该程序已授予 `cap.boot`；
- 该程序为无界面程序（有界面程序不会自动弹出窗口）。

后台服务为多实例宿主，可以同时承载多个无界面程序；同一个程序重复启动会被忽略。通知栏合并显示正在后台运行的程序数量，并提供「全部停止」。程序停止时按「运行管理 → 后台策略」执行：始终允许常驻，智能在任务被划掉后结束，禁止后台立即结束。

```json
{
  "id": "com.example.watcher",
  "ui": false,
  "permissions": ["cap.boot", "cap.net"]
}
```

纪律：常驻程序要自己控制唤醒频率，避免频繁网络与定时任务；`cap.boot` 属于较高等级权限，只在确有必要时申请。

## 日志与诊断（2.5.0）

- 程序侧：`kq.log(level, text)` 写一条日志，`kq.logs(limit)` 读回最近记录；网页控制台的 `console.*` 会自动进入同一日志流。
- 等级：框架全局设置之外，每个程序可在「详情 → 运行管理 → 日志等级」单独覆盖，便于只放大某个程序的调试输出。
- 崩溃：未捕获异常会归档到框架私有目录 `files/crash/crash-<时间>.txt`，最多保留 20 份。
- 诊断：日志页的「诊断报告」汇总设备、特权通道、权限矩阵、程序清单、崩溃与最近错误，可复制或导出，用于提交问题。

## 应用源与安装校验（2.6.0）

应用源是一份静态 JSON，放在任意可访问的 https 地址即可，框架不做托管、不上传任何数据：

```json
{
  "name": "示例应用源",
  "updated": "2026-12-31",
  "items": [
    {
      "pkg": "com.example.demo",
      "name": "示例程序",
      "version": "1.0.0",
      "vcode": 1,
      "size": 184320,
      "sha256": "安装包的 SHA-256",
      "url": "https://example.com/demo.kqpg",
      "mirror": ["https://mirror.example.com/demo.kqpg"],
      "category": "工具",
      "note": "一句话说明"
    }
  ]
}
```

- `sha256` 与 `size` 填了就会校验；不填仍然会走签名预检，但少一层完整性保护，正式分发建议必填。
- `mirror` 是可选的备用地址，前一个地址失败、指纹不符或大小不符时自动换下一个。
- 索引本身有 2MB 上限、缓存 6 小时；拉取失败时使用上次缓存并在来源卡片上标注。
- 版本比较用 `vcode`：来源版本号更大显示「可更新」，相等显示「已是最新」，更小显示「已装（比来源新）」并禁用安装按钮。
- 开发阶段可以把索引放在本地 http 服务上（例如 `python3 -m http.server`），框架允许 http 来源。

## 页面自愈与错误页（2.6.0）

- 渲染进程崩溃（`onRenderProcessGone`）后，前台页面会自动重建并重新加载当前地址，同一页面最多重建 2 次；超过后展示错误页，提示去运行日志看原因。
- 主文档请求失败会显示「页面加载失败」页，带「重新加载」按钮；子资源（图片、脚本）失败只写日志，不打断页面。
- 证书校验失败一律拒绝加载并写 ERROR 日志，不提供「继续访问」开关，避免把用户的输入交给中间人。
- 内嵌页里的这些事件都能在「运行日志 → 来源 = web」里看到，定位白屏时先看这里。

## 后台与运行状态（2.6.0）

- `kq.bg(id, action)`：`action` 取 `start` / `stop` / `state`。`start` 只对无界面程序有效，且目标程序必须已授予 `cap.boot`；`stop` 随时可用；不传 id 时操作自己。
- `kq.running()`：返回 `{count, at, list:[{id, name, type, since, runningFor, bg, bgName}]}`，用于在程序里展示框架的后台运行情况。
- 用户在「我的 → 运行状态」可以看到同一份数据，并能单独停止。

## 网址型程序与页面注入（2.4.0）

- `url`（或 `entry` 直接写 `https://…`）让框架把外部站点当主页面，包内不必有 html；`manifest` 仍然要有 `id/name/versionCode/type`。
- 外部站点里也能用 `window.kq`，因为注入发生在框架自己的 WebView 里；但对方站点的 CSP、跨域限制照样生效，别指望在别人站上随便读它的 DOM 之外的资源。
- `inject` 是你唯一能改对方页面的机会：每次页面加载完成都会执行一次，包括 SPA 内部的整页刷新。写法上先判断元素在不在再改，别假设对方结构永远一样：

```json
"inject": "(()=>{const b=document.querySelector('.toolbar');if(!b)return;const x=document.createElement('button');x.textContent='存到本程序';x.onclick=()=>kq.file.write('app','save.json','1');b.appendChild(x)})()"
```

- 内嵌页里 `localStorage` 属于对方的域，框架管不到；要存自己的东西一律用 `kq.file.*` 写到 `app` 档。
- 想指定启动就进某一页（例如跳过开屏广告），让用户在详情页「运行管理 → 启动页面」里填；程序侧不需要任何改动。

## 新增接口（1.1.0）

| 接口 | 说明 | 权限 |
| --- | --- | --- |
| `kq.shortcut()` | 请求桌面添加本快程序的快捷方式 | `cap.shortcut` |
| `kq.camera()` | 调起系统相机拍照，返回 `{path}` | `cap.camera`、`sys.camera` |
| `kq.screen()` | 系统录屏授权后抓一帧，返回 `{path}` | `cap.record` |
| `kq.a11y()` / `kq.click()` / `kq.input()` / `kq.ui()` / `kq.back()` | 无障碍操作 | `cap.a11y` |

相机、读屏是异步接口：调用后框架会拉起系统界面，用户在系统里确认（或取消）后才 resolve / reject，不要在调用后立刻假设成功。

读屏截图保存到框架私有缓存 `cache/screen/shot-*.png`；Web 快程序可以调 `kq.screen(true)` 直接拿到 PNG 的 base64，用来在页面里预览。

## 数据放哪

| 位置 | 路径 | 说明 |
| --- | --- | --- |
| 私有数据 | `files/data/<包名>` | 正式数据，卸载快程序一起删 |
| 缓存 | `cache/pg/<包名>` | 缩略图、下载中间态，随时可被清 |
| 公共交换区 | `files/shared` | 多个快程序交换文件，避免绕外部存储权限 |
| 外部公共 | `shared` scope | 需要 `sys.storage`，用户可见 |

写文件时 `scope` 传对位置，别把临时文件塞进 `app`；`store.usage` 可以查自己占了多少。用户能在「我的 → 存储占用」里看到每个快程序的数据与缓存，并单独清理。
