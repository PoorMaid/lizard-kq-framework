import { el, bar, body, btn, store, tip } from './app.js';

var root = document.getElementById('root');
var db = store('checklist.json', { lists: [], cur: 0 });
var bodyEl;

var TPL = {
  出行: ['身份证', '手机与充电器', '充电宝', '现金与银行卡', '换洗衣物', '洗漱用品', '常用药', '雨具', '车票或登机牌'],
  搬家: ['纸箱与胶带', '衣物打包', '厨具打包', '证件单独收好', '水电燃气过户', '宽带迁机', '门锁钥匙交接', '新旧地址通知'],
  考试: ['准考证', '身份证', '黑色签字笔两支', '2B 铅笔与橡皮', '直尺与圆规', '手表', '水杯', '提前看考场'],
  露营: ['帐篷', '睡袋与防潮垫', '照明与备用电池', '炊具与食材', '饮用水', '急救包', '驱蚊液', '垃圾袋'],
  体检: ['空腹八小时', '身份证与医保卡', '既往病历', '正在服用的药', '穿宽松衣物', '预约短信']
};

function uid() {
  return 'c' + Date.now().toString(36) + Math.random().toString(36).slice(2, 5);
}

function ensure() {
  if (!Array.isArray(db.data.lists)) db.data.lists = [];
  if (!db.data.lists.length) {
    db.data.lists.push({ id: uid(), name: '出行', items: TPL['出行'].map(function (t) {
      return { id: uid(), t: t, done: false };
    }) });
  }
  if (db.data.cur >= db.data.lists.length) db.data.cur = 0;
}

function fromTpl(name) {
  return { id: uid(), name: name, items: (TPL[name] || []).map(function (t) {
    return { id: uid(), t: t, done: false };
  }) };
}

function draw() {
  ensure();
  while (bodyEl.firstChild) bodyEl.removeChild(bodyEl.firstChild);
  var cur = db.data.lists[db.data.cur];

  var tabs = el('div', 'chips');
  tabs.style.marginBottom = '10px';
  db.data.lists.forEach(function (l, i) {
    var c = el('div', 'chip' + (i === db.data.cur ? ' on' : ''), l.name);
    c.addEventListener('click', function () {
      db.data.cur = i;
      db.saveSoon();
      draw();
    });
    tabs.appendChild(c);
  });
  var more = el('div', 'chip', '＋ 模板');
  more.addEventListener('click', function () {
    var names = Object.keys(TPL);
    var pick = prompt('输入模板名：' + names.join('、'), names[0]);
    if (!pick) return;
    var key = names.filter(function (n) {
      return pick.indexOf(n) >= 0;
    })[0];
    if (!key) {
      tip('没有这个模板');
      return;
    }
    db.data.lists.push(fromTpl(key));
    db.data.cur = db.data.lists.length - 1;
    db.saveSoon();
    draw();
  });
  tabs.appendChild(more);
  bodyEl.appendChild(tabs);

  var done = cur.items.filter(function (x) {
    return x.done;
  }).length;
  var pct = cur.items.length ? Math.round(done * 100 / cur.items.length) : 0;

  var head = el('div', 'card');
  head.appendChild(el('div', 't', cur.name));
  head.appendChild(el('div', 's', done + ' / ' + cur.items.length + ' 已完成'));
  var track = el('div');
  track.style.cssText = 'height:6px;border-radius:3px;background:rgba(255,255,255,0.08);margin-top:10px;overflow:hidden';
  var fill = el('div');
  fill.style.cssText = 'height:100%;border-radius:3px;background:linear-gradient(90deg,#3be3c2,#4be38e);width:' + pct + '%';
  track.appendChild(fill);
  head.appendChild(track);
  bodyEl.appendChild(head);

  var card = el('div', 'card flat');
  cur.items.forEach(function (it) {
    var r = el('div', 'row');
    var box = el('div');
    box.style.cssText = 'width:22px;height:22px;border-radius:7px;border:1px solid rgba(255,255,255,0.2);flex:0 0 auto;display:flex;align-items:center;justify-content:center;font-size:13px';
    if (it.done) {
      box.style.background = '#3be3c2';
      box.style.color = '#04120f';
      box.textContent = '✓';
    }
    box.addEventListener('click', function () {
      it.done = !it.done;
      db.saveSoon();
      draw();
    });
    r.appendChild(box);
    var g = el('div', 'grow');
    var t = el('div', 't', it.t);
    if (it.done) {
      t.style.textDecoration = 'line-through';
      t.style.color = '#5c6a7e';
    }
    g.appendChild(t);
    r.appendChild(g);
    var del = btn('删', 'small ghost', function () {
      cur.items = cur.items.filter(function (x) {
        return x.id !== it.id;
      });
      db.saveSoon();
      draw();
    });
    r.appendChild(del);
    card.appendChild(r);
  });
  bodyEl.appendChild(card);

  var addCard = el('div', 'card');
  var inp = el('input', 'input');
  inp.placeholder = '加一条，回车提交';
  inp.addEventListener('keydown', function (e) {
    if (e.key !== 'Enter') return;
    var v = inp.value.trim();
    if (!v) return;
    cur.items.push({ id: uid(), t: v, done: false });
    inp.value = '';
    db.saveSoon();
    draw();
  });
  addCard.appendChild(inp);
  bodyEl.appendChild(addCard);

  var ops = el('div', 'grid');
  ops.style.gridTemplateColumns = '1fr 1fr';
  ops.appendChild(btn('全部取消勾选', 'ghost', function () {
    cur.items.forEach(function (x) {
      x.done = false;
    });
    db.saveSoon();
    draw();
  }));
  ops.appendChild(btn('删这张清单', 'ghost danger', function () {
    if (db.data.lists.length <= 1) {
      tip('至少留一张清单');
      return;
    }
    db.data.lists = db.data.lists.filter(function (x) {
      return x.id !== cur.id;
    });
    db.data.cur = 0;
    db.saveSoon();
    draw();
  }));
  bodyEl.appendChild(ops);
}

function build() {
  root.appendChild(bar('清单模板', '勾选进度一目了然', []));
  bodyEl = body();
  root.appendChild(bodyEl);
  draw();
}

(async function () {
  await db.load();
  build();
})();
