import { head, copy } from './common.js';
import { el, on } from '../../kit/dom.js';
import { colorParse } from '../../services/tools.js';

export var title = '颜色';
export var desc = 'HEX / RGB / HSL';

export function render(host) {
  head(host, '颜色转换', '输入 #37e6d0、rgb(55,230,208) 或 37e6d0');
  var card = el('div', 't-card');
  var inp = el('input', 'kq-input');
  inp.placeholder = '#37e6d0';
  inp.value = '#37e6d0';
  card.appendChild(inp);
  var preview = el('div', 't-color');
  card.appendChild(preview);
  var out = el('div', 't-kvbox');
  card.appendChild(out);
  host.appendChild(card);

  function paint() {
    var c = colorParse(inp.value);
    out.textContent = '';
    if (!c) {
      preview.style.background = 'rgba(255,255,255,0.06)';
      out.appendChild(el('div', 't-err', '看不懂这个颜色值'));
      return;
    }
    preview.style.background = c.hex;
    preview.textContent = c.hex.toUpperCase();
    preview.style.color = c.lum > 58 ? '#0a0f17' : '#ffffff';
    [
      ['HEX', c.hex],
      ['RGB', c.rgb],
      ['HSL', c.hsl],
      ['R / G / B', c.r + ' / ' + c.g + ' / ' + c.b],
      ['H / S / L', c.h + '° / ' + c.s + '% / ' + c.l + '%'],
      ['相对亮度', c.lum + '%']
    ].forEach(function (p) {
      var row = el('div', 't-kv');
      row.appendChild(el('span', 't-kv-k', p[0]));
      row.appendChild(el('span', 't-kv-v', p[1]));
      var b = el('button', 't-kv-c', '复制');
      b.type = 'button';
      on(b, 'click', function () {
        copy(p[1], '已复制 ' + p[1]);
      });
      row.appendChild(b);
      out.appendChild(row);
    });
  }

  on(inp, 'input', paint);
  paint();
}
