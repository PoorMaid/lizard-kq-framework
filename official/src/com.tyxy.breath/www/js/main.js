import { el, bar, body, btn, store, tip } from './app.js';

var root = document.getElementById('root');
var db = store('breath.json', { mode: '478', total: 0, times: 0 });
var MODES = {
  '478': { name: '4-7-8 助眠', steps: [['吸气', 4], ['屏息', 7], ['呼气', 8]] },
  box: { name: '箱式呼吸', steps: [['吸气', 4], ['屏息', 4], ['呼气', 4], ['屏息', 4]] },
  calm: { name: '放松 4-6', steps: [['吸气', 4], ['呼气', 6]] }
};
var st = { on: false, step: 0, left: 0, round: 1, timer: 0 };
var v = { ring: null, phase: null, num: null, round: null, stat: null, pick: null, chips: null };

function cur() {
  var m = MODES[db.data.mode] || MODES['478'];
  return m.steps[st.step % m.steps.length];
}

function show() {
  var s = cur();
  if (v.phase) v.phase.textContent = s[0];
  if (v.num) v.num.textContent = String(st.left);
  if (v.round) v.round.textContent = '第 ' + st.round + ' 轮';
  if (v.ring) {
    var k = 1 - st.left / s[1];
    v.ring.style.transform = 'scale(' + k + ')';
    v.ring.style.opacity = String(0.35 + 0.65 * k);
  }
}

function beat() {
  if (!st.on) return;
  st.left--;
  if (st.left <= 0) {
    st.step++;
    var m = MODES[db.data.mode] || MODES['478'];
    if (st.step % m.steps.length === 0) {
      st.round++;
      db.data.total = (db.data.total || 0) + 1;
    }
    st.left = cur()[1];
  }
  show();
}

function start() {
  if (st.on) return;
  st.on = true;
  st.step = 0;
  st.round = 1;
  st.left = cur()[1];
  if (v.pick) v.pick.textContent = '停下';
  st.timer = setInterval(beat, 1000);
  show();
}

function stop() {
  st.on = false;
  if (st.timer) clearInterval(st.timer);
  st.timer = 0;
  if (st.round > 1) db.data.times = (db.data.times || 0) + 1;
  db.saveSoon();
  if (v.pick) v.pick.textContent = '开始';
  if (v.phase) v.phase.textContent = '已停下';
  showStat();
}

function showStat() {
  if (!v.stat) return;
  var t = db.data.total || 0;
  v.stat.textContent = t > 0 ? '累计 ' + t + ' 轮 · 练过 ' + (db.data.times || 0) + ' 次' : '还没练过，四轮就够';
}

function build() {
  root.appendChild(bar('呼吸训练', '跟着节奏慢下来', []));
  var b = body();
  var chips = el('div', 'chips');
  v.chips = chips;
  Object.keys(MODES).forEach(function (k) {
    chips.appendChild(btn(MODES[k].name, db.data.mode === k ? 'chip on' : 'chip', function () {
      if (st.on) return;
      db.data.mode = k;
      db.saveSoon();
      st.step = 0;
      st.left = MODES[k].steps[0][1];
      st.round = 1;
      show();
      Array.prototype.forEach.call(chips.children, function (x, i) {
        x.className = 'btn chip' + (Object.keys(MODES)[i] === k ? ' on' : '');
      });
    }));
  });
  b.appendChild(chips);

  var card = el('div', 'card');
  card.style.cssText = 'text-align:center;padding:26px 14px';
  var wrap = el('div');
  wrap.style.cssText = 'position:relative;width:188px;height:188px;margin:0 auto 12px;display:flex;align-items:center;justify-content:center';
  v.ring = el('div');
  v.ring.style.cssText = 'position:absolute;inset:6px;border-radius:50%;border:2px solid #35c2d6;transition:transform .9s linear,opacity .9s linear;transform:scale(0)';
  var inner = el('div');
  inner.style.cssText = 'display:flex;flex-direction:column;align-items:center';
  v.phase = el('div', null, '准备好了');
  v.phase.style.cssText = 'font-size:21px;font-weight:600';
  v.num = el('div', 'mono', '0');
  v.num.style.cssText = 'font-size:40px;font-weight:600';
  v.round = el('div', 'muted', '第 1 轮');
  inner.appendChild(v.phase);
  inner.appendChild(v.num);
  inner.appendChild(v.round);
  wrap.appendChild(v.ring);
  wrap.appendChild(inner);
  card.appendChild(wrap);
  v.stat = el('div', 'faint');
  v.stat.style.fontSize = '11px';
  card.appendChild(v.stat);
  b.appendChild(card);

  var ops = el('div', 'grid');
  ops.style.gridTemplateColumns = '1fr 1fr';
  v.pick = btn('开始', 'pri', function () {
    if (st.on) stop();
    else start();
  });
  v.pick.style.height = '48px';
  ops.appendChild(v.pick);
  var reset = btn('清零', '', function () {
    if (st.on) return;
    db.data.total = 0;
    db.data.times = 0;
    db.saveSoon();
    showStat();
    tip('记录已清零');
  });
  reset.style.height = '48px';
  ops.appendChild(reset);
  b.appendChild(ops);
  root.appendChild(b);
  st.left = cur()[1];
  show();
  showStat();
}

(async function () {
  await db.load();
  build();
  document.addEventListener('visibilitychange', function () {
    if (document.hidden && st.on) stop();
  });
})();
