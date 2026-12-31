var host = null;
var warned = false;

export function bridge() {
  if (host) return host;
  if (typeof window.kq === 'function') {
    host = window.kq;
    return host;
  }
  if (window.kq && typeof window.kq.call === 'function') {
    host = window.kq.call;
    return host;
  }
  throw new Error('框架桥未就绪');
}

export async function call(name, params) {
  var k;
  try {
    k = bridge();
  } catch (e) {
    return null;
  }
  try {
    return await k(name, params || {});
  } catch (e) {
    return null;
  }
}

export async function toast(text) {
  var k;
  try {
    k = bridge();
  } catch (e) {
    return;
  }
  try {
    await k('ui.toast', { text: String(text || '') });
  } catch (e) {
  }
}

export function debounce(fn, ms) {
  var t = 0;
  return function () {
    var a = arguments;
    clearTimeout(t);
    t = setTimeout(function () {
      fn.apply(null, a);
    }, ms);
  };
}

function kvBridge() {
  if (typeof window === 'undefined') return null;
  var b = window.kq;
  if (b && typeof b.kvGet === 'function' && typeof b.kvSet === 'function') return b;
  return null;
}

function persist(file, obj) {
  var text;
  try {
    text = JSON.stringify(obj == null ? {} : obj);
  } catch (e) {
    return Promise.resolve(false);
  }
  var b = kvBridge();
  if (!b) {
    return call('file.write', { path: file, scope: 'app', data: text }).then(function () {
      return true;
    }).catch(function () {
      warnData();
      return false;
    });
  }
  var saved = false;
  return Promise.resolve(b.kvSet(file, text)).then(function () {
    saved = true;
  }).catch(function () {
  }).then(function () {
    return call('file.write', { path: file, scope: 'app', data: text }).then(function () {
      return true;
    }).catch(function () {
      return saved;
    });
  }).then(function (ok) {
    if (!ok) warnData();
    return ok;
  });
}

function warnData() {
  if (warned) return;
  warned = true;
  call('log.write', { level: 'warn', text: '快程序数据未能保存' });
  toast('数据没有保存成功，请到权限中心查看「私有目录」');
}

function restore(file) {
  var b = kvBridge();
  var fromKv = b ? Promise.resolve(b.kvGet(file)).then(function (r) {
    if (!r || !r.has || !r.v) return null;
    try {
      var v = JSON.parse(r.v);
      return v && typeof v === 'object' ? v : null;
    } catch (e) {
      return null;
    }
  }).catch(function () {
    return null;
  }) : Promise.resolve(null);
  return fromKv.then(function (v) {
    if (v) return v;
    return call('file.read', { path: file, scope: 'app' }).then(function (r) {
      var raw = null;
      if (r && typeof r === 'object') {
        raw = r.text || null;
        if (!raw && r.b64) {
          try {
            raw = decodeURIComponent(escape(atob(r.b64)));
          } catch (e) {
            raw = null;
          }
        }
      }
      if (!raw) return null;
      try {
        var o = JSON.parse(raw);
        if (o && typeof o === 'object') {
          persist(file, o);
          return o;
        }
      } catch (e) {
      }
      return null;
    }).catch(function () {
      return null;
    });
  });
}

export function store(file, defaults) {
  var api = {
    data: null,
    ready: false,
    async load() {
      var v = await restore(file);
      api.data = v && typeof v === 'object' ? v : (typeof defaults === 'function' ? defaults() : JSON.parse(JSON.stringify(defaults || {})));
      api.ready = true;
      return api.data;
    },
    save() {
      if (!api.ready) return;
      return persist(file, api.data || {});
    }
  };
  api.saveSoon = function () {
    api.save();
    api.later();
  };
  api.later = debounce(api.save, 320);
  return api;
}

export function el(tag, cls, text) {
  var e = document.createElement(tag);
  if (cls) e.className = cls;
  if (text != null) e.textContent = String(text);
  return e;
}

export function esc(s) {
  return String(s == null ? '' : s).replace(/[&<>"']/g, function (c) {
    return { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c];
  });
}

var toastTimer = 0;

export function tip(text) {
  var t = document.querySelector('.toast');
  if (!t) {
    t = el('div', 'toast');
    document.body.appendChild(t);
  }
  t.textContent = String(text || '');
  t.classList.add('on');
  clearTimeout(toastTimer);
  toastTimer = setTimeout(function () {
    t.classList.remove('on');
  }, 1800);
}

export function bytes(n) {
  if (!n || n < 0) return '0 B';
  var u = ['B', 'KB', 'MB', 'GB', 'TB'];
  var i = 0;
  var v = n;
  while (v >= 1024 && i < u.length - 1) {
    v /= 1024;
    i++;
  }
  return (i === 0 ? v : v.toFixed(v >= 100 ? 0 : 1)) + ' ' + u[i];
}

export function pad(n, w) {
  var s = String(n);
  while (s.length < (w || 2)) s = '0' + s;
  return s;
}

export function stamp(t) {
  var d = new Date(t);
  return d.getFullYear() + '-' + pad(d.getMonth() + 1) + '-' + pad(d.getDate()) + ' ' + pad(d.getHours()) + ':' + pad(d.getMinutes());
}

export function bar(title, sub, actions) {
  var b = el('div', 'bar');
  var g = el('div', 'grow');
  g.appendChild(el('h1', null, title));
  if (sub) g.appendChild(el('div', 'sub', sub));
  b.appendChild(g);
  (actions || []).forEach(function (a) {
    b.appendChild(a);
  });
  return b;
}

export function body() {
  return el('div', 'body');
}

export function btn(text, cls, fn) {
  var b = el('button', 'btn ' + (cls || ''), text);
  if (fn) b.addEventListener('click', fn);
  return b;
}
