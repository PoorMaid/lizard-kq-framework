import { docStore, uid } from '../kit/store.js';

var DAY = 86400000;
var store = docStore('countdown.json', { events: [] });

function startOfDay(ms) {
  var d = new Date(ms);
  d.setHours(0, 0, 0, 0);
  return d.getTime();
}

function parseDate(s) {
  var parts = String(s).split('-');
  return new Date(Number(parts[0]), Number(parts[1]) - 1, Number(parts[2]));
}

export function nextAnniversary(dateStr, yearly) {
  var now = new Date();
  var target = parseDate(dateStr);
  if (!yearly) return startOfDay(target.getTime());
  var cur = new Date(now.getFullYear(), target.getMonth(), target.getDate());
  if (startOfDay(cur.getTime()) < startOfDay(now.getTime())) {
    cur = new Date(now.getFullYear() + 1, target.getMonth(), target.getDate());
  }
  return startOfDay(cur.getTime());
}

export function daysUntil(e) {
  var target = nextAnniversary(e.date, !!e.yearly);
  var today = startOfDay(Date.now());
  return Math.round((target - today) / DAY);
}

export var repo = {
  data: null,

  async load() {
    await store.load();
    if (!Array.isArray(store.data.events)) store.data.events = [];
    repo.data = store.data.events;
    return repo.data;
  },

  add(obj) {
    var e = Object.assign({ id: uid('e'), name: '', date: '', kind: '纪念日', yearly: false }, obj || {});
    repo.data.unshift(e);
    store.saveSoon();
    return e;
  },

  remove(id) {
    repo.data = repo.data.filter(function (x) { return x.id !== id; });
    store.saveSoon();
  },

  rows() {
    return repo.data.map(function (e) {
      return { e: e, days: daysUntil(e) };
    }).sort(function (a, b) {
      return Math.abs(a.days) - Math.abs(b.days);
    });
  }
};
