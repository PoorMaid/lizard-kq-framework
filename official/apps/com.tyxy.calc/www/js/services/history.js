import { docStore } from '../kit/store.js';

var store = docStore('calc.json', { history: [] });

export var history = {
  data: null,

  async load() {
    await store.load();
    if (!Array.isArray(store.data.history)) store.data.history = [];
    history.data = store.data.history;
    return history.data;
  },

  add(entry) {
    history.data.unshift(entry);
    if (history.data.length > 40) history.data.pop();
    store.saveSoon();
  },

  clear() {
    history.data = [];
    store.saveSoon();
  }
};
