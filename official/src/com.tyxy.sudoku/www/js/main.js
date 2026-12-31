import { el, bar, body, btn, store, tip } from './app.js';

var root = document.getElementById('root');
var db = store('sudoku.json', { puzzle: null, user: null, diff: 46 });
var gridEl;
var sel = { r: 0, c: 0 };

function rnd(n) {
  return Math.floor(Math.random() * n);
}

function shuffled(a) {
  var x = a.slice();
  for (var i = x.length - 1; i > 0; i--) {
    var j = rnd(i + 1);
    var t = x[i];
    x[i] = x[j];
    x[j] = t;
  }
  return x;
}

function solution() {
  var rows = [];
  shuffled([0, 1, 2]).forEach(function (b) {
    shuffled([0, 1, 2]).forEach(function (k) {
      rows.push(b * 3 + k);
    });
  });
  var cols = [];
  shuffled([0, 1, 2]).forEach(function (s) {
    shuffled([0, 1, 2]).forEach(function (k) {
      cols.push(s * 3 + k);
    });
  });
  var digits = shuffled([1, 2, 3, 4, 5, 6, 7, 8, 9]);
  var g = [];
  for (var i = 0; i < 9; i++) {
    var row = [];
    for (var j = 0; j < 9; j++) {
      var v = (rows[i] * 3 + Math.floor(rows[i] / 3) + cols[j]) % 9;
      row.push(digits[v]);
    }
    g.push(row);
  }
  return g;
}

function newGame(diff) {
  var sol = solution();
  var cell = [];
  for (var i = 0; i < 81; i++) cell.push({ v: sol[Math.floor(i / 9)][i % 9], fixed: false });
  var idx = shuffled(cell.map(function (x, i) {
    return i;
  })).slice(0, diff);
  idx.forEach(function (i) {
    cell[i].fixed = false;
    cell[i].v = 0;
  });
  var fixed = [];
  for (var j = 0; j < 81; j++) fixed.push(cell[j].v > 0);
  db.data.solution = sol;
  db.data.puzzle = cell.map(function (x) {
    return x.v;
  });
  db.data.fixed = fixed;
  db.data.user = db.data.puzzle.slice();
  db.data.diff = diff;
  db.saveSoon();
  sel = { r: 0, c: 0 };
}

function conflicts(g) {
  var bad = {};
  function mark(r, c) {
    bad[r * 9 + c] = 1;
  }
  for (var i = 0; i < 9; i++) {
    var rows = {};
    var cols = {};
    for (var j = 0; j < 9; j++) {
      var rv = g[i][j];
      if (rv) {
        if (rows[rv]) {
          mark(i, j);
          mark(i, rows[rv] - 1);
        } else {
          rows[rv] = j + 1;
        }
      }
      var cv = g[j][i];
      if (cv) {
        if (cols[cv]) {
          mark(j, i);
          mark(cols[cv] - 1, i);
        } else {
          cols[cv] = j + 1;
        }
      }
    }
    var br = Math.floor(i / 3) * 3;
    var bc = (i % 3) * 3;
    var box = {};
    for (var a = 0; a < 3; a++) {
      for (var b = 0; b < 3; b++) {
        var v = g[br + a][bc + b];
        if (!v) continue;
        var key = v;
        if (box[key]) {
          mark(br + a, bc + b);
          mark(box[key][0], box[key][1]);
        } else {
          box[key] = [br + a, bc + b];
        }
      }
    }
  }
  return bad;
}

function grid2d(src) {
  var g = [];
  for (var r = 0; r < 9; r++) {
    g.push(src.slice(r * 9, r * 9 + 9));
  }
  return g;
}

function paint() {
  if (!db.data.puzzle) {
    newGame(db.data.diff || 46);
  }
  while (gridEl.firstChild) gridEl.removeChild(gridEl.firstChild);

  var user = db.data.user;
  var fixed = db.data.fixed;
  var g = grid2d(user);
  var bad = conflicts(g);

  var wrap = el('div', '');
  wrap.style.cssText = 'display:grid;grid-template-columns:repeat(9,1fr);gap:2px;background:rgba(255,255,255,.12);padding:6px;border-radius:14px';

  for (var i = 0; i < 81; i++) {
    var r = Math.floor(i / 9);
    var c = i % 9;
    var v = user[i];
    var cell = el('div', '', v ? String(v) : '');
    var isSel = sel.r === r && sel.c === c;
    var bg = 'rgba(255,255,255,0.03)';
    if (bad[i]) bg = 'rgba(255,93,126,0.22)';
    else if (isSel) bg = 'rgba(59,227,194,0.22)';
    else if (sel.r === r || sel.c === c) bg = 'rgba(124,123,255,0.10)';
    var color = fixed[i] ? '#e7ecf5' : '#3be3c2';
    if (bad[i]) color = '#ff8ba0';
    cell.style.cssText = 'aspect-ratio:1;display:flex;align-items:center;justify-content:center;font-size:16px;font-weight:600;border-radius:6px;background:' + bg + ';color:' + color;
    if (c % 3 === 0 && c > 0) bt = 2;
    cell.style.marginLeft = c % 3 === 0 && c > 0 ? '2px' : '0';
    cell.style.marginTop = r % 3 === 0 && r > 0 ? '2px' : '0';
    cell.dataset.r = String(r);
    cell.dataset.c = String(c);
    cell.addEventListener('click', (function (rr, cc) {
      return function () {
        sel = { r: rr, c: cc };
        paint();
      };
    })(r, c));
    wrap.appendChild(cell);
  }
  gridEl.appendChild(wrap);

  var filled = user.filter(function (x, k) {
    return x > 0;
  }).length;
  var info = el('div', 'muted', '已填 ' + filled + ' / 81 · 冲突 ' + Object.keys(bad).length + ' 处');
  info.style.cssText = 'margin-top:10px;font-size:11.5px;color:#7b8798;text-align:center';
  gridEl.appendChild(info);

  var pad = el('div', '');
  pad.style.cssText = 'display:grid;grid-template-columns:repeat(5,1fr);gap:8px;margin-top:12px';
  for (var n = 1; n <= 9; n++) {
    (function (nn) {
      var b = btn(String(nn), '', function () {
        put(nn);
      });
      b.style.height = '42px';
      pad.appendChild(b);
    })(n);
  }
  var er = btn('擦', 'ghost', function () {
    put(0);
  });
  er.style.height = '42px';
  pad.appendChild(er);
  gridEl.appendChild(pad);

  var ops = el('div', 'grid');
  ops.style.cssText = 'grid-template-columns:1fr 1fr;margin-top:10px';
  ops.appendChild(btn('提示一格', 'ghost', function () {
    hint();
  }));
  ops.appendChild(btn('重新开始', 'ghost', function () {
    if (!confirm('清掉本题的填写内容？')) return;
    db.data.user = db.data.puzzle.slice();
    db.saveSoon();
    paint();
  }));
  gridEl.appendChild(ops);

  var ops2 = el('div', 'grid');
  ops2.style.cssText = 'grid-template-columns:1fr 1fr 1fr;margin-top:8px';
  [38, 46, 54].forEach(function (d) {
    var b = btn(d === 38 ? '简单' : (d === 46 ? '普通' : '困难'), d === db.data.diff ? 'pri' : '', function () {
      newGame(d);
      paint();
    });
    ops2.appendChild(b);
  });
  gridEl.appendChild(ops2);
}

function put(n) {
  var i = sel.r * 9 + sel.c;
  if (db.data.fixed[i]) {
    tip('这一格是题目给的，不能改');
    return;
  }
  db.data.user[i] = n;
  db.saveSoon();
  paint();
  if (n && done()) {
    tip('全部填完，没有冲突');
  }
}

function done() {
  var bad = conflicts(grid2d(db.data.user));
  if (Object.keys(bad).length) return false;
  for (var i = 0; i < 81; i++) {
    if (!db.data.user[i]) return false;
  }
  return true;
}

function hint() {
  var target = -1;
  if (!db.data.fixed[sel.r * 9 + sel.c] && db.data.user[sel.r * 9 + sel.c] !== db.data.solution[sel.r][sel.c]) {
    target = sel.r * 9 + sel.c;
  } else {
    for (var i = 0; i < 81; i++) {
      if (db.data.user[i] !== db.data.solution[Math.floor(i / 9)][i % 9]) {
        target = i;
        break;
      }
    }
  }
  if (target < 0) {
    tip('这题已经完成');
    return;
  }
  db.data.user[target] = db.data.solution[Math.floor(target / 9)][target % 9];
  db.saveSoon();
  paint();
}

function build() {
  root.innerHTML = '';
  root.appendChild(bar('数独', '填数查冲突', []));
  var b = body();
  gridEl = el('div');
  b.appendChild(gridEl);
  root.appendChild(b);
  paint();
}

(async function () {
  await db.load();
  if (!db.data.puzzle || db.data.puzzle.length !== 81) {
    newGame(db.data.diff || 46);
  }
  build();
})();
