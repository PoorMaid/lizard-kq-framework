import { readJSON, writeJSON, mkdir } from './kq.js';
import { debounce } from './dom.js';

export function uid(prefix) {
  return (prefix || 'i') + Date.now().toString(36) + Math.random().toString(36).slice(2, 7);
}

export function settings(name, defaults) {
  var api = {
    data: null,
    file: (name || 'settings') + '.json',
    async load() {
      var raw = await readJSON(api.file, 'app');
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
      return writeJSON(api.file, api.data || {}, 'app').catch(function () {
      });
    }
  };
  api.saveSoon = debounce(api.save, 350);
  return api;
}

export function docStore(file, defaults) {
  var api = {
    data: null,
    file: file,
    async load() {
      var raw = await readJSON(file, 'app');
      api.data = raw && typeof raw === 'object' ? raw : (typeof defaults === 'function' ? defaults() : Object.assign({}, defaults || {}));
      return api.data;
    },
    save() {
      return writeJSON(api.file, api.data || {}, 'app').catch(function () {
      });
    }
  };
  api.saveSoon = debounce(api.save, 300);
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
