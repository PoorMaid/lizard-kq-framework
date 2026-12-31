export function $(sel, root) {
  return (root || document).querySelector(sel);
}

export function $$(sel, root) {
  return Array.prototype.slice.call((root || document).querySelectorAll(sel));
}

export function el(tag, cls, text) {
  var n = document.createElement(tag);
  if (cls) n.className = cls;
  if (text != null) n.textContent = String(text);
  return n;
}

export function clear(node) {
  if (!node) return node;
  while (node.firstChild) node.removeChild(node.firstChild);
  return node;
}

export function on(node, ev, fn, opt) {
  if (!node || !fn) return function () {
  };
  node.addEventListener(ev, fn, opt || false);
  return function () {
    try {
      node.removeEventListener(ev, fn, opt || false);
    } catch (e) {
    }
  };
}

export function off(node, ev, fn) {
  if (!node) return;
  node.removeEventListener(ev, fn);
}

export function debounce(fn, ms) {
  var t = 0;
  return function () {
    var args = arguments;
    var self = this;
    clearTimeout(t);
    t = setTimeout(function () {
      fn.apply(self, args);
    }, ms || 200);
  };
}

export function throttle(fn, ms) {
  var last = 0;
  var timer = 0;
  return function () {
    var args = arguments;
    var self = this;
    var now = Date.now();
    var wait = ms - (now - last);
    if (wait <= 0) {
      last = now;
      fn.apply(self, args);
    } else if (!timer) {
      timer = setTimeout(function () {
        timer = 0;
        last = Date.now();
        fn.apply(self, args);
      }, wait);
    }
  };
}

export function press(node, ms, fn) {
  var timer = 0;
  var sx = 0;
  var sy = 0;
  var fired = false;
  function stop() {
    clearTimeout(timer);
    timer = 0;
  }
  on(node, 'touchstart', function (e) {
    if (e.touches && e.touches.length > 1) return;
    var t = e.touches ? e.touches[0] : e;
    sx = t.clientX;
    sy = t.clientY;
    fired = false;
    stop();
    timer = setTimeout(function () {
      fired = true;
      fn(e);
    }, ms || 480);
  }, { passive: true });
  on(node, 'touchmove', function (e) {
    var t = e.touches ? e.touches[0] : e;
    if (Math.abs(t.clientX - sx) > 12 || Math.abs(t.clientY - sy) > 12) stop();
  }, { passive: true });
  on(node, 'touchend', stop);
  on(node, 'touchcancel', stop);
  on(node, 'mousedown', function (e) {
    stop();
    timer = setTimeout(function () {
      fired = true;
      fn(e);
    }, ms || 480);
  });
  on(node, 'mouseup', stop);
  on(node, 'mouseleave', stop);
  on(node, 'contextmenu', function (e) {
    e.preventDefault();
  });
  return function () {
    return fired;
  };
}

export function idle(fn) {
  if (window.requestIdleCallback) window.requestIdleCallback(fn, { timeout: 800 });
  else setTimeout(fn, 16);
}

export function nextFrame(fn) {
  requestAnimationFrame(function () {
    requestAnimationFrame(fn);
  });
}

export function scrollTop(node) {
  if (node) node.scrollTop = 0;
}

export function show(node, yes) {
  if (node) node.style.display = yes ? '' : 'none';
}

export function addCls(node, cls) {
  if (node && node.classList) node.classList.add(cls);
}

export function delCls(node, cls) {
  if (node && node.classList) node.classList.remove(cls);
}

export function toggleCls(node, cls, yes) {
  if (!node || !node.classList) return;
  if (yes) node.classList.add(cls);
  else node.classList.remove(cls);
}

export function cssVar(name, value) {
  document.documentElement.style.setProperty(name, value);
}
