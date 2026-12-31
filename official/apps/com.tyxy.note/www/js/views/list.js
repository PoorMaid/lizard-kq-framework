import { el, on, press } from '../kit/dom.js';
import { fmtDay } from '../kit/fmt.js';

export function render(host, ctx) {
  var items = ctx.items || [];
  if (!items.length) {
    var box = el('div', 'kq-empty');
    box.appendChild(el('div', 'kq-empty-title', ctx.emptyTitle || '没有笔记'));
    box.appendChild(el('div', 'kq-empty-sub', ctx.emptySub || '点右上角 ＋ 新建一条'));
    host.appendChild(box);
    return;
  }
  var card = el('div', 'card');
  items.forEach(function (n) {
    card.appendChild(rowOf(n, ctx));
  });
  host.appendChild(card);
}

function rowOf(n, ctx) {
  var row = el('div', 'note-card');
  var head = el('div', 'note-head');
  var title = el('div', 'note-title', (n.pin ? '📌 ' : '') + (n.title || '（无标题）'));
  var time = el('div', 'note-time', fmtDay(n.ts));
  head.appendChild(title);
  head.appendChild(time);
  row.appendChild(head);

  if (n.body) {
    row.appendChild(el('div', 'note-body', n.body));
  }
  if (n.tags.length) {
    var tags = el('div', 'note-tags');
    n.tags.forEach(function (t) {
      tags.appendChild(el('span', 'note-tag', t));
    });
    row.appendChild(tags);
  }
  on(row, 'click', function () {
    ctx.onEdit(n);
  });
  press(row, 480, function () {
    ctx.onLong(n);
  });
  return row;
}
