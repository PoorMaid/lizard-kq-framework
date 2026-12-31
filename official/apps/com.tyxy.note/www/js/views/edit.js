import { el, on, debounce } from '../kit/dom.js';
import { buildSheet, openSheet, closeSheet } from '../kit/sheet.js';

export function openEditor(opts) {
  var note = opts.note;
  var node = buildSheet();
  var body = node.querySelector('.kq-sheet-body');

  var title = el('input', 'kq-input');
  title.placeholder = '标题';
  title.value = note.title || '';
  var tags = el('input', 'kq-input');
  tags.placeholder = '标签，用空格分隔';
  tags.value = note.tags.join(' ');
  var area = el('textarea', 'kq-input area');
  area.placeholder = '正文…';
  area.value = note.body || '';
  var saved = el('div', 'edit-saved', '自动保存');

  var f1 = el('div', 'edit-field');
  f1.appendChild(title);
  var f2 = el('div', 'edit-field');
  f2.appendChild(tags);
  var f3 = el('div', 'edit-field');
  f3.appendChild(area);

  body.appendChild(f1);
  body.appendChild(f2);
  body.appendChild(f3);
  body.appendChild(saved);

  var pinBtn = el('button', 'kq-btn ghost', note.pin ? '取消置顶' : '置顶');
  pinBtn.type = 'button';
  var copyBtn = el('button', 'kq-btn ghost', '复制');
  copyBtn.type = 'button';
  var delBtn = el('button', 'kq-btn danger', '删除');
  delBtn.type = 'button';
  var doneBtn = el('button', 'kq-btn', '完成');
  doneBtn.type = 'button';
  var actions = el('div', 'edit-actions');
  actions.appendChild(pinBtn);
  actions.appendChild(copyBtn);
  actions.appendChild(delBtn);
  actions.appendChild(doneBtn);
  body.appendChild(actions);

  var flush = debounce(function () {
    note.title = title.value.trim();
    note.tags = tags.value.split(/\s+/).filter(Boolean);
    note.body = area.value;
    note.ts = Date.now();
    opts.onSave(note);
    saved.textContent = '已保存 ' + new Date().toLocaleTimeString();
  }, 500);

  on(title, 'input', flush);
  on(tags, 'input', flush);
  on(area, 'input', flush);

  on(pinBtn, 'click', function () {
    opts.onTogglePin(note);
    pinBtn.textContent = note.pin ? '取消置顶' : '置顶';
  });
  on(copyBtn, 'click', function () {
    opts.onCopy(note);
  });
  on(delBtn, 'click', function () {
    opts.onDelete(note, function () {
      finish();
    });
  });
  on(doneBtn, 'click', function () {
    flush();
    finish();
  });
  on(node, 'click', function (e) {
    if (e.target === node) finish();
  });

  function finish() {
    flush();
    closeSheet(node);
    setTimeout(function () {
      if (node.parentNode) node.parentNode.removeChild(node);
    }, 240);
  }

  openSheet(node);
  setTimeout(function () {
    title.focus();
  }, 260);
}
