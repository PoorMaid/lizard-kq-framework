import { el, bar, body, btn, store, tip, pad } from './app.js';

var root = document.getElementById('root');
var db = store('cron.json', { expr: '0 9 * * 1-5' });
var outEl;
var inp;

var PRESET = [
  ['每天 9 点', '0 9 * * *'],
  ['工作日 9 点', '0 9 * * 1-5'],
  ['每 30 分钟', '*/30 * * * *'],
  ['每小时整点', '0 * * * *'],
  ['每月 1 号零点', '0 0 1 * *'],
  ['每天 12 点与 18 点', '0 12,18 * * *'],
  ['每周一 8 点半', '30 8 * * 1'],
  ['每 5 分钟', '*/5 * * * *']
];

var DAY = ['周日', '周一', '周二', '周三', '周四', '周五', '周六'];

function field(s, min, max) {
  var set = {};
  var parts = String(s || '').split(',');
  for (var i = 0; i < parts.length; i++) {
    var p = parts[i].trim();
    if (!p) continue;
    var step = 1;
    var range = p;
    var sl = p.split('/');
    if (sl.length === 2) {
      step = parseInt(sl[1], 10);
      if (!step || step < 1) return null;
      range = sl[0];
    }
    var lo;
    var hi;
    if (range === '*') {
      lo = min;
      hi = max;
    } else if (range.indexOf('-') > 0) {
      var r = range.split('-');
      lo = parseInt(r[0], 10);
      hi = parseInt(r[1], 10);
      if (isNaN(lo) || isNaN(hi)) return null;
    } else {
      lo = parseInt(range, 10);
      if (isNaN(lo)) return null;
      hi = sl.length === 2 ? max : lo;
    }
    if (lo < min || hi > max || lo > hi) return null;
    for (var v = lo; v <= hi; v += step) set[v] = 1;
  }
  return Object.keys(set).length ? set : null;
}

function parse(expr) {
  var f = String(expr || '').trim().split(/\s+/);
  if (f.length !== 5) {
    return { err: '要 5 段：分 时 日 月 周' };
  }
  var mi = field(f[0], 0, 59);
  var hh = field(f[1], 0, 23);
  var dd = field(f[2], 1, 31);
  var mm = field(f[3], 1, 12);
  var ww = field(f[4], 0, 7);
  if (!mi) return { err: '分钟段写错了' };
  if (!hh) return { err: '小时段写错了' };
  if (!dd) return { err: '日期段写错了' };
  if (!mm) return { err: '月份段写错了' };
  if (!ww) return { err: '星期段写错了' };
  if (ww[7]) {
    ww[0] = 1;
    delete ww[7];
  }
  return { mi: mi, hh: hh, dd: dd, mm: mm, ww: ww };
}

function next(expr, count) {
  var p = parse(expr);
  if (p.err) return [];
  var out = [];
  var t = new Date();
  t.setSeconds(0, 0);
  t.setMinutes(t.getMinutes() + 1);
  var guard = 0;
  while (out.length < count && guard < 400000) {
    guard++;
    if (!p.mm[t.getMonth() + 1]) {
      t.setMonth(t.getMonth() + 1, 1);
      t.setHours(0, 0, 0, 0);
      continue;
    }
    if (!p.dd[t.getDate()] || !p.ww[t.getDay()]) {
      t.setDate(t.getDate() + 1);
      t.setHours(0, 0, 0, 0);
      continue;
    }
    if (!p.hh[t.getHours()]) {
      t.setHours(t.getHours() + 1, 0, 0, 0);
      continue;
    }
    if (!p.mi[t.getMinutes()]) {
      t.setMinutes(t.getMinutes() + 1, 0, 0);
      continue;
    }
    out.push(new Date(t.getTime()));
    t.setMinutes(t.getMinutes() + 1, 0, 0);
  }
  return out;
}

function fmt(d) {
  var w = DAY[d.getDay()];
  return d.getFullYear() + '-' + pad(d.getMonth() + 1) + '-' + pad(d.getDate()) + ' ' + w + ' ' + pad(d.getHours()) + ':' + pad(d.getMinutes());
}

function paint() {
  while (outEl.firstChild) outEl.removeChild(outEl.firstChild);
  var p = parse(db.data.expr);
  if (p.err) {
    var bad = el('div', 'card');
    bad.appendChild(el('div', 't', '表达式有问题'));
    bad.appendChild(el('div', 's', p.err));
    outEl.appendChild(bad);
    return;
  }
  var list = next(db.data.expr, 6);
  if (!list.length) {
    outEl.appendChild(el('div', 'empty', '四年内没有匹配的时间，检查一下日期段'));
    return;
  }
  var card = el('div', 'card flat');
  card.appendChild(el('div', 'muted', '接下来 ' + list.length + ' 次'));
  list.forEach(function (d, i) {
    var row = el('div', 'row');
    var n = el('div', '', String(i + 1));
    n.style.cssText = 'width:20px;height:20px;border-radius:10px;background:rgba(124,123,255,.18);color:#8f8eff;font-size:11px;display:flex;align-items:center;justify-content:center;flex:0 0 auto';
    row.appendChild(n);
    var g = el('div', 'grow');
    g.style.marginLeft = '10px';
    g.appendChild(el('div', 't mono', fmt(d)));
    var diff = Math.round((d - new Date()) / 60000);
    var s = diff >= 1440 ? Math.round(diff / 1440) + ' 天后' : (diff >= 60 ? Math.round(diff / 60) + ' 小时后' : diff + ' 分钟后');
    g.appendChild(el('div', 's', s));
    row.appendChild(g);
    card.appendChild(row);
  });
  outEl.appendChild(card);
}

function build() {
  root.innerHTML = '';
  root.appendChild(bar('Cron 解析', '五段表达式 · 下次执行', []));
  var b = body();

  var c1 = el('div', 'card');
  inp = el('input', 'input mono');
  inp.placeholder = '分 时 日 月 周';
  inp.value = db.data.expr;
  inp.addEventListener('input', function () {
    db.data.expr = inp.value;
    db.saveSoon();
    paint();
  });
  c1.appendChild(inp);
  var hint = el('div', 'faint', '例：0 9 * * 1-5 是工作日九点');
  hint.style.marginTop = '8px';
  c1.appendChild(hint);
  b.appendChild(c1);

  var chips = el('div', 'chips');
  chips.style.marginBottom = '10px';
  PRESET.forEach(function (x) {
    var c = el('div', 'chip' + (db.data.expr === x[1] ? ' on' : ''), x[0]);
    c.addEventListener('click', function () {
      db.data.expr = x[1];
      inp.value = x[1];
      db.saveSoon();
      Array.prototype.forEach.call(chips.children, function (n) {
        n.className = 'chip' + (n.textContent === x[0] ? ' on' : '');
      });
      paint();
    });
    chips.appendChild(c);
  });
  b.appendChild(chips);

  outEl = el('div');
  b.appendChild(outEl);
  root.appendChild(b);
  paint();
}

(async function () {
  await db.load();
  if (!db.data.expr) db.data.expr = '0 9 * * *';
  build();
})();
