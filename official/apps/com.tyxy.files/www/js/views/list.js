import { el, on, press } from '../kit/dom.js';
import { fmtSize, fmtTime, baseName } from '../kit/fmt.js';
import { TYPE } from '../services/fs.js';

export function quick(host, roots, onPick) {
  var box = el('div', 'quick');
  roots.forEach(function (r) {
    var b = el('div', 'qk');
    b.appendChild(el('div', 'qk-ic', r.icon));
    b.appendChild(el('div', 'qk-t', r.name));
    on(b, 'click', function () {
      onPick(r.path);
    });
    box.appendChild(b);
  });
  host.appendChild(box);
}

function nameNode(name, kw) {
  var box = el('div', 'f-name');
  if (!kw) {
    box.textContent = name;
    return box;
  }
  var low = name.toLowerCase();
  var k = String(kw).toLowerCase();
  var from = 0;
  var hit = low.indexOf(k, from);
  if (hit < 0) {
    box.textContent = name;
    return box;
  }
  while (hit >= 0) {
    if (hit > from) box.appendChild(document.createTextNode(name.slice(from, hit)));
    box.appendChild(el('span', 'search-hit', name.slice(hit, hit + k.length)));
    from = hit + k.length;
    hit = low.indexOf(k, from);
  }
  if (from < name.length) box.appendChild(document.createTextNode(name.slice(from)));
  return box;
}

export function render(host, ctx) {
  var items = ctx.items || [];
  if (!items.length) {
    var box = el('div', 'kq-empty');
    box.appendChild(el('div', 'kq-empty-title', ctx.emptyTitle || '这个目录是空的'));
    box.appendChild(el('div', 'kq-empty-sub', ctx.emptySub || '可以新建文件夹，或返回上一级'));
    host.appendChild(box);
    return;
  }
  var card = el('div', 'card');
  items.forEach(function (it) {
    var row = el('div', 'f-row');
    if (ctx.selMode) {
      var chk = el('div', 'f-check' + (ctx.selected.has(it.path) ? ' on' : ''), '✓');
      row.appendChild(chk);
    }
    var t = TYPE[it.type] || TYPE.other;
    row.appendChild(el('div', 'f-ic ' + t.cls, t.ch));
    var mid = el('div', 'f-mid');
    mid.appendChild(nameNode(it.name, ctx.kw));
    var sub = it.dir ? (t.name + ' · ' + fmtTime(it.time)) : (fmtSize(it.size) + ' · ' + fmtTime(it.time));
    mid.appendChild(el('div', 'f-sub', sub));
    row.appendChild(mid);
    row.appendChild(el('div', 'f-tail', it.dir ? '›' : ''));
    on(row, 'click', function () {
      if (ctx.selMode) ctx.onToggle(it);
      else ctx.onOpen(it);
    });
    press(row, 480, function () {
      ctx.onLong(it);
    });
    card.appendChild(row);
  });
  host.appendChild(card);
  if (ctx.selMode) host.appendChild(el('div', 'kq-hint', '点条目勾选，底部可批量删除或复制路径'));
}

export function label(item) {
  return item.dir ? item.name : item.name;
}

export function shortPath(p) {
  if (!p) return '内部存储';
  return baseName(p);
}
