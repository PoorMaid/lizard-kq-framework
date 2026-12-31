export function $(id) {
  return document.getElementById(id);
}

export function $$(sel, root) {
  return Array.prototype.slice.call((root || document).querySelectorAll(sel));
}

export function el(tag, cls, html) {
  var e = document.createElement(tag);
  if (cls) e.className = cls;
  if (html != null) e.innerHTML = html;
  return e;
}

export function clear(node) {
  if (!node) return node;
  while (node.firstChild) node.removeChild(node.firstChild);
  return node;
}

export function on(node, type, fn, opt) {
  if (node) node.addEventListener(type, fn, opt);
  return node;
}

export function debounce(fn, ms) {
  var t = 0;
  return function () {
    var args = arguments;
    var self = this;
    clearTimeout(t);
    t = setTimeout(function () { fn.apply(self, args); }, ms || 200);
  };
}

export function press(node, ms, fn) {
  var timer = 0;
  var fired = false;
  function start(e) {
    if (e.touches && e.touches.length > 1) return;
    fired = false;
    timer = setTimeout(function () {
      fired = true;
      fn(e);
    }, ms || 480);
  }
  function stop() {
    clearTimeout(timer);
  }
  node.addEventListener('touchstart', start, { passive: true });
  node.addEventListener('touchmove', stop, { passive: true });
  node.addEventListener('touchend', stop);
  node.addEventListener('touchcancel', stop);
  node.addEventListener('mousedown', start);
  node.addEventListener('mouseup', stop);
  node.addEventListener('mouseleave', stop);
  node.addEventListener('contextmenu', function (e) {
    e.preventDefault();
    if (!fired) fn(e);
  });
  return function suppressed() {
    var v = fired;
    fired = false;
    return v;
  };
}

export function idle(fn) {
  if (window.requestAnimationFrame) {
    window.requestAnimationFrame(function () { fn(); });
  } else {
    setTimeout(fn, 16);
  }
}
