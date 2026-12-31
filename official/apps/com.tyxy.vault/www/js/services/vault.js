import * as kq from '../kit/kq.js';
import { createVaultKey, seal, open, randomB64, strength } from '../kit/crypto.js';
import { uid } from '../kit/store.js';
import { fmtDay } from '../kit/fmt.js';

var V = {
  meta: null,
  key: null,
  data: null,
  unlockedAt: 0,
  file: 'vault.json',
  metaFile: 'meta.json'
};

export function state() {
  return V;
}

export function isSetup() {
  return !!(V.meta && V.meta.salt);
}

export function isUnlocked() {
  return !!V.key && !!V.data;
}

export async function loadMeta() {
  var m = await kq.readJSON(V.metaFile, 'app');
  V.meta = m && m.salt ? m : null;
  return V.meta;
}

export async function setup(pass) {
  var salt = randomB64(16);
  var iter = 120000;
  var key = await createVaultKey(pass, salt, iter);
  var data = { v: 1, items: [], created: Date.now(), updated: Date.now() };
  var box = await seal(key, JSON.stringify(data));
  await kq.writeJSON(V.file, box, 'app');
  V.meta = { v: 1, salt: salt, iter: iter, created: Date.now(), lock: 60 };
  await kq.writeJSON(V.metaFile, V.meta, 'app');
  V.key = key;
  V.data = data;
  V.unlockedAt = Date.now();
  return true;
}

export async function unlock(pass) {
  if (!V.meta) throw new Error('还没有初始化');
  var key = await createVaultKey(pass, V.meta.salt, V.meta.iter || 120000);
  var box = await kq.readJSON(V.file, 'app');
  if (!box) throw new Error('数据文件丢失');
  var text;
  try {
    text = await open(key, box);
  } catch (e) {
    throw new Error('主密码不对');
  }
  var data;
  try {
    data = JSON.parse(text);
  } catch (e) {
    throw new Error('数据损坏');
  }
  if (!data.items) data.items = [];
  V.key = key;
  V.data = data;
  V.unlockedAt = Date.now();
  return true;
}

export function lock() {
  V.key = null;
  V.data = null;
}

export async function persist() {
  if (!V.key || !V.data) return;
  V.data.updated = Date.now();
  var box = await seal(V.key, JSON.stringify(V.data));
  await kq.writeJSON(V.file, box, 'app');
  touch();
}

export function touch() {
  V.unlockedAt = Date.now();
}

export async function changePass(pass) {
  var salt = randomB64(16);
  var iter = 120000;
  var key = await createVaultKey(pass, salt, iter);
  var box = await seal(key, JSON.stringify(V.data));
  await kq.writeJSON(V.file, box, 'app');
  V.meta = Object.assign({}, V.meta, { salt: salt, iter: iter });
  await kq.writeJSON(V.metaFile, V.meta, 'app');
  V.key = key;
  touch();
}

export function items() {
  return (V.data && V.data.items) || [];
}

export function tags() {
  var set = {};
  items().forEach(function (x) {
    (x.tags || []).forEach(function (t) {
      if (t) set[t] = (set[t] || 0) + 1;
    });
  });
  return Object.keys(set).map(function (k) {
    return { name: k, n: set[k] };
  }).sort(function (a, b) {
    return b.n - a.n;
  });
}

export function get(id) {
  var list = items();
  for (var i = 0; i < list.length; i++) if (list[i].id === id) return list[i];
  return null;
}

export async function save(item) {
  var list = items();
  var now = Date.now();
  if (!item.id) {
    item.id = uid('v');
    item.at = now;
    item.upd = now;
    list.push(item);
  } else {
    for (var i = 0; i < list.length; i++) {
      if (list[i].id === item.id) {
        item.upd = now;
        list[i] = item;
        break;
      }
    }
  }
  await persist();
  return item;
}

export async function remove(id) {
  V.data.items = items().filter(function (x) {
    return x.id !== id;
  });
  await persist();
}

export async function toggleFav(id) {
  var it = get(id);
  if (!it) return;
  it.fav = !it.fav;
  await persist();
  return it.fav;
}

export async function saveMeta(patch) {
  V.meta = Object.assign({}, V.meta, patch);
  await kq.writeJSON(V.metaFile, V.meta, 'app');
}

export async function backup() {
  var box = await kq.readJSON(V.file, 'app');
  var pack = { app: 'kqp-vault', v: 1, meta: V.meta, box: box, at: Date.now() };
  var text = JSON.stringify(pack);
  var name = 'vault-' + fmtDay(Date.now()).replace(/-/g, '') + '.kqv';
  var dir = 'Download/密码本';
  return kq.exportTextSafe(dir, name, text);
}

export async function listBackups() {
  try {
    var r = await kq.listDir('Download/密码本', 'shared');
    return r.items.filter(function (x) {
      return !x.dir && /\.kqv$/i.test(x.name);
    }).map(function (x) {
      return { name: x.name, size: x.size, time: x.time, where: 'shared' };
    });
  } catch (e) {
    return [];
  }
}

export async function importBackup(name, where, pass) {
  var raw;
  if (where === 'shared') {
    var r = await kq.readFile('Download/密码本/' + name, 'shared');
    raw = r.b64 ? atob(r.b64) : r.text;
  } else {
    var r2 = await kq.readFile(name, 'app');
    raw = r2.b64 ? atob(r2.b64) : r2.text;
  }
  var pack;
  try {
    pack = JSON.parse(decodeURIComponent(escape(raw)));
  } catch (e) {
    try {
      pack = JSON.parse(raw);
    } catch (e2) {
      throw new Error('不是本程序导出的备份');
    }
  }
  if (!pack || pack.app !== 'kqp-vault' || !pack.meta || !pack.box) throw new Error('备份格式不对');
  var key = await createVaultKey(pass, pack.meta.salt, pack.meta.iter || 120000);
  var text;
  try {
    text = await open(key, pack.box);
  } catch (e) {
    throw new Error('这个备份的主密码不对');
  }
  var data = JSON.parse(text);
  if (!data.items) data.items = [];
  return { data: data, meta: pack.meta };
}

export async function replaceAll(data) {
  V.data = data;
  await persist();
}

export function genPassword(opt) {
  opt = opt || {};
  var len = Math.max(6, Math.min(64, opt.len || 16));
  var sets = [];
  if (opt.lower !== false) sets.push('abcdefghijkmnopqrstuvwxyz');
  if (opt.upper) sets.push('ABCDEFGHJKLMNPQRSTUVWXYZ');
  if (opt.digit !== false) sets.push('23456789');
  if (opt.symbol) sets.push('!@#$%^&*-_=+?');
  if (!sets.length) sets.push('abcdefghijkmnopqrstuvwxyz23456789');
  var all = sets.join('');
  var out = [];
  sets.forEach(function (s) {
    out.push(pick(s));
  });
  while (out.length < len) out.push(pick(all));
  for (var i = out.length - 1; i > 0; i--) {
    var j = randInt(i + 1);
    var t = out[i];
    out[i] = out[j];
    out[j] = t;
  }
  return out.join('').slice(0, len);
}

function pick(s) {
  return s.charAt(randInt(s.length));
}

function randInt(n) {
  if (window.crypto && crypto.getRandomValues) {
    var a = new Uint32Array(1);
    var lim = Math.floor(4294967296 / n) * n;
    var v = 0;
    do {
      crypto.getRandomValues(a);
      v = a[0];
    } while (v >= lim);
    return v % n;
  }
  return Math.floor(Math.random() * n);
}

export { strength };
