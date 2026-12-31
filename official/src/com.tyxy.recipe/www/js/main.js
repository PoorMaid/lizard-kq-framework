import { el, bar, body, btn } from './app.js';

var root = document.getElementById('root');
var listEl;
var inp;
var q = '';
var taste = '全部';

var BOOK = [
  { n: '西红柿炒蛋', t: 10, k: '家常', s: '咸鲜', i: ['西红柿 2 个', '鸡蛋 3 个', '糖 1 小勺', '盐 适量'], p: ['鸡蛋打散，热油炒到凝固盛出', '西红柿切块下锅炒出汁', '倒回鸡蛋，加糖和盐翻匀出锅'] },
  { n: '青椒土豆丝', t: 15, k: '家常', s: '清爽', i: ['土豆 2 个', '青椒 1 个', '白醋 1 勺', '蒜 2 瓣'], p: ['土豆切丝泡水去淀粉', '热油爆蒜，下土豆丝大火翻炒', '加醋与盐，最后放青椒丝炒断生'] },
  { n: '可乐鸡翅', t: 30, k: '家常', s: '甜咸', i: ['鸡翅 8 个', '可乐 330ml', '生抽 2 勺', '姜 3 片'], p: ['鸡翅两面划刀，冷水下锅焯去血水', '少油煎到两面金黄', '倒入可乐与生抽，放姜片小火收汁'] },
  { n: '蒜蓉油麦菜', t: 8, k: '快手', s: '清爽', i: ['油麦菜 1 把', '蒜 4 瓣', '盐 适量'], p: ['油麦菜洗净切段', '热油爆香蒜末', '下菜大火快炒，加盐出锅'] },
  { n: '红烧肉', t: 70, k: '硬菜', s: '浓香', i: ['五花肉 500g', '冰糖 20g', '生抽 2 勺', '老抽 1 勺', '八角 1 颗'], p: ['五花肉切块冷水下锅焯水', '冰糖小火炒糖色，下肉块裹匀', '加生抽老抽八角与热水，小火炖 50 分钟', '大火收汁'] },
  { n: '番茄牛腩', t: 90, k: '硬菜', s: '酸甜', i: ['牛腩 500g', '番茄 3 个', '洋葱 半个', '番茄酱 2 勺'], p: ['牛腩切块焯水', '炒香洋葱与番茄出沙', '下牛腩加热水，小火炖 70 分钟', '加盐与番茄酱调味'] },
  { n: '麻婆豆腐', t: 15, k: '川味', s: '麻辣', i: ['嫩豆腐 1 盒', '豆瓣酱 1 勺', '花椒粉 少许', '肉末 50g'], p: ['豆腐切块淡盐水浸泡', '炒肉末与豆瓣酱出红油', '下豆腐轻推，勾薄芡', '出锅撒花椒粉'] },
  { n: '宫保鸡丁', t: 20, k: '川味', s: '酸甜微辣', i: ['鸡腿肉 300g', '花生米 一小把', '干辣椒 6 个', '醋 1 勺', '糖 1 勺'], p: ['鸡肉切丁用生抽淀粉抓匀', '调糖醋汁备用', '爆香干辣椒，下鸡丁炒散', '倒汁收浓，撒花生米'] },
  { n: '清蒸鲈鱼', t: 20, k: '家常', s: '清淡', i: ['鲈鱼 1 条', '姜葱 适量', '蒸鱼豉油 3 勺'], p: ['鱼身划刀，铺姜片', '水开上锅蒸 8 分钟', '倒掉汤汁，铺葱丝', '淋热油与豉油'] },
  { n: '蛋炒饭', t: 10, k: '快手', s: '咸香', i: ['隔夜饭 1 碗', '鸡蛋 2 个', '葱 1 根', '生抽 半勺'], p: ['鸡蛋炒散盛出', '下饭粒炒到粒粒分明', '倒回鸡蛋，加盐与生抽', '撒葱花出锅'] },
  { n: '紫菜蛋花汤', t: 8, k: '快手', s: '清淡', i: ['紫菜 1 小把', '鸡蛋 1 个', '虾皮 少许'], p: ['水开下紫菜与虾皮', '淋蛋液成花', '加盐与香油'] },
  { n: '凉拌黄瓜', t: 5, k: '快手', s: '爽口', i: ['黄瓜 2 根', '蒜 3 瓣', '醋 2 勺', '生抽 1 勺'], p: ['黄瓜拍裂切段', '加盐腌 5 分钟倒掉水', '拌入蒜末醋与生抽'] },
  { n: '土豆炖牛肉', t: 80, k: '硬菜', s: '浓香', i: ['牛肉 400g', '土豆 2 个', '胡萝卜 1 根', '桂皮 1 块'], p: ['牛肉焯水', '炒香洋葱下牛肉', '加热水与桂皮炖 50 分钟', '下土豆胡萝卜再炖 20 分钟'] },
  { n: '手撕包菜', t: 10, k: '家常', s: '微辣', i: ['包菜 半个', '干辣椒 3 个', '蒜 3 瓣', '醋 1 勺'], p: ['包菜手撕成片', '爆香蒜与辣椒', '大火快炒，沿锅边淋醋'] },
  { n: '蒜香排骨', t: 40, k: '硬菜', s: '咸香', i: ['排骨 500g', '蒜末 3 勺', '生抽 2 勺', '蜂蜜 1 勺'], p: ['排骨用蒜末生抽腌 30 分钟', '烤箱 200 度烤 20 分钟', '刷蜂蜜再烤 8 分钟'] },
  { n: '冬瓜丸子汤', t: 25, k: '家常', s: '清淡', i: ['冬瓜 300g', '肉末 200g', '姜末 少许'], p: ['肉末加姜末淀粉搅上劲', '水微开挤丸子', '下冬瓜片煮 10 分钟'] },
  { n: '酸辣土豆片', t: 15, k: '家常', s: '酸辣', i: ['土豆 2 个', '干辣椒 4 个', '醋 2 勺'], p: ['土豆切薄片泡水', '爆香辣椒下土豆片', '加醋与盐炒熟'] },
  { n: '香菇滑鸡', t: 30, k: '家常', s: '咸鲜', i: ['鸡腿 2 个', '干香菇 6 朵', '生抽 2 勺', '蚝油 1 勺'], p: ['香菇泡发切块', '鸡肉切块腌制', '一起上锅蒸 20 分钟'] },
  { n: '煎饺', t: 15, k: '快手', s: '咸香', i: ['速冻饺子 12 个', '水 半碗', '油 1 勺'], p: ['平底锅刷油摆饺子', '煎到底部微黄', '倒水盖盖焖 8 分钟', '开盖收干'] },
  { n: '鸡蛋羹', t: 15, k: '快手', s: '嫩滑', i: ['鸡蛋 2 个', '温水 1.5 倍', '生抽 少许'], p: ['蛋液加温水搅匀过筛', '盖保鲜膜扎孔', '中火蒸 10 分钟', '淋生抽与香油'] },
  { n: '干煸四季豆', t: 20, k: '川味', s: '干香', i: ['四季豆 300g', '肉末 50g', '干辣椒 4 个'], p: ['四季豆掐段干煸到起皱', '炒肉末与辣椒', '合炒加盐'] },
  { n: '鱼香肉丝', t: 20, k: '川味', s: '酸甜微辣', i: ['里脊 250g', '木耳 少许', '胡萝卜 半根', '豆瓣酱 1 勺'], p: ['肉丝上浆滑油', '炒豆瓣酱出红油', '下配菜与肉丝', '倒鱼香汁收浓'] },
  { n: '白菜炖豆腐', t: 25, k: '家常', s: '清淡', i: ['白菜 半棵', '豆腐 1 块', '粉条 一小把'], p: ['豆腐煎至微黄', '下白菜炒软', '加水与粉条炖 12 分钟'] },
  { n: '葱油拌面', t: 12, k: '快手', s: '咸香', i: ['面条 150g', '小葱 5 根', '生抽 2 勺', '糖 半勺'], p: ['葱段小火炸到焦黄', '加生抽与糖熬成葱油', '拌入煮熟的面条'] },
  { n: '虾仁滑蛋', t: 10, k: '快手', s: '咸鲜', i: ['虾仁 150g', '鸡蛋 3 个', '料酒 1 勺'], p: ['虾仁用料酒腌 5 分钟', '蛋液加盐打散', '虾仁滑熟倒蛋液，半凝固出锅'] },
  { n: '南瓜小米粥', t: 40, k: '家常', s: '清甜', i: ['小米 80g', '南瓜 200g'], p: ['小米洗净', '南瓜切块', '同煮 30 分钟至软糯'] },
  { n: '凉拌木耳', t: 12, k: '快手', s: '爽口', i: ['干木耳 20g', '蒜 3 瓣', '醋 2 勺', '小米辣 1 个'], p: ['木耳泡发焯水 3 分钟', '过凉水沥干', '拌蒜末醋与辣椒'] },
  { n: '咖喱鸡', t: 40, k: '家常', s: '浓香', i: ['鸡腿 2 个', '土豆 1 个', '咖喱块 2 块'], p: ['鸡块炒到变色', '下土豆块加水煮 15 分钟', '放咖喱块化开收浓'] },
  { n: '水煮肉片', t: 30, k: '川味', s: '麻辣', i: ['里脊 300g', '豆芽 200g', '豆瓣酱 2 勺', '花椒 1 勺'], p: ['肉片上浆', '炒豆瓣酱加水煮开', '下豆芽垫底，肉片滑熟', '泼热油激香花椒'] },
  { n: '蒸蛋饺', t: 30, k: '家常', s: '咸鲜', i: ['蛋饺 8 个', '青菜 少许', '高汤 1 碗'], p: ['蛋饺摆盘', '加高汤与青菜', '蒸 15 分钟'] }
];

function match(r) {
  if (taste !== '全部' && r.k !== taste) return false;
  var s = q.trim().toLowerCase();
  if (!s) return true;
  if (r.n.toLowerCase().indexOf(s) >= 0) return true;
  if (r.k.toLowerCase().indexOf(s) >= 0) return true;
  if (r.s.indexOf(s) >= 0) return true;
  return r.i.some(function (x) {
    return x.toLowerCase().indexOf(s) >= 0;
  });
}

function renderList() {
  while (listEl.firstChild) listEl.removeChild(listEl.firstChild);
  var hits = BOOK.filter(match);
  if (!hits.length) {
    listEl.appendChild(el('div', 'empty', '没有匹配的菜，换个词试试'));
    return;
  }
  var card = el('div', 'card flat');
  hits.forEach(function (r) {
    var row = el('div', 'row');
    var g = el('div', 'grow');
    g.appendChild(el('div', 't', r.n));
    g.appendChild(el('div', 's', r.t + ' 分钟 · ' + r.k + ' · ' + r.s));
    row.appendChild(g);
    var arrow = el('div', '', '›');
    arrow.style.cssText = 'font-size:17px;color:#5c6a7e;flex:0 0 auto';
    row.appendChild(arrow);
    row.addEventListener('click', function () {
      view(r);
    });
    card.appendChild(row);
  });
  listEl.appendChild(card);
}

function view(r) {
  while (listEl.firstChild) listEl.removeChild(listEl.firstChild);
  var back = el('div', 'row');
  back.style.marginBottom = '10px';
  back.appendChild(btn('返回菜谱', 'small ghost', function () {
    build();
  }));
  listEl.appendChild(back);

  var info = el('div', 'card');
  info.appendChild(el('div', 't', r.n));
  info.appendChild(el('div', 's', r.t + ' 分钟 · ' + r.k + ' · ' + r.s));
  listEl.appendChild(info);

  var c1 = el('div', 'card');
  c1.appendChild(el('div', 'muted', '配料'));
  r.i.forEach(function (x) {
    var row = el('div', 'row');
    row.appendChild(el('div', 'grow t', x));
    c1.appendChild(row);
  });
  listEl.appendChild(c1);

  var c2 = el('div', 'card');
  c2.appendChild(el('div', 'muted', '做法'));
  r.p.forEach(function (x, i) {
    var row = el('div', 'row');
    var num = el('div', '', String(i + 1));
    num.style.cssText = 'width:20px;height:20px;border-radius:10px;background:rgba(59,227,194,.16);color:#3be3c2;font-size:11px;display:flex;align-items:center;justify-content:center;flex:0 0 auto';
    row.appendChild(num);
    var g = el('div', 'grow');
    g.style.marginLeft = '10px';
    var t = el('div', '', x);
    t.style.cssText = 'font-size:13px;line-height:1.6;color:#e7ecf5';
    g.appendChild(t);
    row.appendChild(g);
    c2.appendChild(row);
  });
  listEl.appendChild(c2);
}

function build() {
  root.innerHTML = '';
  root.appendChild(bar('菜谱', BOOK.length + ' 道家常做法', []));
  var b = body();

  var box = el('div', 'card');
  inp = el('input', 'input');
  inp.placeholder = '搜菜名、口味或食材';
  inp.value = q;
  inp.addEventListener('input', function () {
    q = inp.value;
    renderList();
  });
  box.appendChild(inp);
  b.appendChild(box);

  var chips = el('div', 'chips');
  chips.style.marginBottom = '10px';
  ['全部', '快手', '家常', '硬菜', '川味'].forEach(function (x) {
    var c = el('div', 'chip' + (taste === x ? ' on' : ''), x);
    c.addEventListener('click', function () {
      taste = x;
      Array.prototype.forEach.call(chips.children, function (n) {
        n.className = 'chip' + (n.textContent === x ? ' on' : '');
      });
      renderList();
    });
    chips.appendChild(c);
  });
  b.appendChild(chips);

  listEl = el('div');
  b.appendChild(listEl);
  root.appendChild(b);
  renderList();
}

build();
