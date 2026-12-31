import { el, clear } from '../kit/dom.js';
import { esc, fmtSize, fmtTime } from '../kit/fmt.js';
import { PERM_LABEL } from '../services/probe.js';

function card(k, v, sub) {
  var d = el('div', 'card');
  d.innerHTML = '<div class="mini-k">' + esc(k) + '</div><div class="mini-v">' + esc(v) + '</div>' + (sub ? '<div class="kq-hint" style="margin-top:4px">' + esc(sub) + '</div>' : '');
  return d;
}

export function render(host, d) {
  clear(host);
  var s = d.sys || {};
  var hero = el('div', 'hero');
  hero.innerHTML =
    '<div class="hero-name">' + esc(s.model || '未知机型') + '</div>' +
    '<div class="hero-sub">' + esc((s.brand || '') + ' · Android ' + (s.android || '?') + ' · SDK ' + (s.sdk || '?') + ' · ' + (s.abi || '')) + '</div>' +
    '<div class="hero-tags">' +
    '<span>' + (s.root ? 'Root 已授权' : '无 Root') + '</span>' +
    '<span>' + (s.shizuku ? 'Shizuku 在线' : '无 Shizuku') + '</span>' +
    (d.net ? '<span>' + esc(d.net.type === 'wifi' ? 'WiFi ' + (d.net.ssid || '') : d.net.type) + '</span>' : '') +
    (d.screen ? '<span>' + d.screen.width + '×' + d.screen.height + '</span>' : '') +
    '</div>';
  host.appendChild(hero);

  var mem = Number(s.memTotalMb || 0);
  var free = Number(s.memFreeMb || 0);
  var used = Math.max(0, mem - free);
  var pct = mem ? used / mem : 0;
  var memCard = el('div', 'card');
  memCard.innerHTML =
    '<div class="row" style="border:0;padding:0;min-height:0"><div class="row-mid"><div class="row-title">运行内存</div>' +
    '<div class="row-sub">已用 ' + fmtSize(used * 1048576) + ' / 共 ' + fmtSize(mem * 1048576) + '</div></div>' +
    '<div class="row-right" style="color:' + (pct > 0.85 ? '#ff6b8b' : pct > 0.7 ? '#ffb04a' : '#37e6d0') + '">' + Math.round(pct * 100) + '%</div></div>' +
    '<div class="meter' + (pct > 0.85 ? ' danger' : pct > 0.7 ? ' warn' : '') + '"><i style="width:' + Math.min(100, Math.round(pct * 100)) + '%"></i></div>' +
    '<div class="kq-hint">堆上限 ' + esc(s.heapMb || '?') + 'MB · 核心 ' + esc(s.cores || '?') + (s.lowRam ? ' · 低内存机型' : '') + '</div>';
  host.appendChild(memCard);

  var g = el('div', 'grid2');
  g.appendChild(card('屏幕', d.screen ? d.screen.width + '×' + d.screen.height : '未授权', d.screen ? d.screen.dpi + ' dpi · ' + (d.screen.dark ? '深色' : '浅色') : '需要「屏幕信息」权限'));
  g.appendChild(card('网络', d.net ? (d.net.online ? '在线' : '离线') : '未授权', d.net ? (d.net.type + (d.net.metered ? ' · 计费网络' : '')) : '需要「网络状态」权限'));
  g.appendChild(card('已装应用', String(d.apps.length), '本机可见应用'));
  g.appendChild(card('快程序', String(d.progs.length), '框架内已安装'));
  host.appendChild(g);

  var sec = el('div', 'section-title');
  sec.innerHTML = '<b>权限自检</b><span>' + (countOk(d) + ' / ' + Object.keys(PERM_LABEL).length) + '</span>';
  host.appendChild(sec);
  var box = el('div', 'kq-list');
  Object.keys(PERM_LABEL).forEach(function (k) {
    var line = el('div', 'perm-line');
    var ok = !!d.perms[k];
    line.innerHTML = '<b>' + esc(PERM_LABEL[k]) + '</b><span class="' + (ok ? 'ok' : 'no') + '">' + (ok ? '已授权' : '未授权') + '</span>';
    box.appendChild(line);
  });
  host.appendChild(box);
  var tip = el('div', 'kq-hint');
  tip.textContent = '缺权限时到框架「快程序 → 本程序 → 权限」里逐项打开，或直接「信任此应用」。';
  host.appendChild(tip);

  if (d.errors.length) {
    var es = el('div', 'section-title');
    es.innerHTML = '<b>读取异常</b>';
    host.appendChild(es);
    var eb = el('div', 'kq-list');
    d.errors.forEach(function (e) {
      var r = el('div', 'perm-line');
      r.innerHTML = '<b>' + esc(e.name) + '</b><span class="no">' + esc(e.err) + '</span>';
      eb.appendChild(r);
    });
    host.appendChild(eb);
  }

  var foot = el('div', 'kq-hint');
  foot.style.marginTop = '14px';
  foot.textContent = '采集于 ' + fmtTime(d.at) + ' · 下拉或点右上角刷新';
  host.appendChild(foot);
}

function countOk(d) {
  var n = 0;
  Object.keys(PERM_LABEL).forEach(function (k) {
    if (d.perms[k]) n++;
  });
  return n;
}
