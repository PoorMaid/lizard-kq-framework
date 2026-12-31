import { $, el, clear, on, debounce } from './kit/dom.js';
import { fmtTime } from './kit/fmt.js';
import * as kq from './kit/kq.js';
import { toast, confirmSheet, menu } from './kit/sheet.js';
import { settings } from './kit/store.js';
import { build, draw, savePng, wifiText, vcardText, utf8Len } from './services/qr.js';
import { bootApp } from './kit/boot.js';

var cfg = settings('qr', {
  type: 'text',
  level: 'M',
  size: 720,
  round: false,
  fg: '#0b0f14',
  fields: { text: 'https://', url: 'https://', ssid: '', pass: '', auth: 'WPA', hidden: false, name: '', tel: '', mail: '', org: '', vurl: '' },
  history: []
});

var S = { qr: null, text: '', err: '' };
var canvas = null;

async function boot() {
  await cfg.load();
  buildChrome();
  renderForm();
  regen();
}

function buildChrome() {
  var app = $('#app');
  clear(app);
  var hd = el('header', 'hd');
  var top = el('div', 'hd-top');
  var left = el('div');
  left.appendChild(el('div', 'hd-title', '二维码'));
  left.appendChild(el('div', 'hd-sub', '离线生成 · 内容不上传'));
  top.appendChild(left);
  var acts = el('div', 'hd-actions');
  var his = el('button', 'icon-btn', '历史');
  his.type = 'button';
  his.style.fontSize = '12px';
  on(his, 'click', openHistory);
  acts.appendChild(his);
  top.appendChild(acts);
  hd.appendChild(top);
  app.appendChild(hd);

  var main = el('main', 'content');
  main.id = 'main';
  app.appendChild(main);

  var stage = el('div', 'qr-stage');
  var card = el('div', 'qr-card');
  canvas = el('canvas');
  card.appendChild(canvas);
  stage.appendChild(card);
  main.appendChild(stage);
  var meta = el('div', 'qr-meta');
  meta.id = 'meta';
  main.appendChild(meta);

  var types = el('div', 'kq-seg');
  types.id = 'types';
  [['text', '文本'], ['url', '网址'], ['wifi', 'WiFi'], ['card', '名片']].forEach(function (p) {
    var b = el('button', 'kq-seg-item' + (cfg.get('type') === p[0] ? ' on' : ''), p[1]);
    b.type = 'button';
    b.setAttribute('data-t', p[0]);
    on(b, 'click', function () {
      cfg.set('type', p[0]);
      Array.prototype.forEach.call(types.children, function (x) {
        x.classList.toggle('on', x === b);
      });
      renderForm();
      regen();
    });
    types.appendChild(b);
  });
  main.appendChild(types);

  var form = el('div');
  form.id = 'form';
  main.appendChild(form);

  var level = el('div');
  level.id = 'level';
  level.className = 'mini-tools';
  main.appendChild(level);
  paintLevel();

  var actions = el('div');
  actions.style.display = 'flex';
  actions.style.marginTop = '10px';
  var save = el('button', 'btn', '保存 PNG');
  save.type = 'button';
  save.style.flex = '1';
  on(save, 'click', doSave);
  var copy = el('button', 'btn ghost', '复制内容');
  copy.type = 'button';
  copy.style.flex = '1';
  copy.style.marginLeft = '8px';
  on(copy, 'click', function () {
    if (!S.text) return toast('还没有内容');
    kq.clipSet(S.text).then(function () {
      toast('已复制');
    });
  });
  actions.appendChild(copy);
  actions.appendChild(save);
  main.appendChild(actions);
  var hint = el('div', 'kq-hint', '扫码器兼容性最好的是深色码点 + 浅色底，尺寸建议 ≥ 512。');
  hint.style.margin = '10px 0 20px';
  hint.style.textAlign = 'center';
  main.appendChild(hint);
}

function paintLevel() {
  var host = $('#level');
  if (!host) return;
  clear(host);
  host.appendChild(el('span', 'kq-field-label', '纠错'));
  var defs = [['L', 'L 7%'], ['M', 'M 15%'], ['Q', 'Q 25%'], ['H', 'H 30%']];
  defs.forEach(function (p) {
    var b = el('button', 'kq-chip' + (cfg.get('level') === p[0] ? ' on' : ''), p[1]);
    b.type = 'button';
    on(b, 'click', function () {
      cfg.set('level', p[0]);
      paintLevel();
      regen();
    });
    host.appendChild(b);
  });
  var r = el('button', 'kq-chip' + (cfg.get('round') ? ' on' : ''), '圆点');
  r.type = 'button';
  on(r, 'click', function () {
    cfg.set('round', !cfg.get('round'));
    paintLevel();
    regen();
  });
  host.appendChild(r);
  var sz = el('button', 'kq-chip', '尺寸 ' + cfg.get('size'));
  sz.type = 'button';
  on(sz, 'click', function () {
    menu('导出尺寸', [
      { label: '512 px', value: 512 },
      { label: '720 px', value: 720 },
      { label: '1024 px', value: 1024 },
      { label: '1600 px', value: 1600 }
    ]).then(function (v) {
      if (!v) return;
      cfg.set('size', v);
      paintLevel();
    });
  });
  host.appendChild(sz);
}

function fieldRow(label, key, opt) {
  opt = opt || {};
  var row = el('div', 'form-row');
  var f = el('label', 'kq-field');
  f.appendChild(el('span', 'kq-field-label', label));
  var i = opt.multiline ? el('textarea', 'kq-input area') : el('input', 'kq-input');
  if (opt.type) i.type = opt.type;
  i.value = cfg.get('fields')[key] || '';
  i.placeholder = opt.placeholder || '';
  if (opt.inputmode) i.setAttribute('inputmode', opt.inputmode);
  i.addEventListener('input', debounce(function () {
    var fields = Object.assign({}, cfg.get('fields'));
    fields[key] = i.value;
    cfg.set('fields', fields);
    regen();
  }, 220));
  f.appendChild(i);
  row.appendChild(f);
  return row;
}

function renderForm() {
  var host = $('#form');
  clear(host);
  var t = cfg.get('type');
  if (t === 'text') {
    host.appendChild(fieldRow('内容', 'text', { multiline: true, placeholder: '任意文字，也可以是链接' }));
  } else if (t === 'url') {
    host.appendChild(fieldRow('网址', 'url', { inputmode: 'url', placeholder: 'https://example.com' }));
  } else if (t === 'wifi') {
    host.appendChild(fieldRow('WiFi 名称', 'ssid', { placeholder: 'SSID' }));
    host.appendChild(fieldRow('密码', 'pass', { placeholder: '没密码就留空' }));
    var row = el('div', 'mini-tools');
    [['WPA', 'WPA/WPA2'], ['WEP', 'WEP'], ['nopass', '无密码']].forEach(function (p) {
      var b = el('button', 'kq-chip' + (cfg.get('fields').auth === p[0] ? ' on' : ''), p[1]);
      b.type = 'button';
      on(b, 'click', function () {
        var f = Object.assign({}, cfg.get('fields'), { auth: p[0] });
        cfg.set('fields', f);
        renderForm();
        regen();
      });
      row.appendChild(b);
    });
    var hid = el('button', 'kq-chip' + (cfg.get('fields').hidden ? ' on' : ''), '隐藏网络');
    hid.type = 'button';
    on(hid, 'click', function () {
      var f = Object.assign({}, cfg.get('fields'), { hidden: !cfg.get('fields').hidden });
      cfg.set('fields', f);
      renderForm();
      regen();
    });
    row.appendChild(hid);
    host.appendChild(row);
  } else {
    host.appendChild(fieldRow('姓名', 'name', { placeholder: '张三' }));
    var two = el('div', 'two');
    two.appendChild(fieldRow('电话', 'tel', { inputmode: 'tel' }));
    two.appendChild(fieldRow('邮箱', 'mail', { inputmode: 'email' }));
    host.appendChild(two);
    host.appendChild(fieldRow('公司', 'org'));
    host.appendChild(fieldRow('网址', 'vurl', { inputmode: 'url' }));
  }
}

function currentText() {
  var t = cfg.get('type');
  var f = cfg.get('fields');
  if (t === 'text') return (f.text || '').trim();
  if (t === 'url') {
    var u = (f.url || '').trim();
    if (u && !/^[a-z]+:\/\//i.test(u)) u = 'https://' + u;
    return u;
  }
  if (t === 'wifi') return f.ssid ? wifiText(f) : '';
  return f.name || f.tel ? vcardText(f) : '';
}

function regen() {
  var text = currentText();
  S.text = text;
  var meta = $('#meta');
  if (!text) {
    S.qr = null;
    var ctx = canvas.getContext('2d');
    canvas.width = 460;
    canvas.height = 460;
    ctx.fillStyle = '#ffffff';
    ctx.fillRect(0, 0, 460, 460);
    ctx.fillStyle = '#c8d2e0';
    ctx.font = '600 26px sans-serif';
    ctx.textAlign = 'center';
    ctx.fillText('填写内容后生成', 230, 240);
    if (meta) meta.textContent = '等待输入';
    return;
  }
  try {
    var qr = build(text, cfg.get('level'));
    S.qr = qr;
    var info = draw(canvas, qr, {
      size: cfg.get('size'),
      fg: cfg.get('fg'),
      bg: '#ffffff',
      round: cfg.get('round')
    });
    if (meta) meta.textContent = '版本 ' + versionOf(qr.n) + ' · ' + qr.n + '×' + qr.n + ' 模块 · ' + utf8Len(text) + ' 字节 · 纠错 ' + cfg.get('level');
  } catch (e) {
    S.qr = null;
    if (meta) meta.textContent = e && e.message ? e.message : '生成失败';
  }
}

function versionOf(n) {
  return Math.round((n - 17) / 4);
}

async function doSave() {
  if (!S.qr || !S.text) return toast('先生成二维码');
  try {
    var where = await savePng(canvas, 'QR-' + Date.now() + '.png');
    var h = cfg.get('history') || [];
    h = [{ text: S.text, type: cfg.get('type'), at: Date.now() }].concat(h.filter(function (x) {
      return x.text !== S.text;
    })).slice(0, 30);
    cfg.set('history', h);
    var ok = await confirmSheet({ title: '已保存', text: where, ok: '复制路径', cancel: '好' });
    if (ok) {
      await kq.clipSet(where);
      toast('路径已复制');
    }
  } catch (e) {
    toast('保存失败：' + (e && e.message ? e.message : '未知'));
  }
}

function openHistory() {
  var h = cfg.get('history') || [];
  if (!h.length) return toast('还没有保存过二维码');
  menu('最近保存', h.slice(0, 12).map(function (x, i) {
    return { label: (x.text || '').slice(0, 28), note: fmtTime(x.at), value: String(i) };
  })).then(function (v) {
    if (v == null) return;
    var it = h[Number(v)];
    if (!it) return;
    var allowed = ['text', 'url', 'wifi', 'card'];
    var t = allowed.indexOf(it.type) >= 0 ? it.type : 'text';
    cfg.set('type', t);
    var f = Object.assign({}, cfg.get('fields'));
    if (t === 'url') f.url = it.text;
    else f.text = it.text;
    cfg.set('fields', f);
    buildChrome();
    renderForm();
    regen();
    toast('已载入历史内容');
  });
}

bootApp(boot);
