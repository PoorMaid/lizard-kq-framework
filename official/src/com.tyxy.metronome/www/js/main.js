import { el, bar, body, btn, tip } from './app.js';

var root = document.getElementById('root');
var state = { bpm: 100, beats: 4, on: false };
var ctx = null;
var timer = 0;
var startedAt = 0;
var count = 0;
var dots = [];
var bpmText = null;
var beatText = null;

function ensureCtx() {
  if (ctx) return ctx;
  var AC = window.AudioContext || window.webkitAudioContext;
  if (!AC) return null;
  ctx = new AC();
  return ctx;
}

function beep(strong) {
  if (!ctx) return;
  try {
    var o = ctx.createOscillator();
    var g = ctx.createGain();
    o.type = 'square';
    o.frequency.value = strong ? 1640 : 980;
    g.gain.setValueAtTime(0.0001, ctx.currentTime);
    g.gain.exponentialRampToValueAtTime(strong ? 0.42 : 0.2, ctx.currentTime + 0.006);
    g.gain.exponentialRampToValueAtTime(0.0001, ctx.currentTime + 0.07);
    o.connect(g);
    g.connect(ctx.destination);
    o.start();
    o.stop(ctx.currentTime + 0.09);
  } catch (e) {
  }
}

function hit(n) {
  var strong = n % state.beats === 0;
  beep(strong);
  flash(n % state.beats, strong);
}

function flash(idx, strong) {
  dots.forEach(function (d, i) {
    d.style.background = i === idx ? (strong ? '#3be3c2' : '#7c7bff') : 'rgba(255,255,255,0.12)';
    d.style.transform = i === idx ? 'scale(1.25)' : 'scale(1)';
  });
  if (beatText) beatText.textContent = String(idx + 1);
}

function start() {
  if (!ensureCtx()) {
    tip('这台设备的浏览器不支持音频播放');
    return;
  }
  if (ctx.state === 'suspended') ctx.resume();
  state.on = true;
  startedAt = Date.now();
  count = 0;
  hit(0);
  count = 1;
  timer = setInterval(function () {
    var period = 60000 / state.bpm;
    var expect = Math.floor((Date.now() - startedAt) / period);
    var guard = 0;
    while (count <= expect && guard < 3) {
      hit(count);
      count++;
      guard++;
    }
    if (count < expect) count = expect;
  }, 16);
  paintBtn();
}

function stop() {
  state.on = false;
  if (timer) {
    clearInterval(timer);
    timer = 0;
  }
  dots.forEach(function (d) {
    d.style.background = 'rgba(255,255,255,0.12)';
    d.style.transform = 'scale(1)';
  });
  paintBtn();
}

function paintBtn() {
  if (!mainBtn) return;
  mainBtn.textContent = state.on ? '停止' : '开始';
  mainBtn.className = state.on ? 'btn sec' : 'btn pri';
}

var mainBtn = null;

function build() {
  root.appendChild(bar('节拍器', state.bpm + ' 拍 / 分钟', []));
  var b = body();

  var card = el('div', 'card');
  card.style.textAlign = 'center';
  bpmText = el('div', 'mono', String(state.bpm));
  bpmText.style.cssText = 'font-size:52px;font-weight:600;line-height:1.1';
  var unit = el('div', 'muted', '每分钟拍数');
  card.appendChild(bpmText);
  card.appendChild(unit);

  var row = el('div');
  row.style.cssText = 'display:flex;gap:8px;justify-content:center;margin-top:16px';
  dots = [];
  for (var i = 0; i < state.beats; i++) {
    var d = el('div');
    d.style.cssText = 'width:16px;height:16px;border-radius:50%;background:rgba(255,255,255,0.12);transition:all 0.08s';
    row.appendChild(d);
    dots.push(d);
  }
  card.appendChild(row);
  beatText = el('div', 'faint');
  beatText.style.marginTop = '8px';
  beatText.textContent = '1';
  card.appendChild(beatText);
  b.appendChild(card);

  var c2 = el('div', 'card');
  c2.appendChild(el('div', 'muted', '速度'));
  var slider = el('input');
  slider.type = 'range';
  slider.min = '40';
  slider.max = '240';
  slider.step = '1';
  slider.value = String(state.bpm);
  slider.style.cssText = 'width:100%;margin-top:10px;accent-color:#3be3c2';
  slider.addEventListener('input', function () {
    state.bpm = parseInt(slider.value, 10);
    bpmText.textContent = String(state.bpm);
    if (state.on) {
      stop();
      start();
    }
  });
  c2.appendChild(slider);

  var beatsBox = el('div', 'chips');
  beatsBox.style.marginTop = '12px';
  [2, 3, 4, 5, 6, 8].forEach(function (n) {
    var c = el('div', 'chip' + (n === state.beats ? ' on' : ''), n + ' 拍');
    c.addEventListener('click', function () {
      state.beats = n;
      Array.prototype.forEach.call(beatsBox.children, function (x) {
        x.className = 'chip';
      });
      c.className = 'chip on';
      if (state.on) {
        stop();
        start();
      } else {
        rebuildDots(row);
      }
    });
    beatsBox.appendChild(c);
  });
  c2.appendChild(beatsBox);
  b.appendChild(c2);

  mainBtn = btn('开始', 'pri', function () {
    if (state.on) stop();
    else start();
  });
  mainBtn.style.height = '50px';
  b.appendChild(mainBtn);
  root.appendChild(b);
}

function rebuildDots(row) {
  while (row.firstChild) row.removeChild(row.firstChild);
  dots = [];
  for (var i = 0; i < state.beats; i++) {
    var d = el('div');
    d.style.cssText = 'width:16px;height:16px;border-radius:50%;background:rgba(255,255,255,0.12);transition:all 0.08s';
    row.appendChild(d);
    dots.push(d);
  }
}

build();
document.addEventListener('visibilitychange', function () {
  if (document.hidden && state.on) stop();
});
window.addEventListener('pagehide', function () {
  if (state.on) stop();
});
