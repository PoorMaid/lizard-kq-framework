import { el, bar, body, btn, store, tip } from './app.js';

var root = document.getElementById('root');
var db = store('spelling.json', { wrong: [], right: 0, total: 0 });
var bodyEl;

var WORDS = [
  ['abandon', '放弃'], ['ability', '能力'], ['accept', '接受'], ['accident', '事故'],
  ['achieve', '实现'], ['active', '积极的'], ['advice', '建议'], ['afford', '负担得起'],
  ['ancient', '古代的'], ['anxious', '焦虑的'], ['apologize', '道歉'], ['appear', '出现'],
  ['approach', '接近'], ['argue', '争论'], ['arrange', '安排'], ['attend', '参加'],
  ['average', '平均的'], ['balance', '平衡'], ['benefit', '益处'], ['brilliant', '出色的'],
  ['camera', '相机'], ['celebrate', '庆祝'], ['challenge', '挑战'], ['character', '性格'],
  ['choice', '选择'], ['climate', '气候'], ['comfortable', '舒适的'], ['compare', '比较'],
  ['complete', '完成'], ['concentrate', '集中'], ['confident', '自信的'], ['consider', '考虑'],
  ['continue', '继续'], ['courage', '勇气'], ['culture', '文化'], ['declare', '宣布'],
  ['delicious', '美味的'], ['describe', '描述'], ['develop', '发展'], ['different', '不同的'],
  ['difficult', '困难的'], ['discover', '发现'], ['education', '教育'], ['electric', '电的'],
  ['encourage', '鼓励'], ['environment', '环境'], ['especially', '尤其'], ['example', '例子'],
  ['exercise', '锻炼'], ['experience', '经验'], ['express', '表达'], ['familiar', '熟悉的'],
  ['favorite', '最喜欢的'], ['festival', '节日'], ['foreign', '外国的'], ['freedom', '自由'],
  ['friendly', '友好的'], ['future', '未来'], ['generate', '产生'], ['gradual', '逐渐的'],
  ['habit', '习惯'], ['happen', '发生'], ['history', '历史'], ['honest', '诚实的'],
  ['imagine', '想象'], ['improve', '改善'], ['include', '包括'], ['increase', '增加'],
  ['independent', '独立的'], ['influence', '影响'], ['interest', '兴趣'], ['introduce', '介绍'],
  ['invent', '发明'], ['journey', '旅程'], ['knowledge', '知识'], ['language', '语言'],
  ['library', '图书馆'], ['listen', '听'], ['machine', '机器'], ['measure', '测量'],
  ['medical', '医疗的'], ['memory', '记忆'], ['message', '信息'], ['modern', '现代的'],
  ['nature', '自然'], ['necessary', '必要的'], ['notice', '注意到'], ['opinion', '观点'],
  ['organize', '组织'], ['patient', '耐心的'], ['perhaps', '也许'], ['popular', '流行的'],
  ['position', '位置'], ['possible', '可能的'], ['practice', '练习'], ['prepare', '准备'],
  ['present', '现在的'], ['pressure', '压力'], ['probably', '大概'], ['produce', '生产'],
  ['progress', '进步'], ['protect', '保护'], ['provide', '提供'], ['purpose', '目的'],
  ['quality', '质量'], ['question', '问题'], ['reason', '原因'], ['receive', '收到'],
  ['recognize', '认出'], ['recommend', '推荐'], ['remember', '记住'], ['repeat', '重复'],
  ['research', '研究'], ['respect', '尊重'], ['result', '结果'], ['safety', '安全'],
  ['science', '科学'], ['season', '季节'], ['serious', '严肃的'], ['similar', '相似的'],
  ['simple', '简单的'], ['situation', '情况'], ['society', '社会'], ['special', '特别的'],
  ['standard', '标准'], ['strength', '力量'], ['succeed', '成功'], ['suggest', '建议'],
  ['support', '支持'], ['surprise', '惊讶'], ['technology', '技术'], ['temperature', '温度'],
  ['through', '穿过'], ['together', '一起'], ['tradition', '传统'], ['travel', '旅行'],
  ['understand', '理解'], ['universe', '宇宙'], ['valuable', '有价值的'], ['weather', '天气'],
  ['welcome', '欢迎'], ['whether', '是否'], ['wonder', '想知道'], ['worry', '担心']
];

var run = null;

function shuffle(arr) {
  var a = arr.slice();
  for (var i = a.length - 1; i > 0; i--) {
    var j = Math.floor(Math.random() * (i + 1));
    var t = a[i];
    a[i] = a[j];
    a[j] = t;
  }
  return a;
}

function draw() {
  while (bodyEl.firstChild) bodyEl.removeChild(bodyEl.firstChild);
  var rate = db.data.total ? Math.round(db.data.right * 100 / db.data.total) : 0;

  var card = el('div', 'card');
  card.style.cssText = 'display:flex;gap:12px;align-items:center';
  var g = el('div', 'grow');
  g.appendChild(el('div', 't', '词库 ' + WORDS.length + ' 词'));
  g.appendChild(el('div', 's', '累计正确 ' + db.data.right + ' / ' + db.data.total + ' · 正确率 ' + rate + '%'));
  card.appendChild(g);
  bodyEl.appendChild(card);

  var c2 = el('div', 'card flat');
  c2.appendChild(el('div', 'muted', '看中文写英文，回车提交，拼错会收进错词本'));
  bodyEl.appendChild(c2);

  var ops = el('div', 'grid');
  ops.style.gridTemplateColumns = '1fr 1fr';
  ops.appendChild(btn('练 20 个', 'pri', function () {
    start(shuffle(WORDS).slice(0, 20), '随机 20 词');
  }));
  ops.appendChild(btn('练错词 ' + db.data.wrong.length, '', function () {
    var pool = WORDS.filter(function (w) {
      return db.data.wrong.indexOf(w[0]) >= 0;
    });
    if (!pool.length) {
      tip('错词本是空的');
      return;
    }
    start(shuffle(pool), '错词复练');
  }));
  bodyEl.appendChild(ops);

  var all = btn('全部 ' + WORDS.length + ' 词', 'ghost', function () {
    start(shuffle(WORDS), '全部词库');
  });
  bodyEl.appendChild(all);

  if (db.data.wrong.length) {
    var wc = el('div', 'card flat');
    wc.appendChild(el('div', 'muted', '错词本 ' + db.data.wrong.length + ' 词'));
    db.data.wrong.slice(0, 40).forEach(function (en) {
      var row = el('div', 'row');
      row.appendChild(el('div', 'grow mono', en));
      var zh = WORDS.filter(function (w) {
        return w[0] === en;
      })[0];
      if (zh) {
        var d = el('div', 's', zh[1]);
        d.style.flex = '0 0 auto';
        row.appendChild(d);
      }
      wc.appendChild(row);
    });
    var clr = btn('清空错词本', 'small ghost danger', function () {
      db.data.wrong = [];
      db.saveSoon();
      draw();
    });
    wc.appendChild(clr);
    bodyEl.appendChild(wc);
  }
}

function start(list, name) {
  if (!list.length) return;
  run = { list: list, i: 0, ok: 0, bad: 0, wrong: [], name: name, locked: false };
  while (bodyEl.firstChild) bodyEl.removeChild(bodyEl.firstChild);

  var head = el('div', 'card');
  var top = el('div');
  top.style.cssText = 'display:flex;align-items:center;gap:10px';
  var g = el('div', 'grow');
  g.appendChild(el('div', 't', name));
  var counter = el('div', 's', '');
  g.appendChild(counter);
  top.appendChild(g);
  head.appendChild(top);
  var track = el('div');
  track.style.cssText = 'height:6px;border-radius:3px;background:rgba(255,255,255,0.08);margin-top:10px;overflow:hidden';
  var fill = el('div');
  fill.style.cssText = 'height:100%;width:0%;border-radius:3px;background:linear-gradient(90deg,#3be3c2,#7c7bff)';
  track.appendChild(fill);
  head.appendChild(track);
  bodyEl.appendChild(head);

  var card = el('div', 'card');
  card.style.textAlign = 'center';
  var zh = el('div', '');
  zh.style.cssText = 'font-size:24px;font-weight:600';
  card.appendChild(zh);
  var hint = el('div', 'mono', '');
  hint.style.cssText = 'margin-top:8px;font-size:12.5px;color:#5c6a7e;letter-spacing:3px';
  card.appendChild(hint);
  var inp = el('input', 'input mono');
  inp.type = 'text';
  inp.autocomplete = 'off';
  inp.autocapitalize = 'off';
  inp.spellcheck = false;
  inp.style.cssText = 'width:100%;margin-top:14px;text-align:center;font-size:20px;letter-spacing:1px';
  card.appendChild(inp);
  var fb = el('div', 'muted', '回车提交');
  fb.style.marginTop = '12px';
  card.appendChild(fb);
  bodyEl.appendChild(card);

  var ops = el('div', 'grid');
  ops.style.gridTemplateColumns = '1fr 1fr';
  var skip = btn('跳过', 'ghost', function () {
    answer('');
  });
  ops.appendChild(skip);
  ops.appendChild(btn('结束', 'ghost', function () {
    finish();
  }));
  bodyEl.appendChild(ops);

  function render() {
    var w = list[run.i];
    zh.textContent = w[1];
    hint.textContent = w[0].charAt(0).toUpperCase() + ' · · · · · (' + w[0].length + ')';
    counter.textContent = (run.i + 1) + ' / ' + list.length;
    fill.style.width = Math.round(run.i * 100 / list.length) + '%';
    inp.value = '';
    inp.disabled = false;
    fb.textContent = '回车提交';
    fb.style.color = '';
    inp.focus();
  }

  function answer(v) {
    if (run.locked) return;
    var w = list[run.i];
    var guess = String(v || '').trim().toLowerCase();
    if (guess === w[0]) {
      run.ok += 1;
      db.data.right += 1;
    } else {
      run.bad += 1;
      if (run.wrong.indexOf(w[0]) < 0) run.wrong.push(w[0]);
      if (db.data.wrong.indexOf(w[0]) < 0) db.data.wrong.push(w[0]);
    }
    db.data.total += 1;
    db.saveSoon();
    if (guess !== w[0]) {
      fb.textContent = '正确拼写：' + w[0];
      fb.style.color = '#ff5d7e';
      hint.textContent = '';
      run.locked = true;
      inp.disabled = true;
      setTimeout(function () {
        run.locked = false;
        run.i += 1;
        if (run.i >= list.length) finish();
        else render();
      }, guess ? 1400 : 600);
      return;
    }
    run.i += 1;
    if (run.i >= list.length) finish();
    else render();
  }

  inp.addEventListener('keydown', function (e) {
    if (e.key !== 'Enter') return;
    answer(inp.value);
  });

  render();

  function finish() {
    while (bodyEl.firstChild) bodyEl.removeChild(bodyEl.firstChild);
    var done = run.i;
    var c = el('div', 'card');
    c.style.textAlign = 'center';
    var big = el('div', 'mono', String(run.ok));
    big.style.cssText = 'font-size:44px;font-weight:600;color:#4be38e';
    c.appendChild(big);
    c.appendChild(el('div', 'muted', '共 ' + done + ' 词 · 答对 ' + run.ok + ' · 答错 ' + run.bad));
    bodyEl.appendChild(c);

    if (run.wrong.length) {
      var wc = el('div', 'card flat');
      wc.appendChild(el('div', 'muted', '本轮错词 ' + run.wrong.length + ' 个'));
      run.wrong.forEach(function (en) {
        var row = el('div', 'row');
        var g2 = el('div', 'grow');
        g2.appendChild(el('div', 't mono', en));
        var zh2 = WORDS.filter(function (w) {
          return w[0] === en;
        })[0];
        if (zh2) g2.appendChild(el('div', 's', zh2[1]));
        row.appendChild(g2);
        wc.appendChild(row);
      });
      bodyEl.appendChild(wc);
    }

    var ops2 = el('div', 'grid');
    ops2.style.gridTemplateColumns = '1fr 1fr';
    ops2.appendChild(btn('练本轮错词', 'pri', function () {
      var pool = WORDS.filter(function (w) {
        return run.wrong.indexOf(w[0]) >= 0;
      });
      if (!pool.length) {
        tip('本轮没有错词');
        return;
      }
      start(shuffle(pool), '本轮错词');
    }));
    ops2.appendChild(btn('回到首页', 'ghost', draw));
    bodyEl.appendChild(ops2);
    run = null;
  }
}

function build() {
  root.appendChild(bar('单词拼写', '看中文写英文', []));
  bodyEl = body();
  root.appendChild(bodyEl);
  draw();
}

(async function () {
  await db.load();
  if (!Array.isArray(db.data.wrong)) db.data.wrong = [];
  build();
})();
