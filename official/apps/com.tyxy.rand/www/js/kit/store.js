import { readJSON, writeJSON, mkdir } from './kq.js';
import { debounce } from './dom.js';

function bridge() {
  if (typeof window === 'undefined') return null;
  var b = window.kq;
  if (b && typeof b.kvGet === 'function' && typeof b.kvSet === 'function') return b;
  return null;
}

function put(file, obj) {
  var text;
  try {
    text = JSON.stringify(obj == null ? {} : obj);
  } catch (e) {
    return Promise.resolve(false);
  }
  var b = bridge();
  if (!b) {
    return writeJSON(file, obj == null ? {} : obj, 'app').then(function () {
      return true;
    }).catch(function () {
      return false;
    });
  }
  var saved = false;
  return Promise.resolve(b.kvSet(file, text)).then(function () {
    saved = true;
  }).catch(function () {
  }).then(function () {
    return writeJSON(file, obj == null ? {} : obj, 'app').then(function () {
      return true;
    }).catch(function () {
      return saved;
    });
  });
}

function take(file) {
  var fromKv = function () {
    var b = bridge();
    if (!b) return Promise.resolve(null);
    return Promise.resolve(b.kvGet(file)).then(function (r) {
      if (!r || !r.has || !r.v) return null;
      try {
        var v = JSON.parse(r.v);
        return v && typeof v === 'object' ? v : null;
      } catch (e) {
        return null;
      }
    }).catch(function () {
      return null;
    });
  };
  return fromKv().then(function (v) {
    if (v) return v;
    return readJSON(file, 'app').then(function (raw) {
      if (raw && typeof raw === 'object') {
        put(file, raw);
        return raw;
      }
      return null;
    });
  });
}

export function uid(prefix) {
  return (prefix || 'i') + Date.now().toString(36) + Math.random().toString(36).slice(2, 7);
}

export function settings(name, defaults) {
  var api = {
    data: null,
    file: (name || 'settings') + '.json',
    async load() {
      var raw = await take(api.file);
      api.data = Object.assign({}, defaults || {}, raw && typeof raw === 'object' ? raw : {});
      return api.data;
    },
    get(key, dft) {
      if (!api.data) return dft;
      return api.data[key] == null ? dft : api.data[key];
    },
    set(key, value) {
      if (!api.data) api.data = Object.assign({}, defaults || {});
      api.data[key] = value;
      api.saveSoon();
      return value;
    },
    patch(obj) {
      if (!api.data) api.data = Object.assign({}, defaults || {});
      for (var k in obj) {
        if (Object.prototype.hasOwnProperty.call(obj, k)) api.data[k] = obj[k];
      }
      api.saveSoon();
    },
    save() {
      return put(api.file, api.data || {});
    }
  };
  api.saveSoon = function () {
    api.save();
    api.later();
  };
  api.later = debounce(api.save, 320);
  return api;
}

export function docStore(file, defaults) {
  var api = {
    data: null,
    file: file,
    async load() {
      var raw = await take(file);
      api.data = raw && typeof raw === 'object' ? raw : (typeof defaults === 'function' ? defaults() : Object.assign({}, defaults || {}));
      return api.data;
    },
    save() {
      return put(api.file, api.data || {});
    }
  };
  api.saveSoon = function () {
    api.save();
    api.later();
  };
  api.later = debounce(api.save, 320);
  return api;
}

export async function ensureDir(path) {
  try {
    await mkdir(path, 'app');
  } catch (e) {
  }
}

export function trimList(list, max) {
  if (!list || list.length <= max) return list || [];
  return list.slice(0, max);
}

export function findIndex(list, fn) {
  for (var i = 0; i < list.length; i++) {
    if (fn(list[i], i)) return i;
  }
  return -1;
}

export function sortBy(list, fn, desc) {
  var arr = list.slice();
  arr.sort(function (a, b) {
    var x = fn(a);
    var y = fn(b);
    if (x === y) return 0;
    var r = x > y ? 1 : -1;
    return desc ? -r : r;
  });
  return arr;
}
