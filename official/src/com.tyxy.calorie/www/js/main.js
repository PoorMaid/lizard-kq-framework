import { el, bar, body, btn, store, tip, pad } from './app.js';

var root = document.getElementById('root');
var db = store('calorie.json', { goal: 1800, days: {} });
var sumEl;
var subEl;
var fillEl;
var hitEl;
var logEl;
var inp;
var q = '';

var FOOD = [
  ['米饭 一碗', 232], ['馒头 一个', 223], ['面条 一碗', 280], ['白粥 一碗', 116],
  ['水煮蛋 一个', 78], ['牛奶 250ml', 135], ['豆浆 250ml', 65], ['全麦面包 两片', 138],
  ['包子 一个', 220], ['油条 一根', 270], ['煎饼果子 一个', 380], ['苹果 一个', 95],
  ['香蕉 一根', 105], ['橙子 一个', 62], ['葡萄 100g', 69], ['西瓜 200g', 60],
  ['草莓 100g', 32], ['梨 一个', 100], ['猕猴桃 一个', 45], ['鸡胸肉 100g', 133],
  ['鸡腿 一个', 220], ['猪肉 100g', 395], ['牛肉 100g', 250], ['鱼 100g', 110],
  ['虾 100g', 93], ['豆腐 100g', 82], ['鸡蛋羹 一碗', 110], ['青菜 100g', 25],
  ['西兰花 100g', 34], ['土豆 100g', 77], ['番茄 一个', 22], ['油麦菜 100g', 15],
  ['黄瓜 一根', 30], ['番茄炒蛋 一份', 240], ['青椒肉丝 一份', 330], ['红烧肉 100g', 480],
  ['可乐鸡翅 三个', 300], ['薯条 中份', 320], ['汉堡 一个', 450], ['方便面 一包', 470],
  ['奶茶 一杯', 350], ['可乐 330ml', 140], ['果汁 250ml', 110], ['咖啡 一杯', 5],
  ['酸奶 100g', 72], ['坚果 30g', 180], ['巧克力 20g', 110], ['蛋糕 一块', 300],
  ['冰淇淋 一个', 200], ['酸奶 一杯', 120]
];

function today() {
  var d = new Date();
  return d.getFullYear() + '-' + pad(d.getMonth() + 1) + '-' + pad(d.getDate());
}

function list() {
  var k = today();
  if (!Array.isArray(db.data.days[k])) db.data.days[k] = [];
  return db.data.days[k];
}

function sum() {
  return list().reduce(function (a, x) {
    return a + (x.kcal || 0);
  }, 0);
}

function add(name, kcal) {
  list().push({ id: 'c' + Date.now().toString(36) + Math.random().toString(36).slice(2, 4), name: name, kcal: kcal });
  db.saveSoon();
  refresh();
}

function paintTotal() {
  var s = sum();
  var goal = db.data.goal || 1800;
  sumEl.textContent = String(s);
  sumEl.style.color = s > goal ? '#ff5d7e' : '#3be3c2';
  subEl.textContent = '千卡 · 目标 ' + goal + ' · ' + (s > goal ? '超出 ' + (s - goal) : '还剩 ' + (goal - s));
  fillEl.style.width = Math.min(100, Math.round(s * 100 / Math.max(1, goal))) + '%';
}

function paintHits() {
  while (hitEl.firstChild) hitEl.removeChild(hitEl.firstChild);
  var s = q.trim();
  if (!s) return;
  var hits = FOOD.filter(function (f) {
    return f[0].indexOf(s) >= 0;
  });
  var card = el('div', 'card flat');
  if (!hits.length) {
    card.appendChild(el('div', 'empty', '没有这个食物，直接记一个热量值'));
    var row = el('div', 'row');
    var ci = el('input', 'input');
    ci.type = 'number';
    ci.placeholder = '千卡';
    row.appendChild(ci);
    row.appendChild(btn('记上', 'small pri', function () {
      var v = parseFloat(ci.value);
      if (!v || v <= 0) {
        tip('填个热量值');
        return;
      }
      add(s, Math.round(v));
      q = '';
      inp.value = '';
    }));
    card.appendChild(row);
    hitEl.appendChild(card);
    return;
  }
  hits.slice(0, 12).forEach(function (f) {
    var row = el('div', 'row');
    var g = el('div', 'grow');
    g.appendChild(el('div', 't', f[0]));
    g.appendChild(el('div', 's', f[1] + ' 千卡'));
    row.appendChild(g);
    row.appendChild(btn('加', 'small pri', function () {
      add(f[0], f[1]);
    }));
    card.appendChild(row);
  });
  hitEl.appendChild(card);
}

function paintLog() {
  while (logEl.firstChild) logEl.removeChild(logEl.firstChild);
  var items = list().slice().reverse();
  var card = el('div', 'card flat');
  card.appendChild(el('div', 'muted', '今天的记录 ' + items.length + ' 条'));
  if (!items.length) {
    card.appendChild(el('div', 'empty', '还没有记录，搜食物加一条'));
    logEl.appendChild(card);
    return;
  }
  items.forEach(function (x) {
    var row = el('div', 'row');
    var g = el('div', 'grow');
    g.appendChild(el('div', 't', x.name));
    g.appendChild(el('div', 's', x.kcal + ' 千卡'));
    row.appendChild(g);
    row.appendChild(btn('删', 'small ghost', function () {
      db.data.days[today()] = list().filter(function (y) {
        return y.id !== x.id;
      });
      db.saveSoon();
      refresh();
    }));
    card.appendChild(row);
  });
  logEl.appendChild(card);
}

function refresh() {
  paintTotal();
  paintHits();
  paintLog();
}

function build() {
  root.innerHTML = '';
  root.appendChild(bar('热量记录', '记录当日摄入', []));
  var b = body();

  var head = el('div', 'card');
  head.style.textAlign = 'center';
  sumEl = el('div', 'mono', '0');
  sumEl.style.cssText = 'font-size:34px;font-weight:600';
  head.appendChild(sumEl);
  subEl = el('div', 'muted', '');
  head.appendChild(subEl);
  var track = el('div');
  track.style.cssText = 'height:6px;border-radius:3px;background:rgba(255,255,255,0.08);margin-top:12px;overflow:hidden';
  fillEl = el('div', '');
  fillEl.style.cssText = 'height:100%;border-radius:3px;background:linear-gradient(90deg,#3be3c2,#4be38e);width:0';
  track.appendChild(fillEl);
  head.appendChild(track);
  b.appendChild(head);

  var box = el('div', 'card');
  inp = el('input', 'input');
  inp.placeholder = '搜食物，例如 米饭';
  inp.addEventListener('input', function () {
    q = inp.value;
    paintHits();
  });
  box.appendChild(inp);
  b.appendChild(box);

  hitEl = el('div');
  b.appendChild(hitEl);

  logEl = el('div');
  b.appendChild(logEl);

  var ops = el('div', 'grid');
  ops.style.gridTemplateColumns = '1fr 1fr';
  ops.appendChild(btn('改目标', 'ghost', function () {
    var v = prompt('每日目标千卡', String(db.data.goal || 1800));
    if (!v) return;
    var n = parseInt(v, 10);
    if (!n || n < 500) {
      tip('目标别低于 500');
      return;
    }
    db.data.goal = n;
    db.saveSoon();
    refresh();
  }));
  ops.appendChild(btn('清空今天', 'ghost danger', function () {
    db.data.days[today()] = [];
    db.saveSoon();
    refresh();
  }));
  b.appendChild(ops);

  root.appendChild(b);
  refresh();
}

(async function () {
  await db.load();
  if (!db.data.days || typeof db.data.days !== 'object') db.data.days = {};
  if (!db.data.goal) db.data.goal = 1800;
  build();
})();
