# 蜥蜴快程序框架 Lizard Quick Program Framework

安卓上的快程序宿主。快程序以 `.kqpg` 压缩包安装，跑在框架统一的容器里，所有能力都要先经过框架的权限中心逐项放行。

## 它能做什么

- 装任意快程序：网页型（WebView 承载，虚拟域名 `https://kq.local/`）与原生型（包内 `classes.dex` + `IKqProgram` 入口）
- 双层权限：框架本体先向系统申请 51 项系统权限，再对每个快程序单独开关 54 项权限；宿主没给，子程序该项直接不可授权
- 特权通道：Root / Shizuku / Dhizuku，三套都有可见申请入口与实时状态
- 无障碍：真实 `AccessibilityService`（快程序无障碍通道），可返回、主页、点击、输入、导出界面树
- 读屏：`MediaProjection` 前台服务抓帧，一次一帧
- 相册相机、创建快捷方式、VPN 隧道、文件 Provider、设备管理员
- UI：自绘玻璃拟态 + 极光背景 + 逐项动画，不依赖 AndroidX / Compose

## 目录

```
app/src/main/java/com/tyxy/kuai/     框架源码
app/src/main/assets/spec.md          快程序规范 kqp/1
app/src/main/assets/dev.md           开发指南
app/src/main/assets/samples/         内置示例包
samples/src/                         示例快程序源码（term / files / apps / notes / browser / sys）
sdk/src/                             原生快程序 SDK（IKqProgram / KqContext）
scripts/build.sh                     手工构建：aapt2 + javac + d8 + zipalign + apksigner
scripts/make-samples.sh              打包示例快程序
```

## 下载

最新安装包、示例快程序与示例合集都在 [Releases](https://github.com/PoorMaid/lizard-kq-framework/releases)，每次版本都会先发 Release 再交付。

## 构建

需要 JDK 17、Android SDK（build-tools 34、platform android-34）。

```
SDK=/path/to/sdk JDK=/path/to/jdk scripts/build.sh
```

产物在 `build/kq-unsigned-final.apk`。不依赖 Gradle，脚本里自动适配路径。

## 内置示例

| 包 | 说明 |
| --- | --- |
| 系统管理台 `com.tyxy.kq.sys` | 靠 Dhizuku 设备所有者权限改系统设置、管应用、授权限、跑命令 |
| 终端 `com.tyxy.kq.term` | Root / Shizuku / 应用身份执行命令 |
| 文件管家 `com.tyxy.kq.files` | 浏览读写私有目录与共享存储 |
| 应用管理 `com.tyxy.kq.apps` | 列出应用、强停、卸载 |
| 便签 `com.tyxy.kq.notes` | 本地存储演示 |
| 浏览器 `com.tyxy.kq.browser` | 原生快程序，多标签 WebView |

## 快程序规范

`app/src/main/assets/spec.md` 是正本，包含 `manifest.json` 全字段、54 项权限表、`window.kq` 全部接口与打包要求。

## 许可

自研项目，代码仅供学习与个人使用。
