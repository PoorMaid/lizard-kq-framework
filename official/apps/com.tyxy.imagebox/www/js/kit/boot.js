import { ready, errText } from './kq.js';
import { el, clear, $ } from './dom.js';
import { toast } from './sheet.js';

var installed = false;

function failHost() {
  return $('#main') || document.body;
}

function showFail(title, sub) {
  var host = failHost();
  clear(host);
  var box = el('div', 'kq-empty');
  box.appendChild(el('div', 'kq-empty-icon', '!'));
  box.appendChild(el('div', 'kq-empty-title', title));
  if (sub) box.appendChild(el('div', 'kq-empty-sub', sub));
  host.appendChild(box);
}

function installGlobalError() {
  if (installed) return;
  installed = true;
  window.addEventListener('error', function (e) {
    if (!e || !e.message) return;
    toast('脚本异常：' + e.message);
  });
  window.addEventListener('unhandledrejection', function (e) {
    var r = e && e.reason;
    if (!r) return;
    toast('异步异常：' + (r.data && r.data.err ? r.data.err : (r.message || String(r))));
  });
}

export function bootApp(initFn, opts) {
  opts = opts || {};
  installGlobalError();
  (async function () {
    try {
      await ready(12000);
    } catch (e) {
      if (opts.onBridgeMissing) opts.onBridgeMissing(e);
      else showFail('框架桥未就绪', '请退出后重新打开本程序');
      return;
    }
    try {
      await initFn();
    } catch (e) {
      var msg = errText(e);
      if (opts.onFail) opts.onFail(e, msg);
      else showFail('初始化失败', msg);
    }
  })();
}
