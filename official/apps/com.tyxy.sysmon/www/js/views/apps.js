import { el, clear, on, debounce } from '../kit/dom.js';
import { esc } from '../kit/fmt.js';
import * as kq from '../kit/kq.js';
import { toast, menu, confirmSheet } from '../kit/sheet.js';

export function render(host, d, state, onChange) {
  clear(host);
  var wrap = el('div', 'card');
  wrap.style.padding = '10px 12px';
  var inp = el('input', 'kq-input');
  inp.placeholder = '搜索应用名或包名';
  inp.value = state.q || '';
  inp.oninput = debounce(function () {
    state.q = inp.value.trim();
    onChange();
  }, 180);
  wrap.appendChild(inp);
  host.appendChild(wrap);

  var q = (state.q || '').toLowerCase();
  var list = d.apps.filter(function (a) {
    if (!q) return true;
    return (a.label || '').toLowerCase().indexOf(q) >= 0 || (a.pkg || '').toLowerCase().indexOf(q) >= 0;
  });
  var sec = el('div', 'section-title');
  sec.innerHTML = '<b>已装应用</b><span>' + list.length + ' / ' + d.apps.length + '</span>';
  host.appendChild(sec);

  if (!d.apps.length) {
    var e = el('div', 'kq-empty');
    e.innerHTML = '<div class="kq-empty-icon">▤</div><div class="kq-empty-title">读不到应用列表</div><div class="kq-empty-sub">需要「应用列表」权限；部分系统会限制读取全部应用</div>';
    host.appendChild(e);
  } else {
    var box = el('div', 'kq-list');
    list.slice(0, 300).forEach(function (a) {
      var r = el('div', 'app-row');
      var initial = (a.label || '?').slice(0, 1);
      r.innerHTML = '<div class="app-ic">' + esc(initial) + '</div><div class="row-mid"><div class="row-title">' + esc(a.label || a.pkg) + '</div><div class="row-sub">' + esc(a.pkg) + '</div></div><div class="row-right">' + esc(a.version || '') + '</div>';
      on(r, 'click', function () {
        menu(a.label || a.pkg, [
          { label: '复制包名', value: 'pkg' },
          { label: '复制版本号', value: 'ver' },
          { label: '应用详情（系统设置）', value: 'sys' }
        ]).then(function (v) {
          if (v === 'pkg') kq.clipSet(a.pkg).then(function () {
            toast('已复制包名');
          });
          if (v === 'ver') kq.clipSet(a.version || '').then(function () {
            toast('已复制版本');
          });
          if (v === 'sys') kq.openSetting('app').catch(function (er) {
            toast(kq.errText(er));
          });
        });
      });
      box.appendChild(r);
    });
    host.appendChild(box);
    if (list.length > 300) {
      host.appendChild(el('div', 'kq-hint', '仅显示前 300 个，输入关键词继续筛选'));
    }
  }

  var sec2 = el('div', 'section-title');
  sec2.innerHTML = '<b>框架内的快程序</b><span>' + d.progs.length + '</span>';
  host.appendChild(sec2);
  var pb = el('div', 'kq-list');
  d.progs.forEach(function (p) {
    var r = el('div', 'app-row');
    r.innerHTML = '<div class="app-ic">' + esc((p.name || '?').slice(0, 1)) + '</div><div class="row-mid"><div class="row-title">' + esc(p.name) + '<span class="pill">' + esc(p.type) + '</span></div><div class="row-sub">' + esc(p.id) + '</div></div><div class="row-right">' + esc(p.version || '') + '</div>';
    on(r, 'click', function () {
      menu(p.name, [
        { label: '打开这个快程序', value: 'open' },
        { label: '复制标识', value: 'id' }
      ]).then(function (v) {
        if (v === 'open') {
          kq.programOpen(p.id, '').catch(function (e) {
            toast(kq.errText(e));
          });
        }
        if (v === 'id') {
          kq.clipSet(p.id).then(function () {
            toast('已复制');
          });
        }
      });
    });
    pb.appendChild(r);
  });
  if (!d.progs.length) {
    pb.appendChild(el('div', 'kq-hint', '没有读到已安装的快程序'));
  }
  host.appendChild(pb);

  var sw = el('div', 'section-title');
  sw.innerHTML = '<b>危险区</b>';
  host.appendChild(sw);
  var card = el('div', 'card');
  var b = el('button', 'btn ghost wide', '打开框架的权限中心');
  b.type = 'button';
  b.onclick = function () {
    kq.openSetting('app').catch(function () {
      toast('请回到框架手动打开');
    });
  };
  card.appendChild(b);
  host.appendChild(card);
}
