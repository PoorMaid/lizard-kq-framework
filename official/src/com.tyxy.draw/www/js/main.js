import { el, bar, body, btn, store, tip } from './app.js';

var root = document.getElementById('root');
var db = store('draw.json', { names: [], drawn: [] });
var showEl;
var listEl;
var nameEl;

function remain() {
  return db.data.names.filter(function (n, i) {
    return db.data.drawn.indexOf(i) < 0;
  });
}

function pick() {
  var idx = [];
  db.data.names.forEach(function (n, i) {
    if (db.data.drawn.indexOf(i) < 0) idx.push(i);
  });
  if (!idx.length) {
    tip('都抽完了，点「重开一轮」');
    return;
  }
  var i = idx[Math.floor(Math.random() * idx.length)];
  db.data.drawn.push(i);
  db.data.last = db.data.names[i];
  db.saveSoon();
  paint();
}

function paint() {
  while (showEl.firstChild) showEl.removeChild(showEl.firstChild);
  while (listEl.firstChild) listEl.removeChild(listEl.firstChild);

  var left = remain().length;
  var card = el('div', 'card');
  card.style.textAlign = 'center';
  var big = el('div', '', db.data.last || '—');
  big.style.cssText = 'font-size:32px;font-weight:600;letter-spacing:2px;min-height:44px;line-height:1.35;word-break:break-all';
  card.appendChild(big);
  card.appendChild(el('div', 'muted', db.data.names.length ? '还剩 ' + left + ' / ' + db.data.names.length + ' 人' : '先把名单贴进来'));
  var go = btn(db.data.names.length ? '抽一个' : '贴名单', 'pri', function () {
    if (!db.data.names.length) {
      nameEl.focus();
      return;
    }
    pick();
  });
  go.style.cssText = 'width:100%;margin-top:14px';
  card.appendChild(go);
  showEl.appendChild(card);

  if (!db.data.names.length) {
    return;
  }

  var done = el('div', 'card flat');
  done.appendChild(el('div', 'muted', '已抽 ' + db.data.drawn.length + ' 人'));
  var chips = el('div', 'chips');
  chips.style.marginTop = '10px';
  db.data.drawn.slice().reverse().forEach(function (i) {
    var c = el('div', 'chip on', db.data.names[i]);
    c.addEventListener('click', function () {
      db.data.drawn = db.data.drawn.filter(function (x) {
        return x !== i;
      });
      db.saveSoon();
      paint();
    });
    chips.appendChild(c);
  });
  if (!db.data.drawn.length) {
    done.appendChild(el('div', 'faint', '还没开始抽'));
  } else {
    done.appendChild(chips);
  }
  var ops = el('div', 'grid');
  ops.style.cssText = 'grid-template-columns:1fr 1fr;margin-top:12px';
  ops.appendChild(btn('重开一轮', 'ghost', function () {
    db.data.drawn = [];
    db.data.last = '';
    db.saveSoon();
    paint();
  }));
  ops.appendChild(btn('清空名单', 'ghost danger', function () {
    if (!confirm('清空全部名单？')) return;
    db.data.names = [];
    db.data.drawn = [];
    db.data.last = '';
    nameEl.value = '';
    db.saveSoon();
    paint();
  }));
  done.appendChild(ops);
  listEl.appendChild(done);

  var nc = el('div', 'card flat');
  nc.appendChild(el('div', 'muted', '名单 ' + db.data.names.length + ' 人'));
  db.data.names.forEach(function (n, i) {
    var row = el('div', 'row');
    var used = db.data.drawn.indexOf(i) >= 0;
    var t = el('div', 'grow t', n);
    if (used) {
      t.style.color = '#5c6a7e';
    }
    row.appendChild(t);
    row.appendChild(btn('删', 'small ghost', function () {
      db.data.names.splice(i, 1);
      db.data.drawn = db.data.drawn.filter(function (x) {
        return x !== i;
      }).map(function (x) {
        return x > i ? x - 1 : x;
      });
      db.saveSoon();
      paint();
    }));
    nc.appendChild(row);
  });
  listEl.appendChild(nc);
}

function build() {
  root.innerHTML = '';
  root.appendChild(bar('随机抽签', db.data.names.length + ' 人名单', []));
  var b = body();

  showEl = el('div');
  b.appendChild(showEl);

  var input = el('div', 'card');
  input.appendChild(el('div', 'muted', '名单，一行一个'));
  nameEl = el('textarea', 'input');
  nameEl.style.cssText = 'width:100%;min-height:96px;margin-top:10px;font-size:13px;line-height:1.7';
  nameEl.placeholder = '张三\n李四\n王五';
  input.appendChild(nameEl);
  input.appendChild(btn('保存名单', 'pri', function () {
    var arr = [];
    nameEl.value.split(/\n+/).forEach(function (x) {
      var t = x.trim();
      if (t && arr.indexOf(t) < 0) arr.push(t);
    });
    if (!arr.length) {
      tip('名单是空的');
      return;
    }
    db.data.names = arr;
    db.data.drawn = [];
    db.data.last = '';
    db.saveSoon();
    paint();
    tip('已保存 ' + arr.length + ' 人');
  }));
  b.appendChild(input);

  listEl = el('div');
  b.appendChild(listEl);
  root.appendChild(b);
  paint();
}

(async function () {
  await db.load();
  if (!Array.isArray(db.data.names)) db.data.names = [];
  if (!Array.isArray(db.data.drawn)) db.data.drawn = [];
  build();
})();
