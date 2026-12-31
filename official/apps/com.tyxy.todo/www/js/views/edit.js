import { $, el, on, clear } from '../kit/dom.js';
import { buildSheet, openSheet, closeSheet, toast, confirmSheet, promptSheet } from '../kit/sheet.js';
import { PRI, repo, startOfDay, todayNum, dayNum, numToMs, priOf } from '../services/repo.js';

function pad(n) {
  return n < 10 ? '0' + n : '' + n;
}

function fmtDate(ms) {
  if (!ms) return '未设置';
  var d = new Date(ms);
  return d.getFullYear() + '-' + pad(d.getMonth() + 1) + '-' + pad(d.getDate());
}

export function open(task, onDone) {
  var isNew = !task;
  var form = {
    title: task ? task.title : '',
    note: task ? task.note || '' : '',
    proj: task ? task.proj || '' : '',
    pri: task ? task.pri || 0 : 0,
    due: task ? task.due || 0 : 0,
    subs: task ? task.subs.map(function (s) {
      return { id: s.id, title: s.title, done: s.done };
    }) : []
  };

  var node = buildSheet('kq-todo-edit');
  var body = node.querySelector('.kq-sheet-body');
  body.appendChild(el('div', 'ed-title', isNew ? '新建任务' : '编辑任务'));

  var titleIn = el('input', 'kq-input');
  titleIn.value = form.title;
  titleIn.placeholder = '要做什么？';
  titleIn.maxLength = 120;
  body.appendChild(titleIn);

  var noteIn = el('textarea', 'kq-input area');
  noteIn.value = form.note;
  noteIn.placeholder = '备注（可选）';
  noteIn.maxLength = 600;
  body.appendChild(noteIn);

  body.appendChild(el('div', 'ed-label', '项目'));
  var projBox = el('div', 'ed-chips');
  body.appendChild(projBox);

  body.appendChild(el('div', 'ed-label', '优先级'));
  var priBox = el('div', 'ed-chips');
  body.appendChild(priBox);

  body.appendChild(el('div', 'ed-label', '截止日期'));
  var dueRow = el('button', 'ed-due');
  dueRow.type = 'button';
  body.appendChild(dueRow);
  var calBox = el('div', 'ed-cal');
  calBox.style.display = 'none';
  body.appendChild(calBox);

  body.appendChild(el('div', 'ed-label', '子任务'));
  var subList = el('div', 'ed-subs');
  body.appendChild(subList);
  var subAdd = el('div', 'ed-subadd');
  var subIn = el('input', 'kq-input');
  subIn.placeholder = '拆一个子步骤，回车添加';
  subIn.maxLength = 80;
  var subBtn = el('button', 'ed-mini', '加');
  subBtn.type = 'button';
  subAdd.appendChild(subIn);
  subAdd.appendChild(subBtn);
  body.appendChild(subAdd);

  var foot = el('div', 'ed-foot');
  var del = el('button', 'kq-btn ghost danger', '删除');
  del.type = 'button';
  var save = el('button', 'kq-btn', isNew ? '添加任务' : '保存');
  save.type = 'button';
  foot.appendChild(del);
  foot.appendChild(save);
  body.appendChild(foot);
  if (isNew) del.style.display = 'none';

  function paintProj() {
    clear(projBox);
    var none = el('button', 'ed-chip' + (form.proj ? '' : ' on'), '无项目');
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
        form.proj = form.proj === p ? '' : p;
        paintProj();
      });
      projBox.appendChild(b);
    });
    var add = el('button', 'ed-chip plus', '＋ 项目');
    add.type = 'button';
    on(add, 'click', function () {
      promptSheet({ title: '新建项目', label: '项目名称', value: '', ok: '创建', maxlength: 12 }).then(function (name) {
        if (!name) return;
        if (repo.addProj(name)) {
          form.proj = String(name).trim();
          paintProj();
        } else {
          toast('项目已存在或名称为空');
        }
      });
    });
    projBox.appendChild(add);
  }

  function paintPri() {
    clear(priBox);
    PRI.forEach(function (p) {
      var b = el('button', 'ed-chip ' + p.cls + (form.pri === p.v ? ' on' : ''), p.name);
      b.type = 'button';
      on(b, 'click', function () {
        form.pri = p.v;
        paintPri();
      });
      priBox.appendChild(b);
    });
  }

  function paintDue() {
    clear(dueRow);
    dueRow.appendChild(el('span', 'ed-due-k', '日期'));
    dueRow.appendChild(el('span', 'ed-due-v' + (form.due ? ' on' : ''), fmtDate(form.due)));
    dueRow.appendChild(el('span', 'ed-due-x', form.due ? '清除' : '选择'));
    dueRow.onclick = function (e) {
      if (e.target === dueRow.querySelector('.ed-due-x') && form.due) {
        form.due = 0;
        paintDue();
        return;
      }
      toggleCal();
    };
  }

  function paintSubs() {
    clear(subList);
    if (!form.subs.length) {
      subList.appendChild(el('div', 'ed-empty', '还没有子任务'));
      return;
    }
    form.subs.forEach(function (s) {
      var r = el('div', 'ed-sub');
      var c = el('button', 'ed-sub-chk' + (s.done ? ' on' : ''), s.done ? '✓' : '');
      c.type = 'button';
      on(c, 'click', function () {
        s.done = !s.done;
        paintSubs();
      });
      r.appendChild(c);
      r.appendChild(el('span', 'ed-sub-t' + (s.done ? ' done' : ''), s.title));
      var x = el('button', 'ed-sub-x', '×');
      x.type = 'button';
      on(x, 'click', function () {
        form.subs = form.subs.filter(function (y) {
          return y !== s;
        });
        paintSubs();
      });
      r.appendChild(x);
      subList.appendChild(r);
    });
  }

  function addSub() {
    var v = String(subIn.value || '').trim();
    if (!v) return;
    form.subs.push({ id: 'n' + Date.now().toString(36) + form.subs.length, title: v, done: false });
    subIn.value = '';
    paintSubs();
  }

  on(subBtn, 'click', addSub);
  on(subIn, 'keydown', function (e) {
    if (e.key === 'Enter') {
      e.preventDefault();
      addSub();
    }
  });

  var calMonth = form.due ? new Date(form.due) : new Date();
  var calOpen = false;

  function toggleCal() {
    calOpen = !calOpen;
    calBox.style.display = calOpen ? 'block' : 'none';
    if (calOpen) paintCal();
  }

  function paintCal() {
    clear(calBox);
    var head = el('div', 'cal-head');
    var prev = el('button', 'cal-nav', '‹');
    var next = el('button', 'cal-nav', '›');
    prev.type = 'button';
    next.type = 'button';
    var label = el('div', 'cal-label', calMonth.getFullYear() + ' 年 ' + (calMonth.getMonth() + 1) + ' 月');
    on(prev, 'click', function () {
      calMonth = new Date(calMonth.getFullYear(), calMonth.getMonth() - 1, 1);
      paintCal();
    });
    on(next, 'click', function () {
      calMonth = new Date(calMonth.getFullYear(), calMonth.getMonth() + 1, 1);
      paintCal();
    });
    head.appendChild(prev);
    head.appendChild(label);
    head.appendChild(next);
    calBox.appendChild(head);

    var week = el('div', 'cal-week');
    ['一', '二', '三', '四', '五', '六', '日'].forEach(function (w) {
      week.appendChild(el('span', 'cal-w', w));
    });
    calBox.appendChild(week);

    var grid = el('div', 'cal-grid');
    var y = calMonth.getFullYear();
    var m = calMonth.getMonth();
    var first = new Date(y, m, 1);
    var startGap = (first.getDay() + 6) % 7;
    var days = new Date(y, m + 1, 0).getDate();
    var i;
    for (i = 0; i < startGap; i++) grid.appendChild(el('span', 'cal-d blank', ''));
    var t = todayNum();
    for (i = 1; i <= days; i++) {
      var ts = startOfDay(new Date(y, m, i).getTime());
      var sel = form.due && dayNum(form.due) === dayNum(ts);
      var b = el('button', 'cal-d' + (sel ? ' sel' : '') + (dayNum(ts) === t ? ' today' : ''), String(i));
      b.type = 'button';
      (function (val) {
        on(b, 'click', function () {
          form.due = val;
          paintDue();
          calOpen = false;
          calBox.style.display = 'none';
        });
      })(ts);
      grid.appendChild(b);
    }
    calBox.appendChild(grid);

    var quick = el('div', 'cal-quick');
    [
      { k: '今天', v: todayNum() },
      { k: '明天', v: todayNum() + 1 },
      { k: '本周末', v: todayNum() + (7 - new Date().getDay()) % 7 },
      { k: '下周', v: todayNum() + 7 }
    ].forEach(function (q) {
      var b = el('button', 'cal-q', q.k);
      b.type = 'button';
      on(b, 'click', function () {
        form.due = numToMs(q.v);
        paintDue();
        calOpen = false;
        calBox.style.display = 'none';
      });
      quick.appendChild(b);
    });
    calBox.appendChild(quick);
  }

  paintProj();
  paintPri();
  paintDue();
  paintSubs();
  openSheet(node);

  function close() {
    closeSheet(node);
    setTimeout(function () {
      if (node.parentNode) node.parentNode.removeChild(node);
    }, 240);
  }

  on(del, 'click', function () {
    confirmSheet({ title: '删除任务', text: '「' + (task.title || '未命名') + '」将被删除，确认继续？', ok: '删除', danger: true }).then(function (yes) {
      if (!yes) return;
      repo.remove(task.id);
      close();
      if (onDone) onDone('removed');
      toast('已删除');
    });
  });

  on(save, 'click', function () {
    var title = String(titleIn.value || '').trim();
    if (!title) {
      toast('先写个标题');
      titleIn.focus();
      return;
    }
    form.title = title;
    form.note = String(noteIn.value || '').trim();
    if (isNew) {
      var t = repo.add({
        title: form.title,
        note: form.note,
        proj: form.proj,
        pri: form.pri,
        due: form.due,
        subs: form.subs
      });
      close();
      if (onDone) onDone(t);
      toast('已添加');
      return;
    }
    var changed = task.subs.length !== form.subs.length;
    repo.update(task.id, {
      title: form.title,
      note: form.note,
      proj: form.proj,
      pri: form.pri,
      due: form.due,
      subs: form.subs
    });
    close();
    if (onDone) onDone('saved');
    toast(changed ? '已保存子任务变更' : '已保存');
  });
}

export { fmtDate };
