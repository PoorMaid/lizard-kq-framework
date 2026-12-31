import { el, bar, body, btn, store, tip } from './app.js';

var root = document.getElementById('root');
var db = store('password.json', { len: 16, upper: true, lower: true, digit: true, symbol: false, safe: true, count: 5 });
var out;
var lenText;

var SET = {
  upper: 'ABCDEFGHJKLMNPQRSTUVWXYZ',
  lower: 'abcdefghijkmnopqrstuvwxyz',
  digit: '23456789',
  symbol: '!@#$%^&*-_=+?'
};

var SET_ALL = {
  upper: 'ABCDEFGHIJKLMNOPQRSTUVWXYZ',
  lower: 'abcdefghijklmnopqrstuvwxyz',
  digit: '0123456789',
  symbol: '!@#$%^&*-_=+?'
};

function pick(pool) {
  var i = Math.floor(Math.random() * pool.length);
  return pool.charAt(i);
}

function make(len) {
  var pool = '';
  var must = [];
  Object.keys(SET).forEach(function (k) {
    if (!db.data[k]) return;
    var p = db.data.safe ? SET[k] : SET_ALL[k];
    pool += p;
    must.push(p);
  });
  if (!pool) return '';
  var arr = [];
  must.forEach(function (p) {
    arr.push(pick(p));
  });
  while (arr.length < len) {
    arr.push(pick(pool));
  }
  for (var i = arr.length - 1; i > 0; i--) {
    var j = Math.floor(Math.random() * (i + 1));
    var t = arr[i];
    arr[i] = arr[j];
    arr[j] = t;
  }
  return arr.join('');
}

function entropy(len) {
  var size = 0;
  Object.keys(SET).forEach(function (k) {
    if (db.data[k]) size += (db.data.safe ? SET[k] : SET_ALL[k]).length;
  });
  if (!size) return 0;
  return Math.round(len * Math.log(size) / Math.log(2));
}

function level(bits) {
  if (bits < 40) return ['弱', '#ff5d7e'];
  if (bits < 60) return ['中', '#ffb457'];
  if (bits < 80) return ['强', '#3be3c2'];
  return ['很强', '#4be38e'];
}

function copy(t) {
  try {
    var ta = document.createElement('textarea');
    ta.value = t;
    document.body.appendChild(ta);
    ta.select();
    document.execCommand('copy');
    document.body.removeChild(ta);
    tip('已复制');
  } catch (e) {
    tip('复制失败，可长按选择');
  }
}

function draw() {
  while (out.firstChild) out.removeChild(out.firstChild);
  var main = make(db.data.len);
  if (!main) {
    out.appendChild(el('div', 'empty', '至少勾选一种字符'));
    return;
  }
  var card = el('div', 'card');
  card.style.textAlign = 'center';
  var txt = el('div', 'mono', main);
  txt.style.cssText = 'font-size:20px;font-weight:600;word-break:break-all;line-height:1.5;letter-spacing:0.5px';
  card.appendChild(txt);
  var bits = entropy(db.data.len);
  var lv = level(bits);
  var sub = el('div', 'muted');
  sub.style.marginTop = '10px';
  sub.textContent = '强度 ' + lv[0] + ' · 约 ' + bits + ' 位熵';
  sub.style.color = lv[1];
  card.appendChild(sub);
  var ops = el('div', 'grid');
  ops.style.gridTemplateColumns = '1fr 1fr';
  ops.style.marginTop = '12px';
  ops.appendChild(btn('复制', 'pri', function () {
    copy(main);
  }));
  ops.appendChild(btn('换一个', 'ghost', draw));
  card.appendChild(ops);
  out.appendChild(card);

  var more = el('div', 'card flat');
  more.appendChild(rowHead('批量候选'));
  for (var i = 0; i < db.data.count; i++) {
    var one = make(db.data.len);
    var r = el('div', 'row');
    var g = el('div', 'grow');
    var t = el('div', 't mono', one);
    t.style.fontSize = '12.5px';
    g.appendChild(t);
    r.appendChild(g);
    var cp = btn('复制', 'small ghost', function () {
      return function () {
        copy(one);
      };
    }());
    r.appendChild(cp);
    more.appendChild(r);
  }
  out.appendChild(more);
}

function rowHead(t) {
  var r = el('div', 'row');
  r.appendChild(el('div', 'grow t', t));
  return r;
}

function build() {
  root.appendChild(bar('密码生成', db.data.len + ' 位', []));
  var b = body();

  var c1 = el('div', 'card');
  c1.appendChild(el('div', 'muted', '长度'));
  lenText = el('div', 'mono', String(db.data.len));
  lenText.style.cssText = 'font-size:26px;font-weight:600;margin-top:4px';
  c1.appendChild(lenText);
  var sl = el('input');
  sl.type = 'range';
  sl.min = '6';
  sl.max = '48';
  sl.value = String(db.data.len);
  sl.style.cssText = 'width:100%;margin-top:8px;accent-color:#3be3c2';
  sl.addEventListener('input', function () {
    db.data.len = parseInt(sl.value, 10);
    lenText.textContent = String(db.data.len);
    db.saveSoon();
    draw();
  });
  c1.appendChild(sl);
  b.appendChild(c1);

  var c2 = el('div', 'card');
  c2.appendChild(el('div', 'muted', '包含字符'));
  var chips = el('div', 'chips');
  chips.style.marginTop = '10px';
  [['upper', '大写 A-Z'], ['lower', '小写 a-z'], ['digit', '数字 0-9'], ['symbol', '符号']].forEach(function (x) {
    var c = el('div', 'chip' + (db.data[x[0]] ? ' on' : ''), x[1]);
    c.addEventListener('click', function () {
      db.data[x[0]] = !db.data[x[0]];
      c.className = 'chip' + (db.data[x[0]] ? ' on' : '');
      db.saveSoon();
      draw();
    });
    chips.appendChild(c);
  });
  c2.appendChild(chips);
  var safe = el('div', 'chip' + (db.data.safe ? ' on' : ''), '排除易混字符 0O1lI');
  safe.style.marginTop = '10px';
  safe.style.display = 'inline-flex';
  safe.addEventListener('click', function () {
    db.data.safe = !db.data.safe;
    safe.className = 'chip' + (db.data.safe ? ' on' : '');
    db.saveSoon();
    draw();
  });
  c2.appendChild(safe);
  b.appendChild(c2);

  out = el('div');
  b.appendChild(out);
  root.appendChild(b);
  draw();
}

(async function () {
  await db.load();
  build();
})();
