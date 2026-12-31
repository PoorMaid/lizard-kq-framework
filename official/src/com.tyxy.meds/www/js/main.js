import { el, bar, body, btn, store, tip, pad } from './app.js';

var root = document.getElementById('root');
var db = store('meds.json', { rows: [], log: {} });
var todayEl;
var listEl;

function today() {
  var d = new Date();
  return d.getFullYear() + '-' + pad(d.getMonth() + 1) + '-' + pad(d.getDate());
}

function slots() {
  var out = [];
  db.data.rows.forEach(function (r) {
    r.times.forEach(function (t) {
      out.push({ key: r.id + '|' + t, id: r.id, name: r.name, dose: r.dose, time: t });
    });
  });
  out.sort(function (a, b) {
    return a.time < b.time ? -1 : 1;
  });
  return out;
}

function taken(key) {
  var d = db.data.log[today()];
  return !!(d && d[key]);
}

function mark(key, on) {
  var k = today();
  if (!db.data.log[k]) db.data.log[k] = {};
  if (on) db.data.log[k][key] = 1;
  else delete db.data.log[k][key];
  db.saveSoon();
  paint();
}

function paint() {
  while (todayEl.firstChild) todayEl.removeChild(todayEl.firstChild);
  while (listEl.firstChild) listEl.removeChild(listEl.firstChild);

  var all = slots();
  var done = all.filter(function (s) {
    return taken(s.key);
  }).length;

  var head = el('div', 'card');
  var top = el('div', 'row');
  var g = el('div', 'grow');
  g.appendChild(el('div', 't', '今天要服 ' + all.length + ' 次'));
  g.appendChild(el('div', 's', '已完成 ' + done + (all.length ? ' · 还差 ' + (all.length - done) : '')));
  top.appendChild(g);
  head.appendChild(top);
  var track = el('div');
  track.style.cssText = 'height:6px;border-radius:3px;background:rgba(255,255,255,0.08);margin-top:10px;overflow:hidden';
  var fill = el('div');
  fill.style.cssText = 'height:100%;border-radius:3px;background:linear-gradient(90deg,#3be3c2,#4be38e);width:' + (all.length ? Math.round(done * 100 / all.length) : 0) + '%';
  track.appendChild(fill);
  head.appendChild(track);
  todayEl.appendChild(head);

  if (!db.data.rows.length) {
    listEl.appendChild(el('div', 'empty', '还没有药品，点「添加」建立服药计划'));
    return;
  }

  var card = el('div', 'card flat');
  card.appendChild(el('div', 'muted', '今日待服'));
  all.forEach(function (s) {
    var on = taken(s.key);
    var row = el('div', 'row');
    var box = el('div');
    box.style.cssText = 'width:22px;height:22px;border-radius:11px;border:1px solid rgba(255,255,255,0.2);flex:0 0 auto;display:flex;align-items:center;justify-content:center;font-size:12px';
    if (on) {
      box.style.background = '#3be3c2';
      box.style.color = '#04120f';
      box.textContent = '✓';
    }
    box.addEventListener('click', function () {
      mark(s.key, !on);
    });
    row.appendChild(box);
    var g2 = el('div', 'grow');
    g2.style.marginLeft = '10px';
    g2.appendChild(el('div', 't', s.name + ' ' + s.dose));
    g2.appendChild(el('div', 's', s.time + (on ? ' · 已服' : ' · 待服')));
    row.appendChild(g2);
    card.appendChild(row);
  });
  listEl.appendChild(card);

  var plan = el('div', 'card flat');
  plan.appendChild(el('div', 'muted', '药品与时间'));
  db.data.rows.forEach(function (r) {
    var row = el('div', 'row');
    var g3 = el('div', 'grow');
    g3.appendChild(el('div', 't', r.name + ' ' + r.dose));
    g3.appendChild(el('div', 's', r.times.join(' / ')));
    row.appendChild(g3);
    row.appendChild(btn('删', 'small ghost', function () {
      db.data.rows = db.data.rows.filter(function (x) {
        return x.id !== r.id;
      });
      db.saveSoon();
      paint();
    }));
    plan.appendChild(row);
  });
  listEl.appendChild(plan);
}

function add() {
  var card = el('div', 'card');
  card.appendChild(el('div', 'muted', '添加药品'));
  var name = el('input', 'input');
  name.placeholder = '药名，例如 降压药';
  name.style.marginTop = '10px';
  card.appendChild(name);
  var row = el('div', 'grid');
  row.style.cssText = 'grid-template-columns:1fr 1fr;margin-top:8px';
  var dose = el('input', 'input');
  dose.placeholder = '剂量，例如 1 片';
  dose.value = '1 片';
  var times = el('input', 'input');
  times.placeholder = '时间 08:00,20:00';
  times.value = '08:00';
  row.appendChild(dose);
  row.appendChild(times);
  card.appendChild(row);
  var hint = el('div', 'faint', '多个时间用逗号分隔，24 小时制');
  hint.style.marginTop = '8px';
  card.appendChild(hint);
  var ops = el('div', 'grid');
  ops.style.cssText = 'grid-template-columns:1fr 1fr;margin-top:10px';
  ops.appendChild(btn('保存', 'pri', function () {
    var n = name.value.trim();
    if (!n) {
      tip('填药名');
      return;
    }
    var ts = [];
    times.value.split(/[,，\s]+/).forEach(function (x) {
      var m = x.match(/^(\d{1,2}):(\d{2})$/);
      if (!m) return;
      var h = parseInt(m[1], 10);
      var mi = parseInt(m[2], 10);
      if (h > 23 || mi > 59) return;
      var t = pad(h) + ':' + pad(mi);
      if (ts.indexOf(t) < 0) ts.push(t);
    });
    if (!ts.length) {
      tip('时间格式写 08:00 这样');
      return;
    }
    db.data.rows.push({ id: 'm' + Date.now().toString(36), name: n, dose: dose.value.trim() || '1 份', times: ts });
    db.saveSoon();
    card.parentNode.removeChild(card);
    paint();
  }));
  ops.appendChild(btn('取消', 'ghost', function () {
    card.parentNode.removeChild(card);
  }));
  card.appendChild(ops);
  listEl.insertBefore(card, listEl.firstChild);
  name.focus();
}

function build() {
  root.innerHTML = '';
  root.appendChild(bar('用药提醒', db.data.rows.length + ' 种药', [btn('添加', 'small pri', add)]));
  var b = body();
  todayEl = el('div');
  listEl = el('div');
  b.appendChild(todayEl);
  b.appendChild(listEl);
  root.appendChild(b);
  paint();
}

(async function () {
  await db.load();
  if (!Array.isArray(db.data.rows)) db.data.rows = [];
  if (!db.data.log || typeof db.data.log !== 'object') db.data.log = {};
  build();
})();
