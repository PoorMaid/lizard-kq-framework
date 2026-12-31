import { el, on, clear } from '../kit/dom.js';
import { buildSheet, openSheet, closeSheet } from '../kit/sheet.js';
import { repo } from '../services/repo.js';

var MODES = [
  { v: 'all', name: '全部' },
  { v: 'open', name: '未完成' },
  { v: 'today', name: '今天到期' },
  { v: 'late', name: '逾期' },
  { v: 'week', name: '本周' },
  { v: 'done', name: '已完成' }
];

var SORTS = [
  { v: 'smart', name: '智能排序' },
  { v: 'due', name: '按截止' },
  { v: 'pri', name: '按优先级' },
  { v: 'created', name: '按创建' },
  { v: 'title', name: '按标题' }
];

export function open(cur, onApply) {
  var form = { mode: cur.mode || 'all', proj: cur.proj || '', sort: cur.sort || 'smart', kw: cur.kw || '' };
  var node = buildSheet('kq-todo-filter');
  var body = node.querySelector('.kq-sheet-body');
  body.appendChild(el('div', 'fl-title', '筛选与排序'));

  body.appendChild(el('div', 'fl-k', '状态'));
  var modeBox = el('div', 'ed-chips');
  body.appendChild(modeBox);

  body.appendChild(el('div', 'fl-k', '项目'));
  var projBox = el('div', 'ed-chips');
  body.appendChild(projBox);

  body.appendChild(el('div', 'fl-k', '排序'));
  var sortBox = el('div', 'ed-chips');
  body.appendChild(sortBox);

  body.appendChild(el('div', 'fl-k', '关键词'));
  var kwIn = el('input', 'kq-input');
  kwIn.value = form.kw;
  kwIn.placeholder = '标题、备注、项目或子任务';
  body.appendChild(kwIn);

  var foot = el('div', 'ed-foot');
  var reset = el('button', 'kq-btn ghost', '重置');
  var ok = el('button', 'kq-btn', '应用');
  reset.type = 'button';
  ok.type = 'button';
  foot.appendChild(reset);
  foot.appendChild(ok);
  body.appendChild(foot);

  function paintMode() {
    clear(modeBox);
    MODES.forEach(function (m) {
      var b = el('button', 'ed-chip' + (form.mode === m.v ? ' on' : ''), m.name);
      b.type = 'button';
      on(b, 'click', function () {
        form.mode = m.v;
        paintMode();
      });
      modeBox.appendChild(b);
    });
  }

  function paintProj() {
    clear(projBox);
    var none = el('button', 'ed-chip' + (form.proj ? '' : ' on'), '全部项目');
    none.type = 'button';
    on(none, 'click', function () {
      form.proj = '';
      paintProj();
    });
    projBox.appendChild(none);
    repo.data.projects.forEach(function (p) {
      var b = el('button', 'ed-chip' + (form.proj === p ? ' on' : ''), p);
      b.type = 'button';
      on(b, 'click', function () {
        form.proj = p;
        paintProj();
      });
      projBox.appendChild(b);
    });
  }

  function paintSort() {
    clear(sortBox);
    SORTS.forEach(function (s) {
      var b = el('button', 'ed-chip' + (form.sort === s.v ? ' on' : ''), s.name);
      b.type = 'button';
      on(b, 'click', function () {
        form.sort = s.v;
        paintSort();
      });
      sortBox.appendChild(b);
    });
  }

  paintMode();
  paintProj();
  paintSort();
  openSheet(node);

  function close() {
    closeSheet(node);
    setTimeout(function () {
      if (node.parentNode) node.parentNode.removeChild(node);
    }, 240);
  }

  on(reset, 'click', function () {
    form.mode = 'all';
    form.proj = '';
    form.sort = 'smart';
    form.kw = '';
    kwIn.value = '';
    paintMode();
    paintProj();
    paintSort();
  });

  on(ok, 'click', function () {
    form.kw = String(kwIn.value || '').trim();
    close();
    if (onApply) onApply(form);
  });

  on(node, 'click', function (e) {
    if (e.target === node) close();
  });
}
