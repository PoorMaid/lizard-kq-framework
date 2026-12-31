import { el, on } from '../kit/dom.js';

export function render(host, items, onPick, recent) {
  if (recent && recent.length) {
    var h = el('div', 'g-sec', '最近用过');
    host.appendChild(h);
    var row = el('div', 'g-recent');
    recent.forEach(function (id) {
      var it = items.filter(function (x) {
        return x.id === id;
      })[0];
      if (!it) return;
      var b = el('button', 'g-rchip', it.name);
      b.type = 'button';
      on(b, 'click', function () {
        onPick(it.id);
      });
      row.appendChild(b);
    });
    host.appendChild(row);
  }
  var sec = el('div', 'g-sec', '全部工具');
  host.appendChild(sec);
  var grid = el('div', 'g-grid');
  items.forEach(function (it) {
    var c = el('div', 'g-card');
    var ic = el('div', 'g-ic', it.ch);
    if (it.hue) ic.style.color = it.hue;
    c.appendChild(ic);
    c.appendChild(el('div', 'g-name', it.name));
    c.appendChild(el('div', 'g-desc', it.desc));
    on(c, 'click', function () {
      onPick(it.id);
    });
    grid.appendChild(c);
  });
  host.appendChild(grid);
  host.appendChild(el('div', 'g-foot', '全部计算在本地完成，不联网、不上传'));
}
