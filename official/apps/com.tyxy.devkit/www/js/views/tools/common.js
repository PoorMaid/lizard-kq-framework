import { el, on, debounce } from '../../kit/dom.js';
import { toast } from '../../kit/sheet.js';
import * as kq from '../../kit/kq.js';

export function copy(text, tip) {
  kq.clipSet(String(text == null ? '' : text)).then(function () {
    toast(tip || '已复制');
    kq.vibrate(12).catch(function () {});
  }).catch(function (e) {
    toast(kq.errText(e));
  });
}

export function head(host, title, sub) {
  var box = el('div', 't-head');
  box.appendChild(el('div', 't-h', title));
  if (sub) box.appendChild(el('div', 't-sub', sub));
  host.appendChild(box);
  return box;
}

export function panel(host, opt) {
  opt = opt || {};
  var card = el('div', 't-card');
  var ta = el('textarea', 'kq-input area t-in');
  ta.placeholder = opt.placeholder || '在这里输入';
  ta.value = opt.value || '';
  ta.spellcheck = false;
  card.appendChild(ta);
  var bar = el('div', 't-ops');
  (opt.ops || []).forEach(function (o) {
    if (o.spacer) {
      bar.appendChild(el('div', 't-gap'));
      return;
    }
    var b = el('button', 't-btn' + (o.cls ? ' ' + o.cls : ''), o.k);
    b.type = 'button';
    on(b, 'click', function () {
      o.fn(ta.value, api);
    });
    bar.appendChild(b);
  });
  card.appendChild(bar);
  var out = el('div', 't-out');
  out.style.display = 'none';
  card.appendChild(out);
  host.appendChild(card);

  var api = {
    input: ta,
    out: out,
    setOut(text, mono) {
      out.style.display = 'block';
      out.textContent = String(text == null ? '' : text);
      out.classList.toggle('mono', mono !== false);
    },
    setNode(node) {
      out.style.display = 'block';
      out.textContent = '';
      out.appendChild(node);
    },
    clearOut() {
      out.style.display = 'none';
      out.textContent = '';
    },
    copyOut() {
      if (out.textContent) copy(out.textContent);
    },
    toast: toast
  };

  if (opt.live && opt.onInput) {
    var run = debounce(function () {
      opt.onInput(ta.value, api);
    }, 220);
    on(ta, 'input', run);
  }
  out.addEventListener('click', function () {
    if (!out.textContent) return;
    copy(out.textContent);
  });
  return api;
}

export function kvRow(parent, k, v, onCopy) {
  var r = el('div', 't-kv');
  r.appendChild(el('span', 't-kv-k', k));
  var val = el('span', 't-kv-v', v);
  r.appendChild(val);
  if (onCopy) {
    var b = el('button', 't-kv-c', '复制');
    b.type = 'button';
    on(b, 'click', function (e) {
      e.stopPropagation();
      copy(v);
    });
    r.appendChild(b);
  } else {
    r.appendChild(el('span', 't-kv-c ghost', ''));
  }
  parent.appendChild(r);
  return r;
}

export function section(parent, title) {
  var h = el('div', 't-sec', title);
  parent.appendChild(h);
  return h;
}
