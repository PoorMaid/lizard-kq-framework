import { $, el, clear, on, press } from './kit/dom.js';
import * as kq from './kit/kq.js';
import { toast, menu, confirmSheet, buildSheet, openSheet, closeSheet } from './kit/sheet.js';
import { bootApp } from './kit/boot.js';
import { repo, streak, dayKey } from './services/repo.js';
import { drawChart } from './services/chart.js';

async function boot() {
  bind();
  await repo.load();
  paint();
  window.addEventListener('resize', function () {
    drawChart($('#chart'), repo.weekStats(), repo.data.length);
  });
}

function bind() {
  on($('#btnAdd'), 'click', function () {
    openEdit(null);
  });
}

function paint() {
  var list = $('#list');
  clear(list);
  var today = dayKey(new Date());
  var days = repo.weekStats();
  var total = days.reduce(function (s, d) { return s + d.total; }, 0);
  $('#weekSum').textContent = '7 天共 ' + total + ' 次';

  if (!repo.data.length) {
    list.appendChild(el('div', 'kq-empty-sub', '还没有习惯，点右上角新建'));
  }
  repo.data.forEach(function (h) {
    var v = h.rec[today] || 0;
    var pct = Math.min(100, Math.round(v / h.goal * 100));
    var item = el('div', 'habit-item');
    var head = el('div', 'habit-head');
    head.appendChild(el('div', 'habit-icon', h.icon || '⭐'));
    var mid = el('div', 'habit-mid');
    mid.appendChild(el('div', 'habit-name', h.name));
    mid.appendChild(el('div', 'habit-meta', '今日 ' + v + ' / ' + h.goal + ' ' + h.unit + ' · 连续 ' + streak(h) + ' 天'));
    head.appendChild(mid);
    var add = el('button', 'btn sm', '＋1');
    add.type = 'button';
    head.appendChild(add);
    item.appendChild(head);

    var bar = el('div', 'habit-bar');
    var fill = el('i');
    fill.style.width = pct + '%';
    fill.style.background = 'linear-gradient(90deg,' + h.color + ',#5ee6c8)';
    bar.appendChild(fill);
    item.appendChild(bar);

    on(add, 'click', function (e) {
      e.stopPropagation();
      repo.addOne(h.id);
      kq.vibrate(18);
      if ((h.rec[today] || 0) === h.goal) toast('今日目标达成 🎉');
      paint();
    });
    press(item, 480, function () {
      menu('习惯', [
        { label: '编辑', value: 'edit' },
        { label: '删除', value: 'del', danger: true }
      ]).then(function (v) {
        if (v === 'edit') openEdit(h);
        if (v === 'del') removeHabit(h);
      });
    });
    list.appendChild(item);
  });

  drawChart($('#chart'), days, repo.data.length);
}

function removeHabit(h) {
  confirmSheet({ title: '删除这个习惯？', text: '历史打卡记录也会一起删除。', ok: '删除', danger: true }).then(function (yes) {
    if (!yes) return;
    repo.remove(h.id);
    paint();
    toast('已删除');
  });
}

function openEdit(h) {
  var node = buildSheet();
  var body = node.querySelector('.kq-sheet-body');
  body.appendChild(el('div', 'kq-confirm-title', h ? '编辑习惯' : '新建习惯'));

  var name = el('input', 'kq-input');
  name.placeholder = '习惯名称，如 早睡';
  name.value = h ? h.name : '';
  var f1 = el('div', 'edit-field');
  f1.appendChild(name);
  body.appendChild(f1);

  var row = el('div', 'edit-row');
  var icon = el('input', 'kq-input');
  icon.placeholder = '图标 emoji';
  icon.value = h ? (h.icon || '') : '✅';
  var goal = el('input', 'kq-input');
  goal.type = 'number';
  goal.placeholder = '每日目标';
  goal.value = h ? h.goal : 1;
  row.appendChild(icon);
  row.appendChild(goal);
  var f2 = el('div', 'edit-field');
  f2.appendChild(row);
  body.appendChild(f2);

  var unit = el('input', 'kq-input');
  unit.placeholder = '单位，如 杯 / 次 / 分钟';
  unit.value = h ? h.unit : '次';
  var f3 = el('div', 'edit-field');
  f3.appendChild(unit);
  body.appendChild(f3);

  var actions = el('div', 'kq-confirm-row');
  var no = el('button', 'kq-btn ghost', '取消');
  var yes = el('button', 'kq-btn', '保存');
  no.type = yes.type = 'button';
  actions.appendChild(no);
  if (h) {
    var del = el('button', 'kq-btn danger', '删除');
    del.type = 'button';
    actions.insertBefore(del, yes);
    on(del, 'click', function () {
      closeSheet(node);
      setTimeout(function () { if (node.parentNode) node.parentNode.removeChild(node); }, 240);
      removeHabit(h);
    });
  }
  actions.appendChild(yes);
  body.appendChild(actions);

  on(no, 'click', finish);
  on(yes, 'click', function () {
    var n = name.value.trim();
    if (!n) { toast('填个名称'); return; }
    var g = Math.max(1, parseInt(goal.value, 10) || 1);
    var u = unit.value.trim() || '次';
    var ic = icon.value.trim() || '✅';
    if (h) repo.update(h.id, { name: n, goal: g, unit: u, icon: ic });
    else repo.add({ name: n, goal: g, unit: u, icon: ic });
    finish();
    paint();
    toast('已保存');
  });
  on(node, 'click', function (e) {
    if (e.target === node) finish();
  });

  function finish() {
    closeSheet(node);
    setTimeout(function () { if (node.parentNode) node.parentNode.removeChild(node); }, 240);
  }

  openSheet(node);
}

bootApp(boot);
