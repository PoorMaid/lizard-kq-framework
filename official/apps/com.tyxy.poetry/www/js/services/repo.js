import { docStore } from '../kit/store.js';

var store = docStore('poetry.json', { done: {} });

export var repo = {
  data: null,

  async load() {
    await store.load();
    if (!store.data.done || typeof store.data.done !== 'object') store.data.done = {};
    repo.data = store.data.done;
    return repo.data;
  },

  isDone(title) {
    return !!repo.data[title];
  },

  toggle(title) {
    if (repo.data[title]) delete repo.data[title];
    else repo.data[title] = true;
    store.saveSoon();
  },

  markDone(title) {
    repo.data[title] = true;
    store.saveSoon();
  },

  count() {
    return Object.keys(repo.data).length;
  }
};
