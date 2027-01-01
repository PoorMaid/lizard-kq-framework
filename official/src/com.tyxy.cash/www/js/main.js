import { el, body, btn, store, tip } from './app.js';

function shell() {
  var b = body();
  root.appendChild(b);
  return b;
}

var root = document.getElementById('root');
var db = store('cash.json', { list: [], cats: ['吃饭', '交通', '学习', '日用', '其他'] });
var v = {};

function money(n) {
  return (n < 0 ? '-¥' : '¥') + (Math.round(Math.abs(n) * 100) / 100).toFixed(2);
}

function sum() {
  var inc = 0;
  var out = 0;
  for (var i = 0; i < db.data.list.length; i++) {
    var it = db.data.list[i];
    if (it.io === 'in') inc += it.amt;
    else out += it.amt;
  }
  return { inc: inc, out: out, left: inc - out };
}

function render() {
  var b = shell();
  var s = sum();
  var c1 = el('div', 'card');
  c1.style.textAlign = 'center';
  var k = el('div', 'muted', '结余');
  c1.appendChild(k);
  var bal = el('div', null, money(s.left));
  bal.style.cssText = 'font-size:32px;font-weight:700;margin:6px 0 4px;color:' + (s.left < 0 ? '#ff6b8b' : '#4be38e');
  c1.appendChild(bal);
  var det = el('div', 'muted');
  det.textContent = '收 ' + money(s.inc) + ' · 支 ' + money(s.out);
  c1.appendChild(det);
  b.appendChild(c1);

  var c2 = el('div', 'card');
  c2.appendChild(el('div', 'row t', '记一笔'));
  var r1 = el('div', 'row');
  var amt = el('input');
  amt.className = 'input';
  amt.type = 'number';
  amt.placeholder = '金额';
  amt.style.flex = '1';
  var ioBtn = btn('支出', 'chip on', function () {
    cur.io = cur.io === 'out' ? 'in' : 'out';
    ioBtn.textContent = cur.io === 'out' ? '支出' : '收入';
    ioBtn.className = 'chip' + (cur.io === 'out' ? ' on' : '');
  });
  r1.appendChild(amt);
  r1.appendChild(ioBtn);
  c2.appendChild(r1);
  var chips = el('div', 'chips');
  var cur = { io: 'out', cat: db.data.cats[0] };
  db.data.cats.forEach(function (c) {
    var cb = btn(c, 'chip' + (cur.cat === c ? ' on' : ''), function () {
      cur.cat = c;
      Array.prototype.forEach.call(chips.children, function (x) {
        x.className = 'chip' + (x.textContent === c ? ' on' : '');
      });
    });
    chips.appendChild(cb);
  });
  c2.appendChild(chips);
  var add = btn('存下这一笔', 'pri', function () {
    var n = Number(amt.value);
    if (!n || n <= 0) {
      tip('先填金额');
      return;
    }
    db.data.list.push({ amt: n, io: cur.io, cat: cur.cat, at: Date.now() });
    db.saveSoon();
    render();
  });
  add.style.height = '44px';
  add.style.marginTop = '10px';
  c2.appendChild(add);
  b.appendChild(c2);

  var c3 = el('div', 'card');
  c3.appendChild(el('div', 'row t', '明细 ' + db.data.list.length + ' 笔'));
  if (!db.data.list.length) {
    c3.appendChild(el('div', 'empty', '还没有记录'));
  }
  db.data.list.slice().reverse().forEach(function (it, idx) {
    var real = db.data.list.length - 1 - idx;
    var row = el('div', 'row');
    var g = el('div', null, '');
    g.style.cssText = 'flex:1;min-width:0';
    var t1 = el('div', 't', it.cat + ' · ' + (it.io === 'in' ? '收入' : '支出'));
    var t2 = el('div', 'muted');
    t2.style.fontSize = '11px';
    t2.textContent = new Date(it.at).toLocaleString('zh-CN');
    g.appendChild(t1);
    g.appendChild(t2);
    var v1 = el('div', 't', (it.io === 'in' ? '+' : '-') + money(it.amt).replace('-', ''));
    v1.style.color = it.io === 'in' ? '#4be38e' : '#ff6b8b';
    var del = btn('删', 'chip', function () {
      db.data.list.splice(real, 1);
      db.saveSoon();
      render();
    });
    row.appendChild(g);
    row.appendChild(v1);
    row.appendChild(del);
    c3.appendChild(row);
  });
  b.appendChild(c3);
}

render();
db.load().then(function () {
  render();
});
