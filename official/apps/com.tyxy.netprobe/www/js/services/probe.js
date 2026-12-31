import * as kq from '../kit/kq.js';

export function normUrl(u) {
  var s = String(u || '').trim();
  if (!s) return '';
  if (/^https?:\/\//i.test(s)) return s;
  if (/^[\w.-]+(:\d+)?(\/|$)/.test(s)) return 'http://' + s;
  return s;
}

export function parseHeaders(text) {
  var out = {};
  String(text || '').split('\n').forEach(function (line) {
    var i = line.indexOf(':');
    if (i <= 0) return;
    var k = line.slice(0, i).trim();
    var v = line.slice(i + 1).trim();
    if (k) out[k] = v;
  });
  return out;
}

function headerOf(h, name) {
  if (!h) return '';
  var lower = name.toLowerCase();
  var keys = Object.keys(h);
  for (var i = 0; i < keys.length; i++) {
    if (keys[i].toLowerCase() === lower) return h[keys[i]];
  }
  return '';
}

export async function probe(url, opt) {
  opt = opt || {};
  var u = normUrl(url);
  if (!u) return { ok: false, url: u, ms: 0, err: '地址为空' };
  var t0 = typeof performance !== 'undefined' ? performance.now() : Date.now();
  try {
    var r = await kq.http(u, {
      method: opt.method || 'GET',
      headers: opt.headers || {},
      body: opt.body || '',
      connectTimeout: opt.connectTimeout || 12000,
      timeout: opt.timeout || 20000
    });
    var t1 = typeof performance !== 'undefined' ? performance.now() : Date.now();
    return {
      ok: true,
      url: u,
      code: r.code,
      ms: Math.round(t1 - t0),
      size: r.size || 0,
      text: r.text || '',
      headers: r.headers || {},
      ct: headerOf(r.headers, 'Content-Type'),
      server: headerOf(r.headers, 'Server'),
      method: (opt.method || 'GET').toUpperCase()
    };
  } catch (e) {
    var t2 = typeof performance !== 'undefined' ? performance.now() : Date.now();
    return { ok: false, url: u, ms: Math.round(t2 - t0), err: kq.errText(e), method: (opt.method || 'GET').toUpperCase() };
  }
}

export async function batch(urls, conc, onEach, isStop) {
  var total = urls.length;
  var idx = 0;
  var done = 0;
  var results = new Array(total);
  var workers = [];
  var n = Math.max(1, Math.min(conc || 3, total));
  for (var i = 0; i < n; i++) workers.push(worker());
  async function worker() {
    while (true) {
      if (isStop && isStop()) return;
      var my = idx++;
      if (my >= total) return;
      var r = await probe(urls[my], { method: 'HEAD' });
      results[my] = r;
      done++;
      if (onEach) onEach(r, done, total, my);
    }
  }
  await Promise.all(workers);
  return results.filter(Boolean);
}

export function codeClass(code) {
  if (!code) return 'bad';
  if (code < 300) return 'good';
  if (code < 400) return 'warn';
  return 'bad';
}

export function levelOf(r) {
  if (!r.ok) return 'bad';
  if (r.code >= 400) return 'bad';
  if (r.code >= 300) return 'warn';
  return 'good';
}

export function statusText(code) {
  var map = {
    200: '正常',
    201: '已创建',
    204: '无内容',
    301: '永久跳转',
    302: '临时跳转',
    304: '未修改',
    400: '请求有误',
    401: '需要认证',
    403: '被拒绝',
    404: '不存在',
    405: '方法不允许',
    408: '请求超时',
    429: '请求过多',
    500: '服务端错误',
    502: '网关错误',
    503: '服务不可用',
    504: '网关超时'
  };
  return map[code] || '';
}

export function summaryText(results) {
  var lines = [];
  var d = new Date();
  function p(n) {
    return n < 10 ? '0' + n : '' + n;
  }
  lines.push('# 网络探测 ' + d.getFullYear() + '-' + p(d.getMonth() + 1) + '-' + p(d.getDate()) + ' ' + p(d.getHours()) + ':' + p(d.getMinutes()));
  lines.push('');
  var okN = results.filter(function (r) {
    return r.ok && r.code < 400;
  }).length;
  lines.push('共 ' + results.length + ' 条，正常 ' + okN + ' 条');
  lines.push('');
  results.forEach(function (r, i) {
    if (!r.ok) {
      lines.push((i + 1) + '. ' + r.url + '  失败 · ' + r.err + ' · ' + r.ms + 'ms');
      return;
    }
    lines.push((i + 1) + '. ' + r.url + '  ' + r.code + ' ' + statusText(r.code) + ' · ' + r.ms + 'ms · ' + r.size + 'B' + (r.ct ? ' · ' + r.ct : ''));
  });
  return lines.join('\n');
}
