import { el, bar, body, btn, store, tip, pad } from './app.js';

var root = document.getElementById('root');
var db = store('timer.json', { items: [] });
var tick = 0;
var listBox;

function uid() {
  return 't' + Date.now().toString(36) + Math.random().toString(36).slice(2, 5);
}

function fmt(ms) {
  if (ms < 0) ms = 0;
  var m = Math.floor(ms / 60000);
  var s = Math.floor(ms % 60000 / 1000);
  var c = Math.floor(ms % 1000 / 100);
  if (ms >= 3600000) {
    var h = Math.floor(ms / 3600000);
    return h + ':' + pad(Math.floor(ms % 3600000 / 60000), 2) + ':' + pad(s, 2);
  }
  return pad(m, 2) + ':' + pad(s, 2) + '.' + c;
}

function left(it) {
  if (!it.run) return it.left;
  return Math.max(0, it.at - Date.now());
}

function loop(on) {
  if (tick) {
    clearInterval(tick);
    tick = 0;
  }
  if (!on) return;
  tick = setInterval(check, 200);
}

function check() {
  var changed = false;
  db.data.items.forEach(function (it) {
    if (!it.run) return;
    var l = left(it);
    if (l <= 0) {
      it.run = false;
      it.left = 0;
      changed = true;
      tip(it.name + ' 时间到');
    }
  });
  if (changed) db.saveSoon();
  paintTimes();
}

function paintTimes() {
  if (!listBox) return;
  var nodes = listBox.querySelectorAll('[data-left]');
  for (var i = 0; i < nodes.length; i++) {
    var id = nodes[i].getAttribute('data-left');
    var it = find(id);
    if (!it) continue;
    nodes[i].textContent = fmt(left(it));
    nodes[i].style.color = it.run ? '#3be3c2' : (left(it) === 0 ? '#ff5d7e' : '#edf3fa');
  }
}

function find(id) {
  for (var i = 0; i < db.data.items.length; i++) {
    if (db.data.items[i].id === id) return db.data.items[i];
  }
  return null;
}

function add() {
  var wrap = el('div', 'card');
  var nameIn = el('input', 'input');
  nameIn.placeholder = '名称，例如 泡面';
  var minIn = el('input', 'input');
  minIn.placeholder = '分钟，例如 3';
  minIn.type = 'number';
  minIn.style.marginTop = '8px';
  var row = el('div', 'grid');
  row.style.gridTemplateColumns = '1fr 1fr';
  row.style.marginTop = '10px';
  var ok = btn('添加', 'pri', function () {
    var name = nameIn.value.trim() || '计时';
    var min = parseFloat(minIn.value);
    if (!min || min <= 0 || min > 1440) {
      tip('分钟填 1 到 1440');
      return;
    }
    db.data.items.push({ id: uid(), name: name, total: Math.round(min * 60000), left: Math.round(min * 60000), at: 0, run: false });
    db.saveSoon();
    wrap.parentNode.removeChild(wrap);
    draw();
    tip('已添加');
  });
  var no = btn('取消', 'ghost', function () {
    wrap.parentNode.removeChild(wrap);
  });
  row.appendChild(ok);
  row.appendChild(no);
  wrap.appendChild(nameIn);
  wrap.appendChild(minIn);
  wrap.appendChild(row);
  var b = root.querySelector('.body');
  b.insertBefore(wrap, b.firstChild);
  nameIn.focus();
}

function toggle(it) {
  if (it.run) {
    it.left = left(it);
    it.run = false;
  } else {
    if (it.left <= 0) {
      tip('这段已结束，先重置');
      return;
    }
    it.at = Date.now() + it.left;
    it.run = true;
  }
  db.saveSoon();
  draw();
}

function reset(it) {
  it.left = it.total;
  it.run = false;
  it.at = 0;
  db.saveSoon();
  draw();
}

function draw() {
  if (!listBox) return;
  while (listBox.firstChild) listBox.removeChild(listBox.firstChild);
  if (!db.data.items.length) {
    listBox.appendChild(el('div', 'empty', '还没有倒计时，点右上角添加'));
    return;
  }
  db.data.items.forEach(function (it) {
    var r = el('div', 'row');
    var g = el('div', 'grow');
    var t = el('div', 't', it.name);
    var tm = el('div', 's mono', fmt(left(it)));
    tm.setAttribute('data-left', it.id);
    tm.style.fontSize = '15px';
    tm.style.marginTop = '2px';
    g.appendChild(t);
    g.appendChild(tm);
    r.appendChild(g);
    var st = btn(it.run ? '暂停' : '开始', 'small ' + (it.run ? 'sec' : 'pri'), function () {
      toggle(it);
    });
    r.appendChild(st);
    var rs = btn('重置', 'small ghost', function () {
      reset(it);
    });
    r.appendChild(rs);
    var del = btn('删', 'small ghost danger', function () {
      db.data.items = db.data.items.filter(function (x) {
        return x.id !== it.id;
      });
      db.saveSoon();
      draw();
    });
    r.appendChild(del);
    listBox.appendChild(r);
  });
}

function build() {
  root.appendChild(bar('倒计时', db.data.items.length + ' 组', [btn('添加', 'small pri', add)]));
  var b = body();
  var card = el('div', 'card flat');
  listBox = card;
  b.appendChild(card);
  root.appendChild(b);
  draw();
}

(async function () {
  await db.load();
  if (!Array.isArray(db.data.items)) db.data.items = [];
  db.data.items.forEach(function (it) {
    if (it.run) it.at = Date.now() + it.left;
  });
  build();
  loop(true);
  document.addEventListener('visibilitychange', function () {
    if (document.hidden) loop(false);
    else {
      check();
      loop(true);
    }
  });
  window.addEventListener('pagehide', function () {
    loop(false);
  });
})();
