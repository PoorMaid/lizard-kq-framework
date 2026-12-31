import { el, bar, body, btn, store, tip, stamp } from './app.js';

var TEXTS = [
  ['中文 · 短文', '把复杂的事情做简单，是工夫；把简单的事情做扎实，是本事。工具的价值不在功能多少，而在每一次用它的时候，都不用多想。'],
  ['中文 · 长句', '一套系统好不好用，要看它在最普通的一天里能不能安静地待在那里，需要的时候立刻出现，不需要的时候完全不打扰，这才是它该有的样子。'],
  ['英文 · 常用', 'The best tool is the one you never have to think about. It stays out of the way, works the same way every time, and leaves your data exactly where you left it.'],
  ['英文 · 长句', 'Speed is useful, but accuracy is what people trust. A program that saves the same thing twice in two different ways is not fast, it is just early.']
];

var root = document.getElementById('root');
var db = store('typing.json', { last: 0, best: 0, rounds: [] });
var state = { idx: 0, started: 0, typed: '', errors: 0, keys: 0 };

function target() {
  return TEXTS[state.idx][1];
}

function reset(keepIdx) {
  state.started = 0;
  state.typed = '';
  state.errors = 0;
  state.keys = 0;
  if (!keepIdx) state.idx = (state.idx + 1) % TEXTS.length;
  boot();
}

function elapsed() {
  if (!state.started) return 0;
  return (Date.now() - state.started) / 1000;
}

function stat() {
  var t = elapsed();
  var done = state.typed.length;
  var cpm = t > 3 ? Math.round(done / t * 60) : 0;
  var acc = state.keys ? Math.max(0, Math.round((1 - state.errors / state.keys) * 100)) : 100;
  return { t: t, cpm: cpm, acc: acc, done: done, total: target().length };
}

function finish() {
  var s = stat();
  db.data.last = s.cpm;
  if (s.cpm > (db.data.best || 0)) db.data.best = s.cpm;
  var rounds = db.data.rounds || [];
  rounds.unshift({ at: Date.now(), cpm: s.cpm, acc: s.acc, sec: Math.round(s.t) });
  db.data.rounds = rounds.slice(0, 20);
  db.saveSoon();
  tip('完成 · ' + s.cpm + ' 字/分 · 准确率 ' + s.acc + '%');
}

function showResult(s) {
  var sheet = el('div', 'sheet on');
  var panel = el('div', 'panel');
  panel.appendChild(el('h1', null, '本轮结果'));
  var grid = el('div', 'grid');
  grid.style.cssText = 'grid-template-columns:repeat(3,1fr);margin:12px 0';
  [['速度', s.cpm + ' 字/分'], ['准确率', s.acc + '%'], ['用时', Math.round(s.t) + ' 秒']].forEach(function (k) {
    var c = el('div', 'card');
    c.style.margin = '0';
    c.style.padding = '12px';
    c.appendChild(el('div', null, k[1]));
    c.firstChild.style.fontSize = '15px';
    c.firstChild.style.fontWeight = '600';
    c.appendChild(el('div', 'faint', k[0]));
    grid.appendChild(c);
  });
  panel.appendChild(grid);
  var again = btn('再来一段', 'pri', function () {
    sheet.remove();
    reset(false);
  });
  again.style.width = '100%';
  panel.appendChild(again);
  var close = btn('关闭', 'ghost', function () {
    sheet.remove();
  });
  close.style.width = '100%';
  close.style.marginTop = '8px';
  panel.appendChild(close);
  sheet.appendChild(panel);
  document.body.appendChild(sheet);
}

function paint() {
  var wrap = el('div');
  wrap.style.cssText = 'font-size:15px;line-height:1.9;letter-spacing:0.2px';
  var text = target();
  var typed = state.typed;
  for (var i = 0; i < text.length; i++) {
    var ch = text[i] === '\n' ? ' ' : text[i];
    var sp = el('span', null, ch);
    if (i < typed.length) {
      sp.style.color = typed[i] === text[i] ? '#3be3c2' : '#ff5d7e';
    } else if (i === typed.length) {
      sp.style.color = '#edf3fa';
      sp.style.borderBottom = '2px solid #7c7bff';
    } else {
      sp.style.color = '#5c6a7e';
    }
    wrap.appendChild(sp);
    if (text[i] === '\n') wrap.appendChild(el('br'));
  }
  return wrap;
}

function boot() {
  root.innerHTML = '';
  var s = stat();
  root.appendChild(bar('打字练习', TEXTS[state.idx][0], [btn('换一段', 'small ghost', function () {
    reset(false);
  })]));
  var b = body();
  var card = el('div', 'card');
  card.appendChild(paint());
  b.appendChild(card);
  var stats = el('div');
  stats.style.cssText = 'display:flex;gap:8px;margin-bottom:10px';
  [['速度', s.cpm + ' 字/分'], ['准确率', s.acc + '%'], ['进度', s.done + '/' + s.total]].forEach(function (k) {
    var c = el('div', 'card');
    c.style.cssText = 'flex:1 1 auto;margin:0;padding:10px;text-align:center';
    var v = el('div', null, k[1]);
    v.style.cssText = 'font-size:14px;font-weight:600';
    c.appendChild(v);
    c.appendChild(el('div', 'faint', k[0]));
    stats.appendChild(c);
  });
  b.appendChild(stats);
  var ta = el('textarea', 'mono');
  ta.style.cssText = 'width:100%;height:120px;resize:none;background:rgba(0,0,0,0.28);border:1px solid rgba(255,255,255,0.09);border-radius:12px;color:#edf3fa;font-size:13.5px;line-height:1.6;padding:12px;outline:none';
  ta.placeholder = '在这里照着上面的文字输入';
  ta.value = state.typed;
  ta.addEventListener('input', function () {
    if (!state.started) state.started = Date.now();
    var v = ta.value;
    if (v.length > state.typed.length) {
      var add = v.length - state.typed.length;
      state.keys += add;
      for (var i = state.typed.length; i < v.length; i++) {
        if (v[i] !== target()[i]) state.errors++;
      }
    }
    state.typed = v;
    if (v.length >= target().length) {
      finish();
      showResult(stat());
      ta.blur();
    }
    var st = stat();
    var host = b.querySelector('div.card');
    if (host) {
      host.innerHTML = '';
      host.appendChild(paint());
    }
  });
  b.appendChild(ta);
  var best = el('div', 'faint');
  best.style.marginTop = '8px';
  best.textContent = db.ready ? ('最好成绩 ' + (db.data.best || 0) + ' 字/分') : '读取成绩中';
  b.appendChild(best);
  var rounds = db.data.rounds || [];
  if (rounds.length) {
    b.appendChild(el('div', 'faint', '最近成绩'));
    var card2 = el('div', 'card flat');
    rounds.slice(0, 5).forEach(function (r) {
      var row = el('div', 'row');
      var g = el('div', 'grow');
      g.appendChild(el('div', 't', r.cpm + ' 字/分 · 准确率 ' + r.acc + '%'));
      g.appendChild(el('div', 's', stamp(r.at) + ' · 用时 ' + r.sec + ' 秒'));
      row.appendChild(g);
      card2.appendChild(row);
    });
    b.appendChild(card2);
  }
  root.appendChild(b);
  ta.focus();
}

db.load().then(function () {
  boot();
});
