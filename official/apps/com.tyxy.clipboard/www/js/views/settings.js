import { el, on } from '../kit/dom.js';
import { buildSheet, openSheet, closeSheet, toast } from '../kit/sheet.js';
import { repo } from '../services/repo.js';
import * as kq from '../kit/kq.js';

export function open(onChange) {
  var node = buildSheet('kq-settings');
  var body = node.querySelector('.kq-sheet-body');
  body.appendChild(el('div', 'kq-confirm-title', '设置'));

  body.appendChild(rowSwitch('自动记录', '页面在前台时每 2 秒读一次剪贴板', !!repo.cfg.get('auto', true), function (v) {
    repo.cfg.set('auto', v);
    onChange('auto');
  }));

  body.appendChild(el('div', 'kq-field-label', '最多保留条数'));
  var chips = el('div');
  chips.style.display = 'flex';
  chips.style.flexWrap = 'wrap';
  [100, 200, 500, 1000].forEach(function (n) {
    var b = el('button', 'kq-chip' + (Number(repo.cfg.get('max', 500)) === n ? ' on' : ''), n + ' 条');
    b.type = 'button';
    on(b, 'click', function () {
      repo.cfg.set('max', n);
      Array.prototype.forEach.call(chips.children, function (c) {
        c.classList.remove('on');
      });
      b.classList.add('on');
      onChange('max');
    });
    chips.appendChild(b);
  });
  body.appendChild(chips);

  body.appendChild(el('div', 'kq-field-label', '单条最长字符'));
  var chips2 = el('div');
  chips2.style.display = 'flex';
  chips2.style.flexWrap = 'wrap';
  [[2000, '2 千'], [10000, '1 万'], [20000, '2 万'], [100000, '10 万']].forEach(function (x) {
    var b = el('button', 'kq-chip' + (Number(repo.cfg.get('maxLen', 20000)) === x[0] ? ' on' : ''), x[1]);
    b.type = 'button';
    on(b, 'click', function () {
      repo.cfg.set('maxLen', x[0]);
      Array.prototype.forEach.call(chips2.children, function (c) {
        c.classList.remove('on');
      });
      b.classList.add('on');
    });
    chips2.appendChild(b);
  });
  body.appendChild(chips2);

  var tip = el('div', 'kq-hint');
  tip.textContent = 'Android 10 起系统只允许前台应用读剪贴板，所以本程序退到后台后不会记录；回到前台会立刻补抓一次。';
  body.appendChild(tip);

  var acts = el('div', 'kq-confirm-row');
  var b1 = el('button', 'btn ghost', '清空记录');
  b1.type = 'button';
  on(b1, 'click', function () {
    closeSheet(node);
    setTimeout(function () {
      if (node.parentNode) node.parentNode.removeChild(node);
    }, 220);
    repo.clear(false);
    onChange('clear');
    toast('已清空');
  });
  var b2 = el('button', 'btn', '完成');
  b2.type = 'button';
  on(b2, 'click', function () {
    closeSheet(node);
    setTimeout(function () {
      if (node.parentNode) node.parentNode.removeChild(node);
    }, 220);
  });
  acts.appendChild(b1);
  acts.appendChild(b2);
  body.appendChild(acts);
  openSheet(node);
  return node;
}

function rowSwitch(title, sub, value, onChange) {
  var r = el('div', 'row');
  var mid = el('div', 'row-mid');
  mid.appendChild(el('div', 'row-title', title));
  mid.appendChild(el('div', 'row-sub', sub));
  r.appendChild(mid);
  var sw = el('button', 'kq-switch' + (value ? ' on' : ''));
  sw.type = 'button';
  on(sw, 'click', function () {
    var next = !sw.classList.contains('on');
    if (next) sw.classList.add('on');
    else sw.classList.remove('on');
    onChange(next);
  });
  r.appendChild(sw);
  return r;
}
