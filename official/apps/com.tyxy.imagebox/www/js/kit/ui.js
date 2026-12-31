import { el, clear, on, $ } from './dom.js';
import { toast } from './sheet.js';

export function seg(node, items, value, onChange) {
  if (!node) return;
  clear(node);
  items.forEach(function (it) {
    var b = el('button', 'kq-seg-item' + (it.value === value ? ' on' : ''), it.label);
    b.type = 'button';
    b.setAttribute('data-v', it.value);
    on(b, 'click', function () {
      onChange(it.value);
    });
    node.appendChild(b);
  });
}

export function chips(node, items, isOn, onPick) {
  if (!node) return;
  clear(node);
  items.forEach(function (it) {
    var b = el('button', 'kq-chip' + (isOn(it) ? ' on' : ''), it.label);
    b.type = 'button';
    on(b, 'click', function () {
      onPick(it);
    });
    node.appendChild(b);
  });
}

export function empty(node, title, sub, action) {
  if (!node) return;
  clear(node);
  var box = el('div', 'kq-empty');
  box.appendChild(el('div', 'kq-empty-icon', action && action.icon ? action.icon : '◌'));
  box.appendChild(el('div', 'kq-empty-title', title || '这里还没有内容'));
  if (sub) box.appendChild(el('div', 'kq-empty-sub', sub));
  if (action && action.label) {
    var b = el('button', 'kq-btn', action.label);
    b.type = 'button';
    on(b, 'click', action.onClick);
    box.appendChild(b);
  }
  node.appendChild(box);
}

export function loading(node, text) {
  if (!node) return;
  clear(node);
  var box = el('div', 'kq-loading');
  box.appendChild(el('div', 'kq-spin'));
  box.appendChild(el('div', 'kq-loading-text', text || '处理中'));
  node.appendChild(box);
}

export function field(parent, label, node, hint) {
  var wrap = el('label', 'kq-field');
  wrap.appendChild(el('span', 'kq-field-label', label));
  wrap.appendChild(node);
  if (hint) wrap.appendChild(el('span', 'kq-hint', hint));
  parent.appendChild(wrap);
  return wrap;
}

export function input(opt) {
  opt = opt || {};
  var n = opt.multiline ? el('textarea', 'kq-input area') : el('input', 'kq-input');
  if (opt.type) n.type = opt.type;
  if (opt.value != null) n.value = String(opt.value);
  if (opt.placeholder) n.placeholder = opt.placeholder;
  if (opt.maxlength) n.maxLength = opt.maxlength;
  if (opt.inputmode) n.setAttribute('inputmode', opt.inputmode);
  return n;
}

export function button(label, cls, onClick) {
  var b = el('button', 'kq-btn' + (cls ? ' ' + cls : ''), label);
  b.type = 'button';
  if (onClick) on(b, 'click', onClick);
  return b;
}

export function row(parent, opt) {
  var r = el('div', 'kq-row' + (opt.cls ? ' ' + opt.cls : ''));
  if (opt.icon) {
    var ic = el('div', 'kq-row-icon' + (opt.iconCls ? ' ' + opt.iconCls : ''), opt.icon);
    r.appendChild(ic);
  }
  var mid = el('div', 'kq-row-mid');
  mid.appendChild(el('div', 'kq-row-title', opt.title || ''));
  if (opt.sub) mid.appendChild(el('div', 'kq-row-sub', opt.sub));
  r.appendChild(mid);
  if (opt.right) {
    var rt = el('div', 'kq-row-right');
    if (typeof opt.right === 'string') rt.textContent = opt.right;
    else rt.appendChild(opt.right);
    r.appendChild(rt);
  }
  if (opt.onClick) on(r, 'click', opt.onClick);
  if (parent) parent.appendChild(r);
  return r;
}

export function kv(parent, key, value) {
  var r = el('div', 'kq-kv');
  r.appendChild(el('span', 'kq-kv-k', key));
  var v = el('span', 'kq-kv-v', value);
  r.appendChild(v);
  parent.appendChild(r);
  return v;
}

export function fab(label, onClick) {
  var b = el('button', 'kq-fab', label);
  b.type = 'button';
  on(b, 'click', onClick);
  document.body.appendChild(b);
  return b;
}

export function badge(node, n) {
  if (!node) return;
  if (!n) {
    node.style.display = 'none';
    node.textContent = '';
    return;
  }
  node.style.display = '';
  node.textContent = n > 99 ? '99+' : String(n);
}

export function switchRow(parent, label, sub, value, onChange) {
  var r = el('div', 'kq-row');
  var mid = el('div', 'kq-row-mid');
  mid.appendChild(el('div', 'kq-row-title', label));
  if (sub) mid.appendChild(el('div', 'kq-row-sub', sub));
  r.appendChild(mid);
  var sw = el('button', 'kq-switch' + (value ? ' on' : ''));
  sw.type = 'button';
  on(sw, 'click', function () {
    var next = !sw.classList.contains('on');
    if (next) sw.classList.add('on');
    else sw.classList.remove('on');
    onChange(next);
  });
  r.appendChild(sw);
  if (parent) parent.appendChild(r);
  return sw;
}
