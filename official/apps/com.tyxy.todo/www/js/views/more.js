import { el, on, clear } from '../kit/dom.js';
import * as kq from '../kit/kq.js';
import { menu, toast, confirmSheet, buildSheet, openSheet, closeSheet } from '../kit/sheet.js';
import { repo } from '../services/repo.js';

function stamp() {
  var d = new Date();
  function p(n) {
    return n < 10 ? '0' + n : '' + n;
  }
  return '' + d.getFullYear() + p(d.getMonth() + 1) + p(d.getDate()) + '-' + p(d.getHours()) + p(d.getMinutes());
}

export async function exportText(state) {
  var text = repo.buildText(state.mode, state.proj, state.kw);
  var dir = 'Download/待办清单';
  var name = '待办-' + stamp() + '.txt';
  try {
    var saved = await kq.exportTextSafe(dir, name, text);
    await repo.flush();
    toast('已导出到 ' + saved.where);
    return saved.where;
  } catch (e2) {
    toast('导出失败：' + kq.errText(e2));
    return null;
  }
}

export function open(state, onDone) {
  var st = repo.stats();
  menu('更多', [
    { label: '导出为文本', value: 'export', note: '写入 Download/待办清单' },
    { label: '复制全文', value: 'copy' },
    { label: '清理已完成', value: 'clean', note: st.done + ' 项' },
    { label: '项目管理', value: 'proj', note: repo.data.projects.length + ' 个' },
    { label: '重新读取', value: 'reload' },
    { label: '关于', value: 'about' }
  ]).then(function (v) {
    if (!v) return;
    if (v === 'export') {
      exportText(state).then(function (p) {
        if (p && onDone) onDone();
      });
      return;
    }
    if (v === 'copy') {
      var text = repo.buildText(state.mode, state.proj, state.kw);
      kq.clipSet(text).then(function () {
        toast('清单已复制，共 ' + text.length + ' 字');
      }).catch(function (e) {
        toast(kq.errText(e));
      });
      return;
    }
    if (v === 'clean') {
      if (!st.done) {
        toast('还没有已完成的任务');
        return;
      }
      confirmSheet({ title: '清理已完成', text: '将删除 ' + st.done + ' 项已完成任务，不可恢复。', ok: '清理', danger: true }).then(function (yes) {
        if (!yes) return;
        repo.data.tasks = repo.data.tasks.filter(function (t) {
          return !t.done;
        });
        repo.save();
        if (onDone) onDone();
        toast('已清理 ' + st.done + ' 项');
      });
      return;
    }
    if (v === 'proj') {
      openProjects(onDone);
      return;
    }
    if (v === 'reload') {
      repo.load().then(function () {
        if (onDone) onDone();
        toast('已重新读取');
      });
      return;
    }
    if (v === 'about') {
      kq.info().then(function (info) {
        menu('待办清单 ' + (info.version || '1.0.0'), [
          { label: '田园蜥蜴工作室', value: null },
          { label: '快程序框架 kqp/1', value: null },
          { label: '数据存于应用私有目录 todo.json', value: null }
        ]);
      });
    }
  });
}

function openProjects(onDone) {
  var node = buildSheet('kq-todo-proj');
  var body = node.querySelector('.kq-sheet-body');
  body.appendChild(el('div', 'fl-title', '项目管理'));
  var list = el('div', 'pj-manage');
  body.appendChild(list);
  var foot = el('div', 'ed-foot');
  var add = el('button', 'kq-btn', '新建项目');
  add.type = 'button';
  foot.appendChild(add);
  body.appendChild(foot);
  openSheet(node);

  function close() {
    closeSheet(node);
    setTimeout(function () {
      if (node.parentNode) node.parentNode.removeChild(node);
    }, 240);
  }

  function paint() {
    clear(list);
    if (!repo.data.projects.length) {
      list.appendChild(el('div', 'ed-empty', '还没有项目'));
      return;
    }
    repo.data.projects.forEach(function (p) {
      var n = repo.data.tasks.filter(function (t) {
        return t.proj === p;
      }).length;
      var r = el('div', 'pj-mrow');
      r.appendChild(el('span', 'pj-mname', p));
      r.appendChild(el('span', 'pj-mn', n + ' 项'));
      var x = el('button', 'pj-mx', '删除');
      x.type = 'button';
      on(x, 'click', function () {
        confirmSheet({ title: '删除项目', text: '「' + p + '」会被移除，其下任务改为未归类。', ok: '删除', danger: true }).then(function (yes) {
          if (!yes) return;
          repo.removeProj(p);
          paint();
          if (onDone) onDone();
        });
      });
      r.appendChild(x);
      list.appendChild(r);
    });
  }

  on(add, 'click', function () {
    var inp = el('input', 'kq-input');
    inp.placeholder = '项目名称，回车创建';
    inp.maxLength = 12;
    list.appendChild(inp);
    inp.focus();
    function submit() {
      var v = String(inp.value || '').trim();
      if (!v) return;
      if (repo.addProj(v)) {
        paint();
        if (onDone) onDone();
        toast('已创建 ' + v);
      } else {
        toast('项目已存在');
      }
    }
    on(inp, 'keydown', function (e) {
      if (e.key === 'Enter') {
        e.preventDefault();
        submit();
      }
    });
  });

  paint();
}
