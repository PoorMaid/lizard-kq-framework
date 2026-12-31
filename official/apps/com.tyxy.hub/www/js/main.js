import { $, el, clear, on } from './kit/dom.js';
import * as kq from './kit/kq.js';
import { toast } from './kit/sheet.js';
import { bootApp } from './kit/boot.js';

var PALETTE = [
  ['#35c9ff', '#3be3c2'], ['#7c5cff', '#35c9ff'], ['#ffb86b', '#ff6a88'],
  ['#5ee6c8', '#2bb3a3'], ['#ffd166', '#ff9f43'], ['#8fa0ff', '#5b6cff'],
  ['#c9a227', '#8a6d1f'], ['#6ec6ff', '#3a7bd5'], ['#8d99ae', '#4a5568'],
  ['#ff9f6e', '#ff5f7e']
];

var selfId = '';

async function boot() {
  bind();
  try {
    var info = await kq.info();
    selfId = String((info && info.id) || '');
  } catch (e) {
    selfId = '';
  }
  load();
}

function bind() {
  on($('#about'), 'click', function () {
    toast('合集中心动态列出本机已安装的快程序，点卡片直接互跳');
  });
}

async function load() {
  var grid = $('#grid');
  clear(grid);
  grid.appendChild(el('div', 'kq-empty', '加载中…'));
  try {
    var res = await kq.programList();
    var list = (res && res.list) || (Array.isArray(res) ? res : []);
    list = list.filter(function (p) {
      return p && p.enabled !== false && p.hidden !== true;
    });
    $('#sub').textContent = '已安装 ' + list.length + ' 个快程序 · 点卡片直接打开';
    paint(list);
  } catch (e) {
    clear(grid);
    grid.appendChild(el('div', 'kq-empty', '读取失败：' + (kq.errText(e) || '无法获取程序列表')));
  }
}

function hashIndex(text) {
  var h = 0;
  for (var i = 0; i < text.length; i++) h = (h * 31 + text.charCodeAt(i)) | 0;
  return Math.abs(h) % PALETTE.length;
}

function paint(list) {
  var grid = $('#grid');
  clear(grid);
  if (!list.length) {
    grid.appendChild(el('div', 'kq-empty', '本机还没有其他快程序'));
    return;
  }
  list.forEach(function (p) {
    var idx = hashIndex(p.id || p.name || 'x');
    var colors = PALETTE[idx];
    var card = el('div', 'hub-card');
    var avatar = el('div', 'hub-avatar', (p.name || '?').slice(0, 1));
    avatar.style.background = 'linear-gradient(135deg,' + colors[0] + ',' + colors[1] + ')';
    card.appendChild(avatar);
    card.appendChild(el('div', 'hub-name', p.name || p.id));
    card.appendChild(el('div', 'hub-ver', p.version ? 'v' + p.version : ''));
    on(card, 'click', function () { openProgram(p); });
    grid.appendChild(card);
  });
}

async function openProgram(p) {
  if (p.id && p.id === selfId) {
    toast('已经在合集中心了');
    return;
  }
  try {
    await kq.programOpen(p.id, '');
    toast('正在打开 ' + (p.name || p.id));
  } catch (e) {
    toast(kq.errText(e) || '打开失败：请确认该程序已安装');
  }
}

bootApp(boot);
