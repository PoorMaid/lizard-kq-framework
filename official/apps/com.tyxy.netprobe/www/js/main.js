import { $, $$, el, on, clear } from './kit/dom.js';
import { settings } from './kit/store.js';
import { menu, toast } from './kit/sheet.js';
import * as kq from './kit/kq.js';
import * as oneView from './views/one.js';
import * as batchView from './views/batch.js';
import * as historyView from './views/history.js';
import { bootApp } from './kit/boot.js';

var prefs = settings('netprobe.json', {
  method: 'GET',
  timeout: 15000,
  conc: 3,
  history: [],
  lastUrl: '',
  headers: '',
  body: '',
  batch: ''
});

var state = { tab: 'one', replay: '' };

var api = {
  prefs: prefs,
  paint: function () {
    paint();
  },
  addHistory: function (r) {
    var list = prefs.get('history', []) || [];
    list.unshift({ url: r.url, code: r.code || 0, ms: r.ms, ok: !!r.ok, at: Date.now(), ct: r.ct || '', size: r.size || 0 });
    prefs.set('history', list.slice(0, 20));
  }
};

async function boot() {
  bind();
  try {
    await prefs.load();
  } catch (e) {
    toast(kq.errText(e));
  }
  paint();
}

function bind() {
  $$('#tabs .kq-seg-item').forEach(function (b) {
    on(b, 'click', function () {
      state.tab = b.getAttribute('data-tab');
      $$('#tabs .kq-seg-item').forEach(function (x) {
        if (x === b) x.classList.add('on');
        else x.classList.remove('on');
      });
      paint();
    });
  });
  on($('#btnMore'), 'click', function () {
    menu('更多', [
      { label: '回到单条探测', value: 'one' },
      { label: '清空历史', value: 'clear' },
      { label: '关于', value: 'about' }
    ]).then(function (v) {
      if (v === 'one') {
        state.tab = 'one';
        $$('#tabs .kq-seg-item').forEach(function (x) {
          x.classList.toggle('on', x.getAttribute('data-tab') === 'one');
        });
        paint();
        return;
      }
      if (v === 'clear') {
        prefs.set('history', []);
        if (state.tab === 'history') paint();
        toast('历史已清空');
        return;
      }
      if (v === 'about') {
        menu('网络探测', [
          { label: '田园蜥蜴工作室', value: null },
          { label: '请求走框架 cap.net 通道', value: null },
          { label: '响应体最多读 8MB，预览截断 3000 字', value: null }
        ]);
      }
    });
  });
}

function paint() {
  var host = $('#main');
  var sub = $('#sub');
  clear(host);
  if (state.tab === 'one') {
    sub.textContent = '检查站点可达性与响应';
    var preset = null;
    if (state.replay) {
      preset = { url: state.replay, auto: true };
      state.replay = '';
    }
    oneView.render(host, api, preset);
    return;
  }
  if (state.tab === 'batch') {
    sub.textContent = '多地址并发探测，HEAD 请求';
    batchView.render(host, api);
    return;
  }
  sub.textContent = '最近 ' + (prefs.get('history', []) || []).length + ' 条';
  historyView.render(host, api, function (url) {
    state.tab = 'one';
    $$('#tabs .kq-seg-item').forEach(function (x) {
      x.classList.toggle('on', x.getAttribute('data-tab') === 'one');
    });
    state.replay = url;
    paint();
  });
}

bootApp(boot, {
  onFail: function (e, msg) { toast('初始化失败：' + msg); }
});
