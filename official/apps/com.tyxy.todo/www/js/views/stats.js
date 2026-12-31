import { el } from '../kit/dom.js';
import { donut, bars, PALETTE } from '../kit/chart.js';
import { repo, PRI, priOf } from '../services/repo.js';

export function render(host) {
  var st = repo.stats();
  var top = el('div', 'st-top');
  var left = el('div', 'st-ring');
  var cv = el('canvas', 'st-canvas');
  left.appendChild(cv);
  top.appendChild(left);
  var right = el('div', 'st-nums');
  [
    { k: '总任务', v: st.total },
    { k: '未完成', v: st.open },
    { k: '已完成', v: st.done },
    { k: '今日到期', v: st.today }
  ].forEach(function (x) {
    var r = el('div', 'st-num');
    r.appendChild(el('span', 'st-num-k', x.k));
    r.appendChild(el('span', 'st-num-v', String(x.v)));
    right.appendChild(r);
  });
  top.appendChild(right);
  host.appendChild(top);

  var box = el('div', 'card st-card');
  box.appendChild(el('div', 'st-h', '近 7 天完成'));
  var bc = el('canvas', 'st-bars');
  box.appendChild(bc);
  host.appendChild(box);

  var st2 = repo.stats();
  var week = st2.last7.reduce(function (a, b) {
    return a + b.n;
  }, 0);
  box.appendChild(el('div', 'st-hint', '本周共完成 ' + week + ' 项' + (week ? '，保持住' : '，先做一件小的也能启动')));

  var pj = el('div', 'card st-card');
  pj.appendChild(el('div', 'st-h', '项目分布'));
  var map = {};
  repo.data.tasks.forEach(function (t) {
    var k = t.proj || '未归类';
    map[k] = map[k] || { total: 0, open: 0 };
    map[k].total++;
    if (!t.done) map[k].open++;
  });
  var keys = Object.keys(map);
  if (!keys.length) {
    pj.appendChild(el('div', 'st-hint', '还没有任务，先加一条'));
  } else {
    keys.sort(function (a, b) {
      return map[b].total - map[a].total;
    });
    keys.forEach(function (k, i) {
      var row = el('div', 'pj-row');
      var dot = el('span', 'pj-dot');
      dot.style.background = PALETTE[i % PALETTE.length];
      row.appendChild(dot);
      row.appendChild(el('span', 'pj-name', k));
      row.appendChild(el('span', 'pj-n', map[k].open + ' 待办 / ' + map[k].total));
      var bar = el('div', 'pj-bar');
      var fill = el('div', 'pj-fill');
      fill.style.width = (map[k].total ? ((map[k].total - map[k].open) / map[k].total) * 100 : 0) + '%';
      bar.appendChild(fill);
      row.appendChild(bar);
      pj.appendChild(row);
    });
  }
  host.appendChild(pj);

  var pr = el('div', 'card st-card');
  pr.appendChild(el('div', 'st-h', '优先级'));
  PRI.forEach(function (p, i) {
    var n = repo.data.tasks.filter(function (t) {
      return t.pri === p.v && !t.done;
    }).length;
    var row = el('div', 'pj-row');
    var dot = el('span', 'pj-dot ' + p.cls);
    row.appendChild(dot);
    row.appendChild(el('span', 'pj-name', priOf(p.v).name + '（未完成）'));
    row.appendChild(el('span', 'pj-n', String(n)));
    pr.appendChild(row);
  });
  host.appendChild(pr);

  requestAnimationFrame(function () {
    donut(cv, [
      { value: st.done, color: '#37e6d0' },
      { value: Math.max(0, st.open), color: 'rgba(255,255,255,0.1)' }
    ], { height: 150, thickness: 16, center: Math.round(st.rate * 100) + '%', centerSub: '完成率', centerSize: 26 });
    bars(bc, st.last7.map(function (x) {
      var d = new Date(x.key * 86400000);
      var lab = (d.getUTCMonth() + 1) + '/' + d.getUTCDate();
      return { value: x.n, label: lab, highlight: x.key === st.last7[st.last7.length - 1].key };
    }), { height: 140, color: '#4aa8ff' });
  });
}
