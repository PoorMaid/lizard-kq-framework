# 附录A · 接口速查

一页看完所有接口：接口名、需要的权限、参数、返回。完整说明见 `03-接口大全.md`。

`—` 表示不需要权限。当前框架共 76 个接口。

| 接口 | 权限 | 参数 | 返回 |
|---|---|---|---|
| `program.open` | `cap.ui` | `id` 目标程序 id、`arg` 可选字符串 | `{ok:true}` |
| `program.list` | — | — | `{list:[{id,name,version,vcode,type,enabled,ui,hidden,bg,startUrl,running,autostart}]}` |
| `program.bg` | 目标 `cap.boot` | `id`、`action`（`start`/`stop`/`state`） | `{ok,id,running}` |
| `runtime.state` | — | — | `{count,at,list:[{id,name,type,since,runningFor,bg,bgName}]}` |
| `program.link` | `cap.link` | `target`、`data`（≤64KB）、`arg` | `{ok,pkg,name,bytes}` |
| `program.linkable` | — | — | `{count,list:[{pkg,name,type,ui,desc,self}]}` |
| `program.info` | — | `target` | `{pkg,name,version,type,ui,desc,hidden,enabled,running,perms,permCount}` |
| `program.args` | — | — | `{arg,data,from,at}` |
| `perm.levels` | — | — | `{count,list:[{key,name,group,level,mechanism,granted,host,usable}]}` |
| `perm.state` | — | — | `{count,list:[{key,name,group,level,mechanism,host,granted}]}` |
| `app.info` | — | — | `{id,name,appDir,dataDir,sharedDir,version,arg,perms:[{key,name,granted}]}` |
| `sys.info` | — | — | 见下 |
| `sys.apis` | — | — | `{apis:[...],count}` |
| `sys.erreport` | — | `msg` | `{ok:true}`（桥自动上报，见第十节） |
| `ui.toast` | `cap.ui` | `text` | `{}` |
| `ui.notify` | `cap.ui` | `title`、`text` | `{}` |
| `ui.vibrate` | `cap.vibrate` | `ms`（10–2000，默认 30） | `{}` |
| `ui.clip.get` | `cap.clip_read` | — | `{text}` |
| `ui.clip.set` | `cap.clip_write` | `text` | `{}` |
| `ui.statusbar` | `cap.statusbar` | — | `{}`（拉下通知栏） |
| `file.list` | `path`、`scope` | `{path,items:[{name,dir,size,time}]}` |
| `file.read` | `path`、`scope`、`offset`、`length`、`meta` | 见下 |
| `file.write` | `path`、`scope`、`data` 或 `base64`、`append` | `{}`（单次最多 32MB） |
| `file.delete` | `path`、`scope` | `{}`（`shared` 下另需 `cap.file_delete`） |
| `file.exists` | `path`、`scope` | `{exists}` |
| `file.size` | `path`、`scope` | `{path,exists,size,app,quota,free}`（每个程序 256MB 上限） |
| `file.mkdir` | `path`、`scope` | `{}` |
| `net.http` | `cap.net` | `url`、`method`（默认 GET）、`headers`、`body` 或 `base64`、`connectTimeout`（12000）、`timeout`（20000） | `{code,size,text,base64,headers}` |
| `net.socket` | `cap.socket` | `host`、`port`（80）、`data` 或 `base64`、`connectTimeout`（10000）、`timeout`（8000） | `{size,text,base64,localPort}` |
| `hash.sha256` | — | `text` | `{hex}` |
| `app.list` | `cap.app_list` | `filter` 关键字（匹配应用名或包名） | `[{pkg,name,version,vcode,system,enabled,uid}]` |
| `app.install` | `sys.install` | `path`（相对路径先当私有目录找，再当公共存储找） | `{}`，随后弹系统安装器 |
| `app.uninstall` | `cap.app_uninstall` | `pkg` | `{}`，随后弹系统卸载确认 |
| `app.stop` | `cap.app_stop` | `pkg` | `{code,out,err,via}` |
| `sys.open` | `cap.settings` | `target`：`wifi`/`bluetooth`/`app`/`display`/`sound`/`storage`/`battery`/`dev`/`home`，其它值开设置首页 | `{}` |
| `store.usage` | `cap.file_app` | — | `{data,cache,free}` 字节 |
| `sys.env` | — | — | `{android,sdk,abi,brand,model,webview,webviewVersion,webviewMajor,storage,allFiles,notif,overlay,install,battery,alarm,a11y,channel,freeMb,selinux,dark,admin,score,need[],warn[]}` |
| `log.write` | `cap.file_app` | `level` debug/info/warn/error、`text` | `{ok:true}` |
| `log.tail` | `cap.file_app` | `limit` 默认 100、`level` 最低级别、`q` 关键字 | `{rows:[{ts,time,level,source,pkg,text}],count}` |
| `log.clear` | `cap.file_app` | — | `{ok:true}`（只清本程序的） |
| `shell.exec` | `cap.shell_root` / `cap.shell_shell` / `cap.shell_app` | `cmd`、`via`（`auto`/`root`/`shizuku`/`dhizuku`/`app`）、`timeout`（20000） | `{code,out,err,via}` |
| `a11y.status` | `cap.a11y` | — | `{ready,service}` |
| `a11y.action` | `cap.a11y` | `what`：`back`(默认)/`home`/`recents`/`notifications`/`quicksettings`/`power`/`lock` | `{ok}` |
| `a11y.click` | `cap.a11y` | `text` 要点的文字 | `{ok}` |
| `a11y.input` | `cap.a11y` | `text` 要输入的文字 | `{ok}` |
| `a11y.dump` | `cap.a11y` | — | `{text}` 当前界面文字树 |
| `a11y.open` | `cap.a11y` | — | `{}`（跳无障碍设置页） |
| `camera.capture` | `cap.camera` + `sys.camera` | — | 异步：`{path}` 或 `{err}` |
| `screen.capture` | `cap.record` | `b64` 是否要 base64 | 异步：`{path}` 或 `{path,base64}` |
| `shortcut.add` | `cap.shortcut` | — | `{msg}` |
| `vpn.open` | `cap.vpn` | 隧道参数（随隧道实现而定） | 隧道状态对象 |
| `vpn.close` | `cap.vpn` | — | `{}` |
| `vpn.status` | — | — | 当前隧道状态 |
| `dev.net_state` | `cap.net_state` | — | `{type:wifi/mobile/ethernet/other/none, metered, online, wifiEnabled, ssid}` |
| `dev.wifi` | `sys.wifi` | `action`：`info`(默认)/`set`；`set` 时 `on` | info：`{enabled,scan:[{ssid,level,freq}]}`；set：`{ok,hint}` |
| `dev.bt` | `sys.bluetooth` | — | `{supported,enabled,bonded:[{name,mac}]}` |
| `dev.loc` | `sys.location` | — | `{ok,lat,lng,acc,ts}` 或 `{ok:false,hint}` |
| `dev.sensor` | `sys.sensors` | `action`：`list`(默认)/`read`；`read` 时 `type`（默认 1） | list：`{list:[{name,type,vendor}]}`；read：`{ok,values:[...]}` |
| `dev.accounts` | `sys.accounts` | — | `{list:[{name,type}]}` |
| `dev.calendar` | `sys.calendar` | `action`：`list`(默认)/`add`；`add` 时 `start`、`end`、`title`、`desc` | add：`{id}` |
| `dev.contacts` | `sys.contacts` | `q` 姓名关键字 | `{list:[{name,number}]}`（最多 200） |
| `dev.sms` | `sys.sms` | `action`：`list`(默认)/`send`；`send` 时 `to`、`text` | list：`{list:[{from,text,date}]}`；send：`{ok}` |
| `dev.call` | `sys.call` | `to`、`direct`（默认 true 直接拨；false 只开拨号盘） | `{ok}` |
| `dev.calllog` | `sys.calllog` | — | `{list:[{number,type,date,duration}]}` |
| `dev.usage` | `sys.usage` | `ms` 回看多久（默认 86400000） | `{list:[{pkg,ms,last}]}` 按前台时长降序，最多 40 |
| `dev.wallpaper` | `sys.wallpaper` | `path`、`scope` | `{ok}` |
| `dev.awake` | `cap.keepawake` | `ms`（默认 600000）、`screen` 是否点亮 | `{ok,ms}` |
| `dev.alarm` | `sys.alarm` | `at` 时间戳（默认一分钟后）、`text` | `{ok,at}` |
| `dev.logcat` | `sys.logs` | `lines`（20–500，默认 200） | `{text}`，拿不到时带 `hint` |
| `dev.settings` | `sys.write_settings` | `key`、`value` | `{ok}` |
| `dev.settings_get` | `cap.settings` | `key` | `{value}` |
| `dev.nfc` | `sys.nfc` | — | `{supported,enabled}` |
| `dev.overlay` | `sys.overlay` | `action`：`show`(默认)/`close`、`text`、`id` | `{ok,id}` 或 `{ok:false,hint}` |
| `dev.lock` | `sys.device_admin` | — | `{ok}` / `{ok:false,hint}` |
| `dev.screen` | `cap.screen` | — | `{width,height,density,dpi,rotation,dark,sdk}` |
| `dev.boot` | `sys.boot` | — | `{uptime,since,locked,foregroundPkg,memClass,lowRam}` |

## 网页型简写对照（22 条）

| 简写 | 等价接口 |
|---|---|
| `kq.toast(t)` / `kq.notify(t,x)` / `kq.vibrate(ms)` | `ui.toast` / `ui.notify` / `ui.vibrate` |
| `kq.clip()` / `kq.clip(t)` | `ui.clip.get` / `ui.clip.set` |
| `kq.info()` / `kq.sys()` / `kq.apis()` | `app.info` / `sys.info` / `sys.apis` |
| `kq.setting(t)` | `sys.open` |
| `kq.list(p,s)` / `kq.read(p,s)` / `kq.write(p,d,s)` / `kq.rm(p,s)` | 四个文件接口 |
| `kq.size(p,s)` / `kq.chunk(p,o,l,s)` | `file.read` 的 `meta` / `offset+length` 形式 |
| `kq.quota(p,s)` | `file.size`：查配额与已用量 |
| `kq.http(u,o)` / `kq.socket(h,p,d)` | `net.http` / `net.socket` |
| `kq.apps(f)` / `kq.exec(cmd,v)` / `kq.sha256(t)` | `app.list` / `shell.exec` / `hash.sha256` |
| `kq.vpn(c)` / `kq.vpnClose()` | `vpn.open` / `vpn.close` |
| `kq.shortcut()` / `kq.camera()` / `kq.screen(b64)` | `shortcut.add` / `camera.capture` / `screen.capture` |
| `kq.a11y()` / `kq.back()` / `kq.home()` / `kq.recents()` / `kq.panel()` | `a11y.status` / `a11y.action` |
| `kq.click(t)` / `kq.input(t)` / `kq.ui()` | `a11y.click` / `a11y.input` / `a11y.dump` |
| `kq.netState()` / `kq.wifi(o)` / `kq.bt()` / `kq.loc()` / `kq.sensor(o)` | 对应 `dev.*` |
| `kq.accounts()` / `kq.calendar(o)` / `kq.contacts(q)` / `kq.sms(o)` | 对应 `dev.*` |
| `kq.dial(n,d)` / `kq.callLog()` / `kq.usage(ms)` | `dev.call` / `dev.calllog` / `dev.usage` |
| `kq.wallpaper(p)` / `kq.keepAwake(ms)` / `kq.alarm(at,text)` / `kq.logcat(n)` | 对应 `dev.*` |
| `kq.putSetting(k,v)` / `kq.getSetting(k)` | `dev.settings` / `dev.settings_get` |
| `kq.nfc()` / `kq.float(t,id)` / `kq.floatClose(id)` / `kq.lock()` / `kq.screenInfo()` | 对应 `dev.*` |
| `kq.open(id,arg)` / `kq.programs()` / `kq.launchArg()` | `program.open` / `program.list` / 取启动参数 |
| `kq.dev(m,p)` | 兜底：`dev.` + m，参数原样传 |
| `kq.call(名,参数)` | 通用兜底：直接按接口名调用，任何接口都行 |
| `kq.storage()` | `store.usage`（自己的数据/缓存/剩余空间） |
| `kq.env()` | `sys.env`（系统版本/内核/权限状态/健康度） |

## 通用入口

- `kq.call(接口名, 参数对象)`：任何接口都能调，不依赖简写是否暴露。
- `kq.storage()`：等价 `store.usage`。
- `kq.apis()`：拉当前框架的全部合法接口名，永远以它为准。
