import { docStore, uid } from '../kit/store.js';

var store = docStore('note.json', { notes: [] });

function normalize(n) {
  if (!Array.isArray(n.tags)) n.tags = [];
  if (typeof n.ts !== 'number') n.ts = Date.now();
  if (typeof n.pin !== 'boolean') n.pin = false;
  return n;
}

export var repo = {
  data: null,

  async load() {
    await store.load();
    var d = store.data;
    if (!Array.isArray(d.notes)) d.notes = [];
    d.notes.forEach(normalize);
    repo.data = d;
    return d;
  },

  saveSoon() {
    store.saveSoon();
  },

  all() {
    return repo.data.notes;
  },

  get(id) {
    var list = repo.data.notes;
    for (var i = 0; i < list.length; i++) if (list[i].id === id) return list[i];
    return null;
  },

  add(obj) {
    var n = normalize(Object.assign({ id: uid('n'), title: '', body: '', tags: [], ts: Date.now(), pin: false }, obj || {}));
    repo.data.notes.unshift(n);
    repo.saveSoon();
    return n;
  },

  update(id, patch) {
    var n = repo.get(id);
    if (!n) return null;
    Object.assign(n, patch);
    normalize(n);
    repo.saveSoon();
    return n;
  },

  remove(id) {
    repo.data.notes = repo.data.notes.filter(function (x) {
      return x.id !== id;
    });
    repo.saveSoon();
  },

  togglePin(id) {
    var n = repo.get(id);
    if (!n) return false;
    n.pin = !n.pin;
    repo.saveSoon();
    return n.pin;
  },

  allTags() {
    var set = [];
    repo.data.notes.forEach(function (n) {
      n.tags.forEach(function (t) {
        if (t && set.indexOf(t) < 0) set.push(t);
      });
    });
    return set;
  },

  list(q, tag) {
    var k = String(q || '').trim().toLowerCase();
    return repo.data.notes.filter(function (n) {
      if (tag && n.tags.indexOf(tag) < 0) return false;
      if (!k) return true;
      var hay = (n.title + ' ' + n.body + ' ' + n.tags.join(' ')).toLowerCase();
      return hay.indexOf(k) >= 0;
    }).sort(function (a, b) {
      if (a.pin !== b.pin) return a.pin ? -1 : 1;
      return b.ts - a.ts;
    });
  }
};
