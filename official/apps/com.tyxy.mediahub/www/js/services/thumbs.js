import { readFile, writeB64, thumbName, IMAGE_LIMIT, VIDEO_THUMB_LIMIT } from '../api/kq.js';
import { hashKey, b64ToBlob, mimeOf, extOf } from '../core/fmt.js';

var mem = new Map();
var MEM_MAX = 240;
var pending = new Map();
var queue = [];
var running = 0;
var CONC = 2;
var written = 0;
var failed = new Set();
var generation = 0;

export var stats = { generated: 0, cached: 0, skipped: 0, bytes: 0 };

export function keyOf(item) {
  if (!item.key) item.key = hashKey(item.p + '|' + item.s + '|' + item.t);
  return item.key;
}

export function clearMem() {
  mem.clear();
  failed.clear();
  generation++;
}

export function forget(item) {
  var key = keyOf(item);
  failed.delete(key);
  mem.delete(key);
  pending.delete(key);
}

function remember(key, url) {
  if (mem.size >= MEM_MAX) {
    var first = mem.keys().next();
    if (!first.done) mem.delete(first.value);
  }
  mem.set(key, url);
}

function pump() {
  while (running < CONC && queue.length) {
    var job = queue.shift();
    running++;
    job.fn().then(function (v) {
      job.resolve(v);
    }).catch(function () {
      job.resolve('');
    }).then(function () {
      running--;
      pump();
    });
  }
}

function enqueue(fn, priority) {
  return new Promise(function (resolve) {
    var job = { fn: fn, resolve: resolve };
    if (priority) queue.unshift(job);
    else queue.push(job);
    pump();
  });
}

function waitEvent(el, name, ms) {
  return new Promise(function (resolve, reject) {
    var done = false;
    var timer = setTimeout(function () { finish(new Error('timeout')); }, ms);
    function finish(err) {
      if (done) return;
      done = true;
      clearTimeout(timer);
      el.removeEventListener(name, ok);
      el.removeEventListener('error', bad);
      if (err) reject(err); else resolve();
    }
    function ok() { finish(null); }
    function bad() { finish(new Error('decode')); }
    el.addEventListener(name, ok);
    el.addEventListener('error', bad);
  });
}

function drawCover(src, sw, sh, size) {
  var canvas = document.createElement('canvas');
  canvas.width = size;
  canvas.height = size;
  var ctx = canvas.getContext('2d');
  ctx.fillStyle = '#0b1220';
  ctx.fillRect(0, 0, size, size);
  if (!sw || !sh) return canvas.toDataURL('image/jpeg', 0.7);
  var scale = Math.max(size / sw, size / sh);
  var w = sw * scale;
  var h = sh * scale;
  ctx.drawImage(src, (size - w) / 2, (size - h) / 2, w, h);
  return canvas.toDataURL('image/jpeg', 0.7);
}

async function genImage(item) {
  if (item.s > IMAGE_LIMIT) {
    stats.skipped++;
    return '';
  }
  var e = extOf(item.p);
  if (e === 'heic' || e === 'heif') {
    stats.skipped++;
    return '';
  }
  var r = await readFile(item.p, 'shared');
  if (!r.b64) return '';
  var blob = b64ToBlob(r.b64, mimeOf(item.p));
  var url = URL.createObjectURL(blob);
  try {
    var img = new Image();
    img.decoding = 'async';
    img.src = url;
    if (img.decode) {
      await img.decode();
    } else {
      await waitEvent(img, 'load', 8000);
    }
    var sw = img.naturalWidth;
    var sh = img.naturalHeight;
    if (!sw || !sh) return '';
    item.w = sw;
    item.h = sh;
    return drawCover(img, sw, sh, 360);
  } finally {
    URL.revokeObjectURL(url);
  }
}

async function genVideo(item) {
  if (item.s > VIDEO_THUMB_LIMIT) {
    stats.skipped++;
    return '';
  }
  var r = await readFile(item.p, 'shared');
  if (!r.b64) return '';
  var blob = b64ToBlob(r.b64, mimeOf(item.p));
  var url = URL.createObjectURL(blob);
  var v = document.createElement('video');
  v.muted = true;
  v.playsInline = true;
  v.preload = 'metadata';
  v.src = url;
  try {
    await waitEvent(v, 'loadedmetadata', 8000);
    if (isFinite(v.duration) && v.duration > 0) item.dur = v.duration;
    item.w = v.videoWidth || 0;
    item.h = v.videoHeight || 0;
    var target = isFinite(v.duration) ? Math.min(Math.max(0.15, v.duration * 0.15), 3) : 0.2;
    v.currentTime = target;
    try {
      await waitEvent(v, 'seeked', 6000);
    } catch (e) { }
    if (!v.videoWidth || !v.videoHeight) return '';
    return drawCover(v, v.videoWidth, v.videoHeight, 360);
  } finally {
    try { v.removeAttribute('src'); v.load(); } catch (e) { }
    URL.revokeObjectURL(url);
  }
}

async function fromDisk(key) {
  try {
    var r = await readFile(thumbName(key), 'app');
    if (!r.b64) return '';
    stats.cached++;
    return 'data:image/jpeg;base64,' + r.b64;
  } catch (e) {
    return '';
  }
}

async function saveDisk(key, dataUrl) {
  try {
    var idx = dataUrl.indexOf(',');
    if (idx < 0) return;
    var b64 = dataUrl.slice(idx + 1);
    if (b64.length > 400000) return;
    await writeB64(thumbName(key), b64, 'app');
    written++;
    stats.bytes += Math.round(b64.length * 0.75);
  } catch (e) { }
}

export function getThumb(item, priority) {
  var key = keyOf(item);
  if (mem.has(key)) {
    var hit = mem.get(key);
    mem.delete(key);
    mem.set(key, hit);
    return Promise.resolve(hit);
  }
  if (pending.has(key)) return pending.get(key);
  if (failed.has(key)) return Promise.resolve('');
  var gen = generation;
  var job = enqueue(async function () {
    var hit = await fromDisk(key);
    if (hit) {
      remember(key, hit);
      return hit;
    }
    var out = '';
    if (item.k === 'image') out = await genImage(item);
    else if (item.k === 'video') out = await genVideo(item);
    if (out) {
      if (gen === generation) remember(key, out);
      stats.generated++;
      saveDisk(key, out);
    } else {
      failed.add(key);
    }
    return out;
  }, priority);
  var wrapped = job.then(function (v) {
    pending.delete(key);
    return v;
  }, function () {
    pending.delete(key);
    return '';
  });
  pending.set(key, wrapped);
  return wrapped;
}

export function queueSize() {
  return queue.length + running;
}

export var thumbWrites = function () { return written; };
