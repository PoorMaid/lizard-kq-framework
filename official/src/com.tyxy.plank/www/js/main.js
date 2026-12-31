import { el, bar, body, btn, store, tip, pad } from './app.js';

var root = document.getElementById('root');
var db = store('plank.json', { sets: [], best: 0, goal: 60 });
var st = { on: false, base: 0, at: 0, timer: 0 };
var v = { time: null, bar: null, best: null, list: null, pick: null };

function now() {
  return st.base + (st.on ? Date.now() - st.at : 0);
}

function fmt(t) {
  var s = Math.floor(t / 1000);
  return pad(Math.floor(s / 60), 2) + ':' + pad(s % 60, 2);
}

function show() {
  if (v.time) v.time.textContent = fmt(now());
  if (v.bar) {
    var p = Math.min(100, now() * 100 / (db.data.goal * 1000));
    v.bar.style.width = p + '%';
    v.bar.style.background = p >= 100 ? '#4be38e' : '#35c2d6';
  }
}

function start() {
  if (st.on) return;
  st.on = true;
  st.at = Date.now();
  if (v.pick) v.pick.textContent = '结束这一组';
  st.timer = setInterval(show, 100);
  show();
}

function stop() {
  if (!st.on) return;
  st.base = now();
  st.on = false;
  if (st.timer) clearInterval(st.timer);
  st.timer = 0;
  var s = Math.round(st.base / 1000);
  st.base = 0;
  if (s >= 3) {
    db.data.sets.push({ secs: s, at: Date.now() });
    if (s > (db.data.best || 0)) db.data.best = s;
    db.saveSoon();
    tip(s + ' 秒，已记一组');
  }
  if (v.pick) v.pick.textContent = '开始一组';
  draw();
}

function draw() {
  show();
  if (v.best) v.best.textContent = db.data.best > 0 ? '最长 ' + fmt(db.data.best * 1000) : '还没有记录';
  var box = v.list;
  if (!box) return;
  while (box.firstChild) box.removeChild(box.firstChild);
  var arr = db.data.sets;
  if (!arr.length) {
    box.appendChild(el('div', 'empty', '一组都没有，先撑 30 秒'));
    return;
  }
  var head = el('div', 'row');
  head.appendChild(el('div', 'grow t', '最近 ' + arr.length + ' 组'));
  head.appendChild(btn('清空', 'small ghost', function () {
    db.data.sets = [];
    db.data.best = 0;
    db.saveSoon();
    draw();
  }));
  box.appendChild(head);
  for (var i = arr.length - 1; i >= 0; i--) {
    var r = el('div', 'row');
    var g = el('div', 'grow');
    g.appendChild(el('div', 't mono', fmt(arr[i].secs * 1000)));
    g.appendChild(el('div', 's', new Date(arr[i].at).toLocaleString('zh-CN')));
    r.appendChild(g);
    if (arr[i].secs === db.data.best) r.appendChild(el('div', 's', '最佳'));
    box.appendChild(r);
  }
}

function build() {
  root.appendChild(bar('平板支撑', '一组一组来', []));
  var b = body();
  var card = el('div', 'card');
  card.style.cssText = 'text-align:center;padding:22px 14px';
  v.time = el('div', 'mono', '00:00');
  v.time.style.cssText = 'font-size:46px;font-weight:600';
  card.appendChild(v.time);
  var track = el('div');
  track.style.cssText = 'height:8px;border-radius:6px;background:#ffffff14;margin:12px 0 8px;overflow:hidden';
  v.bar = el('div');
  v.bar.style.cssText = 'height:100%;width:0;background:#35c2d6;transition:width .12s linear';
  track.appendChild(v.bar);
  card.appendChild(track);
  v.best = el('div', 'muted', '');
  card.appendChild(v.best);
  b.appendChild(card);

  var goals = el('div', 'chips');
  [30, 45, 60, 90].forEach(function (g) {
    goals.appendChild(btn(g + ' 秒', db.data.goal === g ? 'chip on' : 'chip', function () {
      db.data.goal = g;
      db.saveSoon();
      Array.prototype.forEach.call(goals.children, function (x, i) {
        x.className = 'btn chip' + ([30, 45, 60, 90][i] === g ? ' on' : '');
      });
      show();
    }));
  });
  b.appendChild(goals);

  var ops = el('div', 'grid');
  ops.style.gridTemplateColumns = '1fr';
  v.pick = btn('开始一组', 'pri', function () {
    if (st.on) stop();
    else start();
  });
  v.pick.style.height = '48px';
  ops.appendChild(v.pick);
  b.appendChild(ops);

  var listCard = el('div', 'card flat');
  v.list = listCard;
  b.appendChild(listCard);
  root.appendChild(b);
  draw();
}

(async function () {
  await db.load();
  build();
  document.addEventListener('visibilitychange', function () {
    if (document.hidden && st.on) stop();
  });
})();
