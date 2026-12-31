import { $, el, clear, on } from './kit/dom.js';
import * as kq from './kit/kq.js';
import { toast } from './kit/sheet.js';
import { bootApp } from './kit/boot.js';
import { FIELDS, LABELS, formatValue, SET_TARGETS } from './services/info.js';

var raw = {};

async function boot() {
  bind();
  load();
}

function bind() {
  on($('#refresh'), 'click', load);
  on($('#copy'), 'click', copyAll);
  var box = $('#settings');
  SET_TARGETS.forEach(function (s) {
    var b = el('button', 'kq-btn ghost', s[0]);
    b.type = 'button';
    on(b, 'click', function () {
      kq.openSetting(s[1]).then(function () {
        toast('已跳转 ' + s[0]);
      }).catch(function (e) {
        toast(kq.errText(e) || '跳转失败');
      });
    });
    box.appendChild(b);
  });
}

async function load() {
  var box = $('#kvbox');
  clear(box);
  box.appendChild(el('div', 'kq-empty', '读取中…'));
  try {
    raw = (await kq.sysInfo()) || {};
    render();
  } catch (e) {
    clear(box);
    box.appendChild(el('div', 'kq-empty', '读取失败：' + (kq.errText(e) || '未授予系统信息权限')));
    $('#model').textContent = '未知机型';
    $('#os').textContent = '—';
  }
}

function render() {
  $('#model').textContent = raw.model || raw.brand || '未知机型';
  var os = raw.android ? 'Android ' + raw.android : (raw.version || '—');
  if (raw.sdk) os += ' · API ' + raw.sdk;
  $('#os').textContent = os;

  var box = $('#kvbox');
  clear(box);
  var keys = FIELDS.filter(function (k) { return Object.prototype.hasOwnProperty.call(raw, k); });
  if (!keys.length) {
    box.appendChild(el('div', 'kq-empty', '没有拿到数据，请检查权限'));
    return;
  }
  keys.forEach(function (k) {
    var row = el('div', 'kv-row');
    row.appendChild(el('div', 'k', LABELS[k] || k));
    row.appendChild(el('div', 'v', formatValue(k, raw[k])));
    box.appendChild(row);
  });
}

function copyAll() {
  var lines = FIELDS.filter(function (k) { return Object.prototype.hasOwnProperty.call(raw, k); }).map(function (k) {
    return (LABELS[k] || k) + ': ' + formatValue(k, raw[k]);
  });
  if (!lines.length) { toast('暂无信息可复制'); return; }
  kq.clipSet(lines.join('\n')).then(function () {
    toast('已复制');
  }).catch(function () {
    toast('复制失败');
  });
}

bootApp(boot);
