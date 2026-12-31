import { el, bar, body, btn, store, call, tip, pad } from './app.js';

var root = document.getElementById('root');
var db = store('palette.json', { list: [] });
var state = { hex: '#3BE3C2' };

function clamp(v, a, b) {
  return Math.max(a, Math.min(b, v));
}

function parse(hex) {
  var h = String(hex || '').trim().replace(/^#/, '');
  if (h.length === 3) h = h[0] + h[0] + h[1] + h[1] + h[2] + h[2];
  if (!/^[0-9a-fA-F]{6}$/.test(h)) return null;
  return { r: parseInt(h.slice(0, 2), 16), g: parseInt(h.slice(2, 4), 16), b: parseInt(h.slice(4, 6), 16) };
}

function toHex(c) {
  return '#' + [c.r, c.g, c.b].map(function (v) {
    return clamp(Math.round(v), 0, 255).toString(16).padStart(2, '0');
  }).join('').toUpperCase();
}

function toHsl(c) {
  var r = c.r / 255, g = c.g / 255, b = c.b / 255;
  var max = Math.max(r, g, b), min = Math.min(r, g, b);
  var h = 0, s = 0, l = (max + min) / 2;
  var d = max - min;
  if (d) {
    s = l > 0.5 ? d / (2 - max - min) : d / (max + min);
    if (max === r) h = ((g - b) / d + (g < b ? 6 : 0));
    else if (max === g) h = (b - r) / d + 2;
    else h = (r - g) / d + 4;
    h *= 60;
  }
  return { h: Math.round(h), s: Math.round(s * 100), l: Math.round(l * 100) };
}

function fromHsl(h, s, l) {
  h = ((h % 360) + 360) % 360;
  s /= 100;
  l /= 100;
  var c = (1 - Math.abs(2 * l - 1)) * s;
  var x = c * (1 - Math.abs((h / 60) % 2 - 1));
  var m = l - c / 2;
  var rgb;
  if (h < 60) rgb = [c, x, 0];
  else if (h < 120) rgb = [x, c, 0];
  else if (h < 180) rgb = [0, c, x];
  else if (h < 240) rgb = [0, x, c];
  else if (h < 300) rgb = [x, 0, c];
  else rgb = [c, 0, x];
  return { r: (rgb[0] + m) * 255, g: (rgb[1] + m) * 255, b: (rgb[2] + m) * 255 };
}

function lum(c) {
  var f = function (v) {
    v /= 255;
    return v <= 0.03928 ? v / 12.92 : Math.pow((v + 0.055) / 1.055, 2.4);
  };
  return 0.2126 * f(c.r) + 0.7152 * f(c.g) + 0.0722 * f(c.b);
}

function contrast(a, b) {
  var l1 = lum(a), l2 = lum(b);
  var hi = Math.max(l1, l2), lo = Math.min(l1, l2);
  return (hi + 0.05) / (lo + 0.05);
}

function swatch(hex, big) {
  var d = el('div');
  d.style.cssText = 'border-radius:' + (big ? '16px' : '10px') + ';background:' + hex + ';height:' + (big ? '96px' : '44px') + ';border:1px solid rgba(255,255,255,0.12)';
  return d;
}

function copyHex(hex) {
  call('ui.clip.set', { text: hex });
  tip('已复制 ' + hex);
}

function render() {
  root.innerHTML = '';
  var c = parse(state.hex) || { r: 59, g: 227, b: 194 };
  var hex = toHex(c);
  var hsl = toHsl(c);
  root.appendChild(bar('配色板', hex, []));
  var b = body();
  var main = el('div', 'card');
  main.style.padding = '12px';
  main.appendChild(swatch(hex, true));
  var input = el('input', 'input mono');
  input.value = hex;
  input.style.marginTop = '12px';
  input.addEventListener('change', function () {
    if (parse(input.value)) {
      state.hex = toHex(parse(input.value));
      render();
    } else {
      tip('颜色格式不对，应类似 #3BE3C2');
      input.value = hex;
    }
  });
  main.appendChild(input);
  var vals = el('div');
  vals.style.cssText = 'display:flex;gap:8px;margin-top:10px';
  [['HEX', hex], ['RGB', c.r + ', ' + c.g + ', ' + c.b], ['HSL', hsl.h + ', ' + hsl.s + '%, ' + hsl.l + '%']].forEach(function (k) {
    var cell = el('div', 'card');
    cell.style.cssText = 'flex:1 1 auto;margin:0;padding:10px;cursor:pointer';
    cell.appendChild(el('div', 't', k[1]));
    cell.firstChild.style.fontSize = '12px';
    cell.appendChild(el('div', 'faint', k[0]));
    cell.addEventListener('click', function () {
      call('ui.clip.set', { text: k[1] });
      tip('已复制');
    });
    vals.appendChild(cell);
  });
  main.appendChild(vals);
  b.appendChild(main);
  b.appendChild(el('div', 'faint', '色阶'));
  var scales = el('div', 'card');
  scales.style.padding = '12px';
  var grid = el('div', 'grid');
  grid.style.cssText = 'grid-template-columns:repeat(6,1fr);gap:6px';
  [-30, -18, -9, 9, 18, 30].forEach(function (dl) {
    var col = toHex(fromHsl(hsl.h, hsl.s, clamp(hsl.l + dl, 0, 100)));
    var cell = el('div');
    cell.appendChild(swatch(col));
    var lab = el('div', 'faint');
    lab.style.cssText = 'text-align:center;margin-top:4px;font-size:9.5px';
    lab.textContent = col.replace('#', '');
    cell.appendChild(lab);
    cell.addEventListener('click', function () {
      copyHex(col);
    });
    grid.appendChild(cell);
  });
  scales.appendChild(grid);
  b.appendChild(scales);
  b.appendChild(el('div', 'faint', '对比度'));
  var cc = el('div', 'card');
  var white = { r: 255, g: 255, b: 255 };
  var black = { r: 8, g: 10, b: 14 };
  [['白字', white, '#FFFFFF'], ['深色字', black, '#05070C']].forEach(function (t) {
    var row = el('div', 'row');
    row.style.padding = '10px 0';
    var demo = el('div');
    demo.style.cssText = 'flex:0 0 auto;width:70px;height:36px;border-radius:10px;background:' + hex + ';color:' + t[2] + ';display:flex;align-items:center;justify-content:center;font-size:12px;font-weight:600';
    demo.textContent = 'Aa 文字';
    row.appendChild(demo);
    var g = el('div', 'grow');
    g.style.marginLeft = '10px';
    var ratio = contrast(c, t[1]).toFixed(2);
    g.appendChild(el('div', 't', t[0] + ' ' + ratio + ':1'));
    var pass = parseFloat(ratio) >= 4.5 ? '达到 AA 标准' : (parseFloat(ratio) >= 3 ? '仅适合大字号' : '对比不足');
    var s = el('div', 's', pass);
    s.className = 's ' + (parseFloat(ratio) >= 4.5 ? 'ok' : parseFloat(ratio) >= 3 ? 'warn' : 'danger');
    g.appendChild(s);
    row.appendChild(g);
    cc.appendChild(row);
  });
  b.appendChild(cc);
  var save = btn('保存到色板', 'sec', function () {
    var list = db.data.list || [];
    if (list.indexOf(hex) < 0) {
      list.unshift(hex);
      db.data.list = list.slice(0, 40);
      db.saveSoon();
      tip('已保存');
      render();
    } else {
      tip('这个颜色已在色板里');
    }
  });
  save.style.width = '100%';
  b.appendChild(save);
  var list = db.data.list || [];
  if (list.length) {
    b.appendChild(el('div', 'faint', '已保存'));
    var card = el('div', 'card');
    var g2 = el('div', 'grid');
    g2.style.cssText = 'grid-template-columns:repeat(5,1fr);gap:8px';
    list.forEach(function (h) {
      var cell = el('div');
      cell.appendChild(swatch(h));
      var lab = el('div', 'faint');
      lab.style.cssText = 'text-align:center;margin-top:4px;font-size:9.5px';
      lab.textContent = h.replace('#', '');
      cell.appendChild(lab);
      cell.addEventListener('click', function () {
        state.hex = h;
        render();
      });
      cell.addEventListener('contextmenu', function (ev) {
        ev.preventDefault();
        var arr = db.data.list || [];
        var i = arr.indexOf(h);
        if (i >= 0) {
          arr.splice(i, 1);
          db.data.list = arr;
          db.saveSoon();
          render();
        }
      });
      g2.appendChild(cell);
    });
    card.appendChild(g2);
    b.appendChild(card);
    b.appendChild(el('div', 'faint', '长按色块可移除'));
  }
  root.appendChild(b);
}

document.addEventListener('contextmenu', function (ev) {
  ev.preventDefault();
});

db.load().then(render);
