import { docStore, uid } from '../kit/store.js';

var DAY = 86400000;

var store = docStore('todo.json', { v: 1, tasks: [], projects: [] });

export function startOfDay(ms) {
  var d = new Date(ms);
  d.setHours(0, 0, 0, 0);
  return d.getTime();
}

export function dayNum(ms) {
  return Math.round(startOfDay(ms) / DAY);
}

export function numToMs(n) {
  var d = new Date(n * DAY);
  d.setHours(0, 0, 0, 0);
  return d.getTime();
}

export function todayNum() {
  return dayNum(Date.now());
}

export function weekEndNum() {
  var d = new Date();
  var w = d.getDay();
  var gap = w === 0 ? 0 : 7 - w;
  return dayNum(Date.now()) + gap;
}

export function fmtDue(due, done) {
  if (!due) return '';
  var n = dayNum(due);
  var t = todayNum();
  var gap = n - t;
  if (gap === 0) return '今天';
  if (gap === 1) return '明天';
  if (gap === 2) return '后天';
  if (gap === -1) return '昨天';
  var d = new Date(due);
  var md = (d.getMonth() + 1) + '-' + d.getDate();
  if (d.getFullYear() !== new Date().getFullYear()) return d.getFullYear() + '-' + md;
  if (gap < 0) return '逾期 ' + md;
  return md;
}

export function dueState(t) {
  if (!t.due || t.done) return 'none';
  var gap = dayNum(t.due) - todayNum();
  if (gap < 0) return 'late';
  if (gap === 0) return 'today';
  if (gap <= 7) return 'soon';
  return 'later';
}

export var PRI = [
  { v: 0, name: '普通', cls: 'p0' },
  { v: 1, name: '重要', cls: 'p1' },
  { v: 2, name: '紧急', cls: 'p2' }
];

export function priOf(v) {
  return PRI[v] || PRI[0];
}

export var repo = {
  data: null,

  async load() {
    await store.load();
    var d = store.data;
    if (!Array.isArray(d.tasks)) d.tasks = [];
    if (!Array.isArray(d.projects)) d.projects = [];
    d.tasks.forEach(function (t) {
      if (!Array.isArray(t.subs)) t.subs = [];
      if (typeof t.pri !== 'number') t.pri = 0;
      if (typeof t.done !== 'boolean') t.done = !!t.done;
      if (!t.id) t.id = uid('t');
      if (!t.created) t.created = Date.now();
    });
    repo.data = d;
    if (!d.projects.length) {
      d.projects = ['工作', '学习', '生活'];
      repo.save();
    }
    return d;
  },

  save() {
    store.saveSoon();
  },

  flush() {
    return store.save();
  },

  all() {
    return repo.data.tasks;
  },

  get(id) {
    var list = repo.data.tasks;
    for (var i = 0; i < list.length; i++) if (list[i].id === id) return list[i];
    return null;
  },

  add(obj) {
    var t = Object.assign({ id: uid('t'), title: '', note: '', proj: '', pri: 0, due: 0, done: false, doneAt: 0, subs: [], created: Date.now() }, obj || {});
    repo.data.tasks.unshift(t);
    repo.save();
    return t;
  },

  update(id, patch) {
    var t = repo.get(id);
    if (!t) return null;
    Object.assign(t, patch);
    repo.save();
    return t;
  },

  remove(id) {
    var list = repo.data.tasks;
    for (var i = 0; i < list.length; i++) {
      if (list[i].id === id) {
        list.splice(i, 1);
        repo.save();
        return true;
      }
    }
    return false;
  },

  toggle(id) {
    var t = repo.get(id);
    if (!t) return null;
    t.done = !t.done;
    t.doneAt = t.done ? Date.now() : 0;
    if (t.done) {
      t.subs.forEach(function (s) {
        s.done = true;
      });
    }
    repo.save();
    return t;
  },

  addSub(id, title) {
    var t = repo.get(id);
    if (!t || !title) return null;
    var s = { id: uid('s'), title: title, done: false };
    t.subs.push(s);
    repo.save();
    return s;
  },

  subToggle(id, sid) {
    var t = repo.get(id);
    if (!t) return;
    t.subs.forEach(function (s) {
      if (s.id === sid) s.done = !s.done;
    });
    repo.save();
  },

  subRemove(id, sid) {
    var t = repo.get(id);
    if (!t) return;
    t.subs = t.subs.filter(function (s) {
      return s.id !== sid;
    });
    repo.save();
  },

  addProj(name) {
    name = String(name || '').trim();
    if (!name) return false;
    if (repo.data.projects.indexOf(name) >= 0) return false;
    repo.data.projects.push(name);
    repo.save();
    return true;
  },

  removeProj(name) {
    repo.data.projects = repo.data.projects.filter(function (p) {
      return p !== name;
    });
    repo.data.tasks.forEach(function (t) {
      if (t.proj === name) t.proj = '';
    });
    repo.save();
  },

  pending() {
    return repo.data.tasks.filter(function (t) {
      return !t.done;
    });
  },

  stats() {
    var all = repo.data.tasks;
    var t = todayNum();
    var we = weekEndNum();
    var open = 0;
    var done = 0;
    var today = 0;
    var late = 0;
    var week = 0;
    var nosdue = 0;
    all.forEach(function (x) {
      if (x.done) {
        done++;
        return;
      }
      open++;
      if (!x.due) {
        nosdue++;
        return;
      }
      var n = dayNum(x.due);
      if (n < t) late++;
      else if (n === t) today++;
      if (n >= t && n <= we) week++;
    });
    var last7 = [];
    var base = t;
    for (var i = 6; i >= 0; i--) {
      last7.push({ key: base - i, n: 0 });
    }
    all.forEach(function (x) {
      if (!x.done || !x.doneAt) return;
      var n = dayNum(x.doneAt);
      for (var j = 0; j < last7.length; j++) if (last7[j].key === n) last7[j].n++;
    });
    return {
      total: all.length,
      open: open,
      done: done,
      today: today,
      late: late,
      week: week,
      nodue: nosdue,
      rate: all.length ? done / all.length : 0,
      last7: last7
    };
  },

  filter(mode, proj, kw) {
    var t = todayNum();
    var we = weekEndNum();
    var k = String(kw || '').trim().toLowerCase();
    return repo.data.tasks.filter(function (x) {
      if (proj && x.proj !== proj) return false;
      if (k) {
        var hay = (x.title + ' ' + x.note + ' ' + x.proj + ' ' + x.subs.map(function (s) {
          return s.title;
        }).join(' ')).toLowerCase();
        if (hay.indexOf(k) < 0) return false;
      }
      if (mode === 'open') return !x.done;
      if (mode === 'done') return x.done;
      if (mode === 'today') return !x.done && x.due && dayNum(x.due) === t;
      if (mode === 'late') return !x.done && x.due && dayNum(x.due) < t;
      if (mode === 'week') return !x.done && x.due && dayNum(x.due) >= t && dayNum(x.due) <= we;
      return true;
    });
  },

  sort(list, mode) {
    var arr = list.slice();
    if (mode === 'created') {
      arr.sort(function (a, b) {
        return b.created - a.created;
      });
      return arr;
    }
    if (mode === 'pri') {
      arr.sort(function (a, b) {
        if (a.done !== b.done) return a.done ? 1 : -1;
        if (a.pri !== b.pri) return b.pri - a.pri;
        return (a.due || 9e15) - (b.due || 9e15);
      });
      return arr;
    }
    if (mode === 'title') {
      arr.sort(function (a, b) {
        return String(a.title).localeCompare(String(b.title), 'zh');
      });
      return arr;
    }
    arr.sort(function (a, b) {
      if (a.done !== b.done) return a.done ? 1 : -1;
      var ad = a.due || 9e15;
      var bd = b.due || 9e15;
      if (ad !== bd) return ad - bd;
      if (a.pri !== b.pri) return b.pri - a.pri;
      return b.created - a.created;
    });
    return arr;
  },

  buildText(mode, proj, kw) {
    var list = repo.sort(repo.filter(mode, proj, kw), 'smart');
    var st = repo.stats();
    var d = new Date();
    var lines = [];
    lines.push('# 待办清单 ' + d.getFullYear() + '-' + pad(d.getMonth() + 1) + '-' + pad(d.getDate()));
    lines.push('');
    lines.push('进度：完成 ' + st.done + ' / 共 ' + st.total + ' 项，完成率 ' + Math.round(st.rate * 100) + '%');
    lines.push('今日到期 ' + st.today + ' 项，逾期 ' + st.late + ' 项');
    if (proj) lines.push('项目：' + proj);
    if (kw) lines.push('关键词：' + kw);
    lines.push('');
    var open = list.filter(function (x) {
      return !x.done;
    });
    var done = list.filter(function (x) {
      return x.done;
    });
    lines.push('## 未完成 ' + open.length + ' 项');
    open.forEach(function (x) {
      lines.push('- [ ] ' + x.title + meta(x));
      x.subs.forEach(function (s) {
        lines.push('  - [' + (s.done ? 'x' : ' ') + '] ' + s.title);
      });
    });
    if (!open.length) lines.push('- 全部完成');
    lines.push('');
    lines.push('## 已完成 ' + done.length + ' 项');
    done.forEach(function (x) {
      lines.push('- [x] ' + x.title + meta(x));
    });
    if (!done.length) lines.push('- 暂无');
    return lines.join('\n');
  }
};

function meta(x) {
  var parts = [];
  if (x.proj) parts.push('#' + x.proj);
  if (x.pri === 1) parts.push('重要');
  if (x.pri === 2) parts.push('紧急');
  if (x.due) {
    var d = new Date(x.due);
    parts.push('截止 ' + (d.getMonth() + 1) + '-' + d.getDate());
  }
  if (x.note) parts.push(x.note.replace(/\s+/g, ' ').slice(0, 40));
  return parts.length ? '  · ' + parts.join(' · ') : '';
}

function pad(n) {
  return n < 10 ? '0' + n : '' + n;
}
