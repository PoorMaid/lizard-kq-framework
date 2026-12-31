import { el, bar, body, btn, store, tip, esc } from './app.js';

var root = document.getElementById('root');
var db = store('regex.json', { pattern: '', flags: 'g', text: '', rep: '' });
var out;
var stat;

var TPL = [
  ['手机号', '1[3-9]\\d{9}'],
  ['邮箱', '[\\w.+-]+@[\\w-]+\\.[\\w.]+'],
  ['网址', 'https?://[\\w./?=&%-]+'],
  ['日期', '\\d{4}-\\d{2}-\\d{2}'],
  ['时间', '\\d{2}:\\d{2}(:\\d{2})?'],
  ['中文', '[\\u4e00-\\u9fa5]+'],
  ['标签', '<([a-z]+)[^>]*>'],
  ['数字', '-?\\d+(\\.\\d+)?']
];

function compile() {
  var p = db.data.pattern;
  if (!p) return { err: '正则为空' };
  var f = '';
  if (db.data.flags.indexOf('g') >= 0) f += 'g';
  if (db.data.flags.indexOf('i') >= 0) f += 'i';
  if (db.data.flags.indexOf('m') >= 0) f += 'm';
  try {
    return { re: new RegExp(p, f), flags: f };
  } catch (e) {
    return { err: e.message };
  }
}

function run() {
  var c = compile();
  while (out.firstChild) out.removeChild(out.firstChild);
  if (c.err) {
    stat.textContent = '表达式有误';
    stat.style.color = '#ff5d7e';
    out.appendChild(el('div', 'empty', c.err));
    return;
  }
  var text = db.data.text || '';
  var list = [];
  var re = c.re;
  var guard = 0;
  if (re.global) {
    var m;
    while ((m = re.exec(text)) !== null && guard++ < 500) {
      list.push(m);
      if (m[0] === '') re.lastIndex++;
    }
  } else {
    var one = re.exec(text);
    if (one) list.push(one);
  }
  stat.textContent = list.length + ' 处匹配';
  stat.style.color = list.length ? '#3be3c2' : '#94a3b8';

  var hl = el('div', 'card');
  hl.appendChild(el('div', 'muted', '匹配高亮'));
  var pre = el('div', 'mono');
  pre.style.cssText = 'white-space:pre-wrap;word-break:break-all;margin-top:8px;font-size:12.5px;line-height:1.6';
  var pos = 0;
  list.forEach(function (m) {
    if (m.index > pos) pre.appendChild(document.createTextNode(text.slice(pos, m.index)));
    var mark = el('span', null, m[0] || '∅');
    mark.style.cssText = 'background:rgba(59,227,194,0.22);color:#3be3c2;border-radius:4px;padding:0 2px';
    pre.appendChild(mark);
    pos = m.index + m[0].length;
  });
  if (pos < text.length) pre.appendChild(document.createTextNode(text.slice(pos)));
  if (!list.length) pre.textContent = text || '（上面填一段文本）';
  hl.appendChild(pre);
  out.appendChild(hl);

  if (list.length && (list[0].length > 1 || list[0].groups)) {
    var gCard = el('div', 'card flat');
    gCard.appendChild(rowOf('位置', '内容'));
    list.slice(0, 40).forEach(function (m) {
      gCard.appendChild(rowOf(String(m.index), m[0] || '（空）'));
      if (m.length > 1) {
        for (var i = 1; i < m.length; i++) {
          gCard.appendChild(rowOf('分组 ' + i, m[i] === undefined ? '（未参与）' : String(m[i])));
        }
      }
    });
    out.appendChild(gCard);
  }

  if (db.data.rep.length) {
    var res = text.replace(c.re, db.data.rep);
    var rc = el('div', 'card');
    rc.appendChild(el('div', 'muted', '替换结果'));
    var rp = el('div', 'mono', res);
    rp.style.cssText = 'white-space:pre-wrap;word-break:break-all;margin-top:8px;font-size:12.5px';
    rc.appendChild(rp);
    var cp = btn('复制结果', 'small ghost', function () {
      copy(res);
    });
    cp.style.marginTop = '10px';
    rc.appendChild(cp);
    out.appendChild(rc);
  }
}

function rowOf(a, b) {
  var r = el('div', 'row');
  var g = el('div', 'grow');
  var t = el('div', 't mono', a);
  t.style.fontSize = '12px';
  var s = el('div', 's mono', b);
  g.appendChild(t);
  g.appendChild(s);
  r.appendChild(g);
  return r;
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
    tip('复制失败，可长按选择');
  }
}

function build() {
  var head = bar('正则测试', '匹配、分组与替换', []);
  root.appendChild(head);
  var b = body();

  var c1 = el('div', 'card');
  c1.appendChild(el('div', 'muted', '表达式'));
  var pIn = el('input', 'input mono');
  pIn.placeholder = '例如 \\d{3}-\\d{4}';
  pIn.value = db.data.pattern;
  pIn.style.marginTop = '8px';
  pIn.addEventListener('input', function () {
    db.data.pattern = pIn.value;
    db.saveSoon();
    run();
  });
  c1.appendChild(pIn);
  var fl = el('div', 'chips');
  fl.style.marginTop = '10px';
  [['g', '全局'], ['i', '忽略大小写'], ['m', '多行']].forEach(function (x) {
    var c = el('div', 'chip' + (db.data.flags.indexOf(x[0]) >= 0 ? ' on' : ''), x[1]);
    c.addEventListener('click', function () {
      var has = db.data.flags.indexOf(x[0]) >= 0;
      if (x[0] === 'g' && has) return;
      db.data.flags = has ? db.data.flags.replace(x[0], '') : db.data.flags + x[0];
      c.className = 'chip' + (has ? '' : ' on');
      db.saveSoon();
      run();
    });
    fl.appendChild(c);
  });
  c1.appendChild(fl);
  b.appendChild(c1);

  stat = el('div', 'muted');
  stat.style.margin = '2px 2px 8px';
  b.appendChild(stat);

  var c2 = el('div', 'card');
  c2.appendChild(el('div', 'muted', '待匹配文本'));
  var tIn = el('textarea', 'input mono');
  tIn.rows = 5;
  tIn.style.cssText = 'width:100%;margin-top:8px;resize:vertical';
  tIn.value = db.data.text;
  tIn.addEventListener('input', function () {
    db.data.text = tIn.value;
    db.saveSoon();
    run();
  });
  c2.appendChild(tIn);
  b.appendChild(c2);

  var c3 = el('div', 'card');
  c3.appendChild(el('div', 'muted', '替换为（留空只看匹配）'));
  var rIn = el('input', 'input mono');
  rIn.placeholder = '$1 或固定文本';
  rIn.value = db.data.rep;
  rIn.style.marginTop = '8px';
  rIn.addEventListener('input', function () {
    db.data.rep = rIn.value;
    db.saveSoon();
    run();
  });
  c3.appendChild(rIn);
  b.appendChild(c3);

  var tplCard = el('div', 'card');
  tplCard.appendChild(el('div', 'muted', '常用模板'));
  var tc = el('div', 'chips');
  tc.style.marginTop = '10px';
  TPL.forEach(function (x) {
    var c = el('div', 'chip', x[0]);
    c.addEventListener('click', function () {
      db.data.pattern = x[1];
      pIn.value = x[1];
      db.saveSoon();
      run();
      tip('已套用 ' + x[0]);
    });
    tc.appendChild(c);
  });
  tplCard.appendChild(tc);
  b.appendChild(tplCard);

  out = el('div');
  b.appendChild(out);
  root.appendChild(b);
  if (db.data.pattern || db.data.text) run();
  else out.appendChild(el('div', 'empty', '填写表达式与文本后自动匹配'));
}

(async function () {
  await db.load();
  build();
})();
