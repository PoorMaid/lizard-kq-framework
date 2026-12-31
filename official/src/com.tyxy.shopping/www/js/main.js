import { el, bar, body, btn, store, tip } from './app.js';

var root = document.getElementById('root');
var db = store('shopping.json', { lists: [], at: '' });
var bodyEl;
var cur = 0;

function uid() {
  return 's' + Date.now().toString(36) + Math.random().toString(36).slice(2, 5);
}

function ensure() {
  if (!Array.isArray(db.data.lists)) db.data.lists = [];
  if (!db.data.lists.length) {
    db.data.lists.push({ id: uid(), name: '日常采购', items: [] });
  }
  if (cur >= db.data.lists.length) cur = 0;
}

function money(v) {
  return (Math.round(v * 100) / 100).toFixed(2);
}

function sum(list) {
  var total = 0;
  var dones = 0;
  list.items.forEach(function (it) {
    total += (it.price || 0) * (it.num || 1);
    if (it.done) dones += (it.price || 0) * (it.num || 1);
  });
  return { total: total, done: dones };
}

function addItem(list) {
  var card = el('div', 'card');
  card.appendChild(el('div', 'muted', '添加条目'));
  var n = el('input', 'input');
  n.placeholder = '名称，例如 牛奶';
  n.style.marginTop = '8px';
  var row = el('div', 'grid');
  row.style.cssText = 'grid-template-columns:1fr 1fr;margin-top:8px';
  var num = el('input', 'input');
  num.placeholder = '数量';
  num.type = 'number';
  num.value = '1';
  var price = el('input', 'input');
  price.placeholder = '单价';
  price.type = 'number';
  price.inputMode = 'decimal';
  row.appendChild(num);
  row.appendChild(price);
  card.appendChild(row);
  var ops = el('div', 'grid');
  ops.style.cssText = 'grid-template-columns:1fr 1fr;margin-top:10px';
  ops.appendChild(btn('加入', 'pri', function () {
    var name = n.value.trim();
    if (!name) {
      tip('先填名称');
      return;
    }
    list.items.push({ id: uid(), name: name, num: Math.max(1, parseFloat(num.value) || 1), price: Math.max(0, parseFloat(price.value) || 0), done: false });
    db.saveSoon();
    card.parentNode.removeChild(card);
    draw();
  }));
  ops.appendChild(btn('取消', 'ghost', function () {
    card.parentNode.removeChild(card);
  }));
  card.appendChild(ops);
  bodyEl.insertBefore(card, bodyEl.firstChild);
  n.focus();
}

function draw() {
  ensure();
  while (bodyEl.firstChild) bodyEl.removeChild(bodyEl.firstChild);
  var list = db.data.lists[cur];

  var tabs = el('div', 'chips');
  tabs.style.marginBottom = '10px';
  db.data.lists.forEach(function (l, i) {
    var c = el('div', 'chip' + (i === cur ? ' on' : ''), l.name);
    c.addEventListener('click', function () {
      cur = i;
      draw();
    });
    tabs.appendChild(c);
  });
  var add = el('div', 'chip', '＋ 清单');
  add.addEventListener('click', function () {
    var name = prompt('新清单名称', '清单 ' + (db.data.lists.length + 1));
    if (!name) return;
    db.data.lists.push({ id: uid(), name: name.trim() || '清单', items: [] });
    cur = db.data.lists.length - 1;
    db.saveSoon();
    draw();
  });
  tabs.appendChild(add);
  bodyEl.appendChild(tabs);

  var s = sum(list);
  var head = el('div', 'card');
  head.style.cssText = 'display:flex;align-items:center;gap:12px';
  var g = el('div', 'grow');
  g.appendChild(el('div', 't', list.name));
  var sub = el('div', 's', list.items.length + ' 项 · 已购 ' + money(s.done) + ' · 合计 ' + money(s.total));
  g.appendChild(sub);
  head.appendChild(g);
  head.appendChild(btn('添加', 'small pri', function () {
    addItem(list);
  }));
  bodyEl.appendChild(head);

  if (!list.items.length) {
    bodyEl.appendChild(el('div', 'empty', '清单是空的，点「添加」记第一项'));
    return;
  }

  var card = el('div', 'card flat');
  list.items.forEach(function (it) {
    var r = el('div', 'row');
    var box = el('div');
    box.style.cssText = 'width:22px;height:22px;border-radius:7px;border:1px solid rgba(255,255,255,0.2);flex:0 0 auto;display:flex;align-items:center;justify-content:center;font-size:13px';
    if (it.done) {
      box.style.background = '#3be3c2';
      box.style.color = '#04120f';
      box.textContent = '✓';
    }
    box.addEventListener('click', function () {
      it.done = !it.done;
      db.saveSoon();
      draw();
    });
    r.appendChild(box);
    var gg = el('div', 'grow');
    var t = el('div', 't', it.name);
    if (it.done) {
      t.style.textDecoration = 'line-through';
      t.style.color = '#5c6a7e';
    }
    gg.appendChild(t);
    gg.appendChild(el('div', 's', '× ' + it.num + (it.price > 0 ? ' · 单价 ' + money(it.price) : '')));
    r.appendChild(gg);
    if (it.price > 0) {
      var amt = el('div', 'mono', money(it.price * it.num));
      amt.style.cssText = 'font-size:12.5px;color:#94a3b8;flex:0 0 auto';
      r.appendChild(amt);
    }
    var del = btn('删', 'small ghost', function () {
      list.items = list.items.filter(function (x) {
        return x.id !== it.id;
      });
      db.saveSoon();
      draw();
    });
    r.appendChild(del);
    card.appendChild(r);
  });
  bodyEl.appendChild(card);

  var ops = el('div', 'grid');
  ops.style.gridTemplateColumns = '1fr 1fr';
  ops.appendChild(btn('清掉已购', 'ghost', function () {
    list.items = list.items.filter(function (x) {
      return !x.done;
    });
    db.saveSoon();
    draw();
  }));
  ops.appendChild(btn('删这张清单', 'ghost danger', function () {
    if (db.data.lists.length <= 1) {
      tip('至少留一张清单');
      return;
    }
    db.data.lists = db.data.lists.filter(function (x) {
      return x.id !== list.id;
    });
    cur = 0;
    db.saveSoon();
    draw();
  }));
  bodyEl.appendChild(ops);
}

function build() {
  root.appendChild(bar('购物清单', '数量、单价与合计', []));
  bodyEl = body();
  root.appendChild(bodyEl);
  draw();
}

(async function () {
  await db.load();
  build();
})();
