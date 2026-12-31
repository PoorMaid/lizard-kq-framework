# 蜥蜴快程序框架 Lizard Quick Program Framework

自研安卓快程序宿主：像小程序一样安装、运行、授权、卸载，所有能力都收口在一套权限系统里。

- 包名：`com.tyxy.kuai`
- 版本：2.16.0（versionCode 30060）
- minSdk 24 / targetSdk 34
- 纯系统 API 实现，无 AndroidX、无第三方运行时

## 能力

1. 快程序安装器：`.kqpg`（zip + manifest.json）导入、校验、升级、卸载，私有目录按 id 隔离。
2. 权限中心：56 项权限（系统权限 + 框架能力 + 系统设置页 + 特权通道），宿主统一申请 + 每个快程序单独开关 + 权限矩阵自检 + 运行日志。
3. 双运行时：`web`（WebView + `window.kq` JS API，沙箱隔离）与 `native`（classes.dex + `IKqProgram`，全 API）。
4. 特权通道：Root（su）、Shizuku / Shevery（shell），通道自检与诊断。
5. VPN 隧道：宿主 VpnService，按程序分流、路由与 DNS 由快程序声明。
6. 运行管理：逐程序后台策略（智能 / 始终允许 / 禁止后台）、启用停用、隐藏与隐私中心、进入密码与账号、启动页指定、程序自启（`cap.boot`）、使用统计（占比 / 7 日 / 时段分布）。
7. 开发与诊断：76 个统一接口（`perm.state` 一次取回全部权限状态，`runtime.state` 读后台运行快照）、按程序日志等级、崩溃归档、诊断报告、程序内调试面板。
8. 应用源与自愈：官方索引格式（多源 / 镜像 / SHA-256 / 版本比对 / 6 小时缓存），页面渲染进程崩溃自动重建、加载失败可重试错误页、证书失败拒绝加载；安装预检全入口统一。
9. 内置官方程序集：62 款官方程序随安装包提供，索引与包体在 APK 内，离线可安装升级，随框架版本同步更新；在线源与内置版本同步发布，可作为备用来源。
10. 互联与授权治理：`cap.link` + `program.link` / `linkable` / `info` / `args` 程序互相打开并传参（64KB 上限、来源可查）；高危权限闲置自动收回（默认 14 天、可关闭、可调期限）；单程序与全局一键撤销；`perm.levels` 供程序自绘授权面板。
11. 云备份与同步：填 GitHub 令牌即自动建私有仓库，整机或单程序上传、拉取，恢复支持增量（默认）与覆盖，自动上传可开关与调间隔。
12. 界面：极光动态背景 + 玻璃卡片 + 自绘开关/导航/图标，全部代码绘制。

## 目录

```
app/src/main/java/com/tyxy/kuai/
├── KqApp.java                 应用入口
├── MainActivity.java          主壳（首页/权限/安装/我的）
├── DetailActivity.java        快程序详情与权限矩阵
├── PermActivity.java          权限矩阵（按权限看程序）
├── PrivActivity.java          特权通道
├── SpecActivity.java          规范与开发文档
├── data/                      Db、Spec、Parser、Installer、Source、Store、DevKit、Auth、Recover、Cloud
├── perm/                      权限定义、宿主授权、按程序授权
├── priv/                      Root / Shizuku 通道与命令执行
├── runtime/                   Web / 原生运行时、JS 桥、API 实现
├── service/                   VpnService、FileProvider、设备管理员
└── ui/                        极光、玻璃、开关、导航、组件库
sdk/src/com/tyxy/kuai/sdk/     原生快程序 SDK（IKqProgram / KqContext）
official/                      官方程序集工程（apps 源码 / base 原始包 / dist 重签包 / index.json）
samples/src/                   开发者模板与程序示例源码（web ×5 + native ×1）
scripts/build.sh               SDK 直编脚本（无需 Gradle）
scripts/make-samples.sh        示例打包脚本
scripts/make-devkit.sh         开发套件打包脚本
scripts/make-set.sh            应用集打包脚本
scripts/gen-apis.py            接口清单生成脚本
scripts/gen-official.py        官方程序集源生成脚本
```

## 构建

```bash
# 需要 JDK 17、Android build-tools 34、platform 34
SDK=/path/to/sdk bash scripts/build.sh        # 产出 build/kq-unsigned-final.apk
bash scripts/make-devkit.sh                    # 组装开发套件
bash scripts/make-samples.sh                  # 产出 dist/samples/*.kqpg（依赖 build/classes）
bash scripts/make-set.sh                      # 产出 dist/应用集-官方程序集.zip
```

也可用仓库内的 `.github/workflows/build.yml` 在 GitHub Actions 上构建（自动装 SDK 34）。

## 规范

见 `app/src/main/assets/spec.md`（应用内「安装 → 查看快程序规范」同源）。
