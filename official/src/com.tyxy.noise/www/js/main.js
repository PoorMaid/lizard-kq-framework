import { el, body, btn, store, tip } from './app.js';

function shell() {
  var b = body();
  root.appendChild(b);
  return b;
}

var root = document.getElementById('root');
var db = store('noise.json', { type: 'brown', vol: 40, minutes: 0 });
var st = { ac: null, src: null, gain: null, on: false, timer: 0, left: 0, tick: 0 };
var v = {};

function makeBuffer(ac, kind) {
  var sec = 3;
  var len = ac.sampleRate * sec;
  var buf = ac.createBuffer(1, len, ac.sampleRate);
  var d = buf.getChannelData(0);
  var last = 0;
  for (var i = 0; i < len; i++) {
    var w = Math.random() * 2 - 1;
    if (kind === 'white') {
      d[i] = w * 0.6;
    } else if (kind === 'pink') {
      last = last * 0.94 + w * 0.06;
      d[i] = last * 2.4;
    } else {
      last = (last + 0.02 * w) / 1.02;
      d[i] = last * 3.2;
    }
  }
  return buf;
}

function stop() {
  try {
    if (st.src) st.src.stop();
  } catch (e) {}
  st.src = null;
  st.on = false;
  if (st.timer) {
    clearInterval(st.timer);
    st.timer = 0;
  }
  st.left = 0;
  paint();
}

function start() {
  try {
    if (!st.ac) st.ac = new (window.AudioContext || window.webkitAudioContext)();
    if (st.ac.state === 'suspended') st.ac.resume();
  } catch (e) {
    tip('本机不支持音频播放');
    return;
  }
  stop();
  var ac = st.ac;
  var buf = makeBuffer(ac, db.data.type);
  var src = ac.createBufferSource();
  src.buffer = buf;
  src.loop = true;
  var gain = ac.createGain();
  gain.gain.value = Math.max(0, Math.min(100, Number(db.data.vol) || 0)) / 100 * 0.6;
  src.connect(gain);
  gain.connect(ac.destination);
  src.start();
  st.src = src;
  st.gain = gain;
  st.on = true;
  var m = Number(db.data.minutes) || 0;
  st.left = m * 60;
  if (m > 0) {
    st.timer = setInterval(function () {
      st.left--;
      if (st.left <= 0) {
        stop();
        tip('时间到，已停止');
        return;
      }
      paint();
    }, 1000);
  }
  paint();
}

function paint() {
  if (v.toggle) v.toggle.textContent = st.on ? '停止' : '开始';
  if (v.state) v.state.textContent = st.on ? (st.left > 0 ? '播放中 · 剩余 ' + Math.floor(st.left / 60) + ':' + ('0' + (st.left % 60)).slice(-2) : '播放中') : '已停止';
}

function render() {
  var b = shell();
  var c1 = el('div', 'card');
  c1.style.textAlign = 'center';
  var st1 = el('div', 'muted', '');
  v.state = st1;
  c1.appendChild(st1);
  var big = el('div', null, '');
  big.style.cssText = 'font-size:24px;font-weight:700;margin:8px 0 14px';
  big.textContent = db.data.type === 'white' ? '白噪音' : (db.data.type === 'pink' ? '粉噪音' : '棕噪音');
  c1.appendChild(big);
  var t = btn(st.on ? '停止' : '开始', 'pri', function () {
    if (st.on) {
      stop();
    } else {
      start();
    }
  });
  t.style.height = '50px';
  v.toggle = t;
  c1.appendChild(t);
  b.appendChild(c1);

  var c2 = el('div', 'card');
  c2.appendChild(el('div', 'row t', '音色'));
  var chips = el('div', 'chips');
  [{ k: 'white', n: '白' }, { k: 'pink', n: '粉' }, { k: 'brown', n: '棕' }].forEach(function (o) {
    var cb = btn(o.n, 'chip' + (db.data.type === o.k ? ' on' : ''), function () {
      db.data.type = o.k;
      db.saveSoon();
      render();
      if (st.on) start();
    });
    chips.appendChild(cb);
  });
  c2.appendChild(chips);
  b.appendChild(c2);

  var c3 = el('div', 'card');
  c3.appendChild(el('div', 'row t', '音量 ' + db.data.vol + '%'));
  var r = el('input');
  r.type = 'range';
  r.min = '0';
  r.max = '100';
  r.value = String(db.data.vol);
  r.style.width = '100%';
  r.oninput = function () {
    db.data.vol = Number(r.value) || 0;
    db.saveSoon();
    if (st.gain) st.gain.gain.value = db.data.vol / 100 * 0.6;
    var lab = r.previousSibling;
    if (lab) lab.textContent = '音量 ' + db.data.vol + '%';
  };
  c3.appendChild(r);
  b.appendChild(c3);

  var c4 = el('div', 'card');
  c4.appendChild(el('div', 'row t', '定时停止'));
  var chips2 = el('div', 'chips');
  [{ m: 0, n: '不限' }, { m: 15, n: '15 分' }, { m: 30, n: '30 分' }, { m: 60, n: '60 分' }].forEach(function (o) {
    var cb = btn(o.n, 'chip' + (Number(db.data.minutes) === o.m ? ' on' : ''), function () {
      db.data.minutes = o.m;
      db.saveSoon();
      render();
    });
    chips2.appendChild(cb);
  });
  c4.appendChild(chips2);
  b.appendChild(c4);

  var tipEl = el('div', 'muted');
  tipEl.style.cssText = 'font-size:12px;line-height:1.7;margin-top:10px';
  tipEl.textContent = '声音由本机实时合成，不占存储、不需要联网。离开本程序会自动停止。';
  b.appendChild(tipEl);
  paint();
}

render();
db.load().then(function () {
  render();
});
