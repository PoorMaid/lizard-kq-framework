import { el, on, press } from '../kit/dom.js';
import { fmtDue, dueState, priOf, dayNum, todayNum, weekEndNum } from '../services/repo.js';

export function render(host, ctx) {
  var items = ctx.items || [];
  if (!items.length) {
    var box = el('div', 'kq-empty');
    box.appendChild(el('div', 'kq-empty-title', ctx.emptyTitle || '这里空空的'));
    box.appendChild(el('div', 'kq-empty-sub', ctx.emptySub || '点右下角加一条任务'));
    host.appendChild(box);
    return;
  }
  var groups = groupOf(items);
  groups.forEach(function (g) {
    if (!g.items.length) return;
    var head = el('div', 'grp-head');
    head.appendChild(el('span', 'grp-name', g.name));
    head.appendChild(el('span', 'grp-n', String(g.items.length)));
    host.appendChild(head);
    var card = el('div', 'card');
    g.items.forEach(function (t) {
      card.appendChild(rowOf(t, ctx));
    });
    host.appendChild(card);
  });
}

function groupOf(items) {
  var t = todayNum();
  var g = [
    { name: '逾期', items: [] },
    { name: '今天', items: [] },
    { name: '本周', items: [] },
    { name: '之后', items: [] },
    { name: '无截止', items: [] },
    { name: '已完成', items: [] }
  ];
  items.forEach(function (x) {
    if (x.done) return g[5].items.push(x);
    if (!x.due) return g[4].items.push(x);
    var n = dayNum(x.due);
    if (n < t) return g[0].items.push(x);
    if (n === t) return g[1].items.push(x);
    if (n <= weekEndNum()) return g[2].items.push(x);
    return g[3].items.push(x);
  });
  return g;
}

function rowOf(t, ctx) {
  var row = el('div', 'td-row' + (t.done ? ' done' : '') + ' p' + priOf(t.pri).v);
  var chk = el('button', 'td-chk' + (t.done ? ' on' : ''), t.done ? '✓' : '');
  chk.type = 'button';
  on(chk, 'click', function (e) {
    e.stopPropagation();
    ctx.onToggle(t);
  });
  row.appendChild(chk);
  var mid = el('div', 'td-mid');
  var line = el('div', 'td-line');
  line.appendChild(el('div', 'td-title', t.title || '未命名'));
  if (t.pri > 0) line.appendChild(el('span', 'td-pri ' + priOf(t.pri).cls, priOf(t.pri).name));
  mid.appendChild(line);
  var bits = [];
  if (t.proj) bits.push(t.proj);
  if (t.subs.length) {
    var dn = t.subs.filter(function (s) {
      return s.done;
    }).length;
    bits.push('子项 ' + dn + '/' + t.subs.length);
  }
  if (t.due) bits.push(fmtDue(t.due, t.done));
  if (bits.length) {
    var sub = el('div', 'td-sub');
    if (t.proj) sub.appendChild(el('span', 'td-tag', t.proj));
    var rest = bits.slice(t.proj ? 1 : 0).join(' · ');
    if (rest) {
      var ds = dueState(t);
      sub.appendChild(el('span', 'td-meta' + (ds === 'late' ? ' late' : ds === 'today' ? ' now' : ''), rest));
    }
    mid.appendChild(sub);
  }
  row.appendChild(mid);
  row.appendChild(el('div', 'td-arrow', '›'));
  on(row, 'click', function () {
    ctx.onEdit(t);
  });
  press(row, 480, function () {
    ctx.onLong(t);
  });
  return row;
}
