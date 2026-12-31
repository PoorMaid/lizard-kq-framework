import { docStore, settings, uid } from '../kit/store.js';
import { fmtDay, dayKey } from '../kit/fmt.js';

export var OUT_CATS = [
  { key: 'food', name: '餐饮', color: '#ffb04a' },
  { key: 'traffic', name: '交通', color: '#4aa8ff' },
  { key: 'shop', name: '购物', color: '#ff6b8b' },
  { key: 'home', name: '居住', color: '#a78bfa' },
  { key: 'fun', name: '娱乐', color: '#37e6d0' },
  { key: 'health', name: '医疗', color: '#6be27a' },
  { key: 'study', name: '学习', color: '#59c2ff' },
  { key: 'social', name: '人情', color: '#f0d05a' },
  { key: 'other', name: '其他', color: '#8b9bb4' }
];

export var IN_CATS = [
  { key: 'salary', name: '工资', color: '#37e6d0' },
  { key: 'bonus', name: '奖金', color: '#4aa8ff' },
  { key: 'gift', name: '红包', color: '#ff6b8b' },
  { key: 'invest', name: '理财', color: '#a78bfa' },
  { key: 'other_in', name: '其他', color: '#8b9bb4' }
];

export function cats(type) {
  return type === 'in' ? IN_CATS : OUT_CATS;
}

export function catOf(type, key) {
  var list = cats(type);
  for (var i = 0; i < list.length; i++) if (list[i].key === key) return list[i];
  return list[list.length - 1];
}

export var repo = {
  store: docStore('ledger.json', function () {
    return { v: 1, list: [], cats: null };
  }),
  cfg: settings('settings', { budget: 0, currency: '¥' }),
  all() {
    return (this.store.data && this.store.data.list) || [];
  },
  month(ym) {
    return this.all().filter(function (x) {
      return monthKey(x.at) === ym;
    });
  },
  add(rec) {
    rec.id = rec.id || uid('r');
    this.store.data.list.push(rec);
    this.store.data.list.sort(function (a, b) {
      return b.at - a.at;
    });
    this.store.saveSoon();
    return rec;
  },
  update(rec) {
    var list = this.all();
    for (var i = 0; i < list.length; i++) {
      if (list[i].id === rec.id) {
        list[i] = rec;
        break;
      }
    }
    this.store.saveSoon();
  },
  remove(id) {
    this.store.data.list = this.all().filter(function (x) {
      return x.id !== id;
    });
    this.store.saveSoon();
  },
  totals(list) {
    var out = 0;
    var inc = 0;
    list.forEach(function (x) {
      if (x.type === 'in') inc += Number(x.amount) || 0;
      else out += Number(x.amount) || 0;
    });
    return { out: out, in: inc, inc: inc, net: inc - out };
  },
  byCat(list, type) {
    var map = {};
    list.forEach(function (x) {
      if (x.type !== type) return;
      map[x.cat] = (map[x.cat] || 0) + (Number(x.amount) || 0);
    });
    var out = [];
    Object.keys(map).forEach(function (k) {
      out.push({ key: k, name: catOf(type, k).name, color: catOf(type, k).color, value: map[k] });
    });
    out.sort(function (a, b) {
      return b.value - a.value;
    });
    return out;
  },
  byDay(list) {
    var map = {};
    list.forEach(function (x) {
      var k = dayKey(x.at);
      if (!map[k]) map[k] = { key: k, at: x.at, out: 0, in: 0, list: [] };
      if (x.type === 'in') map[k].in += Number(x.amount) || 0;
      else map[k].out += Number(x.amount) || 0;
      map[k].list.push(x);
      if (x.at > map[k].at) map[k].at = x.at;
    });
    var arr = Object.keys(map).map(function (k) {
      return map[k];
    });
    arr.sort(function (a, b) {
      return b.key.localeCompare(a.key);
    });
    arr.forEach(function (d) {
      d.list.sort(function (a, b) {
        return b.at - a.at;
      });
    });
    return arr;
  },
  lastMonths(n, endYm) {
    var arr = [];
    var y = Number(endYm.slice(0, 4));
    var m = Number(endYm.slice(4, 6));
    for (var i = 0; i < n; i++) {
      var mm = String(m).length < 2 ? '0' + m : '' + m;
      var list = this.month(String(y) + mm);
      var t = this.totals(list);
      arr.unshift({ ym: String(y) + mm, label: m + '月', out: t.out, in: t.in });
      m--;
      if (m === 0) {
        m = 12;
        y--;
      }
    }
    return arr;
  },
  async load() {
    await this.cfg.load();
    await this.store.load();
    if (!this.store.data.list) this.store.data.list = [];
    return this;
  }
};

export function monthKey(ms) {
  var d = new Date(Number(ms) || 0);
  return d.getFullYear() + (d.getMonth() + 1 < 10 ? '0' : '') + (d.getMonth() + 1);
}

export function ymLabel(ym) {
  return ym.slice(0, 4) + ' 年 ' + Number(ym.slice(4, 6)) + ' 月';
}

export function money(cents, withSign) {
  var v = Number(cents) || 0;
  var s = (Math.abs(v) / 100).toFixed(2).replace(/\.00$/, '');
  if (withSign === 'out') return '-' + s;
  if (withSign === 'in') return '+' + s;
  return s;
}

export function parseAmount(text) {
  var s = String(text || '').replace(/[^\d.]/g, '');
  if (!s) return 0;
  var n = parseFloat(s);
  if (!isFinite(n) || n < 0) return 0;
  return Math.round(n * 100);
}

export { fmtDay };
