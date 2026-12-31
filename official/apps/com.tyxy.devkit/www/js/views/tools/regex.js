import { head } from './common.js';
import { el, on } from '../../kit/dom.js';
import { regexRun } from '../../services/tools.js';

export var title = '正则';
export var desc = '匹配与分组预览';

var FLAGS = ['g', 'i', 'm', 's'];

export function render(host) {
  head(host, '正则测试', '最多列出 200 条匹配，避免卡住');
  var card = el('div', 't-card');
  var pat = el('input', 'kq-input');
  pat.placeholder = '例如 \\d{4}-\\d{2}-\\d{2}';
  card.appendChild(pat);
  var flagBar = el('div', 't-chips');
  card.appendChild(flagBar);
  var ta = el('textarea', 'kq-input area');
  ta.placeholder = '在这里粘贴要匹配的文本';
  card.appendChild(ta);
  var bar = el('div', 't-ops');
  var run = el('button', 't-btn', '匹配');
  bar.appendChild(run);
  card.appendChild(bar);
  var out = el('div', 't-out');
  card.appendChild(out);
  host.appendChild(card);

  var flags = { g: true, i: false, m: false, s: false };

  function paintFlags() {
    flagBar.textContent = '';
    FLAGS.forEach(function (f) {
      var b = el('button', 't-chip' + (flags[f] ? ' on' : ''), f);
      b.type = 'button';
      on(b, 'click', function () {
        flags[f] = !flags[f];
        paintFlags();
      });
      flagBar.appendChild(b);
    });
  }

  function paint() {
    out.style.display = 'block';
    out.textContent = '';
    var f = FLAGS.filter(function (x) {
      return flags[x];
    }).join('');
    var r = regexRun(pat.value, f, ta.value);
    if (r.error) {
      out.appendChild(el('div', 't-err', '正则不合法：' + r.error));
      return;
    }
    if (!r.list.length) {
      out.appendChild(el('div', 't-err', '没有匹配'));
      return;
    }
    out.appendChild(el('div', 't-count', '共 ' + r.list.length + ' 条匹配'));
    r.list.forEach(function (m, i) {
      var box = el('div', 't-hit');
      var top = el('div', 't-hit-top');
      top.appendChild(el('span', 't-hit-n', '#' + (i + 1)));
      top.appendChild(el('span', 't-hit-pos', '位置 ' + m.index));
      box.appendChild(top);
      box.appendChild(el('div', 't-hit-t', m.text === '' ? '（空匹配）' : m.text));
      if (m.groups.length) {
        m.groups.forEach(function (g, j) {
          box.appendChild(el('div', 't-hit-g', '$' + (j + 1) + '  ' + (g == null ? '未参与匹配' : g)));
        });
      }
      out.appendChild(box);
    });
  }

  on(run, 'click', paint);
  paintFlags();
}
