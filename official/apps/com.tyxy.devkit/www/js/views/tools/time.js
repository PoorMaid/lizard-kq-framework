import { head, kvRow, copy } from './common.js';
import { el, on } from '../../kit/dom.js';
import { tsParse, tsParts } from '../../services/tools.js';

export var title = '时间戳';
export var desc = '秒、毫秒与日期互转';

export function render(host) {
  head(host, '时间戳转换', '支持 10 位秒、13 位毫秒，也支持 2026-10-10 12:30 这类日期串');
  var card = el('div', 't-card');
  var inp = el('input', 'kq-input');
  inp.placeholder = '1770000000 或 2026-10-10 12:30';
  inp.value = String(Math.floor(Date.now() / 1000));
  card.appendChild(inp);
  var bar = el('div', 't-ops');
  var now = el('button', 't-btn', '当前时间');
  var run = el('button', 't-btn', '解析');
  bar.appendChild(now);
  bar.appendChild(run);
  card.appendChild(bar);
  var out = el('div', 't-kvbox');
  card.appendChild(out);
  host.appendChild(card);

  function paint() {
    out.textContent = '';
    var p = tsParse(inp.value);
    if (!p) {
      out.appendChild(el('div', 't-err', '识别不了这个输入，试试 10 位秒、13 位毫秒或日期串'));
      return;
    }
    var t = tsParts(p.ms);
    var rows = [
      ['来源', p.from],
      ['秒', String(t.sec)],
      ['毫秒', String(t.ms)],
      ['ISO', t.iso],
      ['日期', t.date],
      ['时间', t.time],
      ['星期', t.week],
      ['UTC', t.utc]
    ];
    var diff = t.ms - Date.now();
    var abs = Math.abs(diff);
    var unit = abs >= 86400000 ? Math.round(abs / 86400000) + ' 天' : abs >= 3600000 ? Math.round(abs / 3600000) + ' 小时' : Math.round(abs / 60000) + ' 分钟';
    rows.push(['距现在', abs < 60000 ? '一分钟内' : (diff > 0 ? '还有 ' + unit : '已过 ' + unit)]);
    rows.forEach(function (r) {
      kvRow(out, r[0], r[1], true);
    });
  }

  on(run, 'click', paint);
  on(now, 'click', function () {
    inp.value = String(Math.floor(Date.now() / 1000));
    paint();
  });
  on(inp, 'input', function () {
    clearTimeout(paint._t);
    paint._t = setTimeout(paint, 260);
  });
  paint();
}
