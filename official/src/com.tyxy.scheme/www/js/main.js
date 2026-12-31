import { el, bar, body, btn, store, tip } from './app.js';

var root = document.getElementById('root');
var db = store('scheme.json', { base: '#3be3c2' });
var bodyEl;

function clamp(v, a, b) {
  return v < a ? a : (v > b ? b : v);
}

function hex2rgb(h) {
  var s = h.replace('#', '');
  if (s.length === 3) {
    s = s.charAt(0) + s.charAt(0) + s.charAt(1) + s.charAt(1) + s.charAt(2) + s.charAt(2);
  }
  return [parseInt(s.slice(0, 2), 16), parseInt(s.slice(2, 4), 16), parseInt(s.slice(4, 6), 16)];
}

function rgb2hex(r, g, b) {
  return '#' + [r, g, b].map(function (v) {
    var t = Math.round(clamp(v, 0, 255)).toString(16);
    return t.length < 2 ? '0' + t : t;
  }).join('');
}

function rgb2hsl(r, g, b) {
  r /= 255;
  g /= 255;
  b /= 255;
  var mx = Math.max(r, g, b);
  var mn = Math.min(r, g, b);
  var l = (mx + mn) / 2;
  var d = mx - mn;
  var h = 0;
  var s = 0;
  if (d !== 0) {
    s = l > 0.5 ? d / (2 - mx - mn) : d / (mx + mn);
    if (mx === r) h = ((g - b) / d + (g < b ? 6 : 0)) / 6;
    else if (mx === g) h = ((b - r) / d + 2) / 6;
    else h = ((r - g) / d + 4) / 6;
  }
  return [h * 360, s * 100, l * 100];
}

function hsl2rgb(h, s, l) {
  h = ((h % 360) + 360) % 360 / 360;
  s = clamp(s, 0, 100) / 100;
  l = clamp(l, 0, 100) / 100;
  if (s === 0) {
    var v = l * 255;
    return [v, v, v];
  }
  var q = l < 0.5 ? l * (1 + s) : l + s - l * s;
  var p = 2 * l - q;
  function hue(t) {
    if (t < 0) t += 1;
    if (t > 1) t -= 1;
    if (t < 1 / 6) return p + (q - p) * 6 * t;
    if (t < 1 / 2) return q;
    if (t < 2 / 3) return p + (q - p) * (2 / 3 - t) * 6;
    return p;
  }
  return [hue(h + 1 / 3) * 255, hue(h) * 255, hue(h - 1 / 3) * 255];
}

function toHex(h, s, l) {
  var c = hsl2rgb(h, s, l);
  return rgb2hex(c[0], c[1], c[2]);
}

function baseHsl() {
  var c = hex2rgb(db.data.base);
  return rgb2hsl(c[0], c[1], c[2]);
}

function copy(t) {
  try {
    var ta = document.createElement('textarea');
    ta.value = t;
    document.body.appendChild(ta);
    ta.select();
    document.execCommand('copy');
    document.body.removeChild(ta);
    tip('已复制 ' + t);
  } catch (e) {
    tip('复制失败，可长按选择');
  }
}

function group(title, note, colors) {
  var card = el('div', 'card');
  var head = el('div', 'row');
  var g = el('div', 'grow');
  g.appendChild(el('div', 't', title));
  g.appendChild(el('div', 's', note));
  head.appendChild(g);
  head.appendChild(btn('复制全部', 'small ghost', function () {
    copy(colors.join(', '));
  }));
  card.appendChild(head);
  var sw = el('div', '');
  sw.style.cssText = 'display:flex;gap:8px;margin-top:12px';
  colors.forEach(function (c) {
    var it = el('div', '');
    it.style.cssText = 'flex:1;border-radius:10px;padding-top:36px;position:relative;border:1px solid rgba(255,255,255,.08);background:' + c;
    var tx = el('div', '', c);
    tx.style.cssText = 'font-size:9.5px;text-align:center;padding:5px 0;color:' + (luma(c) > 150 ? '#101820' : '#f2f6ff') + ';font-family:monospace';
    it.appendChild(tx);
    it.addEventListener('click', function () {
      copy(c);
    });
    sw.appendChild(it);
  });
  card.appendChild(sw);
  bodyEl.appendChild(card);
}

function luma(h) {
  var c = hex2rgb(h);
  return 0.299 * c[0] + 0.587 * c[1] + 0.114 * c[2];
}

function paint() {
  while (bodyEl.firstChild) bodyEl.removeChild(bodyEl.firstChild);
  var base = baseHsl();
  var h = base[0];
  var s = base[1];
  var l = base[2];

  var top = el('div', 'card');
  var row = el('div', 'row');
  var g = el('div', 'grow');
  g.appendChild(el('div', 't', '主色 ' + db.data.base.toUpperCase()));
  g.appendChild(el('div', 's', '色相 ' + Math.round(h) + '° · 饱和 ' + Math.round(s) + '% · 明度 ' + Math.round(l) + '%'));
  row.appendChild(g);
  var pick = el('input', '');
  pick.type = 'color';
  pick.value = db.data.base;
  pick.style.cssText = 'width:48px;height:38px;border:none;background:transparent';
  pick.addEventListener('input', function () {
    db.data.base = pick.value;
    db.saveSoon();
    paint();
  });
  row.appendChild(pick);
  top.appendChild(row);
  bodyEl.appendChild(top);

  group('邻近色', '同调深浅，适合背景与卡片', [
    toHex(h - 30, s, clamp(l + 12, 8, 92)),
    toHex(h - 15, s, clamp(l + 6, 8, 92)),
    toHex(h, s, l),
    toHex(h + 15, s, clamp(l - 6, 8, 92)),
    toHex(h + 30, s, clamp(l - 12, 8, 92))
  ]);

  group('明度阶', '同一色相的深浅阶梯', [
    toHex(h, s, clamp(l - 28, 6, 92)),
    toHex(h, s, clamp(l - 14, 6, 92)),
    toHex(h, s, l),
    toHex(h, s, clamp(l + 14, 8, 94)),
    toHex(h, s, clamp(l + 28, 8, 96))
  ]);

  group('互补色', '主色与对面色，适合强调与按钮', [
    toHex(h, s, l),
    toHex(h + 180, s, l),
    toHex(h + 180, s, clamp(l + 18, 8, 92)),
    toHex(h + 180, s, clamp(l - 18, 6, 90))
  ]);

  group('三角分割', '三个方向等距，配色更有活力', [
    toHex(h, s, l),
    toHex(h + 120, s, l),
    toHex(h + 240, s, l),
    toHex(h + 120, s, clamp(l + 20, 8, 92)),
    toHex(h + 240, s, clamp(l - 16, 8, 90))
  ]);
}

function build() {
  root.innerHTML = '';
  root.appendChild(bar('配色方案', '从主色生成整套配色', []));
  bodyEl = body();
  root.appendChild(bodyEl);
  paint();
}

(async function () {
  await db.load();
  if (!db.data.base) db.data.base = '#3be3c2';
  build();
})();
