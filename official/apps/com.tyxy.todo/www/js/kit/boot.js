import { ready, errText, call } from './kq.js';
import { el, clear, $, on } from './dom.js';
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
  var btn = el('button', 'kq-btn', '重新加载');
  btn.type = 'button';
  btn.style.marginTop = '14px';
  on(btn, 'click', function () {
    location.reload();
  });
  box.appendChild(btn);
  host.appendChild(box);
  report('启动失败：' + title + (sub ? ' · ' + sub : ''));
}

function report(text) {
  try {
    call('log.write', { level: 'error', text: String(text).slice(0, 400) });
  } catch (e) {
  }
}

function installGlobalError() {
  if (installed) return;
  installed = true;
  window.addEventListener('error', function (e) {
    if (!e || !e.message) return;
    var where = String(e.filename || '').replace('https://kq.local/', '');
    var text = '脚本异常：' + e.message + (where ? ' @' + where + ':' + (e.lineno || 0) : '');
    toast(text);
    report(text);
  });
  window.addEventListener('unhandledrejection', function (e) {
    var r = e && e.reason;
    if (!r) return;
    var msg = r.data && r.data.err ? r.data.err : (r.message || String(r));
    toast('未完成的调用：' + msg);
    report('异步异常：' + msg);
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
