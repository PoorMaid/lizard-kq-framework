import { el, bar, body, btn, store, tip, pad } from './app.js';

var root = document.getElementById('root');
var db = store('timestamp.json', { last: '' });
var nowEl;
var out;
var tick = 0;

function week(d) {
  return ['周日', '周一', '周二', '周三', '周四', '周五', '周六'][d.getDay()];
}

function timeText(d) {
  return d.getFullYear() + '-' + pad(d.getMonth() + 1, 2) + '-' + pad(d.getDate(), 2) + ' ' +
    pad(d.getHours(), 2) + ':' + pad(d.getMinutes(), 2) + ':' + pad(d.getSeconds(), 2);
}

function rel(ms) {
  var diff = Math.abs(ms - Date.now());
  var future = ms > Date.now();
  var unit = '秒';
  var v = Math.floor(diff / 1000);
  if (v >= 86400 * 365) {
    unit = '年';
    v = Math.floor(v / (86400 * 365));
  } else if (v >= 86400) {
    unit = '天';
    v = Math.floor(v / 86400);
  } else if (v >= 3600) {
    unit = '小时';
    v = Math.floor(v / 3600);
  } else if (v >= 60) {
    unit = '分钟';
    v = Math.floor(v / 60);
  }
  return (future ? '还有 ' : '已过去 ') + v + ' ' + unit;
}

function parse(v) {
  var s = String(v || '').trim().replace(/[^\d]/g, '');
  if (!s) return null;
  if (s.length <= 10) return parseInt(s, 10) * 1000;
  return parseInt(s.slice(0, 13), 10);
}

function copy(t) {
  try {
    var ta = document.createElement('textarea');
    ta.value = t;
    document.body.appendChild(ta);
    ta.select();
    document.execCommand('copy');
    document.body.removeChild(ta);
    tip('已复制');
  } catch (e) {
    tip('复制失败');
  }
}

function line(parent, k, v, mono) {
  var r = el('div', 'row');
  var g = el('div', 'grow');
  g.appendChild(el('div', 's', k));
  var val = el('div', 't' + (mono ? ' mono' : ''), v);
  val.style.fontSize = '13px';
  g.appendChild(val);
  r.appendChild(g);
  return r;
}

function show(ms) {
  while (out.firstChild) out.removeChild(out.firstChild);
  if (ms == null || isNaN(ms)) {
    out.appendChild(el('div', 'empty', '输入秒或毫秒时间戳，或选一个日期'));
    return;
  }
  var d = new Date(ms);
  var card = el('div', 'card flat');
  card.appendChild(line(null, '本地时间', timeText(d) + ' ' + week(d), true));
  card.appendChild(line(null, 'UTC', d.toISOString().replace('T', ' ').slice(0, 19), true));
  card.appendChild(line(null, '秒', String(Math.floor(ms / 1000)), true));
  card.appendChild(line(null, '毫秒', String(ms), true));
  card.appendChild(line(null, '距离现在', rel(ms)));
  card.appendChild(line(null, '时区', 'UTC' + (d.getTimezoneOffset() > 0 ? '-' : '+') + Math.abs(d.getTimezoneOffset() / 60), true));
  out.appendChild(card);
  var ops = el('div', 'grid');
  ops.style.gridTemplateColumns = '1fr 1fr 1fr';
  var b1 = btn('复制秒', 'small ghost', function () {
    copy(String(Math.floor(ms / 1000)));
  });
  var b2 = btn('复制毫秒', 'small ghost', function () {
    copy(String(ms));
  });
  var b3 = btn('复制时间', 'small ghost', function () {
    copy(timeText(d));
  });
  ops.appendChild(b1);
  ops.appendChild(b2);
  ops.appendChild(b3);
  out.appendChild(ops);
}

function build() {
  root.appendChild(bar('时间戳', '秒与毫秒互转', []));
  var b = body();

  var c0 = el('div', 'card');
  c0.style.textAlign = 'center';
  nowEl = el('div', 'mono', String(Math.floor(Date.now() / 1000)));
  nowEl.style.cssText = 'font-size:36px;font-weight:600;letter-spacing:1px';
  c0.appendChild(nowEl);
  c0.appendChild(el('div', 'muted', '当前时间戳（秒）'));
  var cp = btn('复制', 'small ghost', function () {
    copy(String(Math.floor(Date.now() / 1000)));
  });
  cp.style.marginTop = '10px';
  c0.appendChild(cp);
  b.appendChild(c0);

  var c1 = el('div', 'card');
  c1.appendChild(el('div', 'muted', '时间戳'));
  var inp = el('input', 'input mono');
  inp.placeholder = '粘贴秒或毫秒时间戳';
  inp.value = db.data.last;
  inp.style.marginTop = '8px';
  inp.addEventListener('input', function () {
    db.data.last = inp.value;
    db.saveSoon();
    show(parse(inp.value));
  });
  c1.appendChild(inp);
  var row = el('div', 'grid');
  row.style.gridTemplateColumns = '1fr 1fr';
  row.style.marginTop = '10px';
  row.appendChild(btn('现在', 'small', function () {
    inp.value = String(Math.floor(Date.now() / 1000));
    db.data.last = inp.value;
    db.saveSoon();
    show(parse(inp.value));
  }));
  row.appendChild(btn('今天零点', 'small ghost', function () {
    var d = new Date();
    d.setHours(0, 0, 0, 0);
    inp.value = String(Math.floor(d.getTime() / 1000));
    db.data.last = inp.value;
    db.saveSoon();
    show(parse(inp.value));
  }));
  c1.appendChild(row);
  b.appendChild(c1);

  var c2 = el('div', 'card');
  c2.appendChild(el('div', 'muted', '日期转时间戳'));
  var dt = el('input', 'input');
  dt.type = 'datetime-local';
  dt.style.marginTop = '8px';
  dt.style.colorScheme = 'dark';
  dt.addEventListener('change', function () {
    if (!dt.value) return;
    var t = new Date(dt.value).getTime();
    inp.value = String(Math.floor(t / 1000));
    db.data.last = inp.value;
    db.saveSoon();
    show(t);
  });
  c2.appendChild(dt);
  b.appendChild(c2);

  out = el('div');
  b.appendChild(out);
  root.appendChild(b);
  if (db.data.last) show(parse(db.data.last));
  else show(null);
  tick = setInterval(function () {
    nowEl.textContent = String(Math.floor(Date.now() / 1000));
  }, 1000);
}

(async function () {
  await db.load();
  build();
  document.addEventListener('visibilitychange', function () {
    if (document.hidden) {
      if (tick) {
        clearInterval(tick);
        tick = 0;
      }
    } else if (!tick) {
      tick = setInterval(function () {
        nowEl.textContent = String(Math.floor(Date.now() / 1000));
      }, 1000);
    }
  });
})();
