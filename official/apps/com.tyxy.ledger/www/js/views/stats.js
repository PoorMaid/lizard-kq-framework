import { el, clear } from '../kit/dom.js';
import { esc } from '../kit/fmt.js';
import { donut, hbars, bars } from '../kit/chart.js';
import { repo, money, ymLabel } from '../services/repo.js';

export function render(host, list, ym) {
  clear(host);
  var t = repo.totals(list);
  var byCat = repo.byCat(list, 'out');
  var sec = el('div', 'section-title');
  sec.innerHTML = '<b>' + ymLabel(ym) + '</b><span>' + list.length + ' 笔</span>';
  host.appendChild(sec);

  if (!list.length) {
    var e = el('div', 'kq-empty');
    e.innerHTML = '<div class="kq-empty-icon">◔</div><div class="kq-empty-title">这个月没有数据</div><div class="kq-empty-sub">记上几笔就能看到分类占比和趋势</div>';
    host.appendChild(e);
    return;
  }

  var card = el('div', 'card');
  var box = el('canvas', 'chart');
  card.appendChild(box);
  host.appendChild(card);
  donut(box, byCat.length ? byCat.map(function (x) {
    return { value: x.value, color: x.color };
  }) : [{ value: 1, color: 'rgba(255,255,255,0.1)' }], {
    center: money(t.out),
    centerSub: '总支出',
    thick: 20
  });

  var legend = el('div', 'legend');
  byCat.forEach(function (x) {
    var s = el('span');
    s.innerHTML = '<i style="background:' + x.color + '"></i>' + esc(x.name) + ' ' + Math.round((x.value / (t.out || 1)) * 100) + '%';
    legend.appendChild(s);
  });
  if (legend.children.length) host.appendChild(legend);

  if (byCat.length) {
    var s2 = el('div', 'section-title');
    s2.innerHTML = '<b>花在哪了</b><span>金额</span>';
    host.appendChild(s2);
    var c2 = el('canvas', 'chart');
    c2.style.height = Math.max(90, byCat.length * 34) + 'px';
    host.appendChild(c2);
    hbars(c2, byCat.slice(0, 8).map(function (x) {
      return { label: x.name, value: x.value, color: x.color, text: money(x.value) };
    }), { rowH: 34 });
  }

  var months = repo.lastMonths(6, ym);
  var s3 = el('div', 'section-title');
  s3.innerHTML = '<b>近 6 个月支出</b><span>' + money(months.reduce(function (a, b) {
    return a + b.out;
  }, 0)) + '</span>';
  host.appendChild(s3);
  var c3 = el('canvas', 'chart');
  host.appendChild(c3);
  bars(c3, months.map(function (m) {
    return { label: m.label, value: m.out, highlight: m.ym === ym, color: m.ym === ym ? '#37e6d0' : 'rgba(74,168,255,0.55)' };
  }), { height: 150 });

  var s4 = el('div', 'section-title');
  s4.innerHTML = '<b>平均每天</b>';
  host.appendChild(s4);
  var days = repo.byDay(list).length || 1;
  var avg = el('div', 'kq-list');
  avg.innerHTML = '<div class="kq-kv"><span class="kq-kv-k">有记录的天数</span><span class="kq-kv-v">' + days + ' 天</span></div>' +
    '<div class="kq-kv"><span class="kq-kv-k">日均支出</span><span class="kq-kv-v">' + money(Math.round(t.out / days)) + '</span></div>' +
    '<div class="kq-kv"><span class="kq-kv-k">单笔最高</span><span class="kq-kv-v">' + money(Math.max.apply(null, list.map(function (x) {
      return x.type === 'out' ? x.amount : 0;
    }))) + '</span></div>';
  host.appendChild(avg);
}
