import { $, el, clear, on } from './kit/dom.js';
import { fmtSize, fmtNum } from './kit/fmt.js';
import * as kq from './kit/kq.js';
import { toast, confirmSheet } from './kit/sheet.js';
import { empty } from './kit/ui.js';
import { scan, openFile } from './services/media.js';
import * as browseView from './views/browse.js';
import { openEditor } from './views/editor.js';
import { bootApp } from './kit/boot.js';

var S = {
  items: [],
  root: 'all',
  scanning: true,
  select: false,
  picked: {},
  err: ''
};

async function boot() {
  build();
  await refresh();
}

function build() {
  var app = $('#app');
  clear(app);
  var hd = el('header', 'hd');
  var top = el('div', 'hd-top');
  var left = el('div');
  left.appendChild(el('div', 'hd-title', '图片工坊'));
  var sub = el('div', 'hd-sub');
  sub.id = 'sub';
  left.appendChild(sub);
  top.appendChild(left);
  var acts = el('div', 'hd-actions');
  var rf = el('button', 'icon-btn', '↻');
  rf.type = 'button';
  on(rf, 'click', function () {
    refresh();
  });
  acts.appendChild(rf);
  top.appendChild(acts);
  hd.appendChild(top);
  var roots = el('div');
  roots.id = 'roots';
  roots.style.marginTop = '10px';
  roots.style.display = 'flex';
  roots.style.flexWrap = 'wrap';
  hd.appendChild(roots);
  app.appendChild(hd);
  var main = el('main', 'content');
  main.id = 'main';
  app.appendChild(main);
}

async function refresh() {
  S.scanning = true;
  S.picked = {};
  S.select = false;
  paint();
  try {
    S.items = await scan();
    S.err = '';
  } catch (e) {
    S.items = [];
    S.err = kq.errText(e);
  }
  S.scanning = false;
  paint();
  toast('找到 ' + S.items.length + ' 张图片');
}

function paint() {
  var sub = $('#sub');
  if (sub) {
    var total = S.items.reduce(function (a, b) {
      return a + (b.size || 0);
    }, 0);
    sub.textContent = S.items.length + ' 张 · ' + fmtSize(total) + ' · 今天 ' + new Date().toLocaleDateString('zh-CN');
  }
  paintRoots();
  var host = $('#main');
  if (!host) return;
  if (S.err) {
    empty(host, '读取不到图片目录', S.err + ' · 确认已授予文件访问权限', {
      label: '再试一次',
      icon: '!',
      onClick: refresh
    });
    return;
  }
  browseView.render(host, S, ctx());
}

function paintRoots() {
  var host = $('#roots');
  if (!host) return;
  clear(host);
  var roots = {};
  S.items.forEach(function (x) {
    roots[x.root] = (roots[x.root] || 0) + 1;
  });
  var all = el('button', 'kq-chip' + (S.root === 'all' ? ' on' : ''), '全部 ' + S.items.length);
  all.type = 'button';
  on(all, 'click', function () {
    S.root = 'all';
    paint();
  });
  host.appendChild(all);
  Object.keys(roots).forEach(function (k) {
    var b = el('button', 'kq-chip' + (S.root === k ? ' on' : ''), k.split('/').pop() + ' ' + roots[k]);
    b.type = 'button';
    on(b, 'click', function () {
      S.root = k;
      paint();
    });
    host.appendChild(b);
  });
}

function ctx() {
  return {
    repaint: paint,
    rescan: refresh,
    open: async function (it) {
      var loading = el('div', 'kq-loading');
      loading.innerHTML = '<div class="kq-spin"></div><div class="kq-loading-text">正在打开 ' + it.name + '</div>';
      document.body.appendChild(loading);
      try {
        var f = await openFile(it);
        loading.parentNode.removeChild(loading);
        openEditor(f, function (r) {
          if (r) toast('已保存到 ' + r.where);
        });
      } catch (e) {
        loading.parentNode.removeChild(loading);
        confirmSheet({ title: '打不开这张图', text: (e && e.message ? e.message : '未知错误') + '\n' + it.path, ok: '好', cancel: '关闭' });
      }
    },
    batch: async function () {
      var picked = S.items.filter(function (x) {
        return S.picked[x.path];
      });
      if (!picked.length) return toast('先勾选要处理的图片');
      var ok = await confirmSheet({
        title: '批量压缩 ' + picked.length + ' 张？',
        text: '统一压到最长边 1600、JPG 质量 82，输出到 Download/图片工坊/批量-xxx，原图不动。',
        ok: '开始'
      });
      if (!ok) return;
      var box = el('div', 'kq-loading');
      box.innerHTML = '<div class="kq-spin"></div><div class="kq-loading-text" id="bp">准备中</div>';
      document.body.appendChild(box);
      var r = await browseView.batchCompress(picked, S, ctx(), function (i, n, name) {
        var t = document.getElementById('bp');
        if (t) t.textContent = i + ' / ' + n + ' · ' + name;
      });
      box.parentNode.removeChild(box);
      S.select = false;
      S.picked = {};
      paint();
      confirmSheet({ title: '批量完成', text: '成功 ' + r.ok + ' 张，失败 ' + r.fail + ' 张\n' + r.dir, ok: '复制目录', cancel: '知道了' }).then(function (v) {
        if (v) kq.clipSet(r.dir).then(function () {
          toast('已复制');
        });
      });
    }
  };
}

bootApp(boot);
