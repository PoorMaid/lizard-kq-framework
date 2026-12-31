import { $, el, clear, on } from './kit/dom.js';
import { toast } from './kit/sheet.js';
import { bootApp } from './kit/boot.js';
import { POEMS } from './services/poems.js';
import { repo } from './services/repo.js';

var state = { cur: 0, mode: 'read' };

function strip(s) {
  return s.replace(/[，。！？；：、“”‘’《》（）—…·,.!?;:()\s"']/g, '');
}

async function boot() {
  await repo.load();
  bind();
  paintSel();
  paint();
}

function bind() {
  on($('#sel'), 'change', function () {
    state.cur = Number(this.value);
    $('#input').value = '';
    paint();
  });

  on($('#modes'), 'click', function (e) {
    var b = e.target.closest('[data-m]');
    if (!b) return;
    Array.prototype.forEach.call($('#modes .kq-seg-item'), function (x) { x.classList.toggle('on', x === b); });
    state.mode = b.dataset.m;
    paint();
  });

  on($('#check'), 'click', check);
  on($('#hintBtn'), 'click', function () {
    var p = POEMS[state.cur];
    $('#input').value = p.l[0];
    $('#input').focus();
  });
  on($('#done'), 'click', function () {
    var p = POEMS[state.cur];
    repo.toggle(p.t);
    paintSel();
    paint();
    toast(repo.isDone(p.t) ? '已标记' : '已取消标记');
  });
  on($('#prev'), 'click', function () {
    state.cur = (state.cur - 1 + POEMS.length) % POEMS.length;
    $('#input').value = '';
    paintSel();
    paint();
  });
  on($('#next'), 'click', function () {
    state.cur = (state.cur + 1) % POEMS.length;
    $('#input').value = '';
    paintSel();
    paint();
  });
  on($('#rand'), 'click', function () {
    state.cur = Math.floor(Math.random() * POEMS.length);
    $('#input').value = '';
    paintSel();
    paint();
  });
}

function paintSel() {
  var sel = $('#sel');
  clear(sel);
  POEMS.forEach(function (p, i) {
    var o = el('option', '', (repo.isDone(p.t) ? '✓ ' : '') + p.t + ' · ' + p.a);
    o.value = i;
    sel.appendChild(o);
  });
  sel.value = state.cur;
}

function paint() {
  var p = POEMS[state.cur];
  $('#ptitle').textContent = p.t;
  $('#pmeta').textContent = p.d + ' · ' + p.a;
  $('#pnote').textContent = p.n || '';
  var body = $('#body');
  clear(body);

  if (state.mode === 'read') {
    p.l.forEach(function (line) {
      body.appendChild(el('div', '', line));
    });
  } else if (state.mode === 'hide') {
    p.l.forEach(function (line) {
      var d = el('div', 'hideline', line);
      on(d, 'click', function () { d.style.filter = 'none'; });
      body.appendChild(d);
    });
    body.appendChild(el('div', 'kq-hint', '点任意一行显示提示，先自己背一遍'));
  } else {
    p.l.forEach(function (line) {
      var d = el('div', '', line);
      d.style.opacity = '0.35';
      body.appendChild(d);
    });
  }

  $('#writeBox').style.display = state.mode === 'write' ? 'flex' : 'none';
  clear($('#score'));
  $('#done').textContent = repo.isDone(p.t) ? '已背 ✓' : '标记已背';
  $('#sub').textContent = '共 ' + POEMS.length + ' 篇 · 已背 ' + repo.count() + ' 篇（' + Math.round(repo.count() / POEMS.length * 100) + '%）';
}

function check() {
  var p = POEMS[state.cur];
  var target = strip(p.l.join(''));
  var user = strip($('#input').value);
  if (!user) { toast('先写点内容'); return; }
  var len = Math.max(target.length, user.length);
  var hit = 0;
  var score = $('#score');
  clear(score);
  var htmlBox = el('div', 'score-line');
  for (var i = 0; i < target.length; i++) {
    var t = target.charAt(i);
    var u = user.charAt(i) || '';
    if (t === u) {
      hit++;
      htmlBox.appendChild(document.createTextNode(t));
    } else {
      var s = el('span', '', t);
      s.style.color = '#ff8fa8';
      s.style.textDecoration = 'underline';
      htmlBox.appendChild(s);
    }
  }
  var acc = Math.round(hit / len * 100);
  var head = el('div', '');
  head.innerHTML = '';
  var color = acc >= 90 ? '#5ee6c8' : acc >= 70 ? '#ffc07a' : '#ff8fa8';
  var headText = document.createElement('b');
  headText.textContent = '准确率 ' + acc + '%';
  headText.style.color = color;
  head.appendChild(headText);
  head.appendChild(document.createTextNode('（' + hit + ' / ' + len + ' 字）'));
  score.appendChild(head);
  score.appendChild(htmlBox);
  score.appendChild(el('div', 'kq-hint', '下划线红字＝写错或漏字的位置'));
  if (acc >= 90) {
    repo.markDone(p.t);
    paintSel();
    paint();
    toast('很稳！已自动标记为已背');
  }
}

bootApp(boot);
