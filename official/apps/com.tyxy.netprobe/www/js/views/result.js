import { el, on } from '../kit/dom.js';
import { toast } from '../kit/sheet.js';
import * as kq from '../kit/kq.js';
import { levelOf, statusText, codeClass } from '../services/probe.js';
import { fmtSize } from '../kit/fmt.js';

export function copy(text, tip) {
  kq.clipSet(String(text || '')).then(function () {
    toast(tip || '已复制');
  }).catch(function (e) {
    toast(kq.errText(e));
  });
}

export function card(r, opt) {
  opt = opt || {};
  var lv = levelOf(r);
  var box = el('div', 'r-card ' + lv);
  var top = el('div', 'r-top');
  if (r.ok) {
    var code = el('span', 'r-code ' + codeClass(r.code), String(r.code));
    top.appendChild(code);
    top.appendChild(el('span', 'r-st', statusText(r.code) || (r.code < 400 ? '可达' : '异常')));
  } else {
    top.appendChild(el('span', 'r-code bad', '失败'));
    top.appendChild(el('span', 'r-st', '请求没有完成'));
  }
  top.appendChild(el('span', 'r-ms', r.ms + ' ms'));
  box.appendChild(top);
  box.appendChild(el('div', 'r-url', r.url));
  if (r.ok) {
    var meta = el('div', 'r-meta');
    meta.appendChild(el('span', 'r-chip', r.method || 'GET'));
    meta.appendChild(el('span', 'r-chip', fmtSize(r.size)));
    if (r.ct) meta.appendChild(el('span', 'r-chip', String(r.ct).split(';')[0]));
    if (r.server) meta.appendChild(el('span', 'r-chip', r.server));
    box.appendChild(meta);
  } else {
    box.appendChild(el('div', 'r-err', r.err || '未知错误'));
  }

  if (r.ok) {
    var acts = el('div', 'r-acts');
    var hBtn = el('button', 'r-btn', '响应头');
    var bBtn = el('button', 'r-btn', '响应体');
    var cBtn = el('button', 'r-btn', '复制摘要');
    hBtn.type = 'button';
    bBtn.type = 'button';
    cBtn.type = 'button';
    acts.appendChild(hBtn);
    acts.appendChild(bBtn);
    acts.appendChild(cBtn);
    box.appendChild(acts);

    var panel = el('div', 'r-panel');
    panel.style.display = 'none';
    box.appendChild(panel);

    on(hBtn, 'click', function () {
      if (panel.style.display !== 'none' && panel.getAttribute('data-k') === 'h') {
        panel.style.display = 'none';
        return;
      }
      panel.textContent = '';
      panel.setAttribute('data-k', 'h');
      var keys = Object.keys(r.headers || {});
      if (!keys.length) panel.appendChild(el('div', 'r-err', '没有响应头'));
      keys.forEach(function (k) {
        var row = el('div', 'r-hrow');
        row.appendChild(el('span', 'r-hk', k));
        row.appendChild(el('span', 'r-hv', String(r.headers[k])));
        panel.appendChild(row);
      });
      panel.style.display = 'block';
    });

    on(bBtn, 'click', function () {
      if (panel.style.display !== 'none' && panel.getAttribute('data-k') === 'b') {
        panel.style.display = 'none';
        return;
      }
      panel.textContent = '';
      panel.setAttribute('data-k', 'b');
      if (!r.text) {
        panel.appendChild(el('div', 'r-err', '响应体为空（HEAD 请求或服务端没有返回内容）'));
      } else {
        var cut = r.text.length > 3000 ? r.text.slice(0, 3000) + '\n… 已截断，共 ' + r.text.length + ' 字符' : r.text;
        panel.appendChild(el('pre', 'r-body', cut));
      }
      panel.style.display = 'block';
    });

    on(cBtn, 'click', function () {
      copy(r.method + ' ' + r.url + '\n' + r.code + ' ' + (statusText(r.code) || '') + '\n耗时 ' + r.ms + 'ms · 大小 ' + fmtSize(r.size) + (r.ct ? '\n类型 ' + r.ct : ''), '已复制摘要');
    });
  }

  if (opt.onRetry) {
    var again = el('button', 'r-again', '再测一次');
    again.type = 'button';
    on(again, 'click', function () {
      opt.onRetry(r.url);
    });
    box.appendChild(again);
  }
  return box;
}
