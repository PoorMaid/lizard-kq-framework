import { el, bar, body, btn, tip } from './app.js';

var root = document.getElementById('root');
var state = { amount: 300000, years: 20, rate: 3.6, way: 'equal' };

function money(v) {
  return '¥' + Math.round(v).toLocaleString('zh-CN');
}

function equalPlan(P, monthRate, n) {
  var pow = Math.pow(1 + monthRate, n);
  var pay = monthRate === 0 ? P / n : P * monthRate * pow / (pow - 1);
  var total = pay * n;
  return { pay: pay, total: total, interest: total - P, rows: buildRows(P, monthRate, n, pay, null) };
}

function principalPlan(P, monthRate, n) {
  var base = P / n;
  var rows = buildRows(P, monthRate, n, null, base);
  var total = 0;
  rows.forEach(function (r) {
    total += r.pay;
  });
  return { pay: rows[0].pay, last: rows[rows.length - 1].pay, total: total, interest: total - P, rows: rows };
}

function buildRows(P, monthRate, n, fixed, base) {
  var rows = [];
  var left = P;
  for (var i = 1; i <= n; i++) {
    var interest = left * monthRate;
    var principal = base != null ? base : (fixed - interest);
    if (i === n && base != null) {
      principal = left;
    }
    var pay = principal + interest;
    left = Math.max(0, left - principal);
    rows.push({ i: i, pay: pay, principal: principal, interest: interest, left: left });
  }
  return rows;
}

function kv(label, value, color) {
  var row = el('div', 'row');
  var g = el('div', 'grow');
  g.appendChild(el('div', 's', label));
  row.appendChild(g);
  var v = el('div', 'mono');
  v.style.cssText = 'font-size:15px;font-weight:600' + (color ? ';color:' + color : '');
  v.textContent = value;
  row.appendChild(v);
  return row;
}

function inputRow(label, value, unit, onchange, type) {
  var wrap = el('div', 'card');
  wrap.style.padding = '12px';
  var lab = el('div', 'faint', label);
  lab.style.marginBottom = '6px';
  wrap.appendChild(lab);
  var row = el('div');
  row.style.cssText = 'display:flex;align-items:center;gap:8px';
  var i = el('input', 'input mono');
  i.type = type || 'number';
  i.value = value;
  i.style.flex = '1 1 auto';
  i.addEventListener('input', function () {
    onchange(i.value);
    paint();
  });
  row.appendChild(i);
  if (unit) {
    row.appendChild(el('div', 'muted', unit));
  }
  wrap.appendChild(row);
  return wrap;
}

function paint() {
  var host = document.getElementById('result');
  if (!host) return;
  host.innerHTML = '';
  var P = Math.max(0, parseFloat(state.amount) || 0);
  var n = Math.max(1, Math.round((parseFloat(state.years) || 0) * 12));
  var rate = Math.max(0, parseFloat(state.rate) || 0) / 100;
  var mr = rate / 12;
  if (!P) {
    host.appendChild(el('div', 'empty', '填写贷款金额后显示结果'));
    return;
  }
  var plan = state.way === 'equal' ? equalPlan(P, mr, n) : principalPlan(P, mr, n);
  var card = el('div', 'card flat');
  if (state.way === 'equal') {
    card.appendChild(kv('每月还款', money(plan.pay), '#3be3c2'));
  } else {
    card.appendChild(kv('首月还款', money(plan.pay), '#3be3c2'));
    card.appendChild(kv('末月还款', money(plan.last)));
    card.appendChild(kv('每月递减', money((plan.pay - plan.last) / Math.max(1, n - 1))));
  }
  card.appendChild(kv('利息总额', money(plan.interest), '#ffb457'));
  card.appendChild(kv('还款总额', money(plan.total)));
  card.appendChild(kv('期数', n + ' 期 · ' + state.years + ' 年'));
  host.appendChild(card);
  host.appendChild(el('div', 'faint', '前 12 期明细'));
  var list = el('div', 'card flat');
  plan.rows.slice(0, 12).forEach(function (r) {
    var row = el('div', 'row');
    var g = el('div', 'grow');
    g.appendChild(el('div', 't', '第 ' + r.i + ' 期 · ' + money(r.pay)));
    g.appendChild(el('div', 's', '本金 ' + money(r.principal) + ' · 利息 ' + money(r.interest)));
    row.appendChild(g);
    var left = el('div', 'mono faint');
    left.style.flex = '0 0 auto';
    left.textContent = money(r.left);
    row.appendChild(left);
    list.appendChild(row);
  });
  host.appendChild(list);
  host.appendChild(el('div', 'faint', '右侧数字为当期还款后的剩余本金'));
}

function boot() {
  root.innerHTML = '';
  root.appendChild(bar('贷款计算', '等额本息 · 等额本金', []));
  var b = body();
  b.appendChild(inputRow('贷款金额', state.amount, '元', function (v) {
    state.amount = v;
  }));
  b.appendChild(inputRow('贷款年限', state.years, '年', function (v) {
    state.years = v;
  }));
  b.appendChild(inputRow('年利率', state.rate, '%', function (v) {
    state.rate = v;
  }));
  var ways = el('div', 'chips');
  ways.style.margin = '4px 0 12px';
  [['equal', '等额本息'], ['principal', '等额本金']].forEach(function (w) {
    var c = el('div', 'chip' + (state.way === w[0] ? ' on' : ''), w[1]);
    c.addEventListener('click', function () {
      state.way = w[0];
      boot();
    });
    ways.appendChild(c);
  });
  b.appendChild(ways);
  var host = el('div');
  host.id = 'result';
  b.appendChild(host);
  root.appendChild(b);
  paint();
}

boot();
