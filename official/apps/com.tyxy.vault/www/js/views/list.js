import { el, clear, on } from '../kit/dom.js';
import { fmtTime, esc } from '../kit/fmt.js';
import { empty } from '../kit/ui.js';
import { items } from '../services/vault.js';

export function render(host, state, ctx) {
  clear(host);
  var list = items().slice();
  var q = (state.q || '').trim().toLowerCase();
  if (state.tag === 'fav') list = list.filter(function (x) {
    return x.fav;
  });
  else if (state.tag && state.tag !== 'all') list = list.filter(function (x) {
    return (x.tags || []).indexOf(state.tag) >= 0;
  });
  if (q) {
    list = list.filter(function (x) {
      return [x.title, x.user, x.url, x.note, (x.tags || []).join(' ')].join(' ').toLowerCase().indexOf(q) >= 0;
    });
  }
  list.sort(function (a, b) {
    if (!!b.fav !== !!a.fav) return b.fav ? 1 : -1;
    return (b.upd || b.at || 0) - (a.upd || a.at || 0);
  });

  if (!list.length) {
    if (q || (state.tag && state.tag !== 'all')) empty(host, '没有匹配的条目', '换个关键词或筛选项试试', { label: '清空筛选', icon: '⌕', onClick: ctx.clearFilter });
    else empty(host, '还没有保存任何账号', '点右下角新建第一条，数据只用主密码加密后存在本机', { label: '＋ 新建条目', icon: '✦', onClick: ctx.add });
    return;
  }

  var card = el('div', 'card');
  list.forEach(function (it) {
    var row = el('div', 'item');
    row.appendChild(el('div', 'item-ic', (it.title || '?').slice(0, 1).toUpperCase()));
    var mid = el('div', 'item-mid');
    var t = el('div', 'item-t', it.title || '未命名');
    if (it.fav) t.appendChild(el('span', 'star', '★'));
    mid.appendChild(t);
    var sub = [it.user, (it.tags || []).join(' · ')].filter(function (x) {
      return x;
    }).join(' · ') || '无账号';
    mid.appendChild(el('div', 'item-s', sub));
    row.appendChild(mid);
    row.appendChild(el('div', 'item-s', fmtTime(it.upd || it.at)));
    on(row, 'click', function () {
      ctx.open(it.id);
    });
    card.appendChild(row);
  });
  host.appendChild(card);
  var tip = el('div', 'kq-hint', '共 ' + list.length + ' 条 · 每条都可单独复制账号或密码');
  tip.style.textAlign = 'center';
  tip.style.margin = '14px 0 4px';
  host.appendChild(tip);
}
