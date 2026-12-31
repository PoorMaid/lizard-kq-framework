import { el, bar, body, btn } from './app.js';
import { ELEMENTS, GROUPS } from '../data/elements.js';

var root = document.getElementById('root');
var state = { q: '', cat: '' };
var bodyEl;

var CAT_COLOR = {
  alkali: '#ff8a65',
  alkaline: '#ffb457',
  transition: '#7c7bff',
  post: '#5cc8ff',
  metalloid: '#3be3c2',
  nonmetal: '#4be38e',
  halogen: '#b6e35c',
  noble: '#a78bfa',
  lanthanide: '#f472b6',
  actinide: '#fb7185',
  unknown: '#94a3b8'
};

function color(e) {
  return CAT_COLOR[e.cat] || '#94a3b8';
}

function match(e) {
  if (state.cat && e.cat !== state.cat) return false;
  var q = state.q.trim().toLowerCase();
  if (!q) return true;
  return String(e.z) === q || String(e.z).indexOf(q) === 0 || e.sym.toLowerCase() === q || e.cn.indexOf(q) >= 0 || e.en.toLowerCase().indexOf(q) >= 0;
}

function detail(e) {
  var sheet = el('div', 'sheet on');
  var panel = el('div', 'panel');
  var head = el('div');
  head.style.cssText = 'display:flex;align-items:center;gap:12px;margin-bottom:12px';
  var box = el('div');
  box.style.cssText = 'width:56px;height:56px;border-radius:14px;display:flex;align-items:center;justify-content:center;font-size:20px;font-weight:700;flex:0 0 auto';
  box.style.background = 'rgba(255,255,255,0.06)';
  box.style.color = color(e);
  box.textContent = e.sym;
  var g = el('div', 'grow');
  g.appendChild(el('div', null, e.cn));
  var s = el('div', 'muted', e.en);
  s.style.marginTop = '2px';
  g.appendChild(s);
  head.appendChild(box);
  head.appendChild(g);
  panel.appendChild(head);
  var rows = [
    ['原子序数', String(e.z)],
    ['元素符号', e.sym],
    ['相对原子质量', e.mass],
    ['分类', GROUPS[e.cat] || '未知']
  ];
  var list = el('div', 'card flat');
  rows.forEach(function (r) {
    var row = el('div', 'row');
    var gg = el('div', 'grow');
    gg.appendChild(el('div', 's', r[0]));
    row.appendChild(gg);
    var v = el('div', 'mono');
    v.style.fontSize = '13.5px';
    v.textContent = r[1];
    row.appendChild(v);
    list.appendChild(row);
  });
  panel.appendChild(list);
  var close = btn('关闭', 'ghost', function () {
    sheet.remove();
  });
  close.style.marginTop = '4px';
  close.style.width = '100%';
  panel.appendChild(close);
  sheet.appendChild(panel);
  sheet.addEventListener('click', function (ev) {
    if (ev.target === sheet) sheet.remove();
  });
  document.body.appendChild(sheet);
}

function render() {
  bodyEl.innerHTML = '';
  var list = ELEMENTS.filter(match);
  var summary = el('div', 'faint');
  summary.style.marginBottom = '8px';
  summary.textContent = list.length === ELEMENTS.length ? '共 ' + ELEMENTS.length + ' 种元素' : list.length + ' 项匹配';
  bodyEl.appendChild(summary);
  if (!list.length) {
    bodyEl.appendChild(el('div', 'empty', '没有匹配的元素'));
    return;
  }
  var card = el('div', 'card flat');
  list.forEach(function (e) {
    var row = el('div', 'row');
    var no = el('div', 'mono faint');
    no.style.width = '26px';
    no.style.flex = '0 0 auto';
    no.textContent = String(e.z);
    row.appendChild(no);
    var sym = el('div');
    sym.style.cssText = 'width:38px;flex:0 0 auto;font-weight:700;font-size:15px;color:' + color(e);
    sym.textContent = e.sym;
    row.appendChild(sym);
    var g = el('div', 'grow');
    g.appendChild(el('div', 't', e.cn));
    g.appendChild(el('div', 's', e.en + ' · ' + GROUPS[e.cat]));
    row.appendChild(g);
    var m = el('div', 'mono muted');
    m.style.flex = '0 0 auto';
    m.textContent = e.mass;
    row.appendChild(m);
    row.addEventListener('click', function () {
      detail(e);
    });
    card.appendChild(row);
  });
  bodyEl.appendChild(card);
}

function chips() {
  var wrap = el('div', 'chips');
  var all = el('div', 'chip' + (state.cat === '' ? ' on' : ''), '全部');
  all.addEventListener('click', function () {
    state.cat = '';
    boot();
  });
  wrap.appendChild(all);
  Object.keys(GROUPS).forEach(function (k) {
    var c = el('div', 'chip' + (state.cat === k ? ' on' : ''), GROUPS[k]);
    c.addEventListener('click', function () {
      state.cat = state.cat === k ? '' : k;
      boot();
    });
    wrap.appendChild(c);
  });
  return wrap;
}

function boot() {
  root.innerHTML = '';
  var search = el('input', 'input');
  search.type = 'search';
  search.placeholder = '搜索序号、符号、中文名或英文名';
  search.value = state.q;
  search.addEventListener('input', function () {
    state.q = search.value;
    render();
  });
  root.appendChild(bar('元素周期表', ELEMENTS.length + ' 种元素', []));
  bodyEl = body();
  var tools = el('div');
  tools.style.marginBottom = '10px';
  tools.appendChild(search);
  var cf = el('div');
  cf.style.marginTop = '10px';
  cf.appendChild(chips());
  tools.appendChild(cf);
  bodyEl.appendChild(tools);
  var host = el('div');
  bodyEl.appendChild(host);
  var real = bodyEl;
  bodyEl = host;
  render();
  bodyEl = real;
  root.appendChild(bodyEl);
}

boot();
