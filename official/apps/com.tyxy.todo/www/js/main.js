import { $, $$, el, on, clear } from './kit/dom.js';
import * as kq from './kit/kq.js';
import { toast, menu, confirmSheet } from './kit/sheet.js';
import { repo } from './services/repo.js';
import * as listView from './views/list.js';
import * as statsView from './views/stats.js';
import * as editView from './views/edit.js';
import * as filterView from './views/filter.js';
import * as moreView from './views/more.js';
import { bootApp } from './kit/boot.js';

var state = {
  tab: 'list',
  mode: 'all',
  proj: '',
  kw: '',
  sort: 'smart'
};

var CHIPS = [
  { v: 'all', name: '全部' },
  { v: 'open', name: '未完成' },
  { v: 'today', name: '今天' },
  { v: 'late', name: '逾期' },
  { v: 'week', name: '本周' },
  { v: 'done', name: '已完成' }
];

async function boot() {
  bind();
  try {
    await repo.load();
  } catch (e) {
    toast(kq.errText(e));
  }
  paint();
}

function bind() {
  $$('#tabs .kq-seg-item').forEach(function (b) {
    on(b, 'click', function () {
      state.tab = b.getAttribute('data-tab');
      $$('#tabs .kq-seg-item').forEach(function (x) {
        if (x === b) x.classList.add('on');
        else x.classList.remove('on');
      });
      paint();
    });
  });
  on($('#btnFilter'), 'click', function () {
    filterView.open(state, function (f) {
      state.mode = f.mode;
      state.proj = f.proj;
      state.sort = f.sort;
      state.kw = f.kw;
      paint();
    });
  });
  on($('#btnMore'), 'click', function () {
    moreView.open(state, paint);
  });
  var fab = el('button', 'kq-fab', '＋ 任务');
  fab.type = 'button';
  on(fab, 'click', function () {
    editView.open(null, function () {
      if (state.tab !== 'list') {
        state.tab = 'list';
        $$('#tabs .kq-seg-item').forEach(function (x) {
          x.classList.toggle('on', x.getAttribute('data-tab') === 'list');
        });
      }
      paint();
    });
  });
  document.body.appendChild(fab);
}

function paint() {
  var host = $('#main');
  var chips = $('#chips');
  clear(host);
  clear(chips);
  $('#chips').style.display = state.tab === 'list' ? 'flex' : 'none';
  $('#btnFilter').textContent = (state.proj || state.kw || state.sort !== 'smart') ? '筛·' : '筛';

  var st = repo.stats();
  var sub = $('#sub');
  if (state.tab === 'stats') {
    $('#title').textContent = '统计';
    sub.textContent = '完成 ' + st.done + ' 项 · 未完成 ' + st.open + ' 项';
    statsView.render(host);
    return;
  }
  $('#title').textContent = state.proj ? state.proj : '待办清单';
  sub.textContent = st.open + ' 项未完成 · 今日 ' + st.today + ' · 逾期 ' + st.late;

  CHIPS.forEach(function (c) {
    var b = el('button', 'kq-chip' + (state.mode === c.v ? ' on' : ''), c.name);
    b.type = 'button';
    on(b, 'click', function () {
      state.mode = c.v;
      paint();
    });
    chips.appendChild(b);
  });

  if (st.total === 0) {
    var box = el('div', 'kq-empty');
    box.appendChild(el('div', 'kq-empty-title', '从一条小任务开始'));
    box.appendChild(el('div', 'kq-empty-sub', '点右下角「＋ 任务」，可以拆子任务、设截止、标优先级'));
    host.appendChild(box);
    return;
  }

  var items = repo.sort(repo.filter(state.mode, state.proj, state.kw), state.sort);
  listView.render(host, {
    items: items,
    emptyTitle: state.kw ? '没有匹配「' + state.kw + '」的任务' : '这个筛选下没有任务',
    emptySub: state.kw ? '换个关键词，或清空筛选' : '切换上面的快捷条件试试',
    onToggle: function (t) {
      repo.toggle(t.id);
      kq.vibrate(t.done ? 12 : 20).catch(function () {});
      paint();
      toast(t.done ? '完成「' + t.title + '」' : '已恢复为未完成');
    },
    onEdit: function (t) {
      editView.open(t, function () {
        paint();
      });
    },
    onLong: function (t) {
      menu(t.title || '任务', [
        { label: '编辑', value: 'edit' },
        { label: t.done ? '标为未完成' : '标为完成', value: 'toggle' },
        { label: '复制标题', value: 'copy' },
        { label: '删除', value: 'del', danger: true }
      ]).then(function (v) {
        if (v === 'edit') {
          editView.open(t, function () {
            paint();
          });
        } else if (v === 'toggle') {
          repo.toggle(t.id);
          paint();
        } else if (v === 'copy') {
          kq.clipSet(t.title).then(function () {
            toast('已复制');
          }).catch(function (e) {
            toast(kq.errText(e));
          });
        } else if (v === 'del') {
          confirmSheet({ title: '删除任务', text: '「' + (t.title || '未命名') + '」将被删除。', ok: '删除', danger: true }).then(function (yes) {
            if (!yes) return;
            repo.remove(t.id);
            paint();
            toast('已删除');
          });
        }
      });
    }
  });

  if (state.kw || state.proj || state.mode !== 'all') {
    var bar = el('div', 'fl-bar');
    var parts = [];
    if (state.mode !== 'all') {
      var m = CHIPS.filter(function (c) {
        return c.v === state.mode;
      })[0];
      if (m) parts.push(m.name);
    }
    if (state.proj) parts.push('项目 ' + state.proj);
    if (state.kw) parts.push('「' + state.kw + '」');
    bar.appendChild(el('span', 'fl-bar-t', parts.join(' · ')));
    var rm = el('button', 'fl-bar-x', '清除');
    rm.type = 'button';
    on(rm, 'click', function () {
      state.mode = 'all';
      state.proj = '';
      state.kw = '';
      paint();
    });
    bar.appendChild(rm);
    host.insertBefore(bar, host.firstChild);
  }
}

bootApp(boot);
