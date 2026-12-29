# 打包与开发指南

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
