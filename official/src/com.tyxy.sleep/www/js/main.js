import { el, bar, body, btn, store, tip, pad } from './app.js';

var root = document.getElementById('root');
var db = store('sleep.json', { rows: [] });
var bodyEl;
var out;

function today() {
  var d = new Date();
  return d.getFullYear() + '-' + pad(d.getMonth() + 1, 2) + '-' + pad(d.getDate(), 2);
}

function mins(t) {
  if (!t) return 0;
  var p = String(t).split(':');
  return (parseInt(p[0], 10) || 0) * 60 + (parseInt(p[1], 10) || 0);
}

function dur(sleep, wake) {
  var a = mins(sleep);
  var b = mins(wake);
  if (b <= a) b += 1440;
  return b - a;
}

function hm(m) {
  return Math.floor(m / 60) + ' 小时 ' + (m % 60) + ' 分';
}

function avg(list) {
  if (!list.length) return 0;
  var s = 0;
  list.forEach(function (r) {
    s += dur(r.sleep, r.wake);
  });
  return Math.round(s / list.length);
}

function draw() {
  while (bodyEl.firstChild) bodyEl.removeChild(bodyEl.firstChild);
  var rows = db.data.rows.slice().sort(function (a, b) {
    return a.date < b.date ? 1 : -1;
  });
  var last7 = rows.slice(0, 7);
  var a = avg(last7);

  var card = el('div', 'card');
  card.style.textAlign = 'center';
  var big = el('div', 'mono', a ? hm(a) : '—');
  big.style.cssText = 'font-size:30px;font-weight:600';
  card.appendChild(big);
  card.appendChild(el('div', 'muted', last7.length + ' 天平均睡眠'));
  bodyEl.appendChild(card);

  var chart = el('div', 'card');
  chart.appendChild(el('div', 'muted', '最近七天'));
  var bars = el('div');
  bars.style.cssText = 'display:flex;align-items:flex-end;gap:6px;height:92px;margin-top:12px';
  var max = 1;
  last7.forEach(function (r) {
    max = Math.max(max, dur(r.sleep, r.wake));
  });
  var empty = 7 - last7.length;
  for (var i = 0; i < empty; i++) {
    var ph = el('div');
    ph.style.cssText = 'flex:1;height:4px;border-radius:4px;background:rgba(255,255,255,0.05)';
    bars.appendChild(ph);
  }
  last7.slice().reverse().forEach(function (r) {
    var m = dur(r.sleep, r.wake);
    var col = el('div');
    var h = Math.max(6, Math.round(m / max * 88));
    col.style.cssText = 'flex:1;height:' + h + 'px;border-radius:6px;background:linear-gradient(180deg,#7c7bff,#3be3c2)';
    col.title = r.date + ' ' + hm(m);
    bars.appendChild(col);
  });
  chart.appendChild(bars);
  bodyEl.appendChild(chart);

  var list = el('div', 'card flat');
  if (!rows.length) {
    list.appendChild(el('div', 'empty', '还没有记录，点「记一觉」'));
  }
  rows.slice(0, 30).forEach(function (r) {
    var row = el('div', 'row');
    var g = el('div', 'grow');
    g.appendChild(el('div', 't', r.date));
    g.appendChild(el('div', 's', '入睡 ' + r.sleep + ' · 起床 ' + r.wake));
    row.appendChild(g);
    var m = el('div', 'mono', hm(dur(r.sleep, r.wake)));
    m.style.cssText = 'font-size:12.5px;color:#3be3c2;flex:0 0 auto';
    row.appendChild(m);
    var del = btn('删', 'small ghost', function () {
      db.data.rows = db.data.rows.filter(function (x) {
        return x.id !== r.id;
      });
      db.saveSoon();
      draw();
    });
    row.appendChild(del);
    list.appendChild(row);
  });
  bodyEl.appendChild(list);
}

function record() {
  var card = el('div', 'card');
  card.appendChild(el('div', 'muted', '记录一次睡眠'));
  var row = el('div', 'grid');
  row.style.cssText = 'grid-template-columns:1fr 1fr;margin-top:10px';
  var date = el('input', 'input');
  date.type = 'date';
  date.value = today();
  date.style.colorScheme = 'dark';
  row.appendChild(date);
  var none = el('div');
  row.appendChild(none);
  var row2 = el('div', 'grid');
  row2.style.cssText = 'grid-template-columns:1fr 1fr;margin-top:8px';
  var s = el('input', 'input');
  s.type = 'time';
  s.value = '23:00';
  s.style.colorScheme = 'dark';
  var w = el('input', 'input');
  w.type = 'time';
  w.value = '07:00';
  w.style.colorScheme = 'dark';
  row2.appendChild(s);
  row2.appendChild(w);
  card.appendChild(row);
  card.appendChild(row2);
  var hint = el('div', 'faint', '入睡晚于起床按跨夜计算');
  hint.style.marginTop = '8px';
  card.appendChild(hint);
  var ops = el('div', 'grid');
  ops.style.cssText = 'grid-template-columns:1fr 1fr;margin-top:10px';
  ops.appendChild(btn('保存', 'pri', function () {
    if (!date.value || !s.value || !w.value) {
      tip('时间没填完');
      return;
    }
    var m = dur(s.value, w.value);
    if (m < 30 || m > 900) {
      tip('时长看起来不对，检查一下');
      return;
    }
    db.data.rows.push({ id: 'sl' + Date.now().toString(36), date: date.value, sleep: s.value, wake: w.value });
    db.saveSoon();
    card.parentNode.removeChild(card);
    draw();
  }));
  ops.appendChild(btn('取消', 'ghost', function () {
    card.parentNode.removeChild(card);
  }));
  card.appendChild(ops);
  bodyEl.insertBefore(card, bodyEl.firstChild);
}

function build() {
  root.appendChild(bar('睡眠记录', db.data.rows.length + ' 条', [btn('记一觉', 'small pri', record)]));
  bodyEl = body();
  root.appendChild(bodyEl);
  draw();
}

(async function () {
  await db.load();
  if (!Array.isArray(db.data.rows)) db.data.rows = [];
  build();
})();
