import * as kq from '../kit/kq.js';

export function settle(p) {
  return Promise.resolve(p).then(function (v) {
    return { ok: true, value: v };
  }, function (e) {
    return { ok: false, err: kq.errText(e) };
  });
}

export async function gather() {
  var info = await settle(kq.info());
  var sys = await settle(kq.sysInfo());
  var screen = await settle(kq.screenInfo());
  var net = await settle(kq.netState());
  var usage = await settle(kq.storeUsage());
  var apps = await settle(kq.appList(''));
  var progs = await settle(kq.programList());
  var map = kq.permMap(info.ok ? info.value : null);
  var errors = [];
  [['系统信息', sys], ['屏幕', screen], ['网络', net], ['存储', usage], ['应用列表', apps], ['快程序', progs]].forEach(function (x) {
    if (!x[1].ok) errors.push({ name: x[0], err: x[1].err });
  });
  return {
    info: info.ok ? info.value : null,
    sys: sys.ok ? sys.value : null,
    screen: screen.ok ? screen.value : null,
    net: net.ok ? net.value : null,
    usage: usage.ok ? usage.value : null,
    apps: apps.ok && apps.value ? apps.value.list || [] : [],
    progs: progs.ok && progs.value ? progs.value.list || [] : [],
    perms: map,
    errors: errors,
    at: Date.now()
  };
}

export var PERM_LABEL = {
  'cap.sysinfo': '系统信息',
  'cap.screen': '屏幕信息',
  'cap.net_state': '网络状态',
  'cap.app_list': '应用列表',
  'cap.settings': '打开系统设置',
  'cap.clip_write': '写入剪贴板',
  'cap.ui': '提示与通知',
  'cap.file_app': '私有目录'
};

export function report(d) {
  var L = [];
  var s = d.sys || {};
  L.push('蜥蜴快程序 · 系统仪表盘');
  L.push('采集时间 ' + new Date(d.at).toLocaleString());
  L.push('');
  L.push('[设备]');
  L.push('品牌 ' + (s.brand || '?') + ' / 型号 ' + (s.model || '?'));
  L.push('Android ' + (s.android || '?') + '（SDK ' + (s.sdk || '?') + '）  ABI ' + (s.abi || '?'));
  L.push('核心 ' + (s.cores || '?') + '  内存 ' + (s.memTotalMb || 0) + 'MB / 可用 ' + (s.memFreeMb || 0) + 'MB');
  L.push('Root ' + (s.root ? '有' : '无') + '  Shizuku ' + (s.shizuku ? '有' : '无'));
  if (d.screen) L.push('屏幕 ' + d.screen.width + '×' + d.screen.height + ' @' + d.screen.dpi + 'dpi' + (d.screen.dark ? ' 深色' : ' 浅色'));
  if (d.net) L.push('网络 ' + d.net.type + (d.net.online ? ' 在线' : ' 离线') + ' ' + (d.net.ssid || ''));
  if (d.usage) L.push('存储 数据 ' + fmt(d.usage.data) + ' / 缓存 ' + fmt(d.usage.cache) + ' / 剩余 ' + fmt(d.usage.free));
  L.push('');
  L.push('[应用] ' + d.apps.length + ' 个；快程序 ' + d.progs.length + ' 个');
  d.progs.forEach(function (p) {
    L.push('· ' + p.name + ' ' + p.version + '（' + p.id + '）');
  });
  return L.join('\n');
}

function fmt(b) {
  b = Number(b) || 0;
  var u = ['B', 'KB', 'MB', 'GB', 'TB'];
  var i = 0;
  while (b >= 1024 && i < u.length - 1) {
    b /= 1024;
    i++;
  }
  return (b >= 100 || i === 0 ? Math.round(b) : b.toFixed(1)) + u[i];
}
