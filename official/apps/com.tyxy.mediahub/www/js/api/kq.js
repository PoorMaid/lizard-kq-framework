import { hashKey, textToB64, b64ToText, b64ToBytes, fmtSize } from '../core/fmt.js';

export var READ_LIMIT = 16 * 1024 * 1024;
export var WRITE_LIMIT = 32 * 1024 * 1024;
export var IMAGE_LIMIT = 8 * 1024 * 1024;
export var VIDEO_THUMB_LIMIT = 10 * 1024 * 1024;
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
        if (Date.now() - t0 > timeout) return reject(new Error('框架桥未注入，请退出后重新打开'));
        setTimeout(tick, 50);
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
  var p = { path: path, scope: scope || 'shared', b64: true };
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
    var r = await call('file.read', { path: path, scope: scope || 'shared', meta: true });
    if (!r) return null;
    var total = Number(r.total || r.size || 0);
    if (!total) return null;
    return { size: total, cap: Number(r.cap || READ_LIMIT), big: !!r.big, offset: Number(r.offset || 0) };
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
    var err = new Error('文件 ' + fmtSize(meta.size) + '，超过应用内打开上限 192MB');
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

export async function writeB64(path, b64, scope) {
  await call('file.write', { path: path, data: b64, base64: b64, scope: scope || 'app' });
}

export async function writeText(path, text, scope) {
  await call('file.write', { path: path, data: text, scope: scope || 'app' });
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

export async function copyText(text) {
  await call('ui.clip.set', { text: String(text) });
}

export async function vibrate(ms) {
  try { await call('ui.vibrate', { ms: ms || 18 }); } catch (e) { }
}

export async function sysToast(text) {
  try { await call('ui.toast', { text: String(text) }); } catch (e) { }
}

export async function setWallpaper(path, scope) {
  return call('dev.wallpaper', { path: path, scope: scope || 'shared' });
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
  try { return JSON.parse(raw); } catch (e) { return null; }
}

export async function writeJSON(path, obj, scope) {
  var b64 = textToB64(JSON.stringify(obj));
  await writeB64(path, b64, scope);
}

export function thumbName(key) {
  return 'thumbs/' + key + '.jpg';
}

export function shortHash(s) {
  return hashKey(s).slice(0, 10);
}
