import { el, clear } from '../kit/dom.js';
import { esc, fmtSize } from '../kit/fmt.js';
import { donut } from '../kit/chart.js';
import * as kq from '../kit/kq.js';
import { toast } from '../kit/sheet.js';

export function render(host, d) {
  clear(host);
  var u = d.usage;
  if (!u) {
    var e = el('div', 'kq-empty');
    e.innerHTML = '<div class="kq-empty-icon">◌</div><div class="kq-empty-title">读不到存储占用</div><div class="kq-empty-sub">需要「私有目录」权限，或在框架里重新打开本程序</div>';
    host.appendChild(e);
    return;
  }
  var data = Number(u.data) || 0;
  var cache = Number(u.cache) || 0;
  var free = Number(u.free) || 0;
  var card = el('div', 'card');
  card.appendChild(el('div', 'section-title', '本程序占用'));
  var box = el('div');
  box.className = 'chart-box';
  card.appendChild(box);
  host.appendChild(card);
  donut(box, [
    { label: '数据', value: data, color: '#37e6d0' },
    { label: '缓存', value: cache, color: '#4aa8ff' }
  ], { center: fmtSize(data + cache), centerSub: '数据 + 缓存', thick: 18 });

  var l1 = el('div', 'kq-list');
  kvRow(l1, '私有数据', fmtSize(data), '#37e6d0');
  kvRow(l1, '可清缓存', fmtSize(cache), '#4aa8ff');
  kvRow(l1, '设备剩余', fmtSize(free), free < 2 * 1024 * 1024 * 1024 ? '#ff6b8b' : '#5fe08a');
  host.appendChild(l1);

  var tip = el('div', 'kq-hint');
  tip.textContent = '缓存由框架统一管理，可在「我的 → 存储管理 → 清理缓存」一次性清掉；数据目录要卸载才会删除。';
  host.appendChild(tip);

  var sec = el('div', 'section-title');
  sec.innerHTML = '<b>快捷操作</b>';
  host.appendChild(sec);
  var acts = el('div', 'card');
  var b1 = el('button', 'btn ghost wide', '打开系统存储设置');
  b1.type = 'button';
  b1.onclick = function () {
    kq.openSetting('storage').catch(function (e) {
      toast(kq.errText(e));
    });
  };
  acts.appendChild(b1);
  var b2 = el('button', 'btn ghost wide', '复制存储摘要');
  b2.type = 'button';
  b2.style.marginTop = '10px';
  b2.onclick = function () {
    kq.clipSet('数据 ' + fmtSize(data) + ' · 缓存 ' + fmtSize(cache) + ' · 剩余 ' + fmtSize(free)).then(function () {
      toast('已复制');
    }, function (e) {
      toast(kq.errText(e));
    });
  };
  acts.appendChild(b2);
  host.appendChild(acts);
}

function kvRow(parent, k, v, color) {
  var r = el('div', 'kq-kv');
  r.innerHTML = '<span class="kq-kv-k">' + esc(k) + '</span><span class="kq-kv-v" style="color:' + color + '">' + esc(v) + '</span>';
  parent.appendChild(r);
}
