import { $, el, clear, on, debounce } from './kit/dom.js';
import { fmtClock, fmtDur, fmtTime, fmtDay } from './kit/fmt.js';
import { toast, menu, confirmSheet, promptSheet, buildSheet, openSheet, closeSheet } from './kit/sheet.js';
import { bars } from './kit/chart.js';
import { S, sw, cfg, stats, init, start, pause, reset, skip, setMode, setCustom, todayStats, weekSeries, streak, swElapsed, swToggle, swReset, swLap, setNoise } from './services/engine.js';
import { bootApp } from './kit/boot.js';

var tab = 'focus';
var ticker = null;
var dial = null;
var timeEl = null;

async function boot() {
  await init();
  render();
  var timer = 0;
  function tick() {
    if (tab === 'stopwatch') paintStopwatch();
    if (tab === 'focus') paintDial();
  }
  function startTick() {
    stopTick();
    timer = setInterval(tick, 200);
  }
  function stopTick() {
    if (timer) {
      clearInterval(timer);
      timer = 0;
    }
  }
  startTick();
  document.addEventListener('visibilitychange', function () {
    if (document.hidden) stopTick();
    else startTick();
  });
  window.addEventListener('pagehide', stopTick);
  document.addEventListener('visibilitychange', function () {
    if (!document.hidden) {
      paintDial();
      paintStopwatch();
    }
  });
}

function render() {
  var app = $('#app');
  clear(app);
  var hd = el('header', 'hd');
  var top = el('div', 'hd-top');
  var left = el('div');
  left.appendChild(el('div', 'hd-title', '专注时钟'));
  left.appendChild(el('div', 'hd-sub', tab === 'stats' ? '只看数据，不评价你' : '番茄工作法 · 自动切换休息'));
  top.appendChild(left);
  var acts = el('div', 'hd-actions');
  var gear = el('button', 'icon-btn', '⚙');
  gear.type = 'button';
  on(gear, 'click', openSettings);
  acts.appendChild(gear);
  top.appendChild(acts);
  hd.appendChild(top);
  var seg = el('div', 'kq-seg mode-tabs');
  [['focus', '番茄'], ['stopwatch', '秒表'], ['stats', '统计']].forEach(function (p) {
    var b = el('button', 'kq-seg-item' + (tab === p[0] ? ' on' : ''), p[1]);
    b.type = 'button';
    on(b, 'click', function () {
      tab = p[0];
      render();
    });
    seg.appendChild(b);
  });
  hd.appendChild(seg);
  app.appendChild(hd);
  var main = el('main', 'content');
  main.id = 'main';
  app.appendChild(main);
  if (tab === 'focus') paintFocus(main);
  else if (tab === 'stopwatch') paintStopwatchPage(main);
  else paintStats(main);
}

function paintFocus(host) {
  var wrap = el('div', 'dial-wrap');
  dial = el('canvas');
  wrap.appendChild(dial);
  var center = el('div', 'dial-center');
  timeEl = el('div', 'dial-time', fmtClock(S.left / 1000));
  center.appendChild(timeEl);
  center.appendChild(el('div', 'dial-phase', phaseText()));
  center.appendChild(el('div', 'dial-rounds', '今日 ' + S.rounds + ' 个番茄'));
  wrap.appendChild(center);
  host.appendChild(wrap);

  var ctrl = el('div', 'ctrl');
  var b1 = el('button', 'btn', S.phase === 'run' ? '暂停' : (S.phase === 'paused' ? '继续' : '开始'));
  b1.type = 'button';
  on(b1, 'click', function () {
    if (S.phase === 'run') pause();
    else start();
    render();
  });
  var b2 = el('button', 'btn ghost', '跳过');
  b2.type = 'button';
  on(b2, 'click', function () {
    skip();
    render();
  });
  var b3 = el('button', 'btn ghost', '重置');
  b3.type = 'button';
  on(b3, 'click', function () {
    reset();
    render();
  });
  ctrl.appendChild(b3);
  ctrl.appendChild(b1);
  ctrl.appendChild(b2);
  host.appendChild(ctrl);

  var preset = el('div', 'preset');
  [['focus', '番茄 ' + cfg.get('focus', 25) + ' 分'], ['short', '短休 ' + cfg.get('short', 5) + ' 分'], ['long', '长休 ' + cfg.get('long', 15) + ' 分']].forEach(function (p) {
    var b = el('button', 'kq-chip' + (S.mode === p[0] ? ' on' : ''), p[1]);
    b.type = 'button';
    on(b, 'click', function () {
      setMode(p[0]);
      render();
    });
    preset.appendChild(b);
  });
  var cus = el('button', 'kq-chip' + (S.mode === 'custom' ? ' on' : ''), '自定义…');
  cus.type = 'button';
  on(cus, 'click', async function () {
    var v = await promptSheet({ title: '计时几分钟', label: '输入 1–180 之间的分钟数', value: '45', type: 'number', ok: '开始计时' });
    var n = Math.round(Number(v));
    if (!v || !n || n < 1 || n > 180) return;
    setCustom(n);
    render();
    start();
    render();
  });
  preset.appendChild(cus);
  host.appendChild(preset);

  var noise = el('div', 'preset');
  [['off', '静音'], ['white', '白噪音'], ['pink', '粉噪音']].forEach(function (p) {
    var b = el('button', 'kq-chip' + (cfg.get('noise') === p[0] ? ' on' : ''), p[1]);
    b.type = 'button';
    on(b, 'click', function () {
      setNoise(p[0]);
      render();
      toast(p[0] === 'off' ? '已静音' : '已开启' + p[1]);
    });
    noise.appendChild(b);
  });
  host.appendChild(noise);
  paintDial();
}

function phaseText() {
  if (S.phase === 'paused') return '已暂停 · 点继续';
  if (S.mode === 'focus') return '专注中 · 别切走';
  if (S.mode === 'short') return '短休息';
  if (S.mode === 'long') return '长休息';
  return '自定义计时';
}

function paintDial() {
  if (!dial || !timeEl) return;
  var dpr = Math.min(2, window.devicePixelRatio || 1);
  var size = 250;
  if (dial.width !== size * dpr) {
    dial.width = size * dpr;
    dial.height = size * dpr;
    dial.style.width = size + 'px';
    dial.style.height = size + 'px';
  }
  var ctx = dial.getContext('2d');
  ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
  ctx.clearRect(0, 0, size, size);
  var cx = size / 2;
  var cy = size / 2;
  var r = 112;
  ctx.beginPath();
  ctx.arc(cx, cy, r, 0, Math.PI * 2);
  ctx.strokeStyle = 'rgba(255,255,255,0.07)';
  ctx.lineWidth = 12;
  ctx.stroke();
  var pct = S.total ? 1 - Math.max(0, S.left) / S.total : 0;
  var grad = ctx.createLinearGradient(0, 0, size, size);
  grad.addColorStop(0, '#37e6d0');
  grad.addColorStop(1, '#4aa8ff');
  ctx.beginPath();
  ctx.arc(cx, cy, r, -Math.PI / 2, -Math.PI / 2 + Math.PI * 2 * pct);
  ctx.strokeStyle = grad;
  ctx.lineWidth = 12;
  ctx.lineCap = 'round';
  ctx.stroke();
  timeEl.textContent = fmtClock(Math.max(0, S.left) / 1000);
  var ph = document.querySelector('.dial-phase');
  if (ph) ph.textContent = phaseText();
  var rd = document.querySelector('.dial-rounds');
  if (rd) rd.textContent = '今日 ' + S.rounds + ' 个番茄';
}

function paintStopwatchPage(host) {
  var card = el('div', 'card');
  card.style.padding = '20px 16px 14px';
  var t = el('div', 'sw-time');
  t.id = 'swTime';
  card.appendChild(t);
  var ctrl = el('div', 'ctrl');
  var main = el('button', 'btn', swText());
  main.id = 'swBtn';
  main.type = 'button';
  on(main, 'click', function () {
    swToggle();
    paintStopwatch();
    main.textContent = swText();
  });
  var lapBtn = el('button', 'btn ghost', '计次');
  lapBtn.type = 'button';
  on(lapBtn, 'click', function () {
    if (!swRun()) return toast('先开始计时');
    swLap();
    paintStopwatch();
  });
  var rst = el('button', 'btn ghost', '重置');
  rst.type = 'button';
  on(rst, 'click', async function () {
    if (swElapsed() > 0) {
      var ok = await confirmSheet({ title: '清空秒表？', text: '计时和全部计次都会被清掉。', ok: '清空', danger: true });
      if (!ok) return;
    }
    swReset();
    paintStopwatch();
    main.textContent = swText();
  });
  ctrl.appendChild(rst);
  ctrl.appendChild(main);
  ctrl.appendChild(lapBtn);
  card.appendChild(ctrl);
  host.appendChild(card);

  var laps = el('div', 'laps');
  laps.id = 'laps';
  host.appendChild(laps);

  var tips = el('div', 'kq-hint', '计次会记录每圈用时和相对上一圈的差值。');
  tips.style.textAlign = 'center';
  tips.style.margin = '14px 0';
  host.appendChild(tips);
  paintStopwatch();
}

function swText() {
  return swRun() ? '暂停' : (swElapsed() > 0 ? '继续' : '开始');
}

function swRun() {
  return sw.run;
}

function paintStopwatch() {
  var t = document.getElementById('swTime');
  if (!t) return;
  t.textContent = fmtDur(swElapsed() / 1000);
  var laps = document.getElementById('laps');
  if (!laps) return;
  clear(laps);
  var list = sw.laps;
  if (!list.length) return;
  var card = el('div', 'card');
  list.slice(0, 20).forEach(function (l, i) {
    var row = el('div', 'lap-row');
    row.appendChild(el('span', '', '第 ' + (list.length - i) + ' 次'));
    row.appendChild(el('span', 'd', '+' + fmtDur(l.split / 1000)));
    row.appendChild(el('span', '', fmtDur(l.at / 1000)));
    card.appendChild(row);
  });
  laps.appendChild(card);
}

function paintStats(host) {
  var s = todayStats();
  var grid = el('div', 'stat-grid');
  [['今日专注', s.min, '分钟'], ['完成番茄', s.count, '个'], ['连续天数', streak(), '天'], ['累计记录', (stats.get('records', []) || []).length, '条']].forEach(function (p) {
    var c = el('div', 'stat-cell');
    var box = el('div', 'stat-in');
    box.appendChild(el('div', 'k', p[0]));
    var v = el('div', 'v', String(p[1]));
    v.appendChild(el('small', '', p[2]));
    box.appendChild(v);
    c.appendChild(box);
    grid.appendChild(c);
  });
  host.appendChild(grid);

  var t = el('div', 'section-title');
  t.appendChild(el('b', '', '近 7 天'));
  t.appendChild(el('span', '', '分钟'));
  host.appendChild(t);
  var card = el('div', 'card');
  var wk = weekSeries();
  var sum = 0;
  wk.forEach(function (x) { sum += x.v; });
  if (sum > 0) {
    var cv = el('canvas', 'chart');
    cv.style.width = '100%';
    card.appendChild(cv);
    bars(cv, wk.map(function (x) {
      return { label: x.label, value: x.v };
    }), { height: 150, unit: '分钟' });
  } else {
    card.appendChild(el('div', 'kq-empty', '本周还没有专注记录'));
  }
  host.appendChild(card);

  host.appendChild(sectionTitle('最近记录', '时间 / 时长'));
  var recs = (stats.get('records', []) || []).slice(0, 12);
  if (!recs.length) {
    host.appendChild(el('div', 'kq-empty', '还没有记录，去完成第一个番茄吧'));
  } else {
    var c2 = el('div', 'card');
    recs.forEach(function (r) {
      var row = el('div', 'lap-row');
      row.appendChild(el('span', '', fmtDay(r.at) + ' ' + new Date(r.at).toTimeString().slice(0, 5)));
      row.appendChild(el('span', 'd', r.kind === 'custom' ? '计时' : '番茄'));
      row.appendChild(el('span', '', r.min + ' 分钟'));
      c2.appendChild(row);
    });
    host.appendChild(c2);
  }
}

function sectionTitle(a, b) {
  var t = el('div', 'section-title');
  t.appendChild(el('b', '', a));
  t.appendChild(el('span', '', b));
  return t;
}

function openSettings() {
  var node = buildSheet();
  var body = node.querySelector('.kq-sheet-body');
  body.appendChild(el('div', 'kq-confirm-title', '设置'));
  var w = el('div');
  body.appendChild(w);
  w.appendChild(numRow('专注时长', '一次番茄多少分钟', cfg.get('focus', 25), 1, 180, function (v) {
    cfg.set('focus', v);
    if (S.mode === 'focus' && S.phase === 'idle') setMode('focus');
    render();
  }));
  w.appendChild(numRow('短休息', '每个番茄之后', cfg.get('short', 5), 1, 60, function (v) {
    cfg.set('short', v);
    render();
  }));
  w.appendChild(numRow('长休息', '每几轮之后的长休息', cfg.get('long', 15), 1, 90, function (v) {
    cfg.set('long', v);
    render();
  }));
  w.appendChild(numRow('长休息间隔', '完成几个番茄进入长休息', cfg.get('rounds', 4), 2, 8, function (v) {
    cfg.set('rounds', v);
  }));
  w.appendChild(swRow('自动开始下一段', '专注结束自动进入休息', 'auto'));
  w.appendChild(swRow('结束提示音', '三段短促提示音', 'sound'));
  w.appendChild(swRow('震动', '结束和开始时轻震', 'vibrate'));
  var vol = el('div', 'sw-line');
  vol.innerHTML = '<div class="mid"><div class="t">白噪音音量</div><div class="s">只影响白/粉噪音</div></div>';
  var val = el('span', 'v', Math.round(cfg.get('volume', 0.35) * 100) + '%');
  vol.appendChild(val);
  on(vol, 'click', async function () {
    var v = await promptSheet({ title: '音量百分比', label: '10–100', value: String(Math.round(cfg.get('volume', 0.35) * 100)), type: 'number' });
    var n = Math.round(Number(v));
    if (!n || n < 10 || n > 100) return;
    cfg.set('volume', n / 100);
    setNoise(cfg.get('noise') || 'off');
    val.textContent = n + '%';
  });
  w.appendChild(vol);

  var clearRow = el('div', 'sw-line');
  clearRow.innerHTML = '<div class="mid"><div class="t">清空统计</div><div class="s">删除全部专注记录，不可恢复</div></div><div class="v">›</div>';
  on(clearRow, 'click', async function () {
    var ok = await confirmSheet({ title: '清空全部记录？', text: '专注分钟、番茄数和连续天数都会归零。', ok: '清空', danger: true });
    if (!ok) return;
    stats.set('records', []);
    stats.set('todayMin', 0);
    stats.set('todayRounds', 0);
    stats.set('timer', null);
    toast('已清空');
    render();
  });
  w.appendChild(clearRow);

  var foot = el('div', 'kq-confirm-row');
  var done = el('button', 'btn', '完成');
  done.type = 'button';
  on(done, 'click', function () {
    closeSheet(node);
    setTimeout(function () {
      if (node.parentNode) node.parentNode.removeChild(node);
    }, 240);
  });
  foot.appendChild(done);
  w.appendChild(foot);
  openSheet(node);
  on(node, 'click', function (e) {
    if (e.target === node) closeSheet(node);
  });
}

function numRow(title, sub, val, min, max, onSet) {
  var r = el('div', 'sw-line');
  var mid = el('div', 'mid');
  mid.appendChild(el('div', 't', title));
  mid.appendChild(el('div', 's', sub));
  r.appendChild(mid);
  r.appendChild(el('span', 'v', String(val)));
  on(r, 'click', async function () {
    var v = await promptSheet({ title: title, label: min + '–' + max + ' 分钟', value: String(val), type: 'number' });
    var n = Math.round(Number(v));
    if (!v || !n || n < min || n > max) return;
    onSet(n);
    var val = r.querySelector('.v');
    if (val) val.textContent = String(n);
    toast('已设为 ' + n);
  });
  return r;
}

function swRow(title, sub, key) {
  var r = el('div', 'sw-line');
  var mid = el('div', 'mid');
  mid.appendChild(el('div', 't', title));
  mid.appendChild(el('div', 's', sub));
  r.appendChild(mid);
  var sw = el('button', 'sw' + (cfg.get(key) ? ' on' : ''));
  sw.type = 'button';
  on(sw, 'click', function () {
    cfg.set(key, !cfg.get(key));
    sw.classList.toggle('on', !!cfg.get(key));
  });
  r.appendChild(sw);
  return r;
}

bootApp(boot, {
  onFail: function (e, msg) { toast('初始化失败：' + msg); }
});
