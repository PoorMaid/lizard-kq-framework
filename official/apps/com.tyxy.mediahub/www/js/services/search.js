import { baseName, parentOf, isHeic, dayKey, fmtDay, fmtSize, fmtTime } from '../core/fmt.js';

export function terms(q) {
  return String(q || '').toLowerCase().split(/\s+/).filter(Boolean);
}

export function matchName(name, list) {
  if (!list.length) return true;
  var low = String(name || '').toLowerCase();
  for (var i = 0; i < list.length; i++) {
    if (low.indexOf(list[i]) < 0) return false;
  }
  return true;
}

export function filterFiles(files, o) {
  var opt = o || {};
  var kinds = opt.kinds || null;
  var qs = terms(opt.q);
  var size = opt.size || [0, Infinity];
  var floor = opt.floor || 0;
  var scope = opt.scope || 'all';
  var dir = opt.dir || '';
  var showHeic = opt.showHeic !== false;
  var favSet = opt.favSet || null;
  var out = [];
  for (var i = 0; i < files.length; i++) {
    var f = files[i];
    if (kinds && !kinds[f.k]) continue;
    if (favSet && !favSet.has(f.p)) continue;
    if (!showHeic && f.k === 'image' && isHeic(f.p)) continue;
    if (f.s < size[0] || f.s >= size[1]) continue;
    if (floor && (f.t || 0) < floor) continue;
    if (scope === 'cur' && dir && f.p.indexOf(dir + '/') !== 0) continue;
    if (qs.length && !matchName(baseName(f.p), qs)) continue;
    out.push(f);
  }
  return out;
}

export function sortFiles(arr, sort) {
  if (sort === 'name') arr.sort(function (a, b) { return baseName(a.p).localeCompare(baseName(b.p), 'zh'); });
  else if (sort === 'size') arr.sort(function (a, b) { return b.s - a.s; });
  else if (sort === 'kind') arr.sort(function (a, b) { return a.k.localeCompare(b.k) || (b.t || 0) - (a.t || 0); });
  else arr.sort(function (a, b) { return (b.t || 0) - (a.t || 0); });
  return arr;
}

export function summarize(arr, limit) {
  var n = 0;
  var readable = 0;
  for (var i = 0; i < arr.length; i++) {
    n++;
    if (arr[i].s <= (limit || 16777216)) readable++;
  }
  return { total: n, readable: readable, blocked: n - readable };
}

export function groupBy(arr, mode) {
  if (mode !== 'date' && mode !== 'dir') return [{ key: '', title: '', items: arr }];
  var map = {};
  var order = [];
  for (var i = 0; i < arr.length; i++) {
    var f = arr[i];
    var k = mode === 'date' ? dayKey(f.t) : (parentOf(f.p) || '根目录');
    if (!map[k]) {
      map[k] = [];
      order.push(k);
    }
    map[k].push(f);
  }
  if (mode === 'date') {
    order.sort(function (a, b) { return a < b ? 1 : a > b ? -1 : 0; });
  } else {
    order.sort(function (a, b) { return b.split('/').length - a.split('/').length; });
  }
  return order.map(function (k) {
    var items = map[k];
    var title = mode === 'date' ? fmtDay(items[0].t) : k;
    return { key: k, title: title, items: items, size: items.length };
  });
}

export function sizeRange(code) {
  if (code === 's') return [0, 1048576];
  if (code === 'm') return [1048576, 10485760];
  if (code === 'l') return [10485760, 104857600];
  if (code === 'xl') return [104857600, Infinity];
  if (code === 'ok') return [0, 16777217];
  return [0, Infinity];
}

export function timeFloor(code) {
  var now = new Date();
  if (code === 'today') return new Date(now.getFullYear(), now.getMonth(), now.getDate()).getTime();
  if (code === 'week') return Date.now() - 7 * 86400000;
  if (code === 'month') return Date.now() - 30 * 86400000;
  if (code === 'year') return new Date(now.getFullYear(), 0, 1).getTime();
  return 0;
}

export function labelOf(it) {
  return baseName(it.p) + ' · ' + fmtSize(it.s) + (it.t ? ' · ' + fmtTime(it.t) : '');
}
