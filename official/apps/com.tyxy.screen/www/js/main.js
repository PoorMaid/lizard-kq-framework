import { $, el, clear, on } from './kit/dom.js';
import * as kq from './kit/kq.js';
import { bootApp } from './kit/boot.js';

var COLORS = [
  ['白', '#ffffff', '#111111'], ['黑', '#000000', '#ffffff'],
  ['红', '#ff0000', '#ffffff'], ['绿', '#00ff00', '#111111'],
  ['蓝', '#0000ff', '#ffffff'], ['青', '#00ffff', '#111111'],
  ['品红', '#ff00ff', '#ffffff'], ['黄', '#ffff00', '#111111']
];

async function boot() {
  buildColors();
  buildGray();
  buildTouch();
  loadScreenInfo();
}

function buildColors() {
  var box = $('#colors');
  COLORS.forEach(function (c) {
    var b = el('button', 'color-cell', c[0]);
    b.type = 'button';
    b.style.background = c[1];
    b.style.color = c[2];
    on(b, 'click', function () { fullColor(c[1]); });
    box.appendChild(b);
  });
}

function fullColor(color) {
  var ov = el('div', 'full-overlay');
  ov.style.background = color;
  on(ov, 'click', function () { ov.remove(); });
  document.body.appendChild(ov);
  kq.vibrate(15).catch(function () {});
}

function buildGray() {
  var gray = $('#gray');
  for (var i = 0; i <= 10; i++) {
    var v = Math.round(i / 10 * 255);
    var d = el('div');
    d.style.background = 'rgb(' + v + ',' + v + ',' + v + ')';
    gray.appendChild(d);
  }
}

function buildTouch() {
  var touch = $('#touch');
  for (var j = 0; j < 64; j++) {
    var cell = el('div', 'touch-cell');
    on(cell, 'pointerdown', function () { this.classList.add('on'); });
    on(cell, 'pointerenter', function () { this.classList.add('on'); });
    touch.appendChild(cell);
  }
  on($('#clearTouch'), 'click', function () {
    Array.prototype.forEach.call(touch.children, function (c) { c.classList.remove('on'); });
  });
}

async function loadScreenInfo() {
  var box = $('#res');
  try {
    var r = await kq.screenInfo();
    clear(box);
    var row1 = el('div', 'kv-row');
    row1.appendChild(el('div', 'k', '尺寸'));
    row1.appendChild(el('div', 'v', (r.width || '—') + ' × ' + (r.height || '—')));
    var row2 = el('div', 'kv-row');
    row2.appendChild(el('div', 'k', '像素比'));
    row2.appendChild(el('div', 'v', r.dpr || window.devicePixelRatio || '—'));
    box.appendChild(row1);
    box.appendChild(row2);
  } catch (e) {
    clear(box);
    box.appendChild(el('div', 'kq-empty', '屏幕信息不可用（需要屏幕信息权限）'));
  }
}

bootApp(boot);
