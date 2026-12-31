import { el, bar, body, btn, store, tip, pad } from './app.js';

var root = document.getElementById('root');
var db = store('stopwatch.json', { laps: [] });
var state = { run: false, base: 0, startAt: 0 };
var view = { time: null, list: null, mark: null };
var tick = 0;

function now() {
  return state.base + (state.run ? Date.now() - state.startAt : 0);
}

function fmt(t) {
  var m = Math.floor(t / 60000);
  var s = Math.floor(t % 60000 / 1000);
  var c = Math.floor(t % 1000 / 10);
  return pad(m, 2) + ':' + pad(s, 2) + '.' + pad(c, 2);
}

function start() {
  state.run = true;
  state.startAt = Date.now();
  loop(true);
  paint();
}

function pause() {
  state.base = now();
  state.run = false;
  loop(false);
  paint();
}

function reset() {
  state.run = false;
  state.base = 0;
  loop(false);
  paint();
}

function loop(on) {
  if (tick) {
    clearInterval(tick);
    tick = 0;
  }
  if (!on) return;
  tick = setInterval(function () {
    if (view.time) view.time.textContent = fmt(now());
  }, 47);
}

function lap() {
  if (!state.run && state.base === 0) return;
  var total = now();
  var prev = db.data.laps.length ? db.data.laps[db.data.laps.length - 1].total : 0;
  db.data.laps.push({ total: total, split: total - prev });
  db.saveSoon();
  paint();
  tip('已记一段');
}

function best() {
  var arr = db.data.laps;
  if (arr.length < 2) return { min: -1, max: -1 };
  var min = 0;
  var max = 0;
  for (var i = 1; i < arr.length; i++) {
    if (arr[i].split < arr[min].split) min = i;
    if (arr[i].split > arr[max].split) max = i;
  }
  return { min: min, max: max };
}

function paint() {
  if (view.mark) view.mark.textContent = state.run ? '计时中' : (state.base > 0 ? '已暂停' : '未开始');
  if (view.time) view.time.textContent = fmt(now());
  drawList();
}

function drawList() {
  var box = view.list;
  if (!box) return;
  while (box.firstChild) box.removeChild(box.firstChild);
  var laps = db.data.laps;
  if (!laps.length) {
    box.appendChild(el('div', 'empty', '还没有分段，计时中按「记一段」'));
    return;
  }
  var b = best();
  var head = el('div', 'row');
  head.appendChild(el('div', 'grow t', '分段记录'));
  var clr = btn('清空', 'small ghost', function () {
    db.data.laps = [];
    db.saveSoon();
    drawList();
  });
  head.appendChild(clr);
  box.appendChild(head);
  for (var i = laps.length - 1; i >= 0; i--) {
    var r = el('div', 'row');
    var g = el('div', 'grow');
    var t1 = el('div', 't mono', '第 ' + (i + 1) + ' 段');
    var t2 = el('div', 's mono', '分段 ' + fmt(laps[i].split) + ' · 总计 ' + fmt(laps[i].total));
    if (b.min === i) t2.style.color = '#4be38e';
    if (b.max === i && b.max !== b.min) t2.style.color = '#ff5d7e';
    g.appendChild(t1);
    g.appendChild(t2);
    r.appendChild(g);
    box.appendChild(r);
  }
}

function build() {
  root.appendChild(bar('秒表', '分段计时 · 记录留存', []));
  var b = body();
  var card = el('div', 'card');
  card.style.textAlign = 'center';
  card.style.padding = '24px 14px';
  view.time = el('div', 'mono', '00:00.00');
  view.time.style.cssText = 'font-size:44px;font-weight:600;letter-spacing:1px';
  view.mark = el('div', 'muted', '未开始');
  view.mark.style.marginTop = '6px';
  card.appendChild(view.time);
  card.appendChild(view.mark);
  b.appendChild(card);

  var ops = el('div', 'grid');
  ops.style.gridTemplateColumns = '1fr 1fr';
  var main = btn('开始', 'pri', function () {
    if (state.run) {
      pause();
      main.textContent = '继续';
      main.className = 'btn pri';
    } else {
      start();
      main.textContent = '暂停';
      main.className = 'btn sec';
    }
  });
  main.style.height = '48px';
  ops.appendChild(main);
  var resetBtn = btn('复位', '', function () {
    reset();
    main.textContent = '开始';
    main.className = 'btn pri';
  });
  resetBtn.style.height = '48px';
  ops.appendChild(resetBtn);
  var lapBtn = btn('记一段', '', lap);
  lapBtn.style.height = '48px';
  ops.appendChild(lapBtn);
  var saveTip = el('div', 'faint');
  saveTip.style.cssText = 'display:flex;align-items:center;justify-content:center;font-size:11px';
  saveTip.textContent = '分段自动保存';
  ops.appendChild(saveTip);
  b.appendChild(ops);

  var listCard = el('div', 'card flat');
  listCard.style.marginTop = '10px';
  view.list = listCard;
  b.appendChild(listCard);
  root.appendChild(b);
  paint();
}

(async function () {
  await db.load();
  build();
  document.addEventListener('visibilitychange', function () {
    if (document.hidden) loop(false);
    else if (state.run) loop(true);
  });
})();
