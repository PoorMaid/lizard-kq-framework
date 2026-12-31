import { $, $$, el, clear, on, debounce } from './kit/dom.js';
import { fmtTime, truncate } from './kit/fmt.js';
import * as kq from './kit/kq.js';
import { toast, menu, confirmSheet, buildSheet, openSheet, closeSheet } from './kit/sheet.js';
import { repo } from './services/repo.js';
import { createWatcher } from './services/watcher.js';
import * as listView from './views/list.js';
import * as settingsView from './views/settings.js';
import { bootApp } from './kit/boot.js';

var state = { q: '', kind: 'all', lastId: '', perms: {} };
var watcher = createWatcher(onClip);

async function boot() {
  bind();
  await repo.load();
  var info = null;
  try {
    info = await kq.info();
    state.perms = kq.permMap(info);
  } catch (e) {
    toast(kq.errText(e));
  }
  if (repo.cfg.get('auto', true)) watcher.start(Number(repo.cfg.get('interval', 1800)));
  paint();
  if (!state.perms['cap.clip_read']) banner('缺少「读取剪贴板」权限，自动记录不会工作。到框架里给本程序打开这一项。');
  else watcher.once().catch(function () {
  });
}

function banner(text) {
  var b = el('div', 'banner', text);
  var host = $('#main');
  if (host.firstChild) host.insertBefore(b, host.firstChild);
  else host.appendChild(b);
}

function bind() {
  on($('#q'), 'input', debounce(function () {
    state.q = $('#q').value.trim();
    paint();
  }, 180));
  on($('#btnPaste'), 'click', async function () {
    try {
      var t = await watcher.once();
      if (!t) return toast('剪贴板是空的');
      var item = repo.add(t);
      watcher.suppress(600);
      if (item) {
        state.lastId = item.id;
        paint();
        toast('已记录');
      } else {
        toast('已是最新');
      }
    } catch (e) {
      toast(kq.errText(e));
    }
  });
  on($('#btnSet'), 'click', function () {
    settingsView.open(function (what) {
      if (what === 'auto') {
        var auto = repo.cfg.get('auto', true);
        if (auto) watcher.start(Number(repo.cfg.get('interval', 1800)));
        else watcher.stop();
      }
      if (what === 'max' || what === 'clear') {
        repo.trim && repo.trim();
      }
      paint();
    });
  });
  on($('#btnMore'), 'click', function () {
    menu('更多', [
      { label: '导出全部到文件', value: 'export' },
      { label: '复制全部（纯文本）', value: 'copyall' },
      { label: '清空（保留置顶）', value: 'clear' },
      { label: '清空全部', value: 'clearall', danger: true }
    ]).then(function (v) {
      if (v === 'export') doExport();
      if (v === 'copyall') copyAll();
      if (v === 'clear') {
        repo.clear(true);
        paint();
        toast('已清空，置顶保留');
      }
      if (v === 'clearall') {
        confirmSheet({ title: '清空全部记录？', text: '置顶的也会一起删掉，无法恢复。', ok: '清空', danger: true }).then(function (yes) {
          if (!yes) return;
          repo.clear(false);
          paint();
          toast('已清空');
        });
      }
    });
  });
  on(document, 'visibilitychange', function () {
    if (!document.hidden && repo.cfg.get('auto', true)) {
      watcher.suppress(300);
      setTimeout(function () {
        watcher.start(Number(repo.cfg.get('interval', 1800)));
      }, 350);
    }
  });
  var chips = $('#chips');
  [['all', '全部'], ['pin', '置顶'], ['link', '链接'], ['text', '多行'], ['num', '数字']].forEach(function (x) {
    var b = el('button', 'kq-chip' + (x[0] === 'all' ? ' on' : ''), x[1]);
    b.type = 'button';
    b.setAttribute('data-kind', x[0]);
    on(b, 'click', function () {
      state.kind = x[0];
      Array.prototype.forEach.call(chips.children, function (c) {
        c.classList.remove('on');
      });
      b.classList.add('on');
      paint();
    });
    chips.appendChild(b);
  });
}

function onClip(text) {
  if (text === null || text === undefined) return;
  var item = repo.add(text);
  if (!item) return;
  state.lastId = item.id;
  if (state.kind === 'all' && !state.q) {
    paint();
  }
  var sub = $('#sub');
  if (sub) sub.textContent = '刚记下 1 条 · ' + fmtTime(item.at);
}

function paint() {
  var list = listView.filtered(state);
  var sub = $('#sub');
  if (sub) sub.textContent = list.length + ' / ' + repo.all().length + ' 条 · ' + (repo.cfg.get('auto', true) ? '自动记录中' : '已暂停');
  listView.render($('#main'), state, {
    copy: function (item) {
      kq.clipSet(item.text).then(function () {
        watcher.suppress(1600);
        kq.vibrate(12);
        toast('已复制');
      }, function (e) {
        toast(kq.errText(e));
      });
    },
    pin: function (item) {
      var p = repo.pin(item.id);
      paint();
      toast(p ? '已置顶' : '已取消置顶');
    },
    remove: function (item) {
      repo.remove(item.id);
      paint();
      toast('已删除');
    },
    view: function (item) {
      var node = buildSheet();
      var body = node.querySelector('.kq-sheet-body');
      body.appendChild(el('div', 'kq-confirm-title', '全文 · ' + item.text.length + ' 字'));
      var pre = el('div', 'clip-text');
      pre.style.maxHeight = '54vh';
      pre.style.overflow = 'auto';
      pre.style.webkitLineClamp = 'unset';
      pre.style.display = 'block';
      pre.textContent = item.text;
      body.appendChild(pre);
      var row = el('div', 'kq-confirm-row');
      var b1 = el('button', 'btn ghost', '复制');
      var b2 = el('button', 'btn', '关闭');
      b1.type = b2.type = 'button';
      on(b1, 'click', function () {
        kq.clipSet(item.text).then(function () {
          watcher.suppress(1600);
          toast('已复制');
        });
      });
      on(b2, 'click', function () {
        closeSheet(node);
        setTimeout(function () {
          if (node.parentNode) node.parentNode.removeChild(node);
        }, 220);
      });
      row.appendChild(b1);
      row.appendChild(b2);
      body.appendChild(row);
      openSheet(node);
    }
  });
}

function copyAll() {
  var text = repo.sorted().map(function (x) {
    return x.text;
  }).join('\n\n');
  if (!text) return toast('没有内容');
  kq.clipSet(text).then(function () {
    watcher.suppress(2000);
    toast('已复制 ' + repo.all().length + ' 条');
  }, function (e) {
    toast(kq.errText(e));
  });
}

async function doExport() {
  try {
    var r = await repo.export();
    watcher.suppress(1600);
    toast((r.shared ? '已导出到 ' : '已存到应用私有目录 ') + r.where + '（' + r.size + ' 字）');
  } catch (e) {
    toast(kq.errText(e));
  }
}

bootApp(boot);
