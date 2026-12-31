import { $, el, clear, on } from './kit/dom.js';
import { toast, confirmSheet } from './kit/sheet.js';
import { bootApp } from './kit/boot.js';
import { ACTIVITY, calc, bmiMarker } from './services/bmi.js';
import { repo } from './services/repo.js';

var last = null;

async function boot() {
  fillAct();
  bind();
  await repo.load();
  paintHistory();
  doCalc();
}

function fillAct() {
  var sel = $('#act');
  ACTIVITY.forEach(function (a) {
    var o = el('option', '', a.name);
    o.value = a.v;
    sel.appendChild(o);
  });
}

function bind() {
  on($('#calc'), 'click', doCalc);
  on($('#save'), 'click', function () {
    if (!last) { toast('先算一次'); return; }
    var today = new Date();
  var p = function (n) { return n < 10 ? '0' + n : '' + n; };
  repo.add({
    h: last.h, w: last.w, age: last.age, sex: last.sex,
    bmi: last.bmi.toFixed(1), tag: last.tag,
    day: today.getFullYear() + '-' + p(today.getMonth() + 1) + '-' + p(today.getDate())
  });
  paintHistory();
  toast('已保存');
  });
}

function input() {
  return {
    h: parseFloat($('#h').value),
    w: parseFloat($('#w').value),
    age: parseFloat($('#age').value),
    sex: $('#sex').value,
    act: parseFloat($('#act').value)
  };
}

function doCalc() {
  var i = input();
  if (!i.h || !i.w || !i.age || i.h < 80 || i.w < 20 || i.age < 1) {
    toast('填一下有效的身高体重年龄');
    return;
  }
  var r = calc(i);
  last = Object.assign({}, i, r);
  $('#result').style.display = 'flex';
  $('#bmi').textContent = r.bmi.toFixed(1);
  $('#bmi').style.color = r.color;
  var tag = $('#bmiTag');
  tag.textContent = r.tag;
  tag.style.color = r.color;
  $('#marker').style.left = bmiMarker(r.bmi) + '%';
  $('#bmr').textContent = r.bmr + ' kcal';
  $('#tdee').textContent = r.tdee + ' kcal';
  $('#water').textContent = r.water + ' ml';
  $('#protein').textContent = r.protein + ' g';
  $('#advice').textContent = r.advice + ' 减脂期建议摄入 ' + r.cut + ' kcal 左右，增肌期 ' + r.bulk + ' kcal 左右。';
}

function paintHistory() {
  var box = $('#history');
  clear(box);
  if (!repo.data.length) {
    box.appendChild(el('div', 'kq-empty-sub', '还没有记录'));
    return;
  }
  repo.data.slice(0, 20).forEach(function (x) {
    var item = el('div', 'hist-item');
    var mid = el('div', 'grow');
    mid.appendChild(el('div', 'hist-title', 'BMI ' + x.bmi + ' · ' + x.tag));
    mid.appendChild(el('div', 'hist-meta', x.h + 'cm / ' + x.w + 'kg · ' + x.day));
    item.appendChild(mid);
    var del = el('div', 'small', '删除');
    on(del, 'click', function () {
      confirmSheet({ title: '删除这条记录？', ok: '删除', danger: true }).then(function (yes) {
        if (!yes) return;
        repo.remove(x.id);
        paintHistory();
      });
    });
    item.appendChild(del);
    box.appendChild(item);
  });
}

bootApp(boot);
