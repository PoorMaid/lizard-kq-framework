import { el, clear, on } from '../kit/dom.js';
import { esc, fmtTime } from '../kit/fmt.js';
import { repo, catOf, money } from '../services/repo.js';

export function render(host, list, actions) {
  clear(host);
  var t = repo.totals(list);
  var sum = el('div', 'sum');
  sum.innerHTML =
    '<div class="sum-item"><div class="sum-k">支出</div><div class="sum-v">' + money(t.out) + '</div></div>' +
    '<div class="sum-item"><div class="sum-k">收入</div><div class="sum-v" style="color:#37e6d0">' + money(t.inc) + '</div></div>' +
    '<div class="sum-item"><div class="sum-k">结余</div><div class="sum-v small" style="color:' + (t.net >= 0 ? '#e9f0fa' : '#ff8fa3') + '">' + money(t.net) + '</div></div>';
  host.appendChild(sum);

  var budget = Number(repo.cfg.get('budget', 0)) || 0;
  if (budget > 0) {
    var pct = Math.min(1, t.out / budget);
    var over = t.out > budget;
    var b = el('div', 'card budget');
    b.innerHTML = '<div class="row" style="border:0;padding:0;min-height:0"><div class="row-mid"><div class="row-title" style="font-size:13px">本月预算</div>' +
      '<div class="row-sub">已花 ' + money(t.out) + ' / ' + money(budget) + '</div></div>' +
      '<div class="row-right" style="color:' + (over ? '#ff6b8b' : '#37e6d0') + '">' + Math.round((t.out / budget) * 100) + '%</div></div>' +
      '<div class="meter' + (over ? ' danger' : pct > 0.85 ? ' warn' : '') + '"><i style="width:' + Math.round(pct * 100) + '%"></i></div>' +
      (over ? '<div class="kq-hint" style="color:#ff8fa3">已超出预算 ' + money(t.out - budget) + '</div>' : '');
    host.appendChild(b);
  }

  if (!list.length) {
    var e = el('div', 'kq-empty');
    e.innerHTML = '<div class="kq-empty-icon">◌</div><div class="kq-empty-title">这个月还没有记录</div><div class="kq-empty-sub">点右下角「记一笔」，两秒就能记完</div>';
    host.appendChild(e);
    return;
  }

  var days = repo.byDay(list);
  days.forEach(function (d) {
    var hd = el('div', 'day-hd');
    var label = d.key.slice(4, 6) + '-' + d.key.slice(6, 8);
    var wd = ['日', '一', '二', '三', '四', '五', '六'][new Date(d.at).getDay()];
    var right = (d.out ? '支出 ' + money(d.out) : '') + (d.in ? (d.out ? ' · ' : '') + '收入 ' + money(d.in) : '');
    hd.innerHTML = '<span>' + label + ' 周' + wd + '</span><span>' + right + '</span>';
    host.appendChild(hd);
    var box = el('div', 'kq-list');
    d.list.forEach(function (r) {
      var c = catOf(r.type, r.cat);
      var row = el('div', 'rec');
      row.innerHTML = '<div class="rec-ic" style="background:' + hexA(c.color, 0.14) + ';color:' + c.color + '">' + esc(c.name.slice(0, 1)) + '</div>' +
        '<div class="rec-mid"><div class="rec-t">' + esc(c.name) + (r.note ? ' · ' + esc(r.note) : '') + '</div>' +
        '<div class="rec-s">' + esc(fmtTime(r.at)) + '</div></div>' +
        '<div class="rec-v ' + (r.type === 'in' ? 'in' : 'out') + '">' + (r.type === 'in' ? '+' : '-') + money(r.amount) + '</div>';
      on(row, 'click', function () {
        actions.open(r);
      });
      box.appendChild(row);
    });
    host.appendChild(box);
  });
}

function hexA(hex, a) {
  var h = String(hex || '#8b9bb4').replace('#', '');
  if (h.length === 3) h = h[0] + h[0] + h[1] + h[1] + h[2] + h[2];
  var r = parseInt(h.slice(0, 2), 16);
  var g = parseInt(h.slice(2, 4), 16);
  var b = parseInt(h.slice(4, 6), 16);
  return 'rgba(' + r + ',' + g + ',' + b + ',' + a + ')';
}
