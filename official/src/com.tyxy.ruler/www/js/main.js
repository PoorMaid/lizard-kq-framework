import { el, body, btn, store, tip } from './app.js';

function shell() {
  var b = body();
  root.appendChild(b);
  return b;
}

var root = document.getElementById('root');
var db = store('ruler.json', { mm: 0, mode: 'h' });
var st = { ref: null, len: 0, unit: 'mm' };
var v = {};

function px2mm(px) {
  var mm = Number(db.data.mm) || 0;
  if (mm <= 0) return 0;
  return px / mm;
}

function draw() {
  var cv = v.cv;
  if (!cv) return;
  var dpr = Math.min(window.devicePixelRatio || 1, 3);
  var w = cv.clientWidth || 300;
  var h = cv.clientHeight || 220;
  cv.width = Math.round(w * dpr);
  cv.height = Math.round(h * dpr);
  var g = cv.getContext('2d');
  if (!g) return;
  g.setTransform(dpr, 0, 0, dpr, 0, 0);
  g.clearRect(0, 0, w, h);
  g.fillStyle = '#0b1418';
  g.fillRect(0, 0, w, h);
  var unit = Number(db.data.mm) || 0;
  if (unit <= 0) {
    g.fillStyle = '#7c8b93';
    g.font = '13px sans-serif';
    g.textAlign = 'center';
    g.fillText('先在下方校准，输入 1 毫米对应的像素', w / 2, h / 2);
    return;
  }
  g.strokeStyle = '#37e6d0';
  g.fillStyle = '#cfe9e4';
  g.font = '10px sans-serif';
  g.textAlign = 'left';
  if (db.data.mode === 'h') {
    var y = 26;
    g.beginPath();
    g.moveTo(0, y);
    g.lineTo(w, y);
    g.lineWidth = 1;
    g.stroke();
    for (var x = 0; x <= w; x += unit) {
      var n = Math.round(x / unit);
      var len = n % 10 === 0 ? 22 : (n % 5 === 0 ? 14 : 8);
      g.beginPath();
      g.moveTo(x, y - len);
      g.lineTo(x, y);
      g.stroke();
      if (n % 10 === 0 && n % 20 === 0) g.fillText(String(n / 10) + 'cm', x + 2, y - 24);
    }
    g.fillStyle = '#ff5d7e';
    g.fillRect(0, h - 40, Math.min(w, st.len), 6);
    g.fillStyle = '#cfe9e4';
    g.fillText('读数 ' + (px2mm(st.len) / 10).toFixed(2) + ' cm', 6, h - 26);
  } else {
    var x0 = 30;
    g.beginPath();
    g.moveTo(x0, 0);
    g.lineTo(x0, h);
    g.stroke();
    for (var yy = 0; yy <= h; yy += unit) {
      var m = Math.round(yy / unit);
      var l2 = m % 10 === 0 ? 22 : (m % 5 === 0 ? 14 : 8);
      g.beginPath();
      g.moveTo(x0, yy);
      g.lineTo(x0 + l2, yy);
      g.stroke();
      if (m % 20 === 0) g.fillText(String(m / 10) + 'cm', x0 + 26, yy + 4);
    }
  }
}

function render() {
  var b = shell();
  var c1 = el('div', 'card');
  c1.appendChild(el('div', 'section-title', '量尺'));
  var seg = el('div', 'chips');
  var h1 = btn('横向', 'chip' + (db.data.mode === 'h' ? ' on' : ''));
  var h2 = btn('纵向', 'chip' + (db.data.mode === 'v' ? ' on' : ''));
  h1.onclick = function () { db.data.mode = 'h'; db.saveSoon(); render(); };
  h2.onclick = function () { db.data.mode = 'v'; db.saveSoon(); render(); };
  seg.appendChild(h1);
  seg.appendChild(h2);
  c1.appendChild(seg);
  var box = el('div', 'ruler-box');
  var cv = el('canvas');
  cv.className = 'ruler';
  box.appendChild(cv);
  v.cv = cv;
  c1.appendChild(box);
  b.appendChild(c1);

  var c2 = el('div', 'card');
  c2.appendChild(el('div', 'section-title', '校准'));
  c2.appendChild(el('div', 's', '用真尺子量屏幕上这段线的长度，把上面的数字改成它显示的像素宽度与实物毫米数一致即可。'));
  var row = el('div', 'row');
  row.appendChild(el('div', 's grow', '1 毫米 = ? 像素'));
  var inp = el('input', 'input w');
  inp.type = 'number';
  inp.step = '0.1';
  inp.value = String(db.data.mm);
  inp.oninput = function () { db.data.mm = Number(inp.value) || 0; db.saveSoon(); draw(); };
  row.appendChild(inp);
  c2.appendChild(row);
  var cardc = el('div', 'cal');
  c2.appendChild(cardc);
  var setCard = btn('用银行卡宽度校准（85.6 毫米）', 'btn wide ghost');
  setCard.onclick = function () {
    var px = cardc.clientWidth || 0;
    if (px < 40) {
      tip('先让校准卡出现');
      return;
    }
    db.data.mm = px / 85.6;
    db.saveSoon();
    render();
  };
  c2.appendChild(setCard);
  b.appendChild(c2);

  var c3 = el('div', 'card');
  c3.appendChild(el('div', 'section-title', '测长度'));
  var row2 = el('div', 'row');
  var b1 = btn('清除', 'mini');
  b1.onclick = function () { st.len = 0; draw(); };
  row2.appendChild(el('div', 's grow', '在量尺上点两个点'));
  row2.appendChild(b1);
  c3.appendChild(row2);
  b.appendChild(c3);

  cv.addEventListener('click', function (e) {
    var box2 = cv.getBoundingClientRect();
    if (db.data.mode === 'h') st.len = e.clientX - box2.left;
    else st.len = e.clientY - box2.top;
    draw();
  });
  setTimeout(draw, 30);
}

render();
db.load().then(function () {
  render();
});
