import { $, el, clear, on, debounce } from './kit/dom.js';
import * as kq from './kit/kq.js';
import { toast, menu, confirmSheet } from './kit/sheet.js';
import { bootApp } from './kit/boot.js';
import { repo } from './services/repo.js';
import * as listView from './views/list.js';
import { openEditor } from './views/edit.js';

var state = { q: '', tag: '' };

async function boot() {
  bind();
  await repo.load();
  paint();
  intake();
}

function intake() {
  try {
    var a = window.kq && typeof window.kq.args === 'function' ? window.kq.args() : null;
    if (!a) return;
    var t = String(a.data || a.arg || '').trim();
    if (!t) return;
    if (t.length > 20000) t = t.slice(0, 20000);
    var first = t.split('\n')[0].slice(0, 40);
    var n = repo.add({ title: first, body: t });
    toast('已收下外部内容');
    editNote(n);
  } catch (e) {
  }
}

function bind() {
  on($('#btnNew'), 'click', function () {
    var n = repo.add({});
    editNote(n);
  });
}

function paint() {
  var host = $('#main');
  clear(host);
  paintChips();

  var items = repo.list(state.q, state.tag);
  var sub = $('#sub');
  if (sub) sub.textContent = repo.all().length + ' 条笔记 · 命中 ' + items.length + ' 条';

  var searchRow = el('div', 'search-row');
  var search = el('input', 'kq-input');
  search.placeholder = '搜索标题、正文或标签…';
  search.value = state.q;
  on(search, 'input', debounce(function () {
    state.q = search.value.trim();
    repaintList();
  }, 180));
  searchRow.appendChild(search);
  host.appendChild(searchRow);

  listView.render(host, { items: items, onEdit: editNote, onLong: longNote });
}

function repaintList() {
  var host = $('#main');
  var items = repo.list(state.q, state.tag);
  var sub = $('#sub');
  if (sub) sub.textContent = repo.all().length + ' 条笔记 · 命中 ' + items.length + ' 条';
  host.querySelectorAll('.card, .kq-empty').forEach(function (c) { c.remove(); });
  listView.render(host, { items: items, onEdit: editNote, onLong: longNote });
}

function paintChips() {
  var box = $('#chips');
  clear(box);
  var mk = function (label, value) {
    var b = el('button', 'kq-chip' + (state.tag === value ? ' on' : ''), label);
    b.type = 'button';
    on(b, 'click', function () {
      state.tag = value;
      paint();
    });
    box.appendChild(b);
  };
  mk('全部', '');
  repo.allTags().forEach(function (t) {
    mk(t, t);
  });
}

function editNote(note) {
  openEditor({
    note: note,
    onSave: function () {
      repo.saveSoon();
      paint();
    },
    onTogglePin: function (note) {
      repo.togglePin(note.id);
      paint();
    },
    onCopy: copyNote,
    onDelete: function (note, done) {
      confirmSheet({ title: '删除这条笔记？', text: '删除后无法恢复。', ok: '删除', danger: true }).then(function (yes) {
        if (!yes) return;
        repo.remove(note.id);
        paint();
        toast('已删除');
        done();
      });
    }
  });
}

function longNote(note) {
  menu('笔记操作', [
    { label: '复制内容', value: 'copy' },
    { label: note.pin ? '取消置顶' : '置顶', value: 'pin' },
    { label: '删除', value: 'del', danger: true }
  ]).then(function (v) {
    if (v === 'copy') copyNote(note);
    if (v === 'pin') {
      repo.togglePin(note.id);
      paint();
      toast(note.pin ? '已置顶' : '已取消置顶');
    }
    if (v === 'del') {
      confirmSheet({ title: '删除这条笔记？', text: '删除后无法恢复。', ok: '删除', danger: true }).then(function (yes) {
        if (!yes) return;
        repo.remove(note.id);
        paint();
        toast('已删除');
      });
    }
  });
}

function copyNote(note) {
  var text = (note.title ? note.title + '\n' : '') + note.body;
  kq.clipSet(text.trim()).then(function () {
    toast('已复制');
  }, function (e) {
    toast(kq.errText(e));
  });
}

bootApp(boot);
