import { $, el, clear, on, debounce } from './kit/dom.js';
import * as kq from './kit/kq.js';
import { toast, menu } from './kit/sheet.js';
import { empty } from './kit/ui.js';
import { settings } from './kit/store.js';
import { hasWebCrypto } from './kit/crypto.js';
import * as vault from './services/vault.js';
import { renderLock } from './views/lock.js';
import * as listView from './views/list.js';
import * as itemView from './views/item.js';
import * as settingsView from './views/settings.js';
import { bootApp } from './kit/boot.js';

var cfg = settings('settings', { clearClip: true });
var S = { q: '', tag: 'all' };
var hiddenAt = 0;
var clipTimer = null;

async function boot() {
  await cfg.load();
  await vault.loadMeta();
  document.addEventListener('visibilitychange', onVisible);
  render();
}

function onVisible() {
  if (document.hidden) {
    hiddenAt = Date.now();
    return;
  }
  vault.touch();
  if (!vault.isUnlocked() || !hiddenAt) return;
  var lock = vault.state().meta && vault.state().meta.lock;
  if (lock == null) lock = 60;
  if (Number(lock) < 0) return;
  if (Number(lock) === 0 || Date.now() - hiddenAt >= Number(lock) * 1000) {
    vault.lock();
    render();
    toast('已自动上锁');
  }
}

function render() {
  var app = $('#app');
  clear(app);
  if (!vault.isUnlocked()) {
    renderLock(app, function () {
      render();
    });
    return;
  }
  buildChrome(app);
  paintList();
}

function buildChrome(app) {
  var hd = el('header', 'hd');
  var top = el('div', 'hd-top');
  var left = el('div');
  left.appendChild(el('div', 'hd-title', '密码本'));
  var sub = el('div', 'hd-sub');
  sub.id = 'sub';
  left.appendChild(sub);
  top.appendChild(left);
  var acts = el('div', 'hd-actions');
  var lockBtn = el('button', 'icon-btn', '锁定');
  lockBtn.type = 'button';
  lockBtn.style.fontSize = '12px';
  on(lockBtn, 'click', function () {
    vault.lock();
    render();
    toast('已上锁');
  });
  var setBtn = el('button', 'icon-btn', '⚙');
  setBtn.type = 'button';
  on(setBtn, 'click', openSettings);
  acts.appendChild(lockBtn);
  acts.appendChild(setBtn);
  top.appendChild(acts);
  hd.appendChild(top);

  var line = el('div');
  line.style.display = 'flex';
  line.style.alignItems = 'center';
  line.style.marginTop = '10px';
  var q = el('input', 'kq-input');
  q.placeholder = '搜标题、账号、网址、标签';
  q.style.flex = '1';
  q.value = S.q;
  on(q, 'input', debounce(function () {
    S.q = q.value;
    paintList();
  }, 180));
  line.appendChild(q);
  hd.appendChild(line);

  var chips = el('div');
  chips.id = 'chips';
  chips.style.marginTop = '10px';
  chips.style.display = 'flex';
  chips.style.flexWrap = 'wrap';
  hd.appendChild(chips);
  app.appendChild(hd);
  var main = el('main', 'content');
  main.id = 'main';
  app.appendChild(main);

  var fab = el('button', 'kq-fab', '＋ 新建');
  fab.type = 'button';
  on(fab, 'click', function () {
    itemView.openEdit(null, ctx());
  });
  app.appendChild(fab);
  paintChips();
}

function paintChips() {
  var host = $('#chips');
  if (!host) return;
  clear(host);
  var all = el('button', 'kq-chip' + (S.tag === 'all' ? ' on' : ''), '全部 ' + vault.items().length);
  all.type = 'button';
  on(all, 'click', function () {
    S.tag = 'all';
    paintChips();
    paintList();
  });
  host.appendChild(all);
  var fav = el('button', 'kq-chip' + (S.tag === 'fav' ? ' on' : ''), '★ 收藏');
  fav.type = 'button';
  on(fav, 'click', function () {
    S.tag = 'fav';
    paintChips();
    paintList();
  });
  host.appendChild(fav);
  vault.tags().forEach(function (t) {
    var c = el('button', 'kq-chip' + (S.tag === t.name ? ' on' : ''), t.name);
    c.type = 'button';
    on(c, 'click', function () {
      S.tag = t.name;
      paintChips();
      paintList();
    });
    host.appendChild(c);
  });
  var sub = $('#sub');
  if (sub) sub.textContent = vault.items().length + ' 条 · 已解锁 · ' + lockText();
}

function lockText() {
  var lock = vault.state().meta && vault.state().meta.lock;
  if (lock == null) lock = 60;
  if (Number(lock) < 0) return '不自动上锁';
  if (Number(lock) === 0) return '离开即上锁';
  return '离开 ' + (Number(lock) >= 60 ? Math.round(Number(lock) / 60) + ' 分钟' : Number(lock) + ' 秒') + '上锁';
}

function paintList() {
  var host = $('#main');
  if (!host) return;
  listView.render(host, S, ctx());
  var sub = $('#sub');
  if (sub) sub.textContent = vault.items().length + ' 条 · 已解锁 · ' + lockText();
}

function ctx() {
  return {
    get: vault.get,
    save: async function (rec) {
      await vault.save(rec);
      toast(rec.id ? '已保存' : '已添加');
      paintChips();
      paintList();
    },
    remove: async function (id) {
      await vault.remove(id);
      paintChips();
      paintList();
      toast('已删除');
    },
    fav: async function (id) {
      await vault.toggleFav(id);
      paintChips();
      paintList();
    },
    copy: copy,
    add: function () {
      itemView.openEdit(null, ctx());
    },
    open: function (id) {
      itemView.openDetail(id, ctx());
    },
    clearFilter: function () {
      S.q = '';
      S.tag = 'all';
      var q = $('.hd .kq-input');
      if (q) q.value = '';
      paintChips();
      paintList();
    },
    meta: function () {
      return vault.state().meta || {};
    },
    cfg: cfg,
    updateLock: function () {
      paintChips();
    },
    refresh: function () {
      paintChips();
      paintList();
    },
    wipe: async function () {
      vault.state().data.items = [];
      await vault.persist();
      paintChips();
      paintList();
      toast('已清空');
    },
    cryptoNote: function () {
      return hasWebCrypto() ? 'AES-GCM 256 · PBKDF2 12 万次' : 'AES-GCM 256 · PBKDF2 12 万次（软件实现）';
    }
  };
}

function copy(text, sensitive) {
  if (!text) return toast('这条是空的');
  kq.clipSet(text).then(function () {
    toast('已复制');
    if (!sensitive || !cfg.get('clearClip', true)) return;
    if (clipTimer) clearTimeout(clipTimer);
    clipTimer = setTimeout(async function () {
      clipTimer = null;
      if (document.hidden) return;
      try {
        var cur = await kq.clipGet();
        if (cur && cur === text) {
          await kq.clipSet('');
          toast('剪贴板已自动清空');
        }
      } catch (e) {
      }
    }, 30000);
  }).catch(function (e) {
    toast('复制失败：' + kq.errText(e));
  });
}

function openSettings() {
  settingsView.openSettings(ctx());
}

bootApp(boot);
