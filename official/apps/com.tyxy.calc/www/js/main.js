import { $, el, on, clear } from './kit/dom.js';
import * as kq from './kit/kq.js';
import { bootApp } from './kit/boot.js';
import { evaluate, fmt } from './services/engine.js';
import { history } from './services/history.js';

var KEYS = [
  ['C', 'fn'], ['⌫', 'fn'], ['(', 'op'], [')', 'op'],
  ['sin', 'sci'], ['cos', 'sci'], ['tan', 'sci'], ['π', 'sci'],
  ['√', 'sci'], ['x²', 'sci'], ['ln', 'sci'], ['log', 'sci'],
  ['7', 'n'], ['8', 'n'], ['9', 'n'], ['÷', 'op'],
  ['4', 'n'], ['5', 'n'], ['6', 'n'], ['×', 'op'],
  ['1', 'n'], ['2', 'n'], ['3', 'n'], ['−', 'op'],
  ['0', 'n'], ['.', 'n'], ['%', 'n'], ['＋', 'op'],
  ['e', 'sci'], ['^', 'op'], ['Ans', 'sci'], ['=', 'eq']
];

var state = { expr: '', ans: 0, deg: true, histOpen: false };

async function boot() {
  await history.load();
  bind();
  paint();
  paintHistory();
}

function bind() {
  var box = $('#keys');
  KEYS.forEach(function (k) {
    var b = el('button', 'key ' + k[1], k[0]);
    b.type = 'button';
    if (k[1] === 'eq') b.classList.add('eq');
    on(b, 'click', function () {
      press(k[0], k[1]);
      kq.vibrate(8);
    });
    box.appendChild(b);
  });

  on($('#mode'), 'click', function () {
    state.deg = !state.deg;
    this.textContent = state.deg ? '角度制 DEG' : '弧度制 RAD';
  });

  on($('#histBtn'), 'click', function () {
    state.histOpen = !state.histOpen;
    $('#hist').style.display = state.histOpen ? 'flex' : 'none';
    paintHistory();
  });
}

function press(k, type) {
  if (type === 'n' || type === 'op') {
    if (type === 'op' && /[+\-×÷^]$/.test(state.expr)) state.expr = state.expr.slice(0, -1);
    state.expr += k;
  } else if (type === 'fn') {
    if (k === 'C') state.expr = '';
    else state.expr = state.expr.slice(0, -1);
  } else if (type === 'sci') {
    if (['sin', 'cos', 'tan', 'ln', 'log', '√'].indexOf(k) >= 0) {
      state.expr += (k === 'ln' ? 'log' : k) + '(';
    } else if (k === 'π') state.expr += 'π';
    else if (k === 'x²') state.expr += '^2';
    else if (k === 'e') state.expr += 'e';
    else if (k === 'Ans') state.expr += 'Ans';
  } else if (type === 'eq') {
    return calculate();
  }
  paint();
}

function calculate() {
  if (!state.expr) return;
  try {
    var r = evaluate(state.expr, { deg: state.deg, ans: state.ans });
    history.add({ e: state.expr, r: fmt(r) });
    state.ans = r;
    state.expr = fmt(r);
    paint();
    paintHistory();
  } catch (e) {
    $('#disp').textContent = '表达式有误';
    setTimeout(paint, 900);
  }
}

function paint() {
  $('#expr').textContent = state.expr || '';
  var disp = $('#disp');
  var last = state.expr;
  if (/[+\-×÷(^%]$/.test(last) && last.length > 1) {
    try {
      disp.textContent = fmt(evaluate(last.slice(0, -1), { deg: state.deg, ans: state.ans }));
    } catch (e) {
      disp.textContent = '…';
    }
  } else if (!state.expr) {
    disp.textContent = '0';
  } else {
    disp.textContent = state.expr;
  }
}

function paintHistory() {
  var box = $('#hist');
  clear(box);
  if (!history.data.length) {
    box.appendChild(el('div', 'kq-empty-sub', '还没有计算记录'));
    return;
  }
  history.data.forEach(function (h) {
    var item = el('div', 'hist-item');
    item.appendChild(el('div', 'hist-e', h.e));
    item.appendChild(el('div', 'hist-r', '= ' + h.r));
    on(item, 'click', function () {
      state.expr = h.r;
      paint();
    });
    box.appendChild(item);
  });
}

bootApp(boot);
