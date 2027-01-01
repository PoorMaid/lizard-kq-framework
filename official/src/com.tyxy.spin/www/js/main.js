import { el, body, btn, store, tip } from './app.js';

function shell() {
  var b = body();
  root.appendChild(b);
  return b;
}

var root = document.getElementById('root');
var db = store('spin.json', { items: [{ t: '一等奖', w: 1 }, { t: '谢谢参与', w: 5 }, { t: '再来一次', w: 3 }], history: [] });
var COLORS = ['#37e6d0', '#4aa8ff', '#b17bff', '#ffb84a', '#ff6b8b', '#5fe08a'];
var st = { angle: 0, spinning: false, raf: 0 };
var v = {};

function total() {
  var s = 0;
  for (var i = 0; i < db.data.items.length; i++) s += Math.max(0, Number(db.data.items[i].w) || 0);
  return s;
}

function draw() {
  var cv = v.cv;
  if (!cv) return;
  var dpr = Math.min(window.devicePixelRatio || 1, 3);
  var w = cv.clientWidth || 300;
  var h = w;
  cv.style.height = h + 'px';
  cv.width = Math.round(w * dpr);
  cv.height = Math.round(h * dpr);
  var g = cv.getContext('2d');
  if (!g) return;
  g.setTransform(dpr, 0, 0, dpr, 0, 0);
  g.clearRect(0, 0, w, h);
  var cx = w / 2;
  var cy = h / 2;
  var r = Math.min(cx, cy) - 8;
  var arr = db.data.items;
  var tt = total();
  if (!arr.length || tt <= 0) {
    g.strokeStyle = '#3a4a52';
    g.lineWidth = 2;
    g.beginPath();
    g.arc(cx, cy, r, 0, Math.PI * 2);
    g.stroke();
    return;
  }
  var a = st.angle;
  for (var i = 0; i < arr.length; i++) {
    var span = (Math.max(0, Number(arr[i].w) || 0) / tt) * Math.PI * 2;
    g.beginPath();
    g.moveTo(cx, cy);
    g.arc(cx, cy, r, a, a + span);
    g.closePath();
    g.fillStyle = COLORS[i % COLORS.length];
    g.globalAlpha = 0.85;
    g.fill();
    g.globalAlpha = 1;
    g.strokeStyle = '#0d1418';
    g.lineWidth = 2;
    g.stroke();
    if (span > 0.4) {
      g.save();
      g.translate(cx, cy);
      g.rotate(a + span / 2);
      g.fillStyle = '#08120f';
      g.font = 'bold 13px sans-serif';
      g.textAlign = 'right';
      g.fillText(arr[i].t.slice(0, 6), r - 14, 5);
      g.restore();
    }
    a += span;
  }
  g.beginPath();
  g.arc(cx, cy, r * 0.16, 0, Math.PI * 2);
  g.fillStyle = '#0d1418';
  g.fill();
  g.beginPath();
  g.moveTo(cx + r + 2, cy);
  g.lineTo(cx + r * 0.8, cy - 11);
  g.lineTo(cx + r * 0.8, cy + 11);
  g.closePath();
  g.fillStyle = '#ff5d7e';
  g.fill();
}

function pick() {
  var arr = db.data.items;
  var tt = total();
  if (!arr.length || tt <= 0) return '';
  var n = Math.random() * tt;
  for (var i = 0; i < arr.length; i++) {
    n -= Math.max(0, Number(arr[i].w) || 0);
    if (n <= 0) return arr[i].t;
  }
  return arr[arr.length - 1].t;
}

function run() {
  if (st.spinning) return;
  if (db.data.items.length < 2) {
    tip('至少两个奖项');
    return;
  }
  st.spinning = true;
  var start = st.angle;
  var extra = Math.PI * 2 * (4 + Math.random() * 3);
  var dur = 2600;
  var t0 = performance.now();
  function step(now) {
    var p = Math.min(1, (now - t0) / dur);
    var e = 1 - Math.pow(1 - p, 3);
    st.angle = start + extra * e;
    draw();
    if (p < 1) st.raf = requestAnimationFrame(step);
    else {
      st.spinning = false;
      var win = pick();
      if (v.res) v.res.textContent = win;
      db.data.history.push({ t: win, at: Date.now() });
      while (db.data.history.length > 40) db.data.history.shift();
      db.saveSoon();
      list();
    }
  }
  st.raf = requestAnimationFrame(step);
}

function list() {
  var box = v.hist;
  if (!box) return;
  while (box.firstChild) box.removeChild(box.firstChild);
  var h = db.data.history;
  if (!h.length) {
    box.appendChild(el('div', 'empty', '还没有抽奖记录'));
    return;
  }
  for (var i = h.length - 1; i >= 0; i--) {
    var r = el('div', 'row');
    r.appendChild(el('div', 't grow', h[i].t));
    r.appendChild(el('div', 's', new Date(h[i].at).toLocaleTimeString('zh-CN')));
    box.appendChild(r);
  }
}

function render() {
  var b = shell();
  var c0 = el('div', 'card center');
  var cv = el('canvas');
  cv.className = 'wheel';
  v.cv = cv;
  c0.appendChild(cv);
  var res = el('div', 'big', '—');
  v.res = res;
  c0.appendChild(res);
  var go = btn('开始抽奖', 'btn wide');
  go.onclick = run;
  c0.appendChild(go);
  b.appendChild(c0);

  var c1 = el('div', 'card');
  c1.appendChild(el('div', 'section-title', '奖项与权重'));
  db.data.items.forEach(function (it, i) {
    var row = el('div', 'row');
    var a = el('input', 'input grow');
    a.value = it.t;
    a.oninput = function () { db.data.items[i].t = a.value; db.saveSoon(); draw(); };
    var b = el('input', 'input w');
    b.type = 'number';
    b.value = String(it.w);
    b.oninput = function () {
      db.data.items[i].w = Math.max(0, Number(b.value) || 0);
      db.saveSoon();
      draw();
    };
    var del = btn('删除', 'mini danger');
    del.onclick = function () {
      db.data.items.splice(i, 1);
      db.saveSoon();
      render();
    };
    row.appendChild(a);
    row.appendChild(b);
    row.appendChild(del);
    c1.appendChild(row);
  });
  var add = btn('加一个奖项', 'btn wide ghost');
  add.onclick = function () {
    db.data.items.push({ t: '奖项' + (db.data.items.length + 1), w: 1 });
    db.saveSoon();
    render();
  };
  c1.appendChild(add);
  b.appendChild(c1);

  var c2 = el('div', 'card');
  c2.appendChild(el('div', 'section-title', '抽奖记录'));
  var hb = el('div', 'list');
  v.hist = hb;
  c2.appendChild(hb);
  b.appendChild(c2);
  list();
  setTimeout(draw, 30);
}

render();
db.load().then(function () {
  render();
});
