import * as kq from '../kit/kq.js';
import { docStore, settings, uid, findIndex } from '../kit/store.js';

export var repo = {
  store: docStore('clips.json', function () {
    return { v: 1, list: [] };
  }),
  cfg: settings('settings', {
    auto: true,
    max: 500,
    maxLen: 20000,
    mono: true,
    interval: 1800
  }),
  all() {
    return (this.store.data && this.store.data.list) || [];
  },
  sorted() {
    var list = this.all().slice();
    list.sort(function (a, b) {
      if (!!a.pin !== !!b.pin) return a.pin ? -1 : 1;
      return b.at - a.at;
    });
    return list;
  },
  add(text, opt) {
    opt = opt || {};
    text = String(text == null ? '' : text);
    if (!text.trim()) return null;
    var maxLen = Number(this.cfg.get('maxLen', 20000)) || 20000;
    if (text.length > maxLen) text = text.slice(0, maxLen);
    var list = this.all();
    var top = list[0];
    if (top && top.text === text && !top.pin && Date.now() - top.at < 8000) return null;
    var dup = findIndex(list, function (x) {
      return x.text === text;
    });
    if (dup >= 0) {
      var old = list.splice(dup, 1)[0];
      old.at = Date.now();
      list.unshift(old);
      this.commit();
      return old;
    }
    var item = { id: uid('c'), text: text, at: Date.now(), pin: false };
    list.unshift(item);
    this.store.data.list = list;
    this.trim();
    this.commit();
    return item;
  },
  remove(id) {
    var list = this.all();
    var i = findIndex(list, function (x) {
      return x.id === id;
    });
    if (i >= 0) list.splice(i, 1);
    this.commit();
  },
  pin(id) {
    var list = this.all();
    var i = findIndex(list, function (x) {
      return x.id === id;
    });
    if (i < 0) return false;
    list[i].pin = !list[i].pin;
    this.commit();
    return list[i].pin;
  },
  clear(keepPin) {
    var list = this.all();
    this.store.data.list = keepPin ? list.filter(function (x) {
      return x.pin;
    }) : [];
    this.commit();
  },
  trim() {
    var max = Number(this.cfg.get('max', 500)) || 500;
    var list = this.all();
    if (list.length <= max) return;
    var pins = list.filter(function (x) {
      return x.pin;
    });
    var rest = list.filter(function (x) {
      return !x.pin;
    });
    this.store.data.list = pins.concat(rest).slice(0, Math.max(max, pins.length));
    this.commit();
  },
  commit() {
    this.store.saveSoon();
  },
  async load() {
    await this.cfg.load();
    await this.store.load();
    if (!this.store.data.list) this.store.data.list = [];
    return this;
  },
  async export() {
    var text = this.sorted().map(function (x) {
      return '[' + new Date(x.at).toLocaleString() + ']' + (x.pin ? ' ★' : '') + '\n' + x.text;
    }).join('\n\n──────────\n\n');
    var d = new Date();
    var day = d.getFullYear() + String(d.getMonth() + 1).padStart(2, '0') + String(d.getDate()).padStart(2, '0');
    var hm = String(d.getHours()).padStart(2, '0') + String(d.getMinutes()).padStart(2, '0');
    var dir = 'Download/剪贴板/' + day;
    var name = '剪贴板-' + day + '-' + hm + '.txt';
    var saved = await kq.exportTextSafe(dir, name, text);
    return { where: saved.where, name: saved.name, size: text.length, shared: saved.scope === 'shared' };
  }
};
