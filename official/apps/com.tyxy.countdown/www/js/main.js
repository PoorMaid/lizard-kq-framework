import { $, el, clear, on } from './kit/dom.js';
import { toast, menu, confirmSheet, buildSheet, openSheet, closeSheet } from './kit/sheet.js';
import { bootApp } from './kit/boot.js';
import { repo } from './services/repo.js';

var KINDS = ['纪念日', '生日', '考试', '假期', '还款', '其他'];

function todayStr() {
  var d = new Date();
  var p = function (n) { return n < 10 ? '0' + n : '' + n; };
  return d.getFullYear() + '-' + p(d.getMonth() + 1) + '-' + p(d.getDate());
}

async function boot() {
  bind();
  await repo.load();
  paint();
}

function bind() {
  on($('#btnAdd'), 'click', function () {
    openAdd();
  });
}

function paint() {
  var host = $('#main');
  clear(host);
  var rows = repo.rows();
  $('#sub').textContent = repo.data.length + ' 个纪念日';
  if (!rows.length) {
    var box = el('div', 'kq-empty');
    box.appendChild(el('div', 'kq-empty-title', '还没有纪念日'));
    box.appendChild(el('div', 'kq-empty-sub', '点右上角 ＋ 添加生日、考试或假期'));
    host.appendChild(box);
    return;
  }
  var list = el('div', 'cd-list');
  rows.forEach(function (r) {
    list.appendChild(rowOf(r));
  });
  host.appendChild(list);
}

function colorOf(days) {
  if (days === 0) return '#ffd166';
  if (days > 0 && days <= 30) return '#ff9f6e';
  if (days > 0) return '#5ee6c8';
  return '#8fa0b5';
}

function rowOf(r) {
  var e = r.e;
  var d = r.days;
  var future = d > 0;
  var item = el('div', 'cd-item');
  var num = el('div', 'cd-num');
  var big = el('div', 'big', d === 0 ? '今天' : String(Math.abs(d)));
  big.style.color = colorOf(d);
  var unit = el('div', 'unit', d === 0 ? '' : (future ? '天后' : '天前'));
  num.appendChild(big);
  num.appendChild(unit);

  var mid = el('div', 'cd-mid');
  var name = el('div', 'cd-name', e.name);
  var meta = el('div', 'cd-meta', e.date);
  var kind = el('span', 'cd-kind', e.kind);
  if (e.yearly) meta.appendChild(document.createTextNode(' · 每年重复'));
  mid.appendChild(name);
  meta.appendChild(kind);
  mid.appendChild(meta);
  item.appendChild(num);
  item.appendChild(mid);

  on(item, 'click', function () {
    menu('纪念日', [
      { label: '删除', value: 'del', danger: true }
    ]).then(function (v) {
      if (v === 'del') removeEvent(e);
    });
  });
  return item;
}

function removeEvent(e) {
  confirmSheet({ title: '删除「' + e.name + '」？', ok: '删除', danger: true }).then(function (yes) {
    if (!yes) return;
    repo.remove(e.id);
    paint();
    toast('已删除');
  });
}

function openAdd() {
  var node = buildSheet();
  var body = node.querySelector('.kq-sheet-body');
  body.appendChild(el('div', 'kq-confirm-title', '添加纪念日'));

  var name = el('input', 'kq-input');
  name.placeholder = '名称，如 中考 / 妈妈生日';
  var f1 = el('div', 'edit-field');
  f1.appendChild(name);
  body.appendChild(f1);

  var date = el('input', 'kq-input');
  date.type = 'date';
  date.value = todayStr();
  var f2 = el('div', 'edit-field');
  f2.appendChild(date);
  body.appendChild(f2);

  var chips = el('div', 'type-chips');
  var kind = KINDS[0];
  var chipBtns = [];
  KINDS.forEach(function (k, i) {
    var b = el('button', 'kq-chip' + (i === 0 ? ' on' : ''), k);
    b.type = 'button';
    on(b, 'click', function () {
      kind = k;
      chipBtns.forEach(function (x) { x.classList.remove('on'); });
      b.classList.add('on');
    });
    chipBtns.push(b);
    chips.appendChild(b);
  });
  var f3 = el('div', 'edit-field');
  f3.appendChild(chips);
  body.appendChild(f3);

  var repeatLab = el('label', 'opt-row');
  var repeat = el('input');
  repeat.type = 'checkbox';
  repeatLab.appendChild(repeat);
  repeatLab.appendChild(document.createTextNode(' 每年重复（生日、周年）'));
  body.appendChild(repeatLab);

  var row = el('div', 'kq-confirm-row');
  var no = el('button', 'kq-btn ghost', '取消');
  var yes = el('button', 'kq-btn', '保存');
  no.type = yes.type = 'button';
  row.appendChild(no);
  row.appendChild(yes);
  body.appendChild(row);

  on(no, 'click', function () { finish(); });
  on(yes, 'click', function () {
    var n = name.value.trim();
    var d = date.value;
    if (!n || !d) { toast('名称和日期都要填'); return; }
    repo.add({ name: n, date: d, kind: kind, yearly: repeat.checked });
    finish();
    paint();
    toast('已保存');
  });
  on(node, 'click', function (e) {
    if (e.target === node) finish();
  });

  function finish() {
    closeSheet(node);
    setTimeout(function () {
      if (node.parentNode) node.parentNode.removeChild(node);
    }, 240);
  }

  openSheet(node);
}

bootApp(boot);
