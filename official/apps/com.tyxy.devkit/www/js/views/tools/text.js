import { head } from './common.js';
import { el, on } from '../../kit/dom.js';
import { textStats, lineOp } from '../../services/tools.js';

export var title = '文本';
export var desc = '统计与行处理';

export function render(host) {
  head(host, '文本统计', '实时统计字数、行数与字节，行处理可一键去重、排序');
  var card = el('div', 't-card');
  var ta = el('textarea', 'kq-input area');
  ta.placeholder = '粘贴或输入文本';
  card.appendChild(ta);
  var stats = el('div', 't-stats');
  card.appendChild(stats);
  var bar = el('div', 't-ops');
  [
    { k: '去空行', op: 'trim' },
    { k: '去重行', op: 'dedupe' },
    { k: '排序行', op: 'sort' },
    { k: '反转行', op: 'reverse' },
    { k: '合并一行', op: 'join' }
  ].forEach(function (x) {
    var b = el('button', 't-btn', x.k);
    b.type = 'button';
    on(b, 'click', function () {
      ta.value = lineOp(ta.value, x.op);
      paint();
    });
    bar.appendChild(b);
  });
  card.appendChild(bar);
  host.appendChild(card);

  function paint() {
    var s = textStats(ta.value);
    stats.textContent = '';
    [
      ['字符', s.chars],
      ['汉字', s.cn],
      ['英文词', s.words],
      ['行数', s.lines],
      ['字节', s.bytes]
    ].forEach(function (p) {
      var box = el('div', 't-stat');
      box.appendChild(el('div', 't-stat-v', String(p[1])));
      box.appendChild(el('div', 't-stat-k', p[0]));
      stats.appendChild(box);
    });
  }

  on(ta, 'input', paint);
  paint();
}
