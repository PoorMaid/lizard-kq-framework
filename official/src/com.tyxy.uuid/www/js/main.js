import { el, bar, body, btn, store, tip, call } from './app.js';

var root = document.getElementById('root');
var db = store('uuid.json', { kind: 'uuid', count: 5 });
var v = { out: null, note: null };

function bytes(n) {
  var a = new Uint8Array(n);
  if (window.crypto && window.crypto.getRandomValues) window.crypto.getRandomValues(a);
  else for (var i = 0; i < n; i++) a[i] = Math.floor(Math.random() * 256);
  return a;
}

function hex(n) {
  var a = bytes(n);
  var s = '';
  for (var i = 0; i < a.length; i++) s += (a[i] + 0x100).toString(16).substring(1);
  return s;
}

function v4() {
  var s = hex(16);
  return s.substring(0, 8) + '-' + s.substring(8, 12) + '-' + '4' + s.substring(13, 16) + '-' + '89ab'[Math.floor(Math.random() * 4)] + s.substring(17, 20) + '-' + s.substring(20);
}

function one() {
  if (db.data.kind === 'short') return hex(5);
  if (db.data.kind === 'hex') return hex(8);
  return v4();
}

function gen() {
  var out = [];
  for (var i = 0; i < db.data.count; i++) out.push(one());
  if (v.out) v.out.value = out.join('\n');
  if (v.note) v.note.textContent = out.length + ' 条已生成';
}

function build() {
  root.appendChild(bar('标识生成', 'UUID 与短码随手就有', []));
  var b = body();
  var kinds = el('div', 'chips');
  [['uuid', 'UUID v4'], ['short', '短码 10 位'], ['hex', '十六进制 16 位']].forEach(function (k, idx) {
    kinds.appendChild(btn(k[1], db.data.kind === k[0] ? 'chip on' : 'chip', function () {
      db.data.kind = k[0];
      db.saveSoon();
      Array.prototype.forEach.call(kinds.children, function (x, i) {
        x.className = 'btn chip' + (i === idx ? ' on' : '');
      });
      gen();
    }));
  });
  b.appendChild(kinds);

  var nums = el('div', 'chips');
  [1, 5, 10, 20].forEach(function (n, idx) {
    nums.appendChild(btn(n + ' 条', db.data.count === n ? 'chip on' : 'chip', function () {
      db.data.count = n;
      db.saveSoon();
      Array.prototype.forEach.call(nums.children, function (x, i) {
        x.className = 'btn chip' + (i === idx ? ' on' : '');
      });
      gen();
    }));
  });
  b.appendChild(nums);

  var card = el('div', 'card');
  v.out = el('textarea');
  v.out.className = 'input mono';
  v.out.style.cssText = 'width:100%;min-height:146px;resize:vertical;font-size:12px';
  v.out.readOnly = true;
  card.appendChild(v.out);
  v.note = el('div', 'faint');
  v.note.style.fontSize = '11px';
  card.appendChild(v.note);
  b.appendChild(card);

  var ops = el('div', 'grid');
  ops.style.gridTemplateColumns = '1fr 1fr';
  var g = btn('重新生成', 'pri', gen);
  g.style.height = '46px';
  ops.appendChild(g);
  var cp = btn('复制全部', '', function () {
    call('ui.clip.set', { text: v.out.value }).then(function (r) {
      tip(r ? '已复制' : '复制没成功');
    });
  });
  cp.style.height = '46px';
  ops.appendChild(cp);
  b.appendChild(ops);
  root.appendChild(b);
  gen();
}

(async function () {
  await db.load();
  build();
})();
