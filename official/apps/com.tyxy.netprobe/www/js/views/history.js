import { el, on } from '../kit/dom.js';
import { toast, confirmSheet } from '../kit/sheet.js';
import { fmtTime } from '../kit/fmt.js';
import { levelOf, statusText } from '../services/probe.js';

export function render(host, api, onReplay) {
  var list = api.prefs.get('history', []) || [];
  if (!list.length) {
    var box = el('div', 'kq-empty');
    box.appendChild(el('div', 'kq-empty-title', '还没有记录'));
    box.appendChild(el('div', 'kq-empty-sub', '在「单条」里探测一次就会记下结果'));
    host.appendChild(box);
    return;
  }
  var card = el('div', 'card');
  list.forEach(function (h) {
    var row = el('div', 'h-row ' + levelOf(h));
    var mid = el('div', 'h-mid');
    mid.appendChild(el('div', 'h-url', h.url));
    mid.appendChild(el('div', 'h-sub', fmtTime(h.at) + ' · ' + h.ms + 'ms · ' + (h.ok ? h.code + ' ' + (statusText(h.code) || '') : '失败')));
    row.appendChild(mid);
    var re = el('button', 'h-btn', '再测');
    re.type = 'button';
    on(re, 'click', function (e) {
      e.stopPropagation();
      onReplay(h.url);
    });
    row.appendChild(re);
    on(row, 'click', function () {
      onReplay(h.url);
    });
    card.appendChild(row);
  });
  host.appendChild(card);
  var clear = el('button', 'kq-btn ghost wide', '清空历史');
  clear.type = 'button';
  clear.style.marginTop = '12px';
  on(clear, 'click', function () {
    confirmSheet({ title: '清空历史', text: '将删除全部 ' + list.length + ' 条探测记录。', ok: '清空', danger: true }).then(function (yes) {
      if (!yes) return;
      api.prefs.set('history', []);
      api.paint();
      toast('已清空');
    });
  });
  host.appendChild(clear);
}
