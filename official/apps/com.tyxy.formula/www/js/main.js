import { $, el, clear, on } from './kit/dom.js';
import * as kq from './kit/kq.js';
import { toast } from './kit/sheet.js';
import { bootApp } from './kit/boot.js';
import { CALCS_LIST } from './services/formulas.js';

var CATS = ['全部', '物理', '化学', '数学'];
var state = { cur: 0, cat: '全部', mode: 'calc' };

function catColor(c) {
  return c === '物理' ? '#5ee6c8' : c === '化学' ? '#ffc07a' : '#8fa0ff';
}

async function boot() {
  bind();
  renderPick();
  paintCards();
}

function bind() {
  on($('#tabs'), 'click', function (e) {
    var b = e.target.closest('[data-t]');
    if (!b) return;
    Array.prototype.forEach.call($('#tabs .kq-seg-item'), function (x) { x.classList.toggle('on', x === b); });
    state.mode = b.dataset.t;
    $('#calcPane').style.display = state.mode === 'calc' ? 'flex' : 'none';
    $('#sheetPane').style.display = state.mode === 'sheet' ? 'flex' : 'none';
  });

  on($('#pick'), 'change', function () {
    state.cur = Number(this.value);
    renderPick();
  });

  on($('#go'), 'click', calculate);

  on($('#copyRes'), 'click', function () {
    var c = CALCS_LIST[state.cur];
    var rval = $('#rval').textContent;
    kq.clipSet(c.n + '：' + rval).then(function () {
      toast('已复制');
    });
  });

  var cats = $('#cats');
  CATS.forEach(function (c, i) {
    var b = el('button', 'kq-chip' + (i === 0 ? ' on' : ''), c);
    b.type = 'button';
    on(b, 'click', function () {
      state.cat = c;
      Array.prototype.forEach.call(cats.children, function (x) { x.classList.remove('on'); });
      b.classList.add('on');
      paintCards();
    });
    cats.appendChild(b);
  });
}

function renderPick() {
  var sel = $('#pick');
  clear(sel);
  CALCS_LIST.forEach(function (c, i) {
    var o = el('option', '', '[' + c.cat + '] ' + c.n + ' · ' + c.f);
    o.value = i;
    sel.appendChild(o);
  });
  sel.value = state.cur;
  var c = CALCS_LIST[state.cur];
  $('#fdesc').textContent = c.cat + ' · ' + c.d;
  $('#fexpr').textContent = c.f;
  var box = $('#fields');
  clear(box);
  c.k.forEach(function (k) {
    var row = el('div', 'field-row');
    var label = el('div', 'label', k[1] + (k[2] ? ' (' + k[2] + ')' : ''));
    var input = el('input', 'kq-input mono');
    input.type = 'number';
    input.inputMode = 'decimal';
    input.dataset.k = k[0];
    var init = c.init && c.init[k[0]] != null ? c.init[k[0]] : '';
    input.value = init;
    row.appendChild(label);
    row.appendChild(input);
    box.appendChild(row);
  });
  $('#result').style.display = 'none';
}

function calculate() {
  var c = CALCS_LIST[state.cur];
  var v = {};
  var bad = false;
  Array.prototype.forEach.call($('#fields input'), function (inp) {
    var x = parseFloat(inp.value);
    if (isNaN(x)) { bad = true; return; }
    v[inp.dataset.k] = x;
  });
  if (bad) { toast('把数值填全'); return; }
  var res;
  try {
    res = c.calc(v);
  } catch (e) {
    res = '算不出来：' + e.message;
  }
  $('#result').style.display = 'block';
  $('#rval').textContent = res;
  $('#rnote').textContent = c.f + ' ｜ ' + c.d;
}

function paintCards() {
  var box = $('#cards');
  clear(box);
  CALCS_LIST.filter(function (c) {
    return state.cat === '全部' || c.cat === state.cat;
  }).forEach(function (c) {
    var idx = CALCS_LIST.indexOf(c);
    var card = el('div', 'formula-card');
    var row = el('div', 'row');
    var tag = el('span', 'cat-tag', c.cat);
    tag.style.color = catColor(c.cat);
    var mid = el('div', 'grow');
    mid.appendChild(el('div', 'formula-name', c.n));
    var arrow = el('div', 'small', '去算 →');
    row.appendChild(tag);
    row.appendChild(mid);
    row.appendChild(arrow);
    card.appendChild(row);
    card.appendChild(el('div', 'expr', c.f));
    card.appendChild(el('div', 'desc', c.d));
    on(card, 'click', function () {
      state.cur = idx;
      state.mode = 'calc';
      $('#tabs .kq-seg-item').forEach(function (x, i) { x.classList.toggle('on', i === 0); });
      $('#calcPane').style.display = 'flex';
      $('#sheetPane').style.display = 'none';
      renderPick();
    });
    box.appendChild(card);
  });
}

bootApp(boot);
