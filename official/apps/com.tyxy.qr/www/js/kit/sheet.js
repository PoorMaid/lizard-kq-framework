import { $, el, clear, on } from './dom.js';

var HOST = null;

export function sheetHost() {
  if (HOST) return HOST;
  HOST = el('div', 'kq-sheet');
  HOST.innerHTML = '<div class="kq-sheet-in"></div>';
  document.body.appendChild(HOST);
  bindSheet(HOST);
  return HOST;
}

export function sheetBody(node) {
  var inNode = node && node.querySelector ? node.querySelector('.kq-sheet-in') : null;
  return inNode || node;
}

export function openSheet(node) {
  if (!node) return;
  node.classList.add('on');
  document.body.classList.add('kq-lock');
}

export function closeSheet(node) {
  if (!node) return;
  node.classList.remove('on');
  if (!document.querySelector('.kq-sheet.on')) document.body.classList.remove('kq-lock');
}

export function bindSheet(node) {
  var inNode = sheetBody(node);
  if (!inNode) return;
  var handle = node.querySelector ? (node.querySelector('.kq-grip') || node.querySelector('.kq-sheet-head') || node.querySelector('.kq-sheet-title')) : null;
  var target = handle || inNode;
  var zone = handle ? 100000 : 56;
  var startY = 0;
  var dy = 0;
  var drag = false;
  function reset() {
    drag = false;
    dy = 0;
    inNode.style.transform = '';
  }
  on(node, 'click', function (e) {
    if (e.target === node) closeSheet(node);
  });
  on(target, 'touchstart', function (e) {
    if (!e.touches || !e.touches.length) return;
    if (!handle) {
      var top = inNode.getBoundingClientRect().top;
      if (e.touches[0].clientY - top > zone) return;
    }
    if (inNode.scrollTop > 0) return;
    drag = true;
    dy = 0;
    startY = e.touches[0].clientY;
  }, { passive: true });
  on(target, 'touchmove', function (e) {
    if (!drag || !e.touches || !e.touches.length) return;
    dy = e.touches[0].clientY - startY;
    if (dy > 0) {
      inNode.style.transform = 'translateY(' + Math.min(dy, 240) + 'px)';
    } else if (inNode.style.transform) {
      inNode.style.transform = '';
    }
  }, { passive: true });
  on(target, 'touchend', function () {
    if (!drag) return;
    var close = dy > 96;
    reset();
    if (close) closeSheet(node);
  });
  on(target, 'touchcancel', reset);
}

export function buildSheet(cls) {
  var node = el('div', 'kq-sheet' + (cls ? ' ' + cls : ''));
  node.innerHTML = '<div class="kq-sheet-in"><div class="kq-grip"></div><div class="kq-sheet-body"></div></div>';
  document.body.appendChild(node);
  bindSheet(node);
  return node;
}

export function menu(title, items) {
  return new Promise(function (resolve) {
    var node = buildSheet('kq-menu');
    var body = node.querySelector('.kq-sheet-body');
    if (title) body.appendChild(el('div', 'kq-menu-title', title));
    var done = false;
    function finish(v) {
      if (done) return;
      done = true;
      closeSheet(node);
      setTimeout(function () {
        if (node.parentNode) node.parentNode.removeChild(node);
      }, 240);
      resolve(v);
    }
    items.forEach(function (it) {
      var row = el('button', 'kq-menu-item' + (it.danger ? ' danger' : ''));
      row.type = 'button';
      row.appendChild(el('span', 'kq-menu-label', it.label));
      if (it.note) row.appendChild(el('span', 'kq-menu-note', it.note));
      on(row, 'click', function () {
        finish(it.value);
      });
      body.appendChild(row);
    });
    var cancel = el('button', 'kq-menu-cancel', '取消');
    cancel.type = 'button';
    on(cancel, 'click', function () {
      finish(null);
    });
    body.appendChild(cancel);
    on(node, 'click', function (e) {
      if (e.target === node) finish(null);
    });
    openSheet(node);
  });
}

export function confirmSheet(opt) {
  opt = opt || {};
  return new Promise(function (resolve) {
    var node = buildSheet('kq-confirm');
    var body = node.querySelector('.kq-sheet-body');
    body.appendChild(el('div', 'kq-confirm-title', opt.title || '确认'));
    if (opt.text) body.appendChild(el('div', 'kq-confirm-text', opt.text));
    var row = el('div', 'kq-confirm-row');
    var no = el('button', 'kq-btn ghost', opt.cancel || '取消');
    var yes = el('button', 'kq-btn' + (opt.danger ? ' danger' : ''), opt.ok || '确定');
    no.type = 'button';
    yes.type = 'button';
    on(no, 'click', function () {
      closeSheet(node);
      resolve(false);
      setTimeout(function () {
        if (node.parentNode) node.parentNode.removeChild(node);
      }, 240);
    });
    on(yes, 'click', function () {
      closeSheet(node);
      resolve(true);
      setTimeout(function () {
        if (node.parentNode) node.parentNode.removeChild(node);
      }, 240);
    });
    row.appendChild(no);
    row.appendChild(yes);
    body.appendChild(row);
    on(node, 'click', function (e) {
      if (e.target === node) resolve(false);
    });
    openSheet(node);
  });
}

export function promptSheet(opt) {
  opt = opt || {};
  return new Promise(function (resolve) {
    var node = buildSheet('kq-prompt');
    var body = node.querySelector('.kq-sheet-body');
    body.appendChild(el('div', 'kq-confirm-title', opt.title || '输入'));
    if (opt.label) body.appendChild(el('div', 'kq-field-label', opt.label));
    var input = opt.multiline ? el('textarea', 'kq-input area') : el('input', 'kq-input');
    input.value = opt.value == null ? '' : String(opt.value);
    if (opt.placeholder) input.placeholder = opt.placeholder;
    if (opt.type) input.type = opt.type;
    if (opt.maxlength) input.maxLength = opt.maxlength;
    body.appendChild(input);
    if (opt.hint) body.appendChild(el('div', 'kq-hint', opt.hint));
    var row = el('div', 'kq-confirm-row');
    var no = el('button', 'kq-btn ghost', '取消');
    var yes = el('button', 'kq-btn', opt.ok || '确定');
    no.type = 'button';
    yes.type = 'button';
    function finish(v) {
      closeSheet(node);
      setTimeout(function () {
        if (node.parentNode) node.parentNode.removeChild(node);
      }, 240);
      resolve(v);
    }
    on(no, 'click', function () {
      finish(null);
    });
    on(yes, 'click', function () {
      finish(input.value);
    });
    on(node, 'click', function (e) {
      if (e.target === node) finish(null);
    });
    row.appendChild(no);
    row.appendChild(yes);
    body.appendChild(row);
    openSheet(node);
    setTimeout(function () {
      input.focus();
      if (input.setSelectionRange && opt.select !== false) input.setSelectionRange(input.value.length, input.value.length);
    }, 260);
  });
}

var toastBox = null;

export function toast(text, ms) {
  if (!text) return;
  var last = toastBox && toastBox.lastChild;
  if (last && last.textContent === String(text)) return;
  if (!toastBox) {
    toastBox = el('div', 'kq-toasts');
    document.body.appendChild(toastBox);
  }
  var n = el('div', 'kq-toast', String(text));
  toastBox.appendChild(n);
  setTimeout(function () {
    n.classList.add('out');
    setTimeout(function () {
      if (n.parentNode) n.parentNode.removeChild(n);
    }, 260);
  }, ms || 1800);
  while (toastBox.children.length > 3) toastBox.removeChild(toastBox.firstChild);
}
