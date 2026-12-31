import { $, el, clear, on } from './kit/dom.js';
import * as kq from './kit/kq.js';
import { toast, menu, confirmSheet } from './kit/sheet.js';
import { bootApp } from './kit/boot.js';
import { filterList } from './services/apps.js';

var state = { all: [], filter: 'all' };

async function boot() {
  bind();
  load();
}

function bind() {
  on($('#refresh'), 'click', load);
  on($('#q'), 'input', paint);
  on($('#filter'), 'click', function (e) {
    var b = e.target.closest('[data-f]');
    if (!b) return;
    Array.prototype.forEach.call($('#filter .kq-seg-item'), function (x) { x.classList.toggle('on', x === b); });
    state.filter = b.dataset.f;
    paint();
  });
}

async function load() {
  var box = $('#list');
  clear(box);
  box.appendChild(el('div', 'kq-empty', '读取中…'));
  try {
    var res = await kq.appList('');
    state.all = Array.isArray(res) ? res : (res && res.apps) || [];
    $('#cnt').textContent = state.all.length + ' 个应用';
    paint();
  } catch (e) {
    clear(box);
    box.appendChild(el('div', 'kq-empty', '读取失败：' + (kq.errText(e) || '未授予应用列表权限')));
    $('#cnt').textContent = '读取失败';
  }
}

function paint() {
  var rows = filterList(state.all, $('#q').value, state.filter).slice(0, 400);
  var box = $('#list');
  clear(box);
  if (!rows.length) {
    box.appendChild(el('div', 'kq-empty', '没有匹配的应用'));
    return;
  }
  rows.forEach(function (a) {
    var name = a.name || a.pkg || '未知';
    var pkg = a.pkg || '';
    var item = el('div', 'app-item');
    var avatar = el('div', 'app-avatar', (name || '?').slice(0, 1));
    var grow = el('div', 'app-grow');
    grow.appendChild(el('div', 'app-name', name));
    grow.appendChild(el('div', 'app-pkg', pkg + (a.version ? ' · v' + a.version : '')));
    var tag = el('div', 'app-tag', a.system ? '系统' : '第三方');
    item.appendChild(avatar);
    item.appendChild(grow);
    item.appendChild(tag);
    on(item, 'click', function () { openMenu(a); });
    box.appendChild(item);
  });
}

async function openMenu(a) {
  var name = a.name || a.pkg || '未知';
  var pkg = a.pkg || '';
  var value = await menu(name, [
    { label: '复制包名', value: 'copy', note: pkg },
    { label: '强行停止', value: 'stop' },
    { label: '应用设置页', value: 'setting' },
    { label: '卸载', value: 'uninstall', danger: true }
  ]);
  if (!value) return;
  if (value === 'copy') {
    await kq.clipSet(pkg).catch(function () {});
    toast('已复制包名');
  } else if (value === 'stop') {
    try {
      await kq.call('app.stop', { pkg: pkg });
      toast('已请求停止');
    } catch (e) {
      toast(kq.errText(e) || '停止失败，需要特权通道');
    }
  } else if (value === 'setting') {
    kq.openSetting('app').then(function () {
      toast('已打开设置');
    }).catch(function (e) {
      toast(kq.errText(e) || '跳转失败');
    });
  } else if (value === 'uninstall') {
    var ok = await confirmSheet({ title: '卸载应用', text: '卸载 ' + name + '？系统将弹出确认窗口。', ok: '卸载', danger: true });
    if (!ok) return;
    try {
      await kq.call('app.uninstall', { pkg: pkg });
      toast('已请求卸载');
      load();
    } catch (e) {
      toast(kq.errText(e) || '卸载失败');
    }
  }
}

bootApp(boot);
