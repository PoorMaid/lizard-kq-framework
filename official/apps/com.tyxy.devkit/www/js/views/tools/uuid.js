import { head, copy } from './common.js';
import { el, on } from '../../kit/dom.js';
import { uuid4 } from '../../services/tools.js';

export var title = 'UUID';
export var desc = '批量生成 v4';

export function render(host) {
  head(host, 'UUID 生成', '点击任意一条即可复制');
  var card = el('div', 't-card');
  var bar = el('div', 't-ops');
  var chips = el('div', 't-chips');
  card.appendChild(chips);
  card.appendChild(bar);
  var list = el('div', 't-uuidlist');
  card.appendChild(list);
  host.appendChild(card);

  var count = 5;

  function paintChips() {
    chips.textContent = '';
    [1, 5, 10, 20].forEach(function (n) {
      var b = el('button', 't-chip' + (count === n ? ' on' : ''), n + ' 条');
      b.type = 'button';
      on(b, 'click', function () {
        count = n;
        paintChips();
        paintList();
      });
      chips.appendChild(b);
    });
  }

  function paintList() {
    list.textContent = '';
    var arr = [];
    for (var i = 0; i < count; i++) arr.push(uuid4());
    arr.forEach(function (u) {
      var r = el('div', 't-uuid');
      r.appendChild(el('span', 't-uuid-t', u));
      r.appendChild(el('span', 't-uuid-c', '复制'));
      on(r, 'click', function () {
        copy(u, '已复制 UUID');
      });
      list.appendChild(r);
    });
  }

  var again = el('button', 't-btn', '重新生成');
  var all = el('button', 't-btn', '复制全部');
  again.type = 'button';
  all.type = 'button';
  on(again, 'click', paintList);
  on(all, 'click', function () {
    var arr = [];
    for (var i = 0; i < count; i++) arr.push(uuid4());
    paintList();
    copy(arr.join('\n'), '已复制 ' + count + ' 条');
  });
  bar.appendChild(again);
  bar.appendChild(all);

  paintChips();
  paintList();
}
