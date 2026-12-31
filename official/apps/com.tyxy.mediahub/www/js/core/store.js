import { call, listDir, del, readJSON, writeJSON } from '../api/kq.js';

var SKEY = 'mediahub.settings.v2';

export var DEFAULTS = {
  root: '',
  maxDepth: 7,
  maxFiles: 8000,
  includeHidden: false,
  showHeic: false,
  sort: 'time',
  group: 'none',
  autoScan: true,
  cacheMax: 1200,
  tab: 'media',
  kind: 'all'
};

function clone(o) {
  return JSON.parse(JSON.stringify(o));
}

export var settings = clone(DEFAULTS);

try {
  var raw = localStorage.getItem(SKEY) || localStorage.getItem('mediahub.settings.v1');
  if (raw) {
    var s = JSON.parse(raw);
    for (var k in DEFAULTS) {
      if (Object.prototype.hasOwnProperty.call(s, k)) settings[k] = s[k];
    }
  }
} catch (e) { }

export function saveSettings() {
  try { localStorage.setItem(SKEY, JSON.stringify(settings)); } catch (e) { }
}

export var index = {
  files: [],
  dirs: 0,
  errors: 0,
  truncated: '',
  scannedAt: 0,
  elapsed: 0,
  root: ''
};

var indexReady = false;

export async function loadIndex() {
  if (indexReady) return index;
  indexReady = true;
  try {
    var r = await call('file.read', { path: 'index.json', scope: 'app' });
    var b64 = (r && r.base64) || '';
    var txt = b64 ? decodeB64(b64) : (r && r.text) || '';
    var o = txt ? JSON.parse(txt) : null;
    if (o && Array.isArray(o.files)) {
      index.files = o.files.map(function (f) {
        return { p: String(f.p || ''), s: Number(f.s || 0), t: Number(f.t || 0), k: String(f.k || '') };
      });
      index.dirs = o.dirs || 0;
      index.errors = o.errors || 0;
      index.truncated = o.truncated || '';
      index.scannedAt = o.scannedAt || 0;
      index.elapsed = o.elapsed || 0;
      index.root = o.root || '';
    }
  } catch (e) { }
  return index;
}

function decodeB64(b64) {
  var raw = atob(b64);
  var u8 = new Uint8Array(raw.length);
  for (var i = 0; i < raw.length; i++) u8[i] = raw.charCodeAt(i);
  return new TextDecoder().decode(u8);
}

export async function saveIndex() {
  var payload = {
    v: 2,
    root: index.root,
    dirs: index.dirs,
    errors: index.errors,
    truncated: index.truncated,
    scannedAt: index.scannedAt,
    elapsed: index.elapsed,
    files: index.files
  };
  var b64 = encodeB64(JSON.stringify(payload));
  await call('file.write', { path: 'index.json', data: b64, base64: b64, scope: 'app' });
}

function encodeB64(text) {
  var bytes = new TextEncoder().encode(text);
  var chunk = 0x8000;
  var str = '';
  for (var i = 0; i < bytes.length; i += chunk) {
    str += String.fromCharCode.apply(null, bytes.subarray(i, i + chunk));
  }
  return btoa(str);
}

export var favorites = { list: [] };
var favSet = null;
var favDirty = 0;

export async function loadFavorites() {
  var o = await readJSON('favorites.json', 'app');
  if (o && Array.isArray(o.list)) favorites.list = o.list.filter(function (x) { return typeof x === 'string' && x; });
  favSet = null;
  return favorites;
}

function setOf() {
  if (!favSet) {
    favSet = new Set();
    favorites.list.forEach(function (p) { favSet.add(p); });
  }
  return favSet;
}

export function isFav(p) {
  return setOf().has(String(p || ''));
}

export function toggleFav(p) {
  var key = String(p || '');
  if (!key) return false;
  var s = setOf();
  var on = false;
  if (s.has(key)) {
    s.delete(key);
    favorites.list = favorites.list.filter(function (x) { return x !== key; });
  } else {
    s.add(key);
    favorites.list.push(key);
    on = true;
  }
  clearTimeout(favDirty);
  favDirty = setTimeout(function () {
    writeJSON('favorites.json', { v: 1, list: favorites.list }, 'app').catch(function () { });
  }, 400);
  return on;
}

export function pruneFavorites(live) {
  var set = new Set(live || []);
  var before = favorites.list.length;
  favorites.list = favorites.list.filter(function (p) { return set.has(p); });
  favSet = null;
  if (favorites.list.length !== before) {
    writeJSON('favorites.json', { v: 1, list: favorites.list }, 'app').catch(function () { });
  }
  return before - favorites.list.length;
}

export var progress = {};
var progressLoaded = false;
var progressDirty = 0;

export async function loadProgress() {
  if (progressLoaded) return progress;
  progressLoaded = true;
  var o = await readJSON('progress.json', 'app');
  if (o && o.map && typeof o.map === 'object') progress = o.map;
  return progress;
}

export function getProgress(p, size) {
  var it = progress[String(p || '')];
  if (!it) return null;
  if (size && it.s && it.s !== size) return null;
  if (!it.t || it.t < 3) return null;
  if (it.d && it.t > it.d - 2) return null;
  return it;
}

function flushProgress() {
  clearTimeout(progressDirty);
  progressDirty = setTimeout(function () {
    var keys = Object.keys(progress);
    if (keys.length > 300) {
      keys.sort(function (a, b) { return (progress[a].at || 0) - (progress[b].at || 0); });
      keys.slice(0, keys.length - 300).forEach(function (k) { delete progress[k]; });
    }
    writeJSON('progress.json', { v: 1, map: progress }, 'app').catch(function () { });
  }, 600);
}

export function setProgress(p, t, d, size) {
  var key = String(p || '');
  if (!key) return;
  if (!t || t < 3) {
    delete progress[key];
  } else {
    progress[key] = { t: Math.round(t), d: Math.round(d || 0), s: size || 0, at: Date.now() };
  }
  flushProgress();
}

export async function clearProgress() {
  progress = {};
  clearTimeout(progressDirty);
  await writeJSON('progress.json', { v: 1, map: {} }, 'app').catch(function () { });
}

export async function pruneThumbs(max) {
  try {
    var r = await listDir('thumbs', 'app');
    var items = r.items.filter(function (x) { return !x.dir; });
    var limit = max || settings.cacheMax || 1200;
    if (items.length <= limit) return 0;
    items.sort(function (a, b) { return a.time - b.time; });
    var drop = items.slice(0, items.length - limit);
    for (var i = 0; i < drop.length; i++) {
      try { await del('thumbs/' + drop[i].name, 'app'); } catch (e) { }
    }
    return drop.length;
  } catch (e) {
    return 0;
  }
}

export async function thumbStats() {
  try {
    var r = await listDir('thumbs', 'app');
    var n = 0;
    var size = 0;
    for (var i = 0; i < r.items.length; i++) {
      if (!r.items[i].dir) {
        n++;
        size += r.items[i].size;
      }
    }
    return { count: n, size: size };
  } catch (e) {
    return { count: 0, size: 0 };
  }
}

export async function clearThumbs() {
  var n = 0;
  try {
    var r = await listDir('thumbs', 'app');
    for (var i = 0; i < r.items.length; i++) {
      if (!r.items[i].dir) {
        try { await del('thumbs/' + r.items[i].name, 'app'); n++; } catch (e) { }
      }
    }
  } catch (e) { }
  return n;
}
