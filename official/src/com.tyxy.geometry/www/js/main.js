import { el, bar, body, btn, tip } from './app.js';

var root = document.getElementById('root');
var outEl;
var cur = 'triangle';
var vals = {};

function num(v) {
  var n = parseFloat(v);
  return isNaN(n) ? 0 : n;
}

function r2(n) {
  return Math.round(n * 100) / 100;
}

var SHAPES = {
  triangle: {
    name: '三角形',
    fields: [['a', '边 a'], ['b', '边 b'], ['c', '边 c']],
    formula: '海伦公式：p=(a+b+c)/2，S=√(p(p-a)(p-b)(p-c))',
    calc: function (v) {
      var a = num(v.a);
      var b = num(v.b);
      var c = num(v.c);
      if (a <= 0 || b <= 0 || c <= 0) return { err: '三条边都要大于 0' };
      if (a + b <= c || a + c <= b || b + c <= a) return { err: '两边之和必须大于第三边' };
      var p = (a + b + c) / 2;
      var s = Math.sqrt(p * (p - a) * (p - b) * (p - c));
      return { main: r2(s), unit: '平方单位', rows: [['周长', r2(a + b + c)], ['半周长', r2(p)]] };
    }
  },
  rect: {
    name: '矩形',
    fields: [['w', '长'], ['h', '宽']],
    formula: 'S=长×宽，C=2×(长+宽)，对角线=√(长²+宽²)',
    calc: function (v) {
      var w = num(v.w);
      var h = num(v.h);
      if (w <= 0 || h <= 0) return { err: '长和宽都要大于 0' };
      return { main: r2(w * h), unit: '平方单位', rows: [['周长', r2(2 * (w + h))], ['对角线', r2(Math.sqrt(w * w + h * h))]] };
    }
  },
  circle: {
    name: '圆',
    fields: [['r', '半径']],
    formula: 'S=πr²，C=2πr',
    calc: function (v) {
      var r = num(v.r);
      if (r <= 0) return { err: '半径要大于 0' };
      return { main: r2(Math.PI * r * r), unit: '平方单位', rows: [['周长', r2(2 * Math.PI * r)], ['直径', r2(2 * r)]] };
    }
  },
  trapezoid: {
    name: '梯形',
    fields: [['a', '上底'], ['b', '下底'], ['h', '高']],
    formula: 'S=(上底+下底)×高÷2',
    calc: function (v) {
      var a = num(v.a);
      var b = num(v.b);
      var h = num(v.h);
      if (a <= 0 || b <= 0 || h <= 0) return { err: '三个值都要大于 0' };
      return { main: r2((a + b) * h / 2), unit: '平方单位', rows: [['中位线', r2((a + b) / 2)]] };
    }
  },
  cylinder: {
    name: '圆柱',
    fields: [['r', '底面半径'], ['h', '高']],
    formula: 'V=πr²h，侧面积=2πrh，表面积=2πr²+2πrh',
    calc: function (v) {
      var r = num(v.r);
      var h = num(v.h);
      if (r <= 0 || h <= 0) return { err: '半径和高都要大于 0' };
      var base = Math.PI * r * r;
      return {
        main: r2(base * h),
        unit: '立方单位',
        rows: [['底面积', r2(base)], ['侧面积', r2(2 * Math.PI * r * h)], ['表面积', r2(2 * base + 2 * Math.PI * r * h)]]
      };
    }
  },
  sphere: {
    name: '球',
    fields: [['r', '半径']],
    formula: 'V=4/3πr³，S=4πr²',
    calc: function (v) {
      var r = num(v.r);
      if (r <= 0) return { err: '半径要大于 0' };
      return {
        main: r2(4 / 3 * Math.PI * r * r * r),
        unit: '立方单位',
        rows: [['表面积', r2(4 * Math.PI * r * r)], ['直径', r2(2 * r)]]
      };
    }
  },
  cone: {
    name: '圆锥',
    fields: [['r', '底面半径'], ['h', '高']],
    formula: 'V=1/3πr²h，母线 l=√(r²+h²)，侧面积=πrl',
    calc: function (v) {
      var r = num(v.r);
      var h = num(v.h);
      if (r <= 0 || h <= 0) return { err: '半径和高都要大于 0' };
      var l = Math.sqrt(r * r + h * h);
      return {
        main: r2(Math.PI * r * r * h / 3),
        unit: '立方单位',
        rows: [['母线', r2(l)], ['侧面积', r2(Math.PI * r * l)], ['表面积', r2(Math.PI * r * l + Math.PI * r * r)]]
      };
    }
  }
};

function paint() {
  while (outEl.firstChild) outEl.removeChild(outEl.firstChild);
  var sp = SHAPES[cur];
  var res = sp.calc(vals);

  var card = el('div', 'card');
  card.style.textAlign = 'center';
  if (res.err) {
    var e = el('div', '', res.err);
    e.style.cssText = 'font-size:13px;color:#ff5d7e;line-height:1.6;padding:6px 0';
    card.appendChild(e);
  } else {
    var big = el('div', 'mono', String(res.main));
    big.style.cssText = 'font-size:36px;font-weight:600;color:#3be3c2';
    card.appendChild(big);
    card.appendChild(el('div', 'muted', res.unit + ' · ' + sp.name));
    if (res.rows && res.rows.length) {
      res.rows.forEach(function (r) {
        var row = el('div', 'row');
        var g = el('div', 'grow');
        g.appendChild(el('div', 't', r[0]));
        row.appendChild(g);
        var v = el('div', 'mono', String(r[1]));
        v.style.cssText = 'font-size:13px;color:#94a3b8';
        row.appendChild(v);
        card.appendChild(row);
      });
    }
  }
  outEl.appendChild(card);

  var fc = el('div', 'card flat');
  fc.appendChild(el('div', 'muted', '公式'));
  var f = el('div', '', sp.formula);
  f.style.cssText = 'font-size:12px;line-height:1.7;color:#a9b8cc;margin-top:6px';
  fc.appendChild(f);
  outEl.appendChild(fc);
}

function drawInputs() {
  var sp = SHAPES[cur];
  var card = el('div', 'card');
  sp.fields.forEach(function (f, i) {
    var row = el('div', 'row');
    if (i > 0) row.style.marginTop = '8px';
    var g = el('div', 'grow');
    g.appendChild(el('div', 's', f[1]));
    row.appendChild(g);
    var inp = el('input', 'input mono');
    inp.type = 'number';
    inp.inputMode = 'decimal';
    inp.placeholder = '0';
    inp.style.cssText = 'width:96px;text-align:right;font-size:14px';
    inp.value = vals[f[0]] == null ? '' : String(vals[f[0]]);
    inp.addEventListener('input', function () {
      vals[f[0]] = inp.value;
      paint();
    });
    row.appendChild(inp);
    card.appendChild(row);
  });
  return card;
}

function build() {
  root.innerHTML = '';
  root.appendChild(bar('几何计算', '面积 · 周长 · 体积', []));
  var b = body();

  var chips = el('div', 'chips');
  chips.style.marginBottom = '10px';
  Object.keys(SHAPES).forEach(function (k) {
    var c = el('div', 'chip' + (k === cur ? ' on' : ''), SHAPES[k].name);
    c.addEventListener('click', function () {
      cur = k;
      vals = {};
      build();
    });
    chips.appendChild(c);
  });
  b.appendChild(chips);

  b.appendChild(drawInputs());
  outEl = el('div');
  b.appendChild(outEl);
  root.appendChild(b);
  paint();
}

build();
