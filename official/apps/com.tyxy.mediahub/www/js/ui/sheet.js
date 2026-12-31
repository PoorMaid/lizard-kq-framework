import { el, clear } from '../core/dom.js';

export function openSheet(sheet) {
  if (!sheet) return;
  sheet.classList.add('on');
  sheet.dataset.open = '1';
}

export function closeSheet(sheet) {
  if (!sheet) return;
  sheet.classList.remove('on');
  sheet.dataset.open = '';
  var box = sheet.querySelector('.sheet-in');
  if (box) box.style.transform = '';
}

export function toggleSheet(sheet) {
  if (!sheet) return;
  if (sheet.classList.contains('on')) closeSheet(sheet);
  else openSheet(sheet);
}

export function bindSheet(sheet, onClose) {
  if (!sheet) return;
  var box = sheet.querySelector('.sheet-in');
  var startY = 0;
  var dy = 0;
  var dragging = false;
  sheet.addEventListener('click', function (e) {
    if (e.target === sheet) {
      closeSheet(sheet);
      if (onClose) onClose();
    }
  });
  if (!box) return;
  box.addEventListener('touchstart', function (e) {
    if (e.touches.length !== 1) return;
    if (box.scrollTop > 0) return;
    startY = e.touches[0].clientY;
    dy = 0;
    dragging = true;
  }, { passive: true });
  box.addEventListener('touchmove', function (e) {
    if (!dragging || e.touches.length !== 1) return;
    dy = e.touches[0].clientY - startY;
    if (dy > 0) {
      box.style.transform = 'translateY(' + dy + 'px)';
    }
  }, { passive: true });
  box.addEventListener('touchend', function () {
    if (!dragging) return;
    dragging = false;
    if (dy > 84) {
      closeSheet(sheet);
      if (onClose) onClose();
    } else {
      box.style.transform = '';
    }
    dy = 0;
  });
  box.addEventListener('touchcancel', function () {
    dragging = false;
    box.style.transform = '';
  });
}

export function menu(title, groups) {
  var wrapper = el('div', 'sheet');
  var inner = el('div', 'sheet-in menu-in');
  var html = title ? '<div class="menu-title">' + title + '</div>' : '';
  inner.innerHTML = html;
  (groups || []).forEach(function (g) {
    var row = el('div', 'menu-group');
    if (g.label) row.appendChild(el('div', 'menu-label', g.label));
    (g.items || []).forEach(function (it) {
      var b = el('button', 'menu-item' + (it.danger ? ' danger' : '') + (it.on ? ' on' : ''), it.label + (it.on ? '<i>✓</i>' : ''));
      b.addEventListener('click', function () {
        closeSheet(wrapper);
        setTimeout(function () {
          if (wrapper.parentNode) wrapper.parentNode.removeChild(wrapper);
        }, 220);
        if (it.onClick) it.onClick();
      });
      row.appendChild(b);
    });
    inner.appendChild(row);
  });
  var cancel = el('button', 'menu-cancel', '取消');
  cancel.addEventListener('click', function () {
    closeSheet(wrapper);
    setTimeout(function () {
      if (wrapper.parentNode) wrapper.parentNode.removeChild(wrapper);
    }, 220);
  });
  inner.appendChild(cancel);
  wrapper.appendChild(inner);
  document.body.appendChild(wrapper);
  bindSheet(wrapper);
  setTimeout(function () { openSheet(wrapper); }, 10);
  return wrapper;
}

export function confirmSheet(title, text, okLabel, onOk) {
  var wrapper = el('div', 'sheet');
  var inner = el('div', 'sheet-in menu-in');
  inner.innerHTML = '<div class="menu-title">' + title + '</div><div class="confirm-text">' + text + '</div>';
  var ok = el('button', 'primary', okLabel || '确定');
  ok.addEventListener('click', function () {
    closeSheet(wrapper);
    setTimeout(function () {
      if (wrapper.parentNode) wrapper.parentNode.removeChild(wrapper);
    }, 220);
    if (onOk) onOk();
  });
  var cancel = el('button', 'menu-cancel', '取消');
  cancel.addEventListener('click', function () {
    closeSheet(wrapper);
    setTimeout(function () {
      if (wrapper.parentNode) wrapper.parentNode.removeChild(wrapper);
    }, 220);
  });
  inner.appendChild(ok);
  inner.appendChild(cancel);
  wrapper.appendChild(inner);
  document.body.appendChild(wrapper);
  bindSheet(wrapper);
  setTimeout(function () { openSheet(wrapper); }, 10);
  return wrapper;
}

export function promptSheet(title, label, value, placeholder, onOk) {
  var wrapper = el('div', 'sheet');
  var inner = el('div', 'sheet-in menu-in');
  inner.innerHTML = '<div class="menu-title">' + title + '</div>';
  if (label) inner.appendChild(el('div', 'confirm-text', label));
  var input = document.createElement('input');
  input.className = 'kq-input';
  input.value = value == null ? '' : String(value);
  if (placeholder) input.placeholder = placeholder;
  inner.appendChild(input);
  var ok = el('button', 'primary', '确定');
  ok.addEventListener('click', function () {
    closeSheet(wrapper);
    setTimeout(function () {
      if (wrapper.parentNode) wrapper.parentNode.removeChild(wrapper);
    }, 220);
    if (onOk) onOk(input.value);
  });
  var cancel = el('button', 'menu-cancel', '取消');
  cancel.addEventListener('click', function () {
    closeSheet(wrapper);
    setTimeout(function () {
      if (wrapper.parentNode) wrapper.parentNode.removeChild(wrapper);
    }, 220);
  });
  inner.appendChild(ok);
  inner.appendChild(cancel);
  wrapper.appendChild(inner);
  document.body.appendChild(wrapper);
  bindSheet(wrapper);
  setTimeout(function () {
    openSheet(wrapper);
    input.focus();
    if (input.setSelectionRange) input.setSelectionRange(input.value.length, input.value.length);
  }, 10);
  return wrapper;
}

export function resetSheet(sheet, html) {
  var inner = sheet.querySelector('.sheet-in');
  if (inner) {
    clear(inner);
    inner.innerHTML = html;
  }
  return inner;
}
