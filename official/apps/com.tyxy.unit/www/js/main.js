import { $, el, clear, on } from './kit/dom.js';
import * as kq from './kit/kq.js';
import { toast } from './kit/sheet.js';
import { bootApp } from './kit/boot.js';
import { CATS, toBase, fromBase, fmtVal } from './services/units.js';

var state = { cat: Object.keys(CATS)[0] };

async function boot() {
  paintCats();
  bind();
  fillFrom();
  conv();
}

function bind() {
  on($('#cats'), 'click', function (e) {
    var b = e.target.closest('[data-c]');
    if (!b) return;
    state.cat = b.dataset.c;
    Array.prototype.forEach.call($('#cats').children, function (x) {
      x.classList.toggle('on', x === b);
    });
    fillFrom();
    conv();
  });
  on($('#val'), 'input', conv);
  on($('#from'), 'change', conv);
}

function paintCats() {
  var box = $('#cats');
  clear(box);
  Object.keys(CATS).forEach(function (k, i) {
    var b = el('button', 'kq-chip' + (i === 0 ? ' on' : ''), k);
    b.type = 'button';
    b.dataset.c = k;
    box.appendChild(b);
  });
}

function units() {
  return Object.keys(CATS[state.cat].u);
}

function fillFrom() {
  var sel = $('#from');
  clear(sel);
  var us = units();
  us.forEach(function (u) {
    var o = el('option', '', u);
    o.value = u;
    sel.appendChild(o);
  });
  sel.value = us[0];
  var hint = CATS[state.cat].note || '基准单位：' + CATS[state.cat].base;
  $('#hint').textContent = hint;
}

function conv() {
  var v = parseFloat($('#val').value);
  var from = $('#from').value;
  var out = $('#out');
  clear(out);
  if (isNaN(v)) {
    out.appendChild(el('div', 'kq-empty-sub', '输入一个数字'));
    return;
  }
  var base = toBase(v, from, state.cat);
  units().forEach(function (u) {
    var x = fromBase(base, u, state.cat);
    var item = el('div', 'conv-item' + (u === from ? ' on' : ''));
    var mid = el('div', 'grow');
    mid.appendChild(el('div', 'conv-unit', u));
    mid.appendChild(el('div', 'conv-val', fmtVal(x)));
    item.appendChild(mid);
    if (u !== from) item.appendChild(el('div', 'small', '复制'));
    on(item, 'click', function () {
      kq.clipSet(fmtVal(x)).then(function () {
        toast('已复制 ' + u);
      });
    });
    out.appendChild(item);
  });
}

bootApp(boot);
