import { textToB64, b64ToText, b64ToBytes, fmtSize } from './fmt.js';

export var READ_LIMIT = 16 * 1024 * 1024;
export var WRITE_LIMIT = 32 * 1024 * 1024;
export var MAX_OPEN = 192 * 1024 * 1024;

var readyTask = null;

export function ready(timeout) {
  timeout = timeout || 15000;
  if (typeof window !== 'undefined' && typeof window.kq === 'function') return Promise.resolve(window.kq);
  if (typeof window !== 'undefined' && window.kq && typeof window.kq.call === 'function') return Promise.resolve(window.kq.call);
  if (!readyTask) {
    readyTask = new Promise(function (resolve, reject) {
      var t0 = Date.now();
      (function tick() {
        if (typeof window.kq === 'function') return resolve(window.kq);
        if (window.kq && typeof window.kq.call === 'function') return resolve(window.kq.call);
        if (Date.now() - t0 > timeout) return reject(new Error('框架连接未就绪，退出后重新打开本程序即可'));
        setTimeout(tick, 60);
      })();
    });
  }
  return readyTask;
}

export async function call(name, params) {
  var k = await ready();
  return k(name, params || {});
}

export function errText(e) {
  if (!e) return '未知错误';
  if (e.data && e.data.err) return String(e.data.err);
  if (e.message) return String(e.message);
  return String(e);
}

export async function info() {
  return call('app.info');
}

export function permMap(infoObj) {
  var out = {};
  var p = infoObj && infoObj.perms;
  if (!p) return out;
  if (p instanceof Array) {
    for (var i = 0; i < p.length; i++) {
      var x = p[i] || {};
      if (x.key) out[String(x.key)] = !!x.granted;
    }
    return out;
  }
  if (typeof p === 'object') {
    for (var k in p) {
      if (!Object.prototype.hasOwnProperty.call(p, k)) continue;
      var v = p[k];
      out[k] = v && typeof v === 'object' ? !!v.granted : !!v;
    }
  }
  return out;
}

export function hasPerm(map, key) {
  return !!(map && map[key]);
}

export function missingPerms(map, keys) {
  var out = [];
  for (var i = 0; i < keys.length; i++) {
    if (!map || !map[keys[i]]) out.push(keys[i]);
  }
  return out;
}

export async function listDir(path, scope) {
  var r = await call('file.list', { path: path || '', scope: scope || 'shared' });
  var arr = r && (r.items || r.list) ? (r.items || r.list) : [];
  var out = [];
  for (var i = 0; i < arr.length; i++) {
    var x = arr[i] || {};
    out.push({
      name: String(x.name || ''),
      dir: !!x.dir,
      size: Number(x.size || 0),
      time: Number(x.time || x.mtime || 0)
    });
  }
  return { path: r && r.path ? String(r.path) : path, items: out };
}

export async function readFile(path, scope, opts) {
  var o = opts || {};
  var p = { path: path, scope: scope || 'app', b64: true };
  if (o.offset != null) p.offset = o.offset;
  if (o.length != null) p.length = o.length;
  var r = await call('file.read', p);
  return {
    size: Number((r && (r.size || r.length)) || 0),
    total: Number((r && r.total) || 0),
    cap: Number((r && r.cap) || READ_LIMIT),
    offset: Number((r && r.offset) || 0),
    b64: (r && r.base64) || '',
    text: (r && r.text) || ''
  };
}

export async function readMeta(path, scope) {
  try {
    var r = await call('file.read', { path: path, scope: scope || 'app', meta: true });
    if (!r) return null;
    var total = Number(r.total || r.size || 0);
    if (!total) return null;
    return { size: total, cap: Number(r.cap || READ_LIMIT), big: !!r.big };
  } catch (e) {
    return null;
  }
}

export async function readAll(path, scope, onProgress) {
  var meta = await readMeta(path, scope);
  if (!meta) {
    var one = await readFile(path, scope);
    if (!one.b64) throw new Error('读取失败');
    return { parts: [b64ToBytes(one.b64)], size: one.size, cap: READ_LIMIT, chunks: 1 };
  }
  if (meta.size > MAX_OPEN) {
    var err = new Error('文件 ' + fmtSize(meta.size) + '，超过应用内读取上限 192MB');
    err.code = 'too_big';
    throw err;
  }
  var cap = Math.max(1, meta.cap);
  var parts = [];
  var off = 0;
  while (off < meta.size) {
    var len = Math.min(cap, meta.size - off);
    var c = await readFile(path, scope, { offset: off, length: len });
    if (!c.b64) throw new Error('读取失败');
    var bytes = b64ToBytes(c.b64);
    parts.push(bytes);
    off += bytes.length || len;
    if (onProgress) onProgress(off, meta.size);
  }
  return { parts: parts, size: meta.size, cap: cap, chunks: parts.length };
}

export function concatBytes(parts) {
  var total = 0;
  var i;
  for (i = 0; i < parts.length; i++) total += parts[i].length;
  var out = new Uint8Array(total);
  var off = 0;
  for (i = 0; i < parts.length; i++) {
    out.set(parts[i], off);
    off += parts[i].length;
  }
  return out;
}

export async function writeText(path, text, scope) {
  await call('file.write', { path: path, data: String(text), scope: scope || 'app' });
}

export async function writeB64(path, b64, scope) {
  await call('file.write', { path: path, data: b64, base64: b64, scope: scope || 'app' });
}

export async function writeBytes(path, bytes, scope) {
  await writeB64(path, requireB64(bytes), scope);
}

function requireB64(bytes) {
  var s = '';
  var arr = bytes instanceof Uint8Array ? bytes : new Uint8Array(bytes);
  for (var i = 0; i < arr.length; i += 8192) s += String.fromCharCode.apply(null, arr.subarray(i, Math.min(i + 8192, arr.length)));
  return btoa(s);
}

export async function exists(path, scope) {
  var r = await call('file.exists', { path: path, scope: scope || 'app' });
  return !!(r && r.exists);
}

export async function mkdir(path, scope) {
  await call('file.mkdir', { path: path, scope: scope || 'app' });
}

export async function del(path, scope) {
  await call('file.delete', { path: path, scope: scope || 'app' });
}

export async function readJSON(path, scope) {
  var r;
  try {
    r = await readFile(path, scope);
  } catch (e) {
    return null;
  }
  var raw = r.b64 ? b64ToText(r.b64) : r.text;
  if (!raw) return null;
  try {
    return JSON.parse(raw);
  } catch (e) {
    return null;
  }
}

export async function kvGet(key) {
  return call('kv.get', { key: String(key) });
}

export async function kvSet(key, value) {
  var v = value === undefined || value === null ? '' : (typeof value === 'string' ? value : JSON.stringify(value));
  return call('kv.set', { key: String(key), value: v });
}

export async function kvDel(key) {
  return call('kv.del', { key: String(key) });
}

export async function kvKeys() {
  var r = await call('kv.keys');
  return r && r.keys ? r.keys : [];
}

export async function kvAll() {
  var r = await call('kv.all');
  return r && r.data ? r.data : {};
}

export async function kvSize() {
  return call('kv.size');
}

export function onHide(fn) {
  if (typeof fn !== 'function') return;
  if (typeof document === 'undefined') return;
  document.addEventListener('visibilitychange', function () {
    if (document.hidden) {
      try {
        fn();
      } catch (e) {
      }
    }
  });
  if (typeof window !== 'undefined') {
    window.addEventListener('pagehide', function () {
      try {
        fn();
      } catch (e) {
      }
    });
  }
}

export async function link(target, data, arg) {
  return call('program.link', { target: String(target || ''), data: data === undefined ? '' : data, arg: arg === undefined ? '' : String(arg) });
}

export async function writeJSON(path, obj, scope) {
  await call('file.write', { path: path, data: JSON.stringify(obj), scope: scope || 'app' });
}

export async function toast(text) {
  try {
    await call('ui.toast', { text: String(text) });
  } catch (e) {
  }
}

export async function notify(title, text) {
  try {
    await call('ui.notify', { title: String(title || ''), text: String(text || '') });
  } catch (e) {
  }
}

export async function vibrate(ms) {
  try {
    await call('ui.vibrate', { ms: ms || 18 });
  } catch (e) {
  }
}

export async function clipGet() {
  var r = await call('ui.clip.get');
  return String((r && r.text) || '');
}

export async function clipSet(text) {
  await call('ui.clip.set', { text: String(text == null ? '' : text) });
}

export async function sysInfo() {
  return call('sys.info');
}

export async function storeUsage() {
  return call('store.usage');
}

export async function screenInfo() {
  return call('dev.screen');
}

export async function netState() {
  return call('dev.net_state');
}

export async function appList(filter) {
  return call('app.list', { filter: filter || '' });
}

export async function programList() {
  return call('program.list');
}

export async function programOpen(id, arg) {
  return call('program.open', { id: id, arg: arg == null ? '' : String(arg) });
}

export async function hash(text) {
  var r = await call('hash.sha256', { text: String(text) });
  return String((r && r.hex) || '');
}

export async function http(url, opt) {
  return call('net.http', Object.assign({ url: url }, opt || {}));
}

export async function setting(key, value) {
  return call('dev.settings', { key: key, value: value });
}

export async function settingGet(key) {
  var r = await call('dev.settings_get', { key: key });
  return r ? r.value : '';
}

export async function openSetting(target) {
  return call('sys.open', { target: target });
}

export async function launchArg() {
  try {
    var r = await call('app.info');
    return String((r && r.arg) || '');
  } catch (e) {
    return '';
  }
}

export function blobOf(bytes, mime) {
  return new Blob([bytes], { type: mime || 'application/octet-stream' });
}

export function textOf(b64Text) {
  return b64ToText(b64Text || '');
}

export function b64OfText(t) {
  return textToB64(t == null ? '' : String(t));
}

function relPath(dir, name) {
  return dir ? dir.replace(/\/+$/, '') + '/' + name : name;
}

export async function exportTextSafe(dir, name, text) {
  var rel = relPath(dir, name);
  try {
    if (dir) await mkdir(dir, 'shared');
    await writeText(rel, String(text), 'shared');
    return { where: '共享存储/' + rel, name: name, scope: 'shared' };
  } catch (e) {
    await writeText(name, String(text), 'app');
    return { where: '程序私有目录/' + name, name: name, scope: 'app' };
  }
}

export async function exportB64Safe(dir, name, b64) {
  var rel = relPath(dir, name);
  try {
    if (dir) await mkdir(dir, 'shared');
    await writeB64(rel, b64, 'shared');
    return { where: '共享存储/' + rel, name: name, scope: 'shared' };
  } catch (e) {
    await writeB64(name, b64, 'app');
    return { where: '程序私有目录/' + name, name: name, scope: 'app' };
  }
}

export function notify(opts) {
  return call('ui.notify', opts || {});
}

export function notifyPending() {
  return call('ui.notify.pending', {});
}

export function onNotify(fn) {
  window.kqNotify = function (ev) {
    try {
      fn(ev);
    } catch (e) {}
  };
  setTimeout(async function () {
    var r = await notifyPending();
    if (r && r.event) {
      try {
        fn(r.event);
      } catch (e) {}
    }
  }, 900);
}
