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
  var k = await waitBridge(6000);
  if (!k) return null;
  try {
    return await k(name, params || {});
  } catch (e) {
    return null;
  }
}

export async function toast(text) {
  var k = await waitBridge(3000);
  if (!k) return;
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

function waitBridge(ms) {
  return new Promise(function (res) {
    var t0 = Date.now();
    (function tick() {
      var b = null;
      try {
        b = bridge();
      } catch (e) {
        b = null;
      }
      if (b) return res(b);
      if (Date.now() - t0 >= (ms || 6000)) return res(null);
      setTimeout(tick, 50);
    })();
  });
}

export async function callStrict(name, params) {
  var k = await waitBridge(6000);
  if (!k) throw new Error('框架桥未就绪');
  return await k(name, params || {});
}

function kvOf(k) {
  if (!k) return null;
  if (typeof k.kvGet !== 'function' || typeof k.kvSet !== 'function') return null;
  return k;
}

function persist(file, obj) {
  var text;
  try {
    text = JSON.stringify(obj == null ? {} : obj);
  } catch (e) {
    return Promise.resolve(false);
  }
  return waitBridge(6000).then(function (k) {
    if (!k) {
      warnData();
      return false;
    }
    var kv = kvOf(k);
    var toKv = kv ? Promise.resolve(kv.kvSet(file, text)).then(function () {
      return true;
    }).catch(function () {
      return false;
    }) : Promise.resolve(false);
    var toFile = Promise.resolve(k('file.write', { path: file, scope: 'app', data: text })).then(function () {
      return true;
    }).catch(function () {
      return false;
    });
    return Promise.all([toKv, toFile]).then(function (r) {
      if (r[0] || r[1]) return true;
      warnData();
      return false;
    });
  });
}

function warnData() {
  if (warned) return;
  warned = true;
  call('log.write', { level: 'warn', text: '快程序数据保存失败' });
  toast('数据没有保存成功，去「存储管理」看这个快程序的数据占用');
}

function takeKv(k, file) {
  var kv = kvOf(k);
  if (!kv) return Promise.resolve(null);
  return Promise.resolve(kv.kvGet(file)).then(function (r) {
    if (!r || !r.has || typeof r.v !== 'string' || r.v.length === 0) return null;
    try {
      var v = JSON.parse(r.v);
      return v && typeof v === 'object' ? v : null;
    } catch (e) {
      return null;
    }
  }).catch(function () {
    return null;
  });
}

function takeFile(k, file) {
  return Promise.resolve(k('file.read', { path: file, scope: 'app' })).then(function (r) {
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
      return o && typeof o === 'object' ? o : null;
  } catch (e) {
      return null;
    }
  }).catch(function () {
    return null;
  });
}

function restore(file) {
  return waitBridge(6000).then(function (k) {
    if (!k) return null;
    return Promise.all([takeKv(k, file), takeFile(k, file)]).then(function (r) {
      var kv = r[0];
      var fl = r[1];
      if (kv && fl) return kv;
      if (kv || fl) return kv || fl;
      return null;
    });
  });
}

function fresh(defaults) {
  try {
    return typeof defaults === 'function' ? defaults() : JSON.parse(JSON.stringify(defaults || {}));
  } catch (e) {
    return {};
  }
}

export function store(file, defaults) {
  var api = {
    data: fresh(defaults),
    ready: false,
    held: false,
    async load() {
      var v = await restore(file);
      api.data = v && typeof v === 'object' ? v : fresh(defaults);
      api.ready = true;
      if (api.held) {
        api.held = false;
        persist(file, api.data || {});
      }
      return api.data;
    },
    save() {
      if (!api.ready) {
        api.held = true;
        return Promise.resolve();
      }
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

export function notify(opts) {
  return call('ui.notify', opts || {});
}

export function notifyPending() {
  return call('ui.notify.pending', {});
}

export function onNotify(fn) {
  window.kqNotify = function (ev) {
    try {
      fn(ev);
    } catch (e) {}
  };
  setTimeout(async function () {
    var r = await notifyPending();
    if (r && r.event) {
      try {
        fn(r.event);
      } catch (e) {}
    }
  }, 900);
}
