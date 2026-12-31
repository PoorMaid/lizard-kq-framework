import { makeQR } from '../lib/qr.js';
import * as kq from '../kit/kq.js';
import { fmtDay } from '../kit/fmt.js';

export function build(text, level) {
  var bytes = utf8Len(text);
  if (bytes > 900) throw new Error('内容太长（' + bytes + ' 字节），二维码最多支持约 900 字节，建议缩短或降低纠错等级');
  return makeQR(text, level || 'M', 0);
}

export function utf8Len(s) {
  var n = 0;
  for (var i = 0; i < s.length; i++) {
    var c = s.charCodeAt(i);
    if (c < 0x80) n += 1;
    else if (c < 0x800) n += 2;
    else if (c >= 0xd800 && c <= 0xdbff) {
      n += 4;
      i++;
    } else n += 3;
  }
  return n;
}

export function draw(canvas, qr, opt) {
  opt = opt || {};
  var size = opt.size || 720;
  var quiet = opt.quiet == null ? 4 : opt.quiet;
  var total = qr.n + quiet * 2;
  var cell = Math.max(1, Math.floor(size / total));
  var w = cell * total;
  canvas.width = w;
  canvas.height = w;
  var ctx = canvas.getContext('2d');
  ctx.fillStyle = opt.bg || '#ffffff';
  ctx.fillRect(0, 0, w, w);
  ctx.fillStyle = opt.fg || '#0b0f14';
  var r = opt.round ? cell * 0.32 : 0;
  for (var row = 0; row < qr.n; row++) {
    for (var col = 0; col < qr.n; col++) {
      if (!qr.dark(row, col)) continue;
      var x = (col + quiet) * cell;
      var y = (row + quiet) * cell;
      if (r > 0) roundRect(ctx, x, y, cell, cell, r);
      else ctx.fillRect(x, y, cell, cell);
    }
  }
  return { px: w, cell: cell, modules: qr.n };
}

function roundRect(ctx, x, y, w, h, r) {
  ctx.beginPath();
  ctx.moveTo(x + r, y);
  ctx.arcTo(x + w, y, x + w, y + h, r);
  ctx.arcTo(x + w, y + h, x, y + h, r);
  ctx.arcTo(x, y + h, x, y, r);
  ctx.arcTo(x, y, x + w, y, r);
  ctx.closePath();
  ctx.fill();
}

export async function savePng(canvas, name) {
  var b64 = canvas.toDataURL('image/png').split(',')[1];
  var dir = 'Download/二维码/' + fmtDay(Date.now()).replace(/-/g, '');
  var file = name || ('QR-' + Date.now() + '.png');
  var saved = await kq.exportB64Safe(dir, file, b64);
  return saved.where;
}

export function wifiText(o) {
  var esc = function (s) {
    return String(s || '').replace(/([\\;,:"])/g, '\\$1');
  };
  var t = 'WIFI:';
  if (o.hidden) t += 'H:true;';
  t += 'T:' + (o.auth || 'WPA') + ';';
  t += 'S:' + esc(o.ssid) + ';';
  if ((o.auth || 'WPA') !== 'nopass') t += 'P:' + esc(o.pass) + ';';
  return t + ';';
}

export function vcardText(o) {
  var L = ['BEGIN:VCARD', 'VERSION:3.0'];
  L.push('FN:' + (o.name || ''));
  L.push('N:' + (o.name || '') + ';;;;');
  if (o.tel) L.push('TEL;TYPE=CELL:' + o.tel);
  if (o.mail) L.push('EMAIL:' + o.mail);
  if (o.org) L.push('ORG:' + o.org);
  if (o.vurl || o.url) L.push('URL:' + (o.vurl || o.url));
  L.push('END:VCARD');
  return L.join('\n');
}
