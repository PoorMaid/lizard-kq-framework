import { $, el, on, clear } from './kit/dom.js';
import { menu, toast } from './kit/sheet.js';
import * as kq from './kit/kq.js';
import * as gridView from './views/grid.js';
import * as toolView from './views/tool.js';
import { bootApp } from './kit/boot.js';

var state = { tool: null, recent: [] };

function boot() {
  bind();
  try {
    var raw = sessionStorage.getItem('devkit.recent');
    if (raw) state.recent = JSON.parse(raw) || [];
  } catch (e) {
    state.recent = [];
  }
  paint();
}

function remember(id) {
  state.recent = [id].concat(state.recent.filter(function (x) {
    return x !== id;
  })).slice(0, 4);
  try {
    sessionStorage.setItem('devkit.recent', JSON.stringify(state.recent));
  } catch (e) {
  }
}

function bind() {
  on($('#btnBack'), 'click', function () {
    if (state.tool) history.back();
  });
  on($('#btnMore'), 'click', function () {
    menu(state.tool ? '工具菜单' : '更多', [
      { label: '回到工具列表', value: 'home' },
      { label: '复制当前结果', value: 'copy' },
      { label: '关于', value: 'about' }
    ]).then(function (v) {
      if (v === 'home') {
        if (state.tool) history.back();
        return;
      }
      if (v === 'copy') {
        var out = document.querySelector('.t-out');
        if (out && out.textContent) {
          kq.clipSet(out.textContent).then(function () {
            toast('已复制结果');
          }).catch(function (e) {
            toast(kq.errText(e));
          });
        } else {
          toast('还没有结果可复制');
        }
        return;
      }
      if (v === 'about') {
        menu('开发者工具箱', [
          { label: '田园蜥蜴工作室', value: null },
          { label: toolView.LIST.length + ' 个离线工具 · 无网络请求', value: null },
          { label: '哈希与编码均在本地完成', value: null }
        ]);
      }
    });
  });
  window.addEventListener('popstate', function () {
    if (!state.tool) return;
    state.tool = null;
    paint();
  });
}

function openTool(id) {
  if (!toolView.get(id)) return;
  state.tool = id;
  remember(id);
  try {
    history.pushState({ devkitTool: id }, '');
  } catch (e) {
  }
  paint();
}

function paint() {
  var host = $('#main');
  clear(host);
  var back = $('#btnBack');
  var title = $('#title');
  var sub = $('#sub');
  if (!state.tool) {
    back.style.display = 'none';
    title.textContent = '开发者工具箱';
    sub.textContent = toolView.LIST.length + ' 个离线工具';
    gridView.render(host, toolView.LIST, openTool, state.recent);
    return;
  }
  var it = toolView.get(state.tool);
  back.style.display = 'flex';
  title.textContent = it.name;
  sub.textContent = it.desc;
  toolView.open(state.tool, host);
}

bootApp(boot);
