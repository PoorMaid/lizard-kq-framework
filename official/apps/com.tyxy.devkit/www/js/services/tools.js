import { textToB64, b64ToText } from '../kit/fmt.js';
import { sha256Hex } from '../kit/crypto.js';

export function b64enc(t) {
  if (!t) return '';
  return textToB64(t);
}

export function b64dec(t) {
  var s = String(t || '').replace(/\s+/g, '');
  if (!s) return '';
  var pad = s.length % 4;
  if (pad) s += new Array(5 - pad).join('=');
  return b64ToText(s);
}

export function urlEnc(t) {
  return encodeURIComponent(String(t || ''));
}

export function urlDec(t) {
  try {
    return decodeURIComponent(String(t || '').replace(/\+/g, ' '));
  } catch (e) {
    return '解码失败：不是合法的百分号编码';
  }
}

export function jsonFmt(t, indent) {
  var v = JSON.parse(t);
  return JSON.stringify(v, null, indent == null ? 2 : indent);
}

export function jsonMini(t) {
  return JSON.stringify(JSON.parse(t));
}

export function jsonInfo(t) {
  var v = JSON.parse(t);
  var keys = 0;
  var depth = 0;
  var arr = 0;
  (function walk(x, d) {
    if (d > depth) depth = d;
    if (Array.isArray(x)) {
      arr++;
      x.forEach(function (y) {
        walk(y, d + 1);
      });
    } else if (x && typeof x === 'object') {
      Object.keys(x).forEach(function (k) {
        keys++;
        walk(x[k], d + 1);
      });
    }
  })(v, 1);
  return { keys: keys, depth: depth, arrays: arr, type: Array.isArray(v) ? 'array' : typeof v };
}

export function hashHex(t) {
  return sha256Hex(String(t || ''));
}

export function tsParse(input) {
  var s = String(input || '').trim();
  if (!s) return null;
  var n = Number(s);
  if (!isNaN(n) && s.length >= 9) {
    var ms = s.length <= 10 ? n * 1000 : n;
    return { ms: ms, from: s.length <= 10 ? '秒' : '毫秒' };
  }
  var d = new Date(s.replace(/-/g, '/'));
  if (isNaN(d.getTime())) return null;
  return { ms: d.getTime(), from: '日期串' };
}

export function tsParts(ms) {
  var d = new Date(ms);
  function p(n) {
    return n < 10 ? '0' + n : '' + n;
  }
  var week = ['日', '一', '二', '三', '四', '五', '六'][d.getDay()];
  return {
    sec: Math.floor(ms / 1000),
    ms: ms,
    iso: d.getFullYear() + '-' + p(d.getMonth() + 1) + '-' + p(d.getDate()) + 'T' + p(d.getHours()) + ':' + p(d.getMinutes()) + ':' + p(d.getSeconds()),
    date: d.getFullYear() + '-' + p(d.getMonth() + 1) + '-' + p(d.getDate()),
    time: p(d.getHours()) + ':' + p(d.getMinutes()) + ':' + p(d.getSeconds()),
    week: '周' + week,
    utc: d.toUTCString()
  };
}

export function uuid4() {
  if (typeof crypto !== 'undefined' && crypto.randomUUID) return crypto.randomUUID();
  var bytes = new Uint8Array(16);
  if (typeof crypto !== 'undefined' && crypto.getRandomValues) crypto.getRandomValues(bytes);
  else for (var i = 0; i < 16; i++) bytes[i] = Math.floor(Math.random() * 256);
  bytes[6] = (bytes[6] & 0x0f) | 0x40;
  bytes[8] = (bytes[8] & 0x3f) | 0x80;
  var hex = '';
  for (var j = 0; j < 16; j++) hex += ('0' + bytes[j].toString(16)).slice(-2);
  return hex.slice(0, 8) + '-' + hex.slice(8, 12) + '-' + hex.slice(12, 16) + '-' + hex.slice(16, 20) + '-' + hex.slice(20);
}

export function colorParse(input) {
  var s = String(input || '').trim().toLowerCase();
  var r;
  var g;
  var b;
  var m = s.match(/^#?([0-9a-f]{3})$/);
  if (m) {
    r = parseInt(m[1][0] + m[1][0], 16);
    g = parseInt(m[1][1] + m[1][1], 16);
    b = parseInt(m[1][2] + m[1][2], 16);
  } else {
    m = s.match(/^#?([0-9a-f]{6})$/);
    if (m) {
      r = parseInt(m[1].slice(0, 2), 16);
      g = parseInt(m[1].slice(2, 4), 16);
      b = parseInt(m[1].slice(4, 6), 16);
    } else {
      m = s.match(/^rgba?\(\s*(\d{1,3})\s*,\s*(\d{1,3})\s*,\s*(\d{1,3})/);
      if (!m) return null;
      r = Math.min(255, +m[1]);
      g = Math.min(255, +m[2]);
      b = Math.min(255, +m[3]);
    }
  }
  var rr = r / 255;
  var gg = g / 255;
  var bb = b / 255;
  var max = Math.max(rr, gg, bb);
  var min = Math.min(rr, gg, bb);
  var l = (max + min) / 2;
  var h = 0;
  var sat = 0;
  if (max !== min) {
    var d = max - min;
    sat = l > 0.5 ? d / (2 - max - min) : d / (max + min);
    if (max === rr) h = (gg - bb) / d + (gg < bb ? 6 : 0);
    else if (max === gg) h = (bb - rr) / d + 2;
    else h = (rr - gg) / d + 4;
    h = h * 60;
  }
  return {
    hex: '#' + [r, g, b].map(function (x) {
      return ('0' + x.toString(16)).slice(-2);
    }).join(''),
    rgb: 'rgb(' + r + ', ' + g + ', ' + b + ')',
    hsl: 'hsl(' + Math.round(h) + ', ' + Math.round(sat * 100) + '%, ' + Math.round(l * 100) + '%)',
    r: r,
    g: g,
    b: b,
    h: Math.round(h),
    s: Math.round(sat * 100),
    l: Math.round(l * 100),
    lum: Math.round((0.2126 * rr + 0.7152 * gg + 0.0722 * bb) * 100)
  };
}

export function regexRun(pattern, flags, text, limit) {
  var re;
  try {
    re = new RegExp(pattern, flags || 'g');
  } catch (e) {
    return { error: e.message, list: [] };
  }
  var list = [];
  var cap = limit || 200;
  if (re.global) {
    var m;
    var guard = 0;
    while ((m = re.exec(text)) !== null && list.length < cap) {
      list.push({ index: m.index, text: m[0], groups: m.slice(1) });
      if (m[0] === '') re.lastIndex++;
      if (++guard > cap * 4) break;
    }
  } else {
    var one = re.exec(text);
    if (one) list.push({ index: one.index, text: one[0], groups: one.slice(1) });
  }
  return { error: '', list: list };
}

export function textStats(t) {
  var s = String(t || '');
  var cn = (s.match(/[\u4e00-\u9fa5]/g) || []).length;
  var words = (s.match(/[A-Za-z0-9_]+/g) || []).length;
  var lines = s ? s.split('\n').length : 0;
  var bytes = 0;
  if (typeof TextEncoder !== 'undefined') bytes = new TextEncoder().encode(s).length;
  else bytes = s.length;
  return { chars: s.length, cn: cn, words: words, lines: lines, bytes: bytes };
}

export function lineOp(text, op) {
  var lines = String(text || '').split('\n');
  if (op === 'trim') {
    return lines.map(function (x) {
      return x.trim();
    }).filter(function (x) {
      return x !== '';
    }).join('\n');
  }
  if (op === 'dedupe') {
    var seen = {};
    return lines.filter(function (x) {
      if (!x.trim()) return false;
      if (seen[x]) return false;
      seen[x] = 1;
      return true;
    }).join('\n');
  }
  if (op === 'sort') {
    return lines.filter(function (x) {
      return x.trim() !== '';
    }).sort(function (a, b) {
      return a.localeCompare(b, 'zh');
    }).join('\n');
  }
  if (op === 'reverse') {
    return lines.filter(function (x) {
      return x.trim() !== '';
    }).reverse().join('\n');
  }
  if (op === 'join') {
    return lines.map(function (x) {
      return x.trim();
    }).filter(function (x) {
      return x;
    }).join(' ');
  }
  if (op === 'strip') {
    return lines.map(function (x) {
      return x.trim();
    }).join('\n');
  }
  return text;
}
