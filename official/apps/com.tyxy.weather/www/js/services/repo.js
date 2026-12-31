import { docStore } from '../kit/store.js';

var store = docStore('weather.json', { city: null });

export var repo = {
  city: null,

  async load() {
    await store.load();
    repo.city = store.data.city || null;
    return repo.city;
  },

  save(city) {
    repo.city = city;
    store.data.city = city;
    store.saveSoon();
  }
};
