import { docStore, uid } from '../kit/store.js';

var store = docStore('bmi.json', { history: [] });

export var repo = {
  data: null,

  async load() {
    await store.load();
    if (!Array.isArray(store.data.history)) store.data.history = [];
    repo.data = store.data.history;
    return repo.data;
  },

  add(entry) {
    repo.data.unshift(Object.assign({ id: uid('b') }, entry));
    if (repo.data.length > 30) repo.data.pop();
    store.saveSoon();
  },

  remove(id) {
    repo.data = repo.data.filter(function (x) { return x.id !== id; });
    store.saveSoon();
  }
};
