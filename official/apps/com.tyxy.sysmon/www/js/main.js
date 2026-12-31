import { $, $$, el, on } from './kit/dom.js';
import * as kq from './kit/kq.js';
import { toast } from './kit/sheet.js';
import * as probe from './services/probe.js';
import * as overview from './views/overview.js';
import * as storage from './views/storage.js';
import * as apps from './views/apps.js';
import { bootApp } from './kit/boot.js';

var state = { tab: 'overview', q: '', data: null, busy: false };

async function boot() {
  bind();
  await refresh();
}

function bind() {
  $$('#tabs .kq-seg-item').forEach(function (b) {
    on(b, 'click', function () {
      switchTab(b.getAttribute('data-tab'));
    });
  });
  on($('#btnRefresh'), 'click', function () {
    refresh(true);
  });
  on($('#btnCopy'), 'click', function () {
    if (!state.data) return toast('还没读完');
    kq.clipSet(probe.report(state.data)).then(function () {
      toast('报告已复制');
    }, function (e) {
      toast(kq.errText(e));
    });
  });
  on(document, 'visibilitychange', function () {
    if (!document.hidden && state.data && Date.now() - state.data.at > 60000) refresh();
  });
}

function switchTab(t) {
  if (state.tab === t) return;
  state.tab = t;
  $$('#tabs .kq-seg-item').forEach(function (b) {
    if (b.getAttribute('data-tab') === t) b.classList.add('on');
    else b.classList.remove('on');
  });
  paint();
}

async function refresh(manual) {
  if (state.busy) return;
  state.busy = true;
  var btn = $('#btnRefresh');
  if (btn) btn.textContent = '…';
  try {
    state.data = await probe.gather();
    paint();
    if (manual) toast('已刷新');
  } catch (e) {
    toast(kq.errText(e));
  } finally {
    state.busy = false;
    if (btn) btn.textContent = '↻';
  }
}

function paint() {
  var d = state.data;
  var host = $('#main');
  if (!d) {
    host.innerHTML = '<div class="kq-loading"><div class="kq-spin"></div>正在读取</div>';
    return;
  }
  var s = d.sys || {};
  $('#sub').textContent = (s.model || '设备') + ' · ' + (s.android ? 'Android ' + s.android : '读取中') + ' · ' + d.apps.length + ' 个应用';
  if (state.tab === 'overview') overview.render(host, d);
  else if (state.tab === 'storage') storage.render(host, d);
  else apps.render(host, d, state, function () {
    paint();
  });
}

bootApp(boot);
