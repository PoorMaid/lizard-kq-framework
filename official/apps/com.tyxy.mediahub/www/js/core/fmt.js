export function esc(s) {
  return String(s == null ? '' : s).replace(/[&<>"']/g, function (c) {
    return { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c];
  });
}

export function fmtSize(n) {
  n = Number(n) || 0;
  if (n < 1024) return n + ' B';
  if (n < 1048576) return (n / 1024).toFixed(1) + ' KB';
  if (n < 1073741824) return (n / 1048576).toFixed(1) + ' MB';
  return (n / 1073741824).toFixed(2) + ' GB';
}

export function pad2(n) {
  return n < 10 ? '0' + n : '' + n;
}

export function fmtTime(ms) {
  if (!ms) return '';
  var d = new Date(Number(ms));
  if (isNaN(d.getTime())) return '';
  var now = new Date();
  var hm = pad2(d.getHours()) + ':' + pad2(d.getMinutes());
  if (d.getFullYear() === now.getFullYear() && d.getMonth() === now.getMonth() && d.getDate() === now.getDate()) {
    return '今天 ' + hm;
  }
  if (d.getFullYear() === now.getFullYear()) {
    return d.getMonth() + 1 + '月' + d.getDate() + '日 ' + hm;
  }
  return d.getFullYear() + '/' + pad2(d.getMonth() + 1) + '/' + pad2(d.getDate());
}

export function fmtDay(ms) {
  if (!ms) return '未知日期';
  var d = new Date(Number(ms));
  if (isNaN(d.getTime())) return '未知日期';
  var now = new Date();
  var sameYear = d.getFullYear() === now.getFullYear();
  if (sameYear && d.getMonth() === now.getMonth() && d.getDate() === now.getDate()) return '今天';
  if (sameYear) return d.getMonth() + 1 + '月' + d.getDate() + '日';
  return d.getFullYear() + '年' + (d.getMonth() + 1) + '月';
}

export function dayKey(ms) {
  var d = new Date(Number(ms) || 0);
  if (isNaN(d.getTime())) return '0';
  return d.getFullYear() + '-' + pad2(d.getMonth() + 1) + '-' + pad2(d.getDate());
}

export function fmtFullTime(ms) {
  if (!ms) return '未知';
  var d = new Date(ms);
  return d.getFullYear() + '-' + pad2(d.getMonth() + 1) + '-' + pad2(d.getDate()) + ' ' + pad2(d.getHours()) + ':' + pad2(d.getMinutes());
}

export function fmtDur(sec) {
  if (!isFinite(sec) || sec <= 0) return '';
  sec = Math.round(sec);
  var m = Math.floor(sec / 60);
  var s = sec % 60;
  if (m >= 60) {
    var h = Math.floor(m / 60);
    return h + ':' + pad2(m % 60) + ':' + pad2(s);
  }
  return m + ':' + pad2(s);
}

export function baseName(p) {
  var i = String(p || '').lastIndexOf('/');
  return i < 0 ? String(p || '') : String(p).slice(i + 1);
}

export function parentOf(p) {
  var s = String(p || '');
  var i = s.lastIndexOf('/');
  return i <= 0 ? '' : s.slice(0, i);
}

export function joinPath(dir, name) {
  if (!dir) return name;
  return String(dir).replace(/\/+$/, '') + '/' + name;
}

export function extOf(name) {
  var s = baseName(name).toLowerCase();
  var i = s.lastIndexOf('.');
  return i <= 0 ? '' : s.slice(i + 1);
}

export var IMAGE_EXT = ['jpg', 'jpeg', 'png', 'webp', 'gif', 'bmp', 'avif', 'heic', 'heif', 'jfif'];
export var VIDEO_EXT = ['mp4', 'm4v', 'mkv', 'webm', '3gp', '3g2', 'mov', 'ts', 'flv', 'avi', 'wmv', 'mpg', 'mpeg'];
export var AUDIO_EXT = ['mp3', 'm4a', 'aac', 'flac', 'wav', 'ogg', 'opus', 'amr', 'mid', 'midi', 'ape'];

export var KIND_NAME = { image: '图片', video: '视频', audio: '音频' };
export var KIND_GLYPH = { image: '图', video: '▶', audio: '♪' };

export function kindOf(name) {
  var e = extOf(name);
  if (IMAGE_EXT.indexOf(e) >= 0) return 'image';
  if (VIDEO_EXT.indexOf(e) >= 0) return 'video';
  if (AUDIO_EXT.indexOf(e) >= 0) return 'audio';
  return '';
}

export function isHeic(name) {
  return /\.(heic|heif)$/i.test(name);
}

export function mimeOf(name) {
  var e = extOf(name);
  var m = {
    jpg: 'image/jpeg', jpeg: 'image/jpeg', jfif: 'image/jpeg', png: 'image/png', webp: 'image/webp',
    gif: 'image/gif', bmp: 'image/bmp', avif: 'image/avif', heic: 'image/heic', heif: 'image/heif',
    mp4: 'video/mp4', m4v: 'video/mp4', webm: 'video/webm', mkv: 'video/x-matroska', '3gp': 'video/3gpp',
    '3g2': 'video/3gpp2', mov: 'video/quicktime', ts: 'video/mp2t', flv: 'video/x-flv', avi: 'video/x-msvideo',
    wmv: 'video/x-ms-wmv', mpg: 'video/mpeg', mpeg: 'video/mpeg',
    mp3: 'audio/mpeg', m4a: 'audio/mp4', aac: 'audio/aac', flac: 'audio/flac', wav: 'audio/wav',
    ogg: 'audio/ogg', opus: 'audio/opus', amr: 'audio/amr', mid: 'audio/midi', midi: 'audio/midi', ape: 'audio/x-ape'
  };
  return m[e] || 'application/octet-stream';
}

export function hashKey(str) {
  var s = String(str);
  var h1 = 0x811c9dc5;
  var h2 = 0x01000193;
  for (var i = 0; i < s.length; i++) {
    var c = s.charCodeAt(i);
    h1 ^= c;
    h1 = (h1 + ((h1 << 1) + (h1 << 4) + (h1 << 7) + (h1 << 8) + (h1 << 24))) >>> 0;
    h2 = ((h2 ^ c) * 16777619) >>> 0;
  }
  var a = h1.toString(16);
  var b = h2.toString(16);
  while (a.length < 8) a = '0' + a;
  while (b.length < 8) b = '0' + b;
  return a + b + s.length.toString(16);
}

export function bytesToB64(u8) {
  var chunk = 0x8000;
  var out = '';
  for (var i = 0; i < u8.length; i += chunk) {
    out += String.fromCharCode.apply(null, u8.subarray(i, i + chunk));
  }
  return btoa(out);
}

export function b64ToBytes(b64) {
  var raw = atob(b64 || '');
  var u8 = new Uint8Array(raw.length);
  for (var i = 0; i < raw.length; i++) u8[i] = raw.charCodeAt(i);
  return u8;
}

export function b64ToBlob(b64, mime) {
  return new Blob([b64ToBytes(b64)], { type: mime || 'application/octet-stream' });
}

export function textToB64(str) {
  return bytesToB64(new TextEncoder().encode(str));
}

export function b64ToText(b64) {
  return new TextDecoder().decode(b64ToBytes(b64));
}

export function dataUrlOf(b64, mime) {
  return 'data:' + (mime || 'application/octet-stream') + ';base64,' + b64;
}

export function sleep(ms) {
  return new Promise(function (r) { setTimeout(r, ms); });
}

export function clamp(v, a, b) {
  return v < a ? a : v > b ? b : v;
}
