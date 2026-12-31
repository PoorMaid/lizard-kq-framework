import { el, bar, body, btn, store, tip } from './app.js';

var root = document.getElementById('root');
var db = store('multiplication.json', { best: 0, bestRate: 0, hard: false, plays: 0 });
var bodyEl;
var timer = 0;
var game = null;

function rnd(n) {
  return Math.floor(Math.random() * n) + 1;
}

function makeQ() {
  var max = db.data.hard ? 19 : 9;
  var a = rnd(max);
  var b = rnd(db.data.hard ? 9 : 9);
  return { a: a, b: b, ans: a * b };
}

function stopTimer() {
  if (timer) {
    clearInterval(timer);
    timer = 0;
  }
}

function draw() {
  stopTimer();
  while (bodyEl.firstChild) bodyEl.removeChild(bodyEl.firstChild);

  var tabs = el('div', 'chips');
  tabs.style.marginBottom = '10px';
  [['9', '一位数'], ['19', '带两位数']].forEach(function (x) {
    var on = db.data.hard ? x[0] === '19' : x[0] === '9';
    var c = el('div', 'chip' + (on ? ' on' : ''), x[1]);
    c.addEventListener('click', function () {
      db.data.hard = x[0] === '19';
      db.saveSoon();
      draw();
    });
    tabs.appendChild(c);
  });
  bodyEl.appendChild(tabs);

  var best = el('div', 'card');
  best.style.cssText = 'display:flex;gap:12px;align-items:center';
  var g1 = el('div', 'grow');
  g1.appendChild(el('div', 't', '最佳成绩'));
  g1.appendChild(el('div', 's', db.data.best ? db.data.best + ' 题 / 60 秒 · 正确率 ' + db.data.bestRate + '%' : '还没有记录'));
  best.appendChild(g1);
  bodyEl.appendChild(best);

  var rule = el('div', 'card flat');
  rule.appendChild(el('div', 'muted', '60 秒内连续答题，回车提交，答错不扣时但会计入错题'));
  bodyEl.appendChild(rule);

  bodyEl.appendChild(btn('开始 60 秒', 'pri', function () {
    start();
  }));
}

function start() {
  stopTimer();
  while (bodyEl.firstChild) bodyEl.removeChild(bodyEl.firstChild);
  game = { left: 60, ok: 0, bad: 0, wrong: [], q: makeQ(), done: false };

  var head = el('div', 'card');
  head.style.cssText = 'display:flex;align-items:center;gap:12px';
  var g = el('div', 'grow');
  var timeText = el('div', 'mono', '60');
  timeText.style.cssText = 'font-size:30px;font-weight:600;color:#3be3c2';
  g.appendChild(timeText);
  g.appendChild(el('div', 's', '剩余秒数'));
  head.appendChild(g);
  var score = el('div');
  score.style.textAlign = 'right';
  var okText = el('div', 'mono', '0');
  okText.style.cssText = 'font-size:22px;font-weight:600';
  score.appendChild(okText);
  score.appendChild(el('div', 's', '答对'));
  head.appendChild(score);
  bodyEl.appendChild(head);

  var card = el('div', 'card');
  card.style.textAlign = 'center';
  var qText = el('div', 'mono', '');
  qText.style.cssText = 'font-size:38px;font-weight:600;letter-spacing:1px';
  card.appendChild(qText);
  var inp = el('input', 'input mono');
  inp.type = 'text';
  inp.inputMode = 'numeric';
  inp.autocomplete = 'off';
  inp.style.cssText = 'width:100%;margin-top:14px;text-align:center;font-size:24px;letter-spacing:2px';
  card.appendChild(inp);
  var feedback = el('div', 'muted', '填写答案后回车');
  feedback.style.marginTop = '10px';
  card.appendChild(feedback);
  bodyEl.appendChild(card);

  var wrongBox = el('div', 'card flat');
  bodyEl.appendChild(wrongBox);

  function next() {
    game.q = makeQ();
    qText.textContent = game.q.a + ' × ' + game.q.b + ' = ?';
    inp.value = '';
    inp.focus();
  }

  function refreshWrong() {
    while (wrongBox.firstChild) wrongBox.removeChild(wrongBox.firstChild);
    if (!game.wrong.length) {
      wrongBox.appendChild(el('div', 'faint', '暂无错题'));
      return;
    }
    wrongBox.appendChild(el('div', 'muted', '错题 ' + game.wrong.length + ' 道'));
    game.wrong.slice(-8).forEach(function (w) {
      var r = el('div', 'row');
      r.appendChild(el('div', 'grow t mono', w.a + ' × ' + w.b + ' = ' + w.ans));
      wrongBox.appendChild(r);
    });
  }

  inp.addEventListener('keydown', function (e) {
    if (e.key !== 'Enter' || game.done) return;
    var v = inp.value.trim();
    if (!v) return;
    if (parseInt(v, 10) === game.q.ans) {
      game.ok += 1;
      okText.textContent = String(game.ok);
      feedback.textContent = '对';
      feedback.style.color = '#4be38e';
    } else {
      game.bad += 1;
      game.wrong.push(game.q);
      feedback.textContent = '错，正确是 ' + game.q.ans;
      feedback.style.color = '#ff5d7e';
      refreshWrong();
    }
    next();
  });

  var quit = btn('结束', 'ghost', function () {
    finish(timeText);
  });
  bodyEl.appendChild(quit);

  next();
  refreshWrong();

  timer = setInterval(function () {
    game.left -= 1;
    if (game.left < 0) game.left = 0;
    timeText.textContent = String(game.left);
    if (game.left <= 10) timeText.style.color = '#ff5d7e';
    if (game.left === 0) finish(timeText);
  }, 1000);
}

function finish(timeText) {
  if (!game || game.done) return;
  game.done = true;
  stopTimer();
  var total = game.ok + game.bad;
  var rate = total ? Math.round(game.ok * 100 / total) : 0;
  db.data.plays += 1;
  if (game.left === 0 || total >= 5) {
    if (game.ok > db.data.best) {
      db.data.best = game.ok;
      db.data.bestRate = rate;
    }
  }
  db.saveSoon();
  var wrong = game.wrong.slice();
  var ok = game.ok;
  var bad = game.bad;

  while (bodyEl.firstChild) bodyEl.removeChild(bodyEl.firstChild);

  var card = el('div', 'card');
  card.style.textAlign = 'center';
  var big = el('div', 'mono', String(ok));
  big.style.cssText = 'font-size:44px;font-weight:600;color:#4be38e';
  card.appendChild(big);
  card.appendChild(el('div', 'muted', '答对 ' + ok + ' 题 · 答错 ' + bad + ' · 正确率 ' + rate + '%'));
  bodyEl.appendChild(card);

  if (wrong.length) {
    var wc = el('div', 'card flat');
    wc.appendChild(el('div', 'muted', '本轮错题'));
    wrong.forEach(function (w) {
      var r = el('div', 'row');
      r.appendChild(el('div', 'grow t mono', w.a + ' × ' + w.b + ' = ' + w.ans));
      wc.appendChild(r);
    });
    bodyEl.appendChild(wc);
  }

  var ops = el('div', 'grid');
  ops.style.gridTemplateColumns = '1fr 1fr';
  ops.appendChild(btn('再来一局', 'pri', start));
  ops.appendChild(btn('回到设置', 'ghost', draw));
  bodyEl.appendChild(ops);
}

function build() {
  root.appendChild(bar('口算练习', db.data.plays + ' 局练习', []));
  bodyEl = body();
  root.appendChild(bodyEl);
  draw();
}

(async function () {
  await db.load();
  build();
})();
