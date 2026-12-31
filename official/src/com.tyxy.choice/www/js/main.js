import { el, bar, body, btn, store, tip } from './app.js';

var root = document.getElementById('root');
var db = store('choice.json', { items: ['吃面', '吃米饭'], history: [] });
var st = { on: false, timer: 0 };
var v = { out: null, count: null, list: null, pick: null };

function roll() {
  if (st.on) return;
  var arr = db.data.items;
  if (arr.length < 2) {
    tip('至少要有两个选项');
    return;
  }
  st.on = true;
  if (v.pick) v.pick.textContent = '抽取中';
  var n = 0;
  st.timer = setInterval(function () {
    n++;
    if (v.out) v.out.textContent = arr[Math.floor(Math.random() * arr.length)];
    if (n > 12) {
      clearInterval(st.timer);
      st.timer = 0;
      st.on = false;
      var pick = arr[Math.floor(Math.random() * arr.length)];
      if (v.out) v.out.textContent = pick;
      if (v.pick) v.pick.textContent = '再抽一次';
      db.data.history.push({ text: pick, at: Date.now() });
      while (db.data.history.length > 30) db.data.history.shift();
      db.saveSoon();
      showHistory();
    }
  }, 80);
}

function showHistory() {
  var box = v.list;
  if (!box) return;
  while (box.firstChild) box.removeChild(box.firstChild);
  var h = db.data.history;
  if (!h.length) {
    box.appendChild(el('div', 'empty', '还没有抽取记录'));
    return;
  }
  box.appendChild(el('div', 'row t', '最近结果'));
  for (var i = h.length - 1; i >= 0; i--) {
    var r = el('div', 'row');
    var g = el('div', 'grow');
    g.appendChild(el('div', 't', h[i].text));
    g.appendChild(el('div', 's', new Date(h[i].at).toLocaleString('zh-CN')));
    r.appendChild(g);
    box.appendChild(r);
  }
}

function build() {
  root.appendChild(bar('决策骰子', '选不动就交给它', []));
  var b = body();
  var card = el('div', 'card');
  card.style.cssText = 'text-align:center;padding:30px 14px';
  v.out = el('div', null, '准备好了');
  v.out.style.cssText = 'font-size:24px;font-weight:600;min-height:34px';
  card.appendChild(v.out);
  v.count = el('div', 'muted', '');
  card.appendChild(v.count);
  b.appendChild(card);

  var ops = el('div', 'grid');
  ops.style.gridTemplateColumns = '1fr';
  v.pick = btn('抽一个', 'pri', roll);
  v.pick.style.height = '48px';
  ops.appendChild(v.pick);
  b.appendChild(ops);

  var edit = el('div', 'card');
  edit.appendChild(el('div', 'row t', '选项，一行一个'));
  var ta = el('textarea');
  ta.className = 'input';
  ta.style.cssText = 'width:100%;min-height:104px;resize:vertical';
  ta.value = db.data.items.join('\n');
  ta.placeholder = '午饭吃面\n午饭吃米饭\n先写作业\n先睡一会';
  edit.appendChild(ta);
  var row = el('div', 'row');
  row.appendChild(btn('保存选项', 'pri small', function () {
    var arr = ta.value.split(/[\n,，、;；]/).map(function (s) {
      return s.trim();
    }).filter(function (s) {
      return s.length > 0;
    });
    db.data.items = arr;
    db.saveSoon();
    count();
    tip('已存 ' + arr.length + ' 个');
  }));
  row.appendChild(btn('加两个随机', 'small ghost', function () {
    var pool = ['去散步', '喝杯水', '先做五分钟', '换个环境', '问问别人', '明天再说'];
    var add = [];
    while (add.length < 2) {
      var p = pool[Math.floor(Math.random() * pool.length)];
      if (add.indexOf(p) < 0 && db.data.items.indexOf(p) < 0) add.push(p);
      if (db.data.items.length + add.length >= 8) break;
    }
    db.data.items = db.data.items.concat(add);
    ta.value = db.data.items.join('\n');
    db.saveSoon();
    count();
  }));
  edit.appendChild(row);
  b.appendChild(edit);

  var his = el('div', 'card flat');
  v.list = his;
  b.appendChild(his);
  root.appendChild(b);
  count();
  showHistory();
}

function count() {
  if (v.count) v.count.textContent = '当前 ' + db.data.items.length + ' 个选项';
}

(async function () {
  await db.load();
  build();
})();
