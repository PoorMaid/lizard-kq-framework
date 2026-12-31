import * as kq from '../kit/kq.js';
import { baseName, dirName, joinPath, extOf, fmtSize, fmtTime, b64ToText } from '../kit/fmt.js';

var IMG = ['jpg', 'jpeg', 'png', 'gif', 'webp', 'bmp', 'heic', 'heif', 'svg'];
var VID = ['mp4', 'mkv', 'mov', 'avi', 'webm', '3gp', 'flv', 'ts', 'm4v'];
var AUD = ['mp3', 'm4a', 'aac', 'wav', 'flac', 'ogg', 'opus', 'amr'];
var DOC = ['pdf', 'doc', 'docx', 'xls', 'xlsx', 'ppt', 'pptx', 'epub'];
var CODE = ['js', 'mjs', 'ts', 'json', 'html', 'htm', 'css', 'java', 'kt', 'py', 'c', 'h', 'cpp', 'sh', 'xml', 'yml', 'yaml', 'ini', 'conf', 'sql', 'gradle'];
var TXT = ['txt', 'md', 'log', 'csv', 'tsv'];
var ZIP = ['zip', 'rar', '7z', 'tar', 'gz', 'bz2', 'xz', 'apks'];
var APK = ['apk', 'xapk', 'kqpg'];

export var TYPE = {
  dir: { ch: '夹', cls: 'dir', name: '文件夹' },
  img: { ch: '图', cls: 'img', name: '图片' },
  vid: { ch: '影', cls: 'vid', name: '视频' },
  aud: { ch: '音', cls: 'aud', name: '音频' },
  doc: { ch: '文', cls: 'doc', name: '文档' },
  code: { ch: '码', cls: 'code', name: '代码' },
  txt: { ch: '本', cls: 'txt', name: '文本' },
  zip: { ch: '压', cls: 'zip', name: '压缩包' },
  apk: { ch: '装', cls: 'apk', name: '安装包' },
  other: { ch: '件', cls: 'other', name: '文件' }
};

export function typeOf(name, dir) {
  if (dir) return 'dir';
  var e = extOf(name);
  if (IMG.indexOf(e) >= 0) return 'img';
  if (VID.indexOf(e) >= 0) return 'vid';
  if (AUD.indexOf(e) >= 0) return 'aud';
  if (DOC.indexOf(e) >= 0) return 'doc';
  if (ZIP.indexOf(e) >= 0) return 'zip';
  if (APK.indexOf(e) >= 0) return 'apk';
  if (TXT.indexOf(e) >= 0) return 'txt';
  if (CODE.indexOf(e) >= 0) return 'code';
  return 'other';
}

export function mimeOf(name) {
  var e = extOf(name);
  if (e === 'jpg' || e === 'jpeg') return 'image/jpeg';
  if (e === 'png') return 'image/png';
  if (e === 'gif') return 'image/gif';
  if (e === 'webp') return 'image/webp';
  if (e === 'bmp') return 'image/bmp';
  if (e === 'svg') return 'image/svg+xml';
  return 'application/octet-stream';
}

export async function list(path) {
  var r = await kq.listDir(path, 'shared');
  return r.items.map(function (x) {
    return {
      name: x.name,
      path: joinPath(path, x.name),
      dir: x.dir,
      size: x.size,
      time: x.time,
      type: typeOf(x.name, x.dir)
    };
  });
}

export function parentOf(path) {
  return dirName(path);
}

export function statOf(items) {
  var d = 0;
  var f = 0;
  var size = 0;
  items.forEach(function (x) {
    if (x.dir) d++;
    else {
      f++;
      size += x.size;
    }
  });
  return { dirs: d, files: f, size: size };
}

export function sortItems(items, key, desc) {
  var k = key || 'name';
  var dirs = items.filter(function (x) { return x.dir; });
  var files = items.filter(function (x) { return !x.dir; });
  var cmp = function (a, b) {
    var r = 0;
    if (k === 'time') r = a.time - b.time;
    else if (k === 'size') r = a.size - b.size;
    else if (k === 'type') r = a.type < b.type ? -1 : (a.type > b.type ? 1 : 0);
    else r = a.name.localeCompare(b.name, 'zh-Hans-CN');
    if (r === 0) r = a.name.localeCompare(b.name, 'zh-Hans-CN');
    return desc ? -r : r;
  };
  dirs.sort(function (a, b) {
    var r = a.name.localeCompare(b.name, 'zh-Hans-CN');
    return desc ? -r : r;
  });
  files.sort(cmp);
  return dirs.concat(files);
}

export function canText(name, size) {
  var t = typeOf(name, false);
  if (t !== 'txt' && t !== 'code' && t !== 'other') return false;
  return size <= 2 * 1024 * 1024;
}

export function canImage(name, size) {
  return typeOf(name, false) === 'img' && size <= 6 * 1024 * 1024;
}

export async function readText(path, limit) {
  var max = Math.min(limit || 65536, 262144);
  var r = await kq.readFile(path, 'shared', { length: max });
  var text = r.b64 ? b64ToText(r.b64) : (r.text || '');
  return { text: text, size: r.size, total: r.total || r.size, truncated: (r.total || r.size) > max };
}

export async function readImage(path) {
  var r = await kq.readFile(path, 'shared');
  if (!r.b64) throw new Error('读取失败');
  return 'data:' + mimeOf(path) + ';base64,' + r.b64;
}

export async function readBytes(path) {
  var r = await kq.readFile(path, 'shared');
  return r.b64;
}

export async function remove(path) {
  await kq.del(path, 'shared');
}

export async function makeDir(path) {
  await kq.mkdir(path, 'shared');
}

export async function rename(path, next) {
  var name = baseName(path);
  var dir = dirName(path);
  var target = joinPath(dir, next);
  var meta = await kq.readMeta(path, 'shared');
  var size = meta ? meta.size : 0;
  if (size > 16 * 1024 * 1024) {
    throw new Error('超过 16MB 的文件暂不支持重命名，请用其它文件工具处理');
  }
  var b64 = await readBytes(path);
  await kq.writeB64(target, b64, 'shared');
  await kq.del(path, 'shared');
  return { from: name, to: next };
}

export async function search(root, kw, opt) {
  var o = opt || {};
  var depth = o.depth || 3;
  var limit = o.limit || 600;
  var token = o.token || { stop: false };
  var out = [];
  var seen = 0;
  async function walk(path, d) {
    if (token.stop || out.length >= limit) return;
    var items;
    try {
      items = await list(path);
    } catch (e) {
      return;
    }
    for (var i = 0; i < items.length; i++) {
      if (token.stop || out.length >= limit) return;
      var it = items[i];
      seen++;
      if (o.onStep) o.onStep(seen, out.length);
      if (it.name.toLowerCase().indexOf(kw) >= 0) out.push(it);
      if (it.dir && d < depth) await walk(it.path, d + 1);
    }
  }
  await walk(root, 1);
  return { items: out, seen: seen, cut: out.length >= limit };
}

