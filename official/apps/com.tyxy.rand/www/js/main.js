import { $, el, clear, on } from './kit/dom.js';
import * as kq from './kit/kq.js';
import { toast } from './kit/sheet.js';
import { bootApp } from './kit/boot.js';
import { password, strength, ints, draw, pickOne, DICE, FOODS } from './services/random.js';

var tabs = ['pw', 'num', 'lot', 'fun'];
var timers = [];

function later(fn, ms) {
  var t = setTimeout(fn, ms);
  timers.push(t);
  return t;
}

function clearTimers() {
  timers.forEach(clearTimeout);
  timers = [];
}

async function boot() {
  bindTabs();
  paint();
}

function bindTabs() {
  on($('#tabs'), 'click', function (e) {
    var b = e.target.closest('[data-t]');
    if (!b) return;
    $$('#tabs .kq-seg-item').forEach(function (x) { x.classList.toggle('on', x === b); });
    clearTimers();
    paint();
  });
}

function current() {
  var on = document.querySelector('#tabs .kq-seg-item.on');
  return on ? on.dataset.t : 'pw';
}

function paint() {
  var host = $('#main');
  clear(host);
  var t = current();
  if (t === 'pw') paintPw(host);
  else if (t === 'num') paintNum(host);
  else if (t === 'lot') paintLot(host);
  else paintFun(host);
}

function $$(sel) {
  return Array.prototype.slice.call(document.querySelectorAll(sel));
}

function paintPw(host) {
  var panel = el('div', 'panel');
  var card = el('div', 'card');

  var rangeRow = el('div', 'range-row');
  var lenLabel = el('span', 'label', '长度');
  var range = el('input');
  range.type = 'range';
  range.min = 4;
  range.max = 40;
  range.value = 16;
  var val = el('span', 'val', '16');
  rangeRow.appendChild(lenLabel);
  rangeRow.appendChild(range);
  rangeRow.appendChild(val);
  on(range, 'input', function () { val.textContent = range.value; });
  card.appendChild(rangeRow);

  var grid = el('div', 'check-grid');
  var opts = [
    ['upper', '大写 A-Z', true],
    ['lower', '小写 a-z', true],
    ['digit', '数字 0-9', true],
    ['symbol', '符号 !@#', true]
  ];
  var checks = {};
  opts.forEach(function (o) {
    var lab = el('label');
    var cb = el('input');
    cb.type = 'checkbox';
    cb.checked = o[2];
    checks[o[0]] = cb;
    lab.appendChild(cb);
    lab.appendChild(document.createTextNode(' ' + o[1]));
    grid.appendChild(lab);
  });
  card.appendChild(grid);

  var gen = el('button', 'btn', '生成密码');
  gen.type = 'button';
  card.appendChild(gen);
  panel.appendChild(card);

  var res = el('div', 'card result-card');
  var out = el('div', 'pw-out', '—');
  var info = el('div', 'small');
  info.style.marginTop = '8px';
  res.appendChild(out);
  res.appendChild(info);
  panel.appendChild(res);

  var tip = el('div', 'small', '密码只在本机用安全随机数生成，不联网。重要账号建议 16 位以上、每站不同。');
  panel.appendChild(tip);

  on(gen, 'click', function () {
    var pw = password({
      length: Number(range.value),
      upper: checks.upper.checked,
      lower: checks.lower.checked,
      digit: checks.digit.checked,
      symbol: checks.symbol.checked
    });
    if (!pw) {
      toast('至少勾选一种字符');
      return;
    }
    out.textContent = pw;
    var s = strength(pw);
    info.textContent = '强度：' + s.level + ' · ' + pw.length + ' 位';
    kq.vibrate(8);
  });
  on(res, 'click', function () {
    if (out.textContent === '—') return;
    kq.clipSet(out.textContent).then(function () {
      toast('已复制');
    });
  });

  host.appendChild(panel);
}

function paintNum(host) {
  var panel = el('div', 'panel');
  var card = el('div', 'card');
  var row1 = el('div', 'opt-row');
  var minI = el('input', 'kq-input mono');
  minI.type = 'number';
  minI.value = 1;
  var maxI = el('input', 'kq-input mono');
  maxI.type = 'number';
  maxI.value = 100;
  var cntI = el('input', 'kq-input mono');
  cntI.type = 'number';
  cntI.value = 5;
  row1.appendChild(minI);
  row1.appendChild(maxI);
  row1.appendChild(cntI);
  card.appendChild(row1);

  var lab = el('label', 'opt-row');
  var uniq = el('input');
  uniq.type = 'checkbox';
  uniq.checked = true;
  lab.appendChild(uniq);
  lab.appendChild(document.createTextNode(' 不重复'));
  card.appendChild(lab);

  var gen = el('button', 'btn', '生成');
  gen.type = 'button';
  card.appendChild(gen);
  panel.appendChild(card);

  var res = el('div', 'card result-card');
  var out = el('div', 'num-out', '—');
  res.appendChild(out);
  panel.appendChild(res);

  on(gen, 'click', function () {
    var arr = ints(minI.value, maxI.value, cntI.value, uniq.checked);
    out.textContent = arr.join('  ');
    kq.vibrate(12);
  });
  on(res, 'click', function () {
    if (out.textContent === '—') return;
    kq.clipSet(out.textContent).then(function () {
      toast('已复制');
    });
  });

  host.appendChild(panel);
}

function paintLot(host) {
  var panel = el('div', 'panel');
  var card = el('div', 'card');
  var names = el('textarea', 'kq-input area');
  names.placeholder = '参与名单，每行一个';
  names.value = '小明\n小红\n小刚\n小丽';
  card.appendChild(names);
  var row = el('div', 'opt-row');
  var winI = el('input', 'kq-input mono');
  winI.type = 'number';
  winI.value = 1;
  winI.style.maxWidth = '110px';
  var gen = el('button', 'btn', '开始抽取');
  gen.type = 'button';
  row.appendChild(winI);
  row.appendChild(gen);
  card.appendChild(row);
  panel.appendChild(card);

  var res = el('div', 'card result-card');
  var out = el('div', 'big-result', '—');
  var log = el('div', 'small');
  log.style.marginTop = '8px';
  res.appendChild(out);
  res.appendChild(log);
  panel.appendChild(res);

  on(gen, 'click', function () {
    var list = names.value.split('\n').map(function (s) { return s.trim(); }).filter(Boolean);
    var n = Math.max(1, parseInt(winI.value, 10) || 1);
    if (!list.length) return toast('先填写名单');
    if (list.length < n) return toast('名单人数不够');
    var resNames = draw(list, n);
    var tick = 0;
    var iv = setInterval(function () {
      out.textContent = pickOne(list);
      tick++;
      if (tick > 12) {
        clearInterval(iv);
        out.textContent = resNames.join(' · ');
        log.textContent = '共 ' + list.length + ' 人参与，抽 ' + n + ' 位';
        kq.vibrate(60);
      }
    }, 70);
    timers.push(iv);
  });

  host.appendChild(panel);
}

function paintFun(host) {
  var panel = el('div', 'panel');
  var grid = el('div', 'dice-grid');

  var diceCard = el('div', 'card dice-card');
  var diceIcon = el('div', 'dice-icon', '🎲');
  var roll = el('button', 'kq-btn ghost sm', '掷骰子');
  roll.type = 'button';
  diceCard.appendChild(diceIcon);
  diceCard.appendChild(roll);
  grid.appendChild(diceCard);

  var coinCard = el('div', 'card dice-card');
  var coinIcon = el('div', 'dice-icon', '🪙');
  var flip = el('button', 'kq-btn ghost sm', '抛硬币');
  flip.type = 'button';
  coinCard.appendChild(coinIcon);
  coinCard.appendChild(flip);
  grid.appendChild(coinCard);
  panel.appendChild(grid);

  var foodCard = el('div', 'card dice-card');
  foodCard.appendChild(el('div', 'small', '今天吃什么'));
  var foodOut = el('div', 'big-result', '—');
  foodOut.style.margin = '8px 0';
  var foodBtn = el('button', 'kq-btn ghost sm', '帮我决定');
  foodBtn.type = 'button';
  foodCard.appendChild(foodOut);
  foodCard.appendChild(foodBtn);
  panel.appendChild(foodCard);

  on(roll, 'click', function () {
    var tick = 0;
    var iv = setInterval(function () {
      diceIcon.textContent = pickOne(DICE);
      if (++tick > 8) {
        clearInterval(iv);
        kq.vibrate(30);
      }
    }, 60);
    timers.push(iv);
  });
  on(flip, 'click', function () {
    var tick = 0;
    var iv = setInterval(function () {
      coinIcon.textContent = pickOne(['🪙', '🌕']);
      if (++tick > 8) {
        clearInterval(iv);
        coinIcon.textContent = pickOne(['🪙 正面', '🌑 反面']);
        kq.vibrate(30);
      }
    }, 60);
    timers.push(iv);
  });
  on(foodBtn, 'click', function () {
    foodOut.textContent = pickOne(FOODS);
  });

  host.appendChild(panel);
}

bootApp(boot);
