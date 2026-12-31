import * as kq from '../kit/kq.js';
import { extOf, baseName, fmtDay, b64ToBytes } from '../kit/fmt.js';

var ROOTS = ['DCIM/Camera', 'Pictures', 'Download', 'Pictures/Screenshots', 'Pictures/WeiXin', 'Movies'];
var IMG = /\.(jpe?g|png|webp|gif|bmp|avif)$/i;
var HEIC = /\.(heic|heif)$/i;

export function isImage(name) {
  return IMG.test(name) || HEIC.test(name);
}

export function isHeic(name) {
  return HEIC.test(name);
}

export async function scan(onTick) {
  var out = [];
  var seen = {};
  for (var i = 0; i < ROOTS.length; i++) {
    var root = ROOTS[i];
    try {
      var r = await kq.listDir(root, 'shared');
      for (var j = 0; j < r.items.length; j++) {
        var x = r.items[j];
        if (x.dir) continue;
        if (!isImage(x.name)) continue;
        var p = root + '/' + x.name;
        if (seen[p]) continue;
        seen[p] = 1;
        out.push({ path: p, name: x.name, size: x.size, time: x.time, root: root, heic: isHeic(x.name) });
      }
    } catch (e) {
    }
    if (onTick) onTick(out.length);
  }
  out.sort(function (a, b) {
    return (b.time || 0) - (a.time || 0);
  });
  return out.slice(0, 300);
}

export async function readBytes(path, scope) {
  var r = await kq.readFile(path, scope || 'shared', {});
  if (!r.b64) throw new Error('读不到文件内容');
  return { bytes: b64ToBytes(r.b64), size: r.size, b64: r.b64 };
}

export function urlOf(bytes, mime) {
  try {
    return URL.createObjectURL(new Blob([bytes], { type: mime || 'image/jpeg' }));
  } catch (e) {
    return '';
  }
}

export function releaseFile(f) {
  if (!f) return;
  if (f.url) {
    try { URL.revokeObjectURL(f.url); } catch (e) {}
  }
  f.url = null;
}

export function mimeOf(name) {
  var e = extOf(name).toLowerCase();
  if (e === 'png') return 'image/png';
  if (e === 'webp') return 'image/webp';
  if (e === 'gif') return 'image/gif';
  if (e === 'bmp') return 'image/bmp';
  if (e === 'avif') return 'image/avif';
  return 'image/jpeg';
}

export function loadImage(url) {
  return new Promise(function (resolve, reject) {
    var img = new Image();
    img.onload = function () {
      resolve(img);
    };
    img.onerror = function () {
      reject(new Error('这张图解码失败（可能是 HEIC 或文件损坏）'));
    };
    img.src = url;
  });
}

export async function openFile(item) {
  var r = await readBytes(item.path, 'shared');
  var url = urlOf(r.bytes, mimeOf(item.name));
  var img;
  try {
    img = await loadImage(url);
  } catch (e) {
    if (url) { try { URL.revokeObjectURL(url); } catch (x) {} }
    throw e;
  }
  return { img: img, url: url, bytes: r.bytes, name: item.name, path: item.path, size: r.size };
}

export function canvasToB64(canvas, format, quality) {
  return new Promise(function (resolve, reject) {
    var mime = format === 'png' ? 'image/png' : (format === 'webp' ? 'image/webp' : 'image/jpeg');
    try {
      canvas.toBlob(function (blob) {
        if (!blob) return reject(new Error('导出失败'));
        var fr = new FileReader();
        fr.onload = function () {
          var s = String(fr.result || '');
          resolve({ b64: s.slice(s.indexOf(',') + 1), mime: mime, size: blob.size });
        };
        fr.onerror = function () {
          reject(new Error('读取导出结果失败'));
        };
        fr.readAsDataURL(blob);
      }, mime, quality == null ? 0.9 : quality);
    } catch (e) {
      reject(e);
    }
  });
}

export async function exportCanvas(canvas, opt) {
  opt = opt || {};
  var r = await canvasToB64(canvas, opt.format || 'jpg', opt.quality);
  if (r.size > kq.WRITE_LIMIT) throw new Error('导出文件超过 32MB，请降低尺寸或质量');
  var dir = opt.dir || ('Download/图片工坊/' + fmtDay(Date.now()).replace(/-/g, ''));
  var name = opt.name || ('IMG-' + Date.now() + '.' + (opt.format === 'png' ? 'png' : 'jpg'));
  var saved = await kq.exportB64Safe(dir, name, r.b64);
  return { where: saved.where, size: r.size };
}

export function outName(name, format) {
  return baseName(name) + '-' + Date.now().toString(36).slice(-4) + '.' + (format === 'png' ? 'png' : 'jpg');
}

export function sourceRect(img, ratio) {
  var W = img.naturalWidth || img.width;
  var H = img.naturalHeight || img.height;
  if (!ratio || ratio === 'free') return { x: 0, y: 0, w: W, h: H };
  var parts = ratio.split(':');
  var rw = Number(parts[0]) || 1;
  var rh = Number(parts[1]) || 1;
  var target = rw / rh;
  var cur = W / H;
  if (cur > target) {
    var w = Math.round(H * target);
    return { x: Math.round((W - w) / 2), y: 0, w: w, h: H };
  }
  var h = Math.round(W / target);
  return { x: 0, y: Math.round((H - h) / 2), w: W, h: h };
}

export function render(canvas, img, st, maxSide) {
  var src = sourceRect(img, st.ratio);
  var cw = st.rot % 180 ? src.h : src.w;
  var ch = st.rot % 180 ? src.w : src.h;
  var scale = 1;
  if (maxSide && Math.max(cw, ch) > maxSide) scale = maxSide / Math.max(cw, ch);
  canvas.width = Math.max(1, Math.round(cw * scale));
  canvas.height = Math.max(1, Math.round(ch * scale));
  var ctx = canvas.getContext('2d');
  var fx = st.fx || {};
  var filter = [];
  if (fx.b && fx.b !== 100) filter.push('brightness(' + fx.b + '%)');
  if (fx.c && fx.c !== 100) filter.push('contrast(' + fx.c + '%)');
  if (fx.s && fx.s !== 100) filter.push('saturate(' + fx.s + '%)');
  if (fx.sepia) filter.push('sepia(' + fx.sepia + '%)');
  if (fx.gray) filter.push('grayscale(100%)');
  if (fx.blur) filter.push('blur(' + fx.blur + 'px)');
  ctx.save();
  ctx.clearRect(0, 0, canvas.width, canvas.height);
  if (filter.length) ctx.filter = filter.join(' ');
  ctx.translate(canvas.width / 2, canvas.height / 2);
  if (st.rot) ctx.rotate(st.rot * Math.PI / 180);
  if (st.flipX || st.flipY) ctx.scale(st.flipX ? -1 : 1, st.flipY ? -1 : 1);
  ctx.drawImage(img, src.x, src.y, src.w, src.h, -src.w * scale / 2, -src.h * scale / 2, src.w * scale, src.h * scale);
  ctx.restore();
  if (st.watermark && st.watermark.text) {
    ctx.save();
    if (filter.length) ctx.filter = 'none';
    drawMark(canvas, st.watermark);
    ctx.restore();
  }
}

function drawMark(canvas, wm) {
  var ctx = canvas.getContext('2d');
  var fs = Math.max(12, Math.round(canvas.width * (wm.scale || 0.045)));
  ctx.save();
  ctx.font = '600 ' + fs + 'px sans-serif';
  ctx.textBaseline = 'bottom';
  var pad = Math.round(fs * 0.5);
  ctx.globalAlpha = wm.opacity == null ? 0.75 : wm.opacity;
  ctx.fillStyle = '#ffffff';
  ctx.shadowColor = 'rgba(0,0,0,0.55)';
  ctx.shadowBlur = Math.round(fs * 0.35);
  var x = pad;
  var y = canvas.height - pad;
  if (wm.pos === 'br') {
    x = canvas.width - ctx.measureText(wm.text).width - pad;
  } else if (wm.pos === 'bl') {
    x = pad;
  } else if (wm.pos === 'tr') {
    x = canvas.width - ctx.measureText(wm.text).width - pad;
    y = fs + pad;
  } else if (wm.pos === 'tl') {
    y = fs + pad;
  } else {
    x = (canvas.width - ctx.measureText(wm.text).width) / 2;
    y = canvas.height - pad;
  }
  ctx.fillText(wm.text, x, y);
  ctx.restore();
}
