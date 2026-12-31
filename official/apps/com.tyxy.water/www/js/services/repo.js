import { docStore, uid } from '../kit/store.js';

var store = docStore('water.json', { habits: [] });

function pad(n) {
  return n < 10 ? '0' + n : '' + n;
}

export function dayKey(d) {
  return d.getFullYear() + '-' + pad(d.getMonth() + 1) + '-' + pad(d.getDate());
}

function seed() {
  return [
    { id: uid('h'), name: '喝水', icon: '💧', goal: 8, unit: '杯', color: '#35c9ff', rec: {} },
    { id: uid('h'), name: '散步 30 分钟', icon: '🚶', goal: 1, unit: '次', color: '#3be3c2', rec: {} }
  ];
}

export function streak(h) {
  var n = 0;
  var d = new Date();
  for (var i = 0; i < 400; i++) {
    var k = dayKey(d);
    var v = h.rec[k] || 0;
    if (v >= h.goal) n++;
    else if (i > 0) break;
    d.setDate(d.getDate() - 1);
  }
  return n;
}

export var repo = {
  data: null,

  async load() {
    await store.load();
    if (!Array.isArray(store.data.habits)) store.data.habits = [];
    repo.data = store.data.habits;
    if (!repo.data.length) {
      repo.data = seed();
      store.saveSoon();
    }
    return repo.data;
  },

  add(obj) {
    var h = Object.assign({ id: uid('h'), name: '', icon: '✅', goal: 1, unit: '次', color: '#35c9ff', rec: {} }, obj || {});
    repo.data.push(h);
    store.saveSoon();
    return h;
  },

  update(id, patch) {
    var h = repo.get(id);
    if (!h) return null;
    Object.assign(h, patch);
    store.saveSoon();
    return h;
  },

  remove(id) {
    repo.data = repo.data.filter(function (x) { return x.id !== id; });
    store.saveSoon();
  },

  get(id) {
    for (var i = 0; i < repo.data.length; i++) if (repo.data[i].id === id) return repo.data[i];
    return null;
  },

  addOne(id) {
    var h = repo.get(id);
    if (!h) return;
    var k = dayKey(new Date());
    h.rec[k] = (h.rec[k] || 0) + 1;
    store.saveSoon();
  },

  weekStats() {
    var days = [];
    for (var i = 6; i >= 0; i--) {
      var d = new Date();
      d.setDate(d.getDate() - i);
      var k = dayKey(d);
      var total = 0;
      var done = 0;
      repo.data.forEach(function (h) {
        var v = h.rec[k] || 0;
        total += v;
        if (v >= h.goal) done++;
      });
      days.push({ key: k, label: ['日', '一', '二', '三', '四', '五', '六'][d.getDay()], total: total, done: done });
    }
    return days;
  }
};
