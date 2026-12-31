import { docStore } from '../kit/store.js';
import { WORDS } from './words.js';

var INTERVALS = [0, 1, 2, 4, 7, 15, 30];
var store = docStore('words.json', { state: {} });

var repo = {
  state: {},
  deck: [],

  async load() {
    await store.load();
    if (!store.data.state || typeof store.data.state !== 'object') store.data.state = {};
    repo.state = store.data.state;
    return repo.state;
  },

  rec(w) {
    var k = w[0];
    if (!repo.state[k]) repo.state[k] = { lv: 0, due: 0 };
    return repo.state[k];
  },

  buildDeck() {
    var now = Date.now();
    var due = WORDS.filter(function (w) {
      var r = repo.rec(w);
      return r.lv > 0 && r.due <= now;
    });
    var fresh = WORDS.filter(function (w) {
      return repo.rec(w).lv === 0;
    });
    repo.deck = due.concat(fresh).slice(0, 30);
    if (!repo.deck.length) repo.deck = WORDS.slice();
    return repo.deck;
  },

  mark(word, ok) {
    var w = WORDS.find(function (x) { return x[0] === word; });
    if (!w) return;
    var r = repo.rec(w);
    if (ok) {
      r.lv = Math.min(6, r.lv + 1);
      r.due = Date.now() + INTERVALS[r.lv] * 86400000;
    } else {
      r.lv = 0;
      r.due = Date.now();
    }
    store.saveSoon();
  },

  knownCount() {
    return Object.keys(repo.state).filter(function (k) { return repo.state[k].lv > 0; }).length;
  },

  freshCount() {
    return WORDS.filter(function (w) { return repo.rec(w).lv === 0; }).length;
  },

  reset() {
    repo.state = {};
    store.data.state = {};
    store.saveSoon();
  }
};

export { repo, INTERVALS };
