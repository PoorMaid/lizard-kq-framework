import { el, bar, body, btn, store, tip } from './app.js';

var root = document.getElementById('root');
var db = store('diff.json', { a: '', b: '' });
var out;
var MAX = 400;

function lines(t) {
  if (!t) return [];
  return t.replace(/\r\n/g, '\n').split('\n');
}

function compare(A, B) {
  var n = Math.min(A.length, MAX);
  var m = Math.min(B.length, MAX);
  var dp = [];
  for (var i = 0; i <= n; i++) {
    dp.push(new Array(m + 1).fill(0));
  }
  for (var i2 = n - 1; i2 >= 0; i2--) {
    for (var j2 = m - 1; j2 >= 0; j2--) {
      dp[i2][j2] = A[i2] === B[j2] ? dp[i2 + 1][j2 + 1] + 1 : Math.max(dp[i2 + 1][j2], dp[i2][j2 + 1]);
    }
  }
  var rows = [];
  var i3 = 0;
  var j3 = 0;
  while (i3 < n && j3 < m) {
    if (A[i3] === B[j3]) {
      rows.push({ t: 'same', a: i3 + 1, b: j3 + 1, s: A[i3] });
      i3++;
      j3++;
    } else if (dp[i3 + 1][j3] >= dp[i3][j3 + 1]) {
      rows.push({ t: 'del', a: i3 + 1, b: 0, s: A[i3] });
      i3++;
    } else {
      rows.push({ t: 'add', a: 0, b: j3 + 1, s: B[j3] });
      j3++;
    }
  }
  while (i3 < n) {
    rows.push({ t: 'del', a: i3 + 1, b: 0, s: A[i3] });
    i3++;
  }
  while (j3 < m) {
    rows.push({ t: 'add', a: 0, b: j3 + 1, s: B[j3] });
    j3++;
  }
  return { rows: rows, cut: A.length > MAX || B.length > MAX };
}

function run() {
  var A = lines(db.data.a);
  var B = lines(db.data.b);
  while (out.firstChild) out.removeChild(out.firstChild);
  if (!db.data.a && !db.data.b) {
    out.appendChild(el('div', 'empty', '粘贴两段文本后点「对比」'));
    return;
  }
  var r = compare(A, B);
  var add = 0;
  var del = 0;
  r.rows.forEach(function (x) {
    if (x.t === 'add') add++;
    if (x.t === 'del') del++;
  });
  var head = el('div', 'muted');
  head.style.margin = '2px 2px 8px';
  head.textContent = '新增 ' + add + ' 行 · 删除 ' + del + ' 行 · 相同 ' + (r.rows.length - add - del) + ' 行';
  if (r.cut) head.textContent += ' · 超出 ' + MAX + ' 行只比对前半段';
  out.appendChild(head);

  var card = el('div', 'card flat');
  r.rows.slice(0, 800).forEach(function (x) {
    var row = el('div', 'row');
    row.style.cssText = 'padding:6px 12px;gap:8px;align-items:flex-start';
    var no = el('div', 'mono', (x.a ? x.a : x.b) + '');
    no.style.cssText = 'width:34px;flex:0 0 auto;font-size:11px;color:#5c6a7e;text-align:right';
    var sign = el('div', null, x.t === 'add' ? '+' : x.t === 'del' ? '−' : '');
    sign.style.cssText = 'width:12px;flex:0 0 auto;font-size:12px;font-weight:700';
    sign.style.color = x.t === 'add' ? '#4be38e' : x.t === 'del' ? '#ff5d7e' : 'transparent';
    var txt = el('div', 'mono', x.s === '' ? '（空行）' : x.s);
    txt.style.cssText = 'flex:1 1 auto;min-width:0;font-size:12px;white-space:pre-wrap;word-break:break-all';
    if (x.t === 'add') {
      row.style.background = 'rgba(75,227,142,0.08)';
      txt.style.color = '#a7f3c9';
    }
    if (x.t === 'del') {
      row.style.background = 'rgba(255,93,126,0.08)';
      txt.style.color = '#ffb3c1';
    }
    row.appendChild(no);
    row.appendChild(sign);
    row.appendChild(txt);
    card.appendChild(row);
  });
  out.appendChild(card);
}

function build() {
  root.appendChild(bar('文本对比', '逐行标注新增与删除', [btn('对比', 'small pri', run)]));
  var b = body();
  var c1 = el('div', 'card');
  c1.appendChild(el('div', 'muted', '原文'));
  var ta = el('textarea', 'input mono');
  ta.rows = 6;
  ta.style.cssText = 'width:100%;margin-top:8px;resize:vertical';
  ta.placeholder = '粘贴第一段';
  ta.value = db.data.a;
  ta.addEventListener('input', function () {
    db.data.a = ta.value;
    db.saveSoon();
  });
  c1.appendChild(ta);
  b.appendChild(c1);

  var c2 = el('div', 'card');
  c2.appendChild(el('div', 'muted', '对照'));
  var tb = el('textarea', 'input mono');
  tb.rows = 6;
  tb.style.cssText = 'width:100%;margin-top:8px;resize:vertical';
  tb.placeholder = '粘贴第二段';
  tb.value = db.data.b;
  tb.addEventListener('input', function () {
    db.data.b = tb.value;
    db.saveSoon();
  });
  c2.appendChild(tb);
  b.appendChild(c2);

  var ops = el('div', 'grid');
  ops.style.gridTemplateColumns = '1fr 1fr';
  var go = btn('对比', 'pri', run);
  go.style.height = '46px';
  var sw = btn('交换两侧', 'ghost', function () {
    var t = db.data.a;
    db.data.a = db.data.b;
    db.data.b = t;
    ta.value = db.data.a;
    tb.value = db.data.b;
    db.saveSoon();
    run();
  });
  sw.style.height = '46px';
  ops.appendChild(go);
  ops.appendChild(sw);
  b.appendChild(ops);

  out = el('div');
  out.style.marginTop = '10px';
  b.appendChild(out);
  root.appendChild(b);
  if (db.data.a || db.data.b) run();
  else out.appendChild(el('div', 'empty', '粘贴两段文本后点「对比」'));
}

(async function () {
  await db.load();
  build();
})();
