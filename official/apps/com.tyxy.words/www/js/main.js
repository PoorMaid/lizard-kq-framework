import { $, el, clear, on } from './kit/dom.js';
import * as kq from './kit/kq.js';
import { toast, confirmSheet } from './kit/sheet.js';
import { bootApp } from './kit/boot.js';
import { WORDS } from './services/words.js';
import { repo } from './services/repo.js';

var state = { mode: 'card', idx: 0, cur: null, busy: false };

async function boot() {
  await repo.load();
  repo.buildDeck();
  bind();
  paintCard();
  paintSub();
}

function bind() {
  on($('#modes'), 'click', function (e) {
    var b = e.target.closest('[data-m]');
    if (!b) return;
    Array.prototype.forEach.call($('#modes .kq-seg-item'), function (x) { x.classList.toggle('on', x === b); });
    state.mode = b.dataset.m;
    $('#cardPane').style.display = state.mode === 'card' ? 'flex' : 'none';
    $('#quizPane').style.display = state.mode === 'quiz' ? 'flex' : 'none';
    $('#listPane').style.display = state.mode === 'list' ? 'flex' : 'none';
    if (state.mode === 'quiz') newQuiz();
    if (state.mode === 'list') paintList();
  });

  on($('#card'), 'click', reveal);
  on($('#known'), 'click', function () { mark(true); });
  on($('#unknown'), 'click', function () { mark(false); });
  on($('#prevw'), 'click', function () {
    state.idx = (state.idx - 1 + repo.deck.length) % repo.deck.length;
    paintCard();
  });
  on($('#nextw'), 'click', function () {
    state.idx = (state.idx + 1) % repo.deck.length;
    paintCard();
  });
  on($('#filter'), 'input', paintList);
  on($('#reset'), 'click', async function () {
    var ok = await confirmSheet({ title: '重置进度', text: '清空所有单词的熟练度与复习记录？', ok: '重置', danger: true });
    if (!ok) return;
    repo.reset();
    repo.buildDeck();
    state.idx = 0;
    paintCard();
    paintList();
    paintSub();
    toast('已重置');
  });
}

function paintSub() {
  $('#sub').textContent = '词库 ' + WORDS.length + ' 词 · 待复习 ' + repo.deck.length + ' · 已掌握 ' + repo.knownCount();
}

function reveal() {
  $('#card').classList.add('revealed');
}

function paintCard() {
  var w = repo.deck[state.idx];
  if (!w) return;
  $('#word').textContent = w[0];
  $('#meaning').textContent = w[1];
  $('#example').textContent = w[2];
  $('#card').classList.remove('revealed');
  var r = repo.rec(w);
  $('#pos').textContent = (state.idx + 1) + ' / ' + repo.deck.length + ' · 熟练度 ' + r.lv + '/6';
}

function mark(ok) {
  var w = repo.deck[state.idx];
  if (!w) return;
  repo.mark(w[0], ok);
  kq.vibrate(12).catch(function () {});
  paintSub();
  if (state.idx < repo.deck.length - 1) {
    state.idx++;
    paintCard();
  } else {
    toast('这一轮过完了，重新开始');
    state.idx = 0;
    repo.buildDeck();
    paintCard();
  }
}

function newQuiz() {
  state.busy = false;
  var w = WORDS[Math.floor(Math.random() * WORDS.length)];
  state.cur = w;
  $('#qword').textContent = w[0];
  $('#qpos').textContent = w[1].split(' ')[0];
  $('#qres').textContent = '';
  var opts = [w[1]];
  var guard = 0;
  while (opts.length < 4 && guard < 200) {
    guard++;
    var o = WORDS[Math.floor(Math.random() * WORDS.length)][1];
    if (opts.indexOf(o) < 0) opts.push(o);
  }
  opts.sort(function () { return Math.random() - 0.5; });
  var box = $('#options');
  clear(box);
  opts.forEach(function (o) {
    var b = el('button', 'kq-btn ghost opt', o);
    b.type = 'button';
    on(b, 'click', function () {
      if (state.busy) return;
      var right = o === w[1];
      state.busy = true;
      if (right) {
        b.classList.add('ok');
        $('#qres').textContent = '答对了：' + w[0] + ' = ' + w[1];
        repo.mark(w[0], true);
      } else {
        b.classList.add('bad');
        var rightBtn = Array.prototype.find.call(box.children, function (x) { return x.textContent === w[1]; });
        if (rightBtn) rightBtn.classList.add('ok');
        $('#qres').textContent = '不对，正确答案：' + w[1];
        repo.mark(w[0], false);
      }
      paintSub();
      setTimeout(newQuiz, right ? 900 : 1400);
    });
    box.appendChild(b);
  });
}

function paintList() {
  var q = $('#filter').value.trim().toLowerCase();
  var box = $('#allwords');
  clear(box);
  WORDS.filter(function (w) {
    return !q || (w[0] + w[1]).toLowerCase().indexOf(q) >= 0;
  }).forEach(function (w) {
    var r = repo.rec(w);
    var item = el('div', 'word-item');
    var row = el('div', 'row');
    var grow = el('div', 'grow');
    var en = el('div', 'en', w[0]);
    var cn = el('div', 'cn', w[1]);
    grow.appendChild(en);
    grow.appendChild(cn);
    var tag = el('span', 'tag' + (r.lv >= 4 ? '' : ' warn'), r.lv ? 'Lv ' + r.lv : '新词');
    row.appendChild(grow);
    row.appendChild(tag);
    item.appendChild(row);
    item.appendChild(el('div', 'ex', w[2]));
    box.appendChild(item);
  });
}

bootApp(boot);
