import { el, bar, body, btn, tip } from './app.js';

var root = document.getElementById('root');
var inputs = {};
var bitsEl;
var guard = false;

var BASE = { 2: '二进制', 8: '八进制', 10: '十进制', 16: '十六进制' };
var CHECK = { 2: /^[01]+$/, 8: /^[0-7]+$/, 10: /^[0-9]+$/, 16: /^[0-9a-fA-F]+$/ };

function toBig(text, base) {
  var s = String(text || '').trim();
  if (!s) return null;
  if (!CHECK[base].test(s)) return 'bad';
  try {
    return BigInt((base === 16 ? '0x' : base === 8 ? '0o' : base === 2 ? '0b' : '') + s);
  } catch (e) {
    return 'bad';
  }
}

function bits(v) {
  if (v === null) return '';
  var s = v.toString(2);
  var bytes = Math.ceil(s.length / 8);
  var pad8 = s.length % 8 === 0 ? s : new Array(8 - (s.length % 8) + 1).join('0') + s;
  var grouped = pad8.replace(/(.{8})/g, '$1 ').trim();
  return '位 ' + s.length + ' · 字节 ' + bytes + '\n' + grouped;
}

function fill(srcBase, value) {
  guard = true;
  var v = toBig(value, srcBase);
  Object.keys(inputs).forEach(function (k) {
    var base = parseInt(k, 10);
    if (base === srcBase) return;
    var node = inputs[k];
    if (v === null) {
      node.value = '';
      return;
    }
    if (v === 'bad') {
      node.value = '';
      return;
    }
    node.value = v.toString(base).toUpperCase();
  });
  if (bitsEl) {
    bitsEl.textContent = v === null || v === 'bad' ? '—' : bits(v);
  }
  guard = false;
}

function buildInput(parent, base) {
  var card = el('div', 'card');
  var head = el('div');
  head.style.cssText = 'display:flex;align-items:center;justify-content:space-between';
  head.appendChild(el('div', 'muted', BASE[base] + '（' + base + '）'));
  var cp = btn('复制', 'small ghost', function () {
    copy(inputs[base].value);
  });
  head.appendChild(cp);
  card.appendChild(head);
  var inp = el('input', 'input mono');
  inp.placeholder = '0-9' + (base === 16 ? ' 与 a-f' : '');
  inp.style.cssText = 'width:100%;margin-top:8px;font-size:16px;letter-spacing:0.5px';
  inp.inputMode = base === 10 ? 'numeric' : 'text';
  inp.addEventListener('input', function () {
    if (guard) return;
    var v = inp.value.toUpperCase();
    if (v !== inp.value) inp.value = v;
    fill(base, v);
  });
  card.appendChild(inp);
  inputs[base] = inp;
  parent.appendChild(card);
  return inp;
}

function copy(t) {
  if (!t) {
    tip('没有内容可复制');
    return;
  }
  try {
    var ta = document.createElement('textarea');
    ta.value = t;
    document.body.appendChild(ta);
    ta.select();
    document.execCommand('copy');
    document.body.removeChild(ta);
    tip('已复制');
  } catch (e) {
    tip('复制失败');
  }
}

function build() {
  root.appendChild(bar('进制转换', '二、八、十、十六进制', []));
  var b = body();
  [10, 16, 2, 8].forEach(function (base) {
    buildInput(b, base);
  });
  var c = el('div', 'card');
  c.appendChild(el('div', 'muted', '位宽'));
  bitsEl = el('div', 'mono', '—');
  bitsEl.style.cssText = 'white-space:pre-wrap;word-break:break-all;margin-top:8px;font-size:12px;line-height:1.7';
  c.appendChild(bitsEl);
  b.appendChild(c);
  var ops = el('div', 'grid');
  ops.style.gridTemplateColumns = '1fr 1fr';
  ops.appendChild(btn('清空', 'ghost', function () {
    Object.keys(inputs).forEach(function (k) {
      inputs[k].value = '';
    });
    bitsEl.textContent = '—';
  }));
  ops.appendChild(btn('示例 255', '', function () {
    inputs[10].value = '255';
    fill(10, '255');
  }));
  b.appendChild(ops);
  root.appendChild(b);
  inputs[10].focus();
}

build();
