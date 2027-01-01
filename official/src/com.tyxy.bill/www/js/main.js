import { el, body, btn, store, tip } from './app.js';

function shell() {
  var b = body();
  root.appendChild(b);
  return b;
}

var root = document.getElementById('root');
var db = store('bill.json', { total: '', n: 3, tipPct: 0, round: 0, history: [] });
var v = {};

function calc() {
  var total = Number(db.data.total) || 0;
  var n = Math.max(1, Number(db.data.n) || 1);
  var tp = Math.max(0, Number(db.data.tipPct) || 0);
  var sum = total * (1 + tp / 100);
  var per = sum / n;
  var round = Number(db.data.round) || 0;
  if (round > 0) per = Math.ceil(per / round) * round;
  return { total: total, tip: sum - total, sum: sum, n: n, per: per, all: per * n };
}

function money(x) {
  return '¥' + (Math.round(x * 100) / 100).toFixed(2);
}

function refresh() {
  var r = calc();
  if (v.per) v.per.textContent = money(r.per);
  if (v.det) {
    v.det.textContent = '总额 ' + money(r.total) + ' · 小费 ' + money(r.tip) + ' · 合计 ' + money(r.sum) + ' · ' + r.n + ' 人 · 实收 ' + money(r.all);
  }
}

function render() {
  var b = shell();
  var c1 = el('div', 'card');
  c1.appendChild(el('div', 'section-title', '账单'));
  var inT = el('input', 'input');
  inT.type = 'number';
  inT.setAttribute('placeholder', '消费总额');
  inT.value = db.data.total;
  inT.oninput = function () { db.data.total = inT.value; db.saveSoon(); refresh(); };
  c1.appendChild(inT);

  var r2 = el('div', 'row');
  r2.appendChild(el('div', 's grow', '人数'));
  var minus = btn('−', 'mini');
  var num = el('div', 'big small', String(db.data.n));
  var plus = btn('+', 'mini');
  minus.onclick = function () { db.data.n = Math.max(1, db.data.n - 1); db.saveSoon(); render(); };
  plus.onclick = function () { db.data.n = Math.min(50, db.data.n + 1); db.saveSoon(); render(); };
  r2.appendChild(minus);
  r2.appendChild(num);
  r2.appendChild(plus);
  c1.appendChild(r2);
  b.appendChild(c1);

  var c2 = el('div', 'card');
  c2.appendChild(el('div', 'section-title', '小费与抹零'));
  var chips = el('div', 'chips');
  [0, 5, 10, 15].forEach(function (p) {
    var b = btn(p + '%', 'chip' + (Number(db.data.tipPct) === p ? ' on' : ''));
    b.onclick = function () { db.data.tipPct = p; db.saveSoon(); render(); };
    chips.appendChild(b);
  });
  c2.appendChild(chips);
  var chips2 = el('div', 'chips');
  [{ v: 0, t: '不抹零' }, { v: 1, t: '抹到元' }, { v: 5, t: '抹到 5 元' }, { v: 10, t: '抹到 10 元' }].forEach(function (o) {
    var b = btn(o.t, 'chip' + (Number(db.data.round) === o.v ? ' on' : ''));
    b.onclick = function () { db.data.round = o.v; db.saveSoon(); render(); };
    chips2.appendChild(b);
  });
  c2.appendChild(chips2);
  b.appendChild(c2);

  var c3 = el('div', 'card center');
  c3.appendChild(el('div', 's', '每人应付'));
  var per = el('div', 'big');
  v.per = per;
  c3.appendChild(per);
  var det = el('div', 's');
  v.det = det;
  c3.appendChild(det);
  b.appendChild(c3);

  var c4 = el('div', 'card');
  var save = btn('保存这一笔', 'btn wide');
  save.onclick = function () {
    var r = calc();
    if (!r.total) {
      tip('先填总额');
      return;
    }
    db.data.history.push({ total: r.total, n: r.n, per: r.per, at: Date.now() });
    while (db.data.history.length > 30) db.data.history.shift();
    db.saveSoon();
    render();
    tip('已保存');
  };
  c4.appendChild(save);
  b.appendChild(c4);

  var c5 = el('div', 'card');
  c5.appendChild(el('div', 'section-title', '历史分账'));
  if (!db.data.history.length) c5.appendChild(el('div', 'empty', '还没有记录'));
  db.data.history.slice().reverse().forEach(function (h) {
    var row = el('div', 'row');
    var g = el('div', 'grow');
    g.appendChild(el('div', 't', money(h.total) + ' ÷ ' + h.n + ' 人'));
    g.appendChild(el('div', 's', new Date(h.at).toLocaleString('zh-CN')));
    row.appendChild(g);
    row.appendChild(el('div', 't', money(h.per)));
    c5.appendChild(row);
  });
  b.appendChild(c5);
  refresh();
}

render();
db.load().then(function () {
  render();
});
