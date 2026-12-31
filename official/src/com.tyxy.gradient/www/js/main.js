import { el, bar, body, btn, store, tip } from './app.js';

var root = document.getElementById('root');
var db = store('gradient.json', { a: '#ff7a59', b: '#3be3c2', deg: 135 });
var preview;
var code;
var angleText;

var PRESET = [
  ['暖阳', '#ff9a3c', '#ff5d7e', 135],
  ['海洋', '#2e6bff', '#3be3c2', 120],
  ['樱花', '#ffb6c1', '#c86dd7', 160],
  ['夜空', '#0f2027', '#2c5364', 180],
  ['青柠', '#a8e063', '#56ab2f', 90],
  ['晨雾', '#e0eafc', '#cfdef3', 45],
  ['落日', '#ff512f', '#f09819', 160],
  ['薄荷', '#43e97b', '#38f9d7', 135]
];

function css() {
  return 'background: linear-gradient(' + db.data.deg + 'deg, ' + db.data.a + ' 0%, ' + db.data.b + ' 100%);';
}

function copy(t) {
  try {
    var ta = document.createElement('textarea');
    ta.value = t;
    document.body.appendChild(ta);
    ta.select();
    document.execCommand('copy');
    document.body.removeChild(ta);
    tip('已复制');
  } catch (e) {
    tip('复制失败，可长按选择');
  }
}

function paint() {
  if (preview) {
    preview.style.background = 'linear-gradient(' + db.data.deg + 'deg, ' + db.data.a + ', ' + db.data.b + ')';
  }
  if (code) {
    code.textContent = css();
  }
  if (angleText) {
    angleText.textContent = db.data.deg + '°';
  }
}

function build() {
  root.innerHTML = '';
  root.appendChild(bar('渐变生成', '双色 · 角度 · CSS', []));
  var b = body();

  preview = el('div', 'card');
  preview.style.cssText = 'height:150px;border-radius:18px;margin-bottom:12px';
  b.appendChild(preview);

  var c1 = el('div', 'card');
  var row = el('div', 'grid');
  row.style.cssText = 'grid-template-columns:1fr 1fr;gap:10px';
  var f1 = el('div', '');
  f1.appendChild(el('div', 'muted', '起点色'));
  var in1 = el('input', '');
  in1.type = 'color';
  in1.value = db.data.a;
  in1.style.cssText = 'width:100%;height:44px;border:none;background:transparent;margin-top:8px';
  in1.addEventListener('input', function () {
    db.data.a = in1.value;
    db.saveSoon();
    paint();
  });
  f1.appendChild(in1);
  var f2 = el('div', '');
  f2.appendChild(el('div', 'muted', '终点色'));
  var in2 = el('input', '');
  in2.type = 'color';
  in2.value = db.data.b;
  in2.style.cssText = 'width:100%;height:44px;border:none;background:transparent;margin-top:8px';
  in2.addEventListener('input', function () {
    db.data.b = in2.value;
    db.saveSoon();
    paint();
  });
  f2.appendChild(in2);
  row.appendChild(f1);
  row.appendChild(f2);
  c1.appendChild(row);
  b.appendChild(c1);

  var c2 = el('div', 'card');
  var head = el('div', 'row');
  var g = el('div', 'grow');
  g.appendChild(el('div', 'muted', '角度'));
  head.appendChild(g);
  angleText = el('div', 'mono', db.data.deg + '°');
  angleText.style.cssText = 'font-size:13px;color:#3be3c2';
  head.appendChild(angleText);
  c2.appendChild(head);
  var sl = el('input', '');
  sl.type = 'range';
  sl.min = '0';
  sl.max = '360';
  sl.step = '5';
  sl.value = String(db.data.deg);
  sl.style.cssText = 'width:100%;margin-top:10px;accent-color:#3be3c2';
  sl.addEventListener('input', function () {
    db.data.deg = parseInt(sl.value, 10);
    db.saveSoon();
    paint();
  });
  c2.appendChild(sl);
  b.appendChild(c2);

  var c3 = el('div', 'card');
  c3.appendChild(el('div', 'muted', 'CSS'));
  code = el('div', 'mono', css());
  code.style.cssText = 'font-size:11.5px;line-height:1.6;word-break:break-all;margin-top:8px;color:#a9b8cc';
  c3.appendChild(code);
  var ops = el('div', 'grid');
  ops.style.cssText = 'grid-template-columns:1fr 1fr;margin-top:12px';
  ops.appendChild(btn('复制 CSS', 'pri', function () {
    copy(code.textContent);
  }));
  ops.appendChild(btn('反向', 'ghost', function () {
    db.data.deg = (db.data.deg + 180) % 360;
    sl.value = String(db.data.deg);
    db.saveSoon();
    paint();
  }));
  c3.appendChild(ops);
  b.appendChild(c3);

  var c4 = el('div', 'card');
  c4.appendChild(el('div', 'muted', '常用组合'));
  var gd = el('div', 'grid');
  gd.style.cssText = 'grid-template-columns:1fr 1fr;gap:10px;margin-top:10px';
  PRESET.forEach(function (p) {
    var it = el('div', '');
    it.style.cssText = 'border-radius:12px;overflow:hidden;border:1px solid rgba(255,255,255,.08)';
    var sw = el('div', '');
    sw.style.cssText = 'height:44px;background:linear-gradient(' + p[3] + 'deg,' + p[1] + ',' + p[2] + ')';
    it.appendChild(sw);
    var tx = el('div', '', p[0]);
    tx.style.cssText = 'font-size:11.5px;color:#94a3b8;padding:6px 8px';
    it.appendChild(tx);
    it.addEventListener('click', function () {
      db.data.a = p[1];
      db.data.b = p[2];
      db.data.deg = p[3];
      db.saveSoon();
      build();
    });
    gd.appendChild(it);
  });
  c4.appendChild(gd);
  b.appendChild(c4);

  root.appendChild(b);
  paint();
}

(async function () {
  await db.load();
  build();
})();
