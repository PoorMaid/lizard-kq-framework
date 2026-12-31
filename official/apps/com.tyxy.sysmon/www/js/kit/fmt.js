export function pad2(n) {
  return n < 10 ? '0' + n : '' + n;
}

export function clamp(v, a, b) {
  v = Number(v) || 0;
  return v < a ? a : v > b ? b : v;
}

export function esc(s) {
  return String(s == null ? '' : s)
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#39;');
}

export function fmtSize(b) {
  b = Number(b) || 0;
  if (b <= 0) return '0 B';
  var u = ['B', 'KB', 'MB', 'GB', 'TB'];
  var i = 0;
  while (b >= 1024 && i < u.length - 1) {
    b = b / 1024;
    i++;
  }
  return (b >= 100 || i === 0 ? Math.round(b) : b.toFixed(1)) + ' ' + u[i];
}

export function fmtNum(n, digits) {
  n = Number(n) || 0;
  var d = digits == null ? 0 : digits;
  var s = n.toFixed(d);
  var p = s.split('.');
  p[0] = p[0].replace(/\B(?=(\d{3})+(?!\d))/g, ',');
  return p.join('.');
}

export function fmtTime(ms) {
  ms = Number(ms) || 0;
  if (!ms) return '';
  var d = new Date(ms);
  var now = new Date();
  var t = pad2(d.getHours()) + ':' + pad2(d.getMinutes());
  var d0 = new Date(now.getFullYear(), now.getMonth(), now.getDate()).getTime();
  var day = new Date(d.getFullYear(), d.getMonth(), d.getDate()).getTime();
  if (day === d0) return '今天 ' + t;
  if (day === d0 - 86400000) return '昨天 ' + t;
  if (d.getFullYear() === now.getFullYear()) return (d.getMonth() + 1) + '月' + d.getDate() + '日 ' + t;
  return d.getFullYear() + '-' + pad2(d.getMonth() + 1) + '-' + pad2(d.getDate());
}

export function fmtDay(ms) {
  var d = new Date(Number(ms) || 0);
  return d.getFullYear() + '-' + pad2(d.getMonth() + 1) + '-' + pad2(d.getDate());
}

export function dayKey(ms) {
  var d = new Date(Number(ms) || 0);
  return d.getFullYear() + pad2(d.getMonth() + 1) + pad2(d.getDate());
}

export function fmtFullTime(ms) {
  var d = new Date(Number(ms) || 0);
  if (!ms) return '未知';
  return d.getFullYear() + '-' + pad2(d.getMonth() + 1) + '-' + pad2(d.getDate()) + ' ' + pad2(d.getHours()) + ':' + pad2(d.getMinutes());
}

export function fmtDur(sec) {
  sec = Math.max(0, Math.floor(Number(sec) || 0));
  var m = Math.floor(sec / 60);
  var s = sec % 60;
  return m + ':' + pad2(s);
}

export function fmtClock(sec) {
  sec = Math.max(0, Math.floor(Number(sec) || 0));
  var h = Math.floor(sec / 3600);
  var m = Math.floor((sec % 3600) / 60);
  var s = sec % 60;
  return (h ? pad2(h) + ':' : '') + pad2(m) + ':' + pad2(s);
}

export function baseName(p) {
  var s = String(p || '').replace(/\/+$/, '');
  var i = s.lastIndexOf('/');
  return i < 0 ? s : s.slice(i + 1);
}

export function dirName(p) {
  var s = String(p || '').replace(/\/+$/, '');
  var i = s.lastIndexOf('/');
  return i <= 0 ? '' : s.slice(0, i);
}

export function joinPath(a, b) {
  if (!a) return b || '';
  if (!b) return a;
  return String(a).replace(/\/+$/, '') + '/' + String(b).replace(/^\/+/, '');
}

export function extOf(name) {
  var s = String(name || '');
  var i = s.lastIndexOf('.');
  return i <= 0 ? '' : s.slice(i + 1).toLowerCase();
}

export function kindOf(name) {
  var e = extOf(name);
  if (e === 'jpg' || e === 'jpeg' || e === 'png' || e === 'webp' || e === 'gif' || e === 'bmp' || e === 'heic' || e === 'heif') return 'image';
  if (e === 'mp4' || e === 'mkv' || e === 'webm' || e === 'mov' || e === '3gp' || e === 'avi' || e === 'ts' || e === 'm4v') return 'video';
  if (e === 'mp3' || e === 'm4a' || e === 'aac' || e === 'wav' || e === 'ogg' || e === 'flac' || e === 'opus' || e === 'amr') return 'audio';
  return 'other';
}

export function hashStr(s) {
  var h = 2166136261;
  s = String(s || '');
  for (var i = 0; i < s.length; i++) {
    h ^= s.charCodeAt(i);
    h = (h * 16777619) >>> 0;
  }
  return h.toString(36);
}

export function b64ToBytes(b64) {
  var bin = atob(String(b64 || '').replace(/\s+/g, ''));
  var out = new Uint8Array(bin.length);
  for (var i = 0; i < bin.length; i++) out[i] = bin.charCodeAt(i);
  return out;
}

export function bytesToB64(bytes) {
  var CH = 8192;
  var arr = bytes instanceof Uint8Array ? bytes : new Uint8Array(bytes || []);
  var out = [];
  for (var i = 0; i < arr.length; i += CH) {
    out.push(String.fromCharCode.apply(null, arr.subarray(i, Math.min(i + CH, arr.length))));
  }
  return btoa(out.join(''));
}

export function textToB64(t) {
  var s = String(t == null ? '' : t);
  if (typeof TextEncoder !== 'undefined') return bytesToB64(new TextEncoder().encode(s));
  var utf = unescape(encodeURIComponent(s));
  return btoa(utf);
}

export function b64ToText(b64) {
  var bytes = b64ToBytes(b64);
  if (typeof TextDecoder !== 'undefined') return new TextDecoder().decode(bytes);
  var s = '';
  for (var i = 0; i < bytes.length; i += 8192) s += String.fromCharCode.apply(null, bytes.subarray(i, i + 8192));
  return decodeURIComponent(escape(s));
}

export function dataUrlOf(bytes, mime) {
  return 'data:' + (mime || 'application/octet-stream') + ';base64,' + bytesToB64(bytes);
}

export function fmtPct(v, digits) {
  return (Number(v) * 100).toFixed(digits == null ? 0 : digits) + '%';
}

export function truncate(s, n) {
  s = String(s == null ? '' : s);
  return s.length > n ? s.slice(0, n - 1) + '…' : s;
}
