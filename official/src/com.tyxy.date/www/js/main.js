import { el, bar, body, btn, pad } from './app.js';

var root = document.getElementById('root');
var state = { mode: 'diff', a: today(), b: today(), n: 30, unit: '天' };

function today() {
  var d = new Date();
  return d.getFullYear() + '-' + pad(d.getMonth() + 1) + '-' + pad(d.getDate());
}

function parseDate(s) {
  var m = /^(\d{4})-(\d{2})-(\d{2})$/.exec(String(s || '').trim());
  if (!m) return null;
  var d = new Date(parseInt(m[1], 10), parseInt(m[2], 10) - 1, parseInt(m[3], 10));
  if (isNaN(d.getTime())) return null;
  return d;
}

function fmt(d) {
  return d.getFullYear() + '-' + pad(d.getMonth() + 1) + '-' + pad(d.getDate());
}

function dayDiff(a, b) {
  var x = Date.UTC(a.getFullYear(), a.getMonth(), a.getDate());
  var y = Date.UTC(b.getFullYear(), b.getMonth(), b.getDate());
  return Math.round((y - x) / 86400000);
}

function workdays(a, b) {
  var n = 0;
  var d = new Date(a.getFullYear(), a.getMonth(), a.getDate());
  var end = new Date(b.getFullYear(), b.getMonth(), b.getDate());
  var step = dayDiff(a, b) >= 0 ? 1 : -1;
  while ((step > 0 && d < end) || (step < 0 && d > end)) {
    d.setDate(d.getDate() + step);
    var w = d.getDay();
    if (w !== 0 && w !== 6) n += step;
  }
  return n;
}

function weeksBetween(a, b) {
  var n = dayDiff(a, b);
  return (n / 7).toFixed(1);
}

function addUnit(base, n, unit) {
  var d = new Date(base.getFullYear(), base.getMonth(), base.getDate());
  if (unit === '天') d.setDate(d.getDate() + n);
  else if (unit === '周') d.setDate(d.getDate() + n * 7);
  else if (unit === '月') {
    var day = d.getDate();
    d.setMonth(d.getMonth() + n);
    if (d.getDate() < day) d.setDate(0);
  } else {
    d.setFullYear(d.getFullYear() + n);
  }
  return d;
}

function weekdayName(i) {
  return ['周日', '周一', '周二', '周三', '周四', '周五', '周六'][i];
}

function isoWeek(d) {
  var t = new Date(Date.UTC(d.getFullYear(), d.getMonth(), d.getDate()));
  var day = t.getUTCDay() || 7;
  t.setUTCDate(t.getUTCDate() + 4 - day);
  var y0 = new Date(Date.UTC(t.getUTCFullYear(), 0, 1));
  return Math.ceil(((t - y0) / 86400000 + 1) / 7);
}

function kv(label, value, color) {
  var row = el('div', 'row');
  var g = el('div', 'grow');
  g.appendChild(el('div', 's', label));
  row.appendChild(g);
  var v = el('div', 'mono');
  v.style.cssText = 'font-size:15px;font-weight:600' + (color ? ';color:' + color : '');
  v.textContent = value;
  row.appendChild(v);
  return row;
}

function modeChips() {
  var w = el('div', 'chips');
  [['diff', '相差'], ['add', '加减'], ['day', '今日']].forEach(function (m) {
    var c = el('div', 'chip' + (state.mode === m[0] ? ' on' : ''), m[1]);
    c.addEventListener('click', function () {
      state.mode = m[0];
      boot();
    });
    w.appendChild(c);
  });
  return w;
}

function field(label, value, onchange) {
  var wrap = el('div');
  wrap.style.cssText = 'flex:1 1 auto;min-width:0';
  var lab = el('div', 'faint', label);
  lab.style.marginBottom = '4px';
  wrap.appendChild(lab);
  var i = el('input', 'input mono');
  i.type = 'date';
  i.value = value;
  i.addEventListener('change', function () {
    onchange(i.value);
  });
  wrap.appendChild(i);
  return wrap;
}

function boot() {
  root.innerHTML = '';
  root.appendChild(bar('日期计算', '相差 · 加减 · 今日', []));
  var b = body();
  var mc = el('div');
  mc.style.marginBottom = '12px';
  mc.appendChild(modeChips());
  b.appendChild(mc);
  if (state.mode === 'diff') {
    var row = el('div');
    row.style.cssText = 'display:flex;gap:10px;margin-bottom:10px';
    row.appendChild(field('开始日期', state.a, function (v) {
      state.a = v;
      boot();
    }));
    row.appendChild(field('结束日期', state.b, function (v) {
      state.b = v;
      boot();
    }));
    b.appendChild(row);
    var A = parseDate(state.a), B = parseDate(state.b);
    if (!A || !B) {
      b.appendChild(el('div', 'empty', '请选择两个日期'));
    } else {
      var n = dayDiff(A, B);
      var card = el('div', 'card flat');
      card.appendChild(kv('相差天数', String(Math.abs(n)) + ' 天', '#3be3c2'));
      card.appendChild(kv('相差周数', weeksBetween(A, B) + ' 周'));
      card.appendChild(kv('工作日数', String(Math.abs(workdays(A, B))) + ' 天'));
      card.appendChild(kv('含周末天数', String(Math.abs(n) - Math.abs(workdays(A, B))) + ' 天'));
      var yd = Math.abs(n) > 365 ? (Math.abs(n) / 365).toFixed(2) + ' 年' : '不足一年';
      card.appendChild(kv('折合', yd));
      b.appendChild(card);
      var dir = n >= 0 ? '结束日期在开始日期之后' : '结束日期在开始日期之前';
      b.appendChild(el('div', 'faint', dir));
    }
  } else if (state.mode === 'add') {
    var row2 = el('div');
    row2.style.cssText = 'display:flex;gap:10px;margin-bottom:10px';
    row2.appendChild(field('基准日期', state.a, function (v) {
      state.a = v;
      boot();
    }));
    b.appendChild(row2);
    var nrow = el('div');
    nrow.style.cssText = 'display:flex;gap:8px;align-items:center;margin-bottom:12px';
    var ni = el('input', 'input mono');
    ni.type = 'number';
    ni.value = state.n;
    ni.style.flex = '1 1 auto';
    ni.addEventListener('input', function () {
      state.n = parseInt(ni.value, 10) || 0;
      paint();
    });
    nrow.appendChild(ni);
    ['天', '周', '月', '年'].forEach(function (u) {
      var c = el('div', 'chip' + (state.unit === u ? ' on' : ''), u);
      c.addEventListener('click', function () {
        state.unit = u;
        boot();
      });
      nrow.appendChild(c);
    });
    b.appendChild(nrow);
    var out = el('div');
    b.appendChild(out);
    function paint() {
      out.innerHTML = '';
      var base = parseDate(state.a);
      if (!base) {
        out.appendChild(el('div', 'empty', '请选择基准日期'));
        return;
      }
      var after = addUnit(base, state.n, state.unit);
      var before = addUnit(base, -state.n, state.unit);
      var card = el('div', 'card flat');
      card.appendChild(kv('日期 ' + (state.n >= 0 ? '+' : '') + state.n + ' ' + state.unit, fmt(after) + ' ' + weekdayName(after.getDay()), '#3be3c2'));
      card.appendChild(kv('日期 ' + (state.n >= 0 ? '-' : '+') + Math.abs(state.n) + ' ' + state.unit, fmt(before) + ' ' + weekdayName(before.getDay())));
      card.appendChild(kv('与基准相差', Math.abs(dayDiff(base, after)) + ' 天'));
      out.appendChild(card);
    }
    paint();
  } else {
    var d = new Date();
    var card2 = el('div', 'card flat');
    card2.appendChild(kv('今天', fmt(d) + ' ' + weekdayName(d.getDay()), '#3be3c2'));
    card2.appendChild(kv('本年进度', isoWeek(d) + ' 周 · 第 ' + (dayDiff(new Date(d.getFullYear(), 0, 1), d) + 1) + ' 天'));
    var end = new Date(d.getFullYear(), 11, 31);
    card2.appendChild(kv('距年底', dayDiff(d, end) + ' 天'));
    var next = new Date(d.getFullYear(), d.getMonth(), d.getDate() + (8 - (d.getDay() || 8)) % 7 || 7);
    card2.appendChild(kv('下周一', fmt(next)));
    b.appendChild(card2);
    var card3 = el('div', 'card flat');
    [7, 15, 30, 60, 90, 180, 365].forEach(function (n2) {
      var t = addUnit(d, n2, '天');
      card3.appendChild(kv(n2 + ' 天后', fmt(t) + ' ' + weekdayName(t.getDay())));
    });
    b.appendChild(card3);
  }
  root.appendChild(b);
}

boot();
