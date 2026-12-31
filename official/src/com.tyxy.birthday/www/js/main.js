import { el, bar, body, btn, store, tip, pad } from './app.js';

var root = document.getElementById('root');
var db = store('birthday.json', { rows: [] });
var listEl;

function daysTo(md) {
  var p = md.split('-');
  var m = parseInt(p[1], 10);
  var d = parseInt(p[2], 10);
  var now = new Date();
  var y = now.getFullYear();
  var t = new Date(y, m - 1, d);
  var base = new Date(now.getFullYear(), now.getMonth(), now.getDate());
  if (t < base) {
    t = new Date(y + 1, m - 1, d);
  }
  return Math.round((t - base) / 86400000);
}

function ageOf(birth) {
  if (!birth || birth.length < 10) return 0;
  var p = birth.split('-');
  var now = new Date();
  var a = now.getFullYear() - parseInt(p[0], 10);
  var passed = (now.getMonth() + 1) > parseInt(p[1], 10) || ((now.getMonth() + 1) === parseInt(p[1], 10) && now.getDate() >= parseInt(p[2], 10));
  return passed ? a : a - 1;
}

function rows() {
  return db.data.rows.slice().sort(function (a, b) {
    return daysTo(a.date) - daysTo(b.date);
  });
}

function paint() {
  while (listEl.firstChild) listEl.removeChild(listEl.firstChild);
  var all = rows();
  if (!all.length) {
    listEl.appendChild(el('div', 'empty', '还没有生日，点「添加」记一个'));
    return;
  }
  var card = el('div', 'card flat');
  all.forEach(function (r) {
    var left = daysTo(r.date);
    var row = el('div', 'row');
    var g = el('div', 'grow');
    g.appendChild(el('div', 't', r.name));
    var info = r.date.slice(5) + ' · ' + (left === 0 ? '今天生日' : '还有 ' + left + ' 天');
    var age = ageOf(r.date);
    if (age > 0) info += ' · ' + age + ' 岁';
    g.appendChild(el('div', 's', info));
    row.appendChild(g);
    if (left === 0) {
      var tag = el('div', '', '生日');
      tag.style.cssText = 'font-size:11px;color:#04120f;background:#3be3c2;border-radius:9px;padding:3px 8px;flex:0 0 auto';
      row.appendChild(tag);
    }
    row.appendChild(btn('删', 'small ghost', function () {
      db.data.rows = db.data.rows.filter(function (x) {
        return x.id !== r.id;
      });
      db.saveSoon();
      paint();
    }));
    card.appendChild(row);
  });
  listEl.appendChild(card);
}

function add() {
  var card = el('div', 'card');
  card.appendChild(el('div', 'muted', '添加生日'));
  var name = el('input', 'input');
  name.placeholder = '称呼，例如 妈妈';
  name.style.marginTop = '10px';
  card.appendChild(name);
  var date = el('input', 'input');
  date.type = 'date';
  date.style.cssText = 'margin-top:8px;color-scheme:dark';
  card.appendChild(date);
  var hint = el('div', 'faint', '填出生年份会显示年龄，只填月日也可以');
  hint.style.marginTop = '8px';
  card.appendChild(hint);
  var ops = el('div', 'grid');
  ops.style.cssText = 'grid-template-columns:1fr 1fr;margin-top:10px';
  ops.appendChild(btn('保存', 'pri', function () {
    var n = name.value.trim();
    if (!n) {
      tip('填个称呼');
      return;
    }
    if (!date.value) {
      tip('选个日期');
      return;
    }
    db.data.rows.push({ id: 'b' + Date.now().toString(36), name: n, date: date.value });
    db.saveSoon();
    card.parentNode.removeChild(card);
    paint();
  }));
  ops.appendChild(btn('取消', 'ghost', function () {
    card.parentNode.removeChild(card);
  }));
  card.appendChild(ops);
  listEl.insertBefore(card, listEl.firstChild);
  name.focus();
}

function build() {
  root.innerHTML = '';
  root.appendChild(bar('生日提醒', db.data.rows.length + ' 人', [btn('添加', 'small pri', add)]));
  var b = body();
  listEl = el('div');
  b.appendChild(listEl);
  root.appendChild(b);
  paint();
}

(async function () {
  await db.load();
  if (!Array.isArray(db.data.rows)) db.data.rows = [];
  build();
})();
