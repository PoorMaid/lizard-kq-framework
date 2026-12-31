import { el, on, clear } from '../kit/dom.js';
import { buildSheet, openSheet, closeSheet, toast } from '../kit/sheet.js';
import { cats, catOf, parseAmount, repo, money } from '../services/repo.js';
import { fmtDay } from '../kit/fmt.js';

export function open(rec, onSaved) {
  var editing = !!rec;
  var draft = rec ? JSON.parse(JSON.stringify(rec)) : { type: 'out', amount: 0, cat: 'food', note: '', at: Date.now() };
  var node = buildSheet('kq-edit');
  var body = node.querySelector('.kq-sheet-body');

  body.appendChild(el('div', 'kq-confirm-title', editing ? '编辑记录' : '记一笔'));

  var seg = el('div', 'kq-seg');
  [['out', '支出'], ['in', '收入']].forEach(function (x) {
    var b = el('button', 'kq-seg-item' + (draft.type === x[0] ? ' on' : ''), x[1]);
    b.type = 'button';
    on(b, 'click', function () {
      draft.type = x[0];
      draft.cat = cats(draft.type)[0].key;
      Array.prototype.forEach.call(seg.children, function (c) {
        c.classList.remove('on');
      });
      b.classList.add('on');
      paintCats();
    });
    seg.appendChild(b);
  });
  body.appendChild(seg);

  var amt = el('input', 'kq-input');
  amt.type = 'text';
  amt.setAttribute('inputmode', 'decimal');
  amt.placeholder = '0.00';
  amt.style.fontSize = '26px';
  amt.style.fontWeight = '700';
  amt.style.height = '58px';
  amt.style.marginTop = '12px';
  amt.value = draft.amount ? (draft.amount / 100).toFixed(2).replace(/\.00$/, '') : '';
  on(amt, 'input', function () {
    draft.amount = parseAmount(amt.value);
  });
  body.appendChild(amt);

  var quick = el('div', 'quick');
  [10, 20, 50, 100].forEach(function (n) {
    var b = el('button', 'kq-chip', '+' + n);
    b.type = 'button';
    on(b, 'click', function () {
      draft.amount = (draft.amount || 0) + n * 100;
      amt.value = (draft.amount / 100).toFixed(2).replace(/\.00$/, '');
    });
    quick.appendChild(b);
  });
  body.appendChild(quick);

  body.appendChild(el('div', 'kq-field-label', '分类'));
  var catBox = el('div');
  catBox.style.display = 'flex';
  catBox.style.flexWrap = 'wrap';
  body.appendChild(catBox);

  function paintCats() {
    clear(catBox);
    cats(draft.type).forEach(function (c) {
      var b = el('button', 'kq-chip' + (draft.cat === c.key ? ' on' : ''), c.name);
      b.type = 'button';
      on(b, 'click', function () {
        draft.cat = c.key;
        Array.prototype.forEach.call(catBox.children, function (x) {
          x.classList.remove('on');
        });
        b.classList.add('on');
      });
      catBox.appendChild(b);
    });
  }
  paintCats();

  var note = el('input', 'kq-input');
  note.placeholder = '备注（可选）';
  note.value = draft.note || '';
  note.maxLength = 60;
  on(note, 'input', function () {
    draft.note = note.value;
  });
  var noteWrap = el('div');
  noteWrap.style.marginTop = '12px';
  noteWrap.appendChild(note);
  body.appendChild(noteWrap);

  var date = el('input', 'kq-input');
  date.type = 'date';
  date.value = fmtDay(draft.at);
  on(date, 'change', function () {
    var parts = date.value.split('-');
    if (parts.length === 3) {
      var old = new Date(draft.at);
      draft.at = new Date(Number(parts[0]), Number(parts[1]) - 1, Number(parts[2]), old.getHours(), old.getMinutes()).getTime();
    }
  });
  var dateWrap = el('div');
  dateWrap.style.marginTop = '10px';
  dateWrap.appendChild(date);
  body.appendChild(dateWrap);

  var err = el('div', 'kq-hint');
  err.style.color = '#ff9db0';
  body.appendChild(err);

  var row = el('div', 'kq-confirm-row');
  var bNo = el('button', 'btn ghost', '取消');
  var bOk = el('button', 'btn', editing ? '保存' : '记下');
  bNo.type = bOk.type = 'button';
  on(bNo, 'click', function () {
    finish(null);
  });
  on(bOk, 'click', function () {
    if (!draft.amount || draft.amount <= 0) {
      err.textContent = '金额要大于 0';
      amt.focus();
      return;
    }
    if (!draft.cat) draft.cat = cats(draft.type)[0].key;
    draft.note = String(draft.note || '').trim().slice(0, 60);
    finish(draft);
  });
  row.appendChild(bNo);
  row.appendChild(bOk);
  body.appendChild(row);

  function finish(v) {
    closeSheet(node);
    setTimeout(function () {
      if (node.parentNode) node.parentNode.removeChild(node);
    }, 220);
    if (v) onSaved(v, editing);
  }

  openSheet(node);
  setTimeout(function () {
    amt.focus();
  }, 280);
  return node;
}

export function confirmDelete(rec) {
  var node = buildSheet();
  var body = node.querySelector('.kq-sheet-body');
  body.appendChild(el('div', 'kq-confirm-title', '删除这条记录？'));
  body.appendChild(el('div', 'kq-confirm-text', (rec.type === 'in' ? '收入 ' : '支出 ') + money(rec.amount) + ' · ' + catOf(rec.type, rec.cat).name + (rec.note ? ' · ' + rec.note : '')));
  var row = el('div', 'kq-confirm-row');
  var no = el('button', 'btn ghost', '取消');
  var yes = el('button', 'btn danger', '删除');
  no.type = yes.type = 'button';
  on(no, 'click', function () {
    closeSheet(node);
    setTimeout(function () {
      if (node.parentNode) node.parentNode.removeChild(node);
    }, 220);
  });
  on(yes, 'click', function () {
    repo.remove(rec.id);
    closeSheet(node);
    setTimeout(function () {
      if (node.parentNode) node.parentNode.removeChild(node);
    }, 220);
    toast('已删除');
  });
  row.appendChild(no);
  row.appendChild(yes);
  body.appendChild(row);
  openSheet(node);
}
