import { $, $$ } from './core/dom.js';
import { info, errText, copyText } from './api/kq.js';
import {
  settings, saveSettings, index, loadIndex, saveIndex, favorites, toggleFav,
  loadFavorites, loadProgress, pruneThumbs
} from './core/store.js';
import { scan } from './services/scanner.js';
import * as thumbs from './services/thumbs.js';
import { MediaView } from './views/media.js';
import { DirView } from './views/dir.js';
import { FindView } from './views/find.js';
import { SettingsView } from './views/settings.js';
import { Viewer } from './views/viewer.js';
import { bindSheet } from './ui/sheet.js';

var PERM_KEYS = ['sys.storage', 'cap.file_app', 'sys.wallpaper', 'cap.ui', 'cap.clip_write', 'cap.vibrate'];

function normPerms(raw) {
  var out = {};
  if (!raw) return out;
  if (Array.isArray(raw)) {
    raw.forEach(function (x) {
      if (x && x.key) out[x.key] = !!x.granted;
    });
    return out;
  }
  for (var k in raw) {
    if (Object.prototype.hasOwnProperty.call(raw, k)) {
      var v = raw[k];
      out[k] = typeof v === 'object' && v ? !!v.granted : !!v;
    }
  }
  return out;
}

export class App {
  constructor() {
    this.state = {
      tab: settings.tab || 'media',
      kind: 'all',
      q: '',
      dir: '',
      onlyMedia: true
    };
    this.ctx = { perms: {}, sharedDir: '' };
    this.store = { favorites: favorites, toggleFav: toggleFav };
    this.scanning = false;
    this.lastSub = '';
    this.toastTimer = 0;
  }

  async init() {
    var self = this;
    this.media = new MediaView(this);
    this.dir = new DirView(this);
    this.find = new FindView(this);
    this.settingsView = new SettingsView(this);
    this.viewer = new Viewer({
      sharedDir: '',
      onToast: function (t) { self.toast(t); }
    });

    this.bindChrome();
    this.media.bind();
    this.dir.bind();
    this.find.bind();
    bindSheet($('settings'));
    bindSheet($('filters'));

    await this.boot();

    this.switchTab(this.state.tab, true);
    this.paintSub();
    this.media.paintToolbar();

    if (!index.files.length && settings.autoScan) {
      this.startScan(settings.root);
    } else {
      this.refreshAll();
    }
  }

  async boot() {
    var self = this;
    var meta = null;
    try {
      meta = await info();
    } catch (e) {
      this.banner('读不到宿主信息：' + errText(e), true);
    }
    if (meta) {
      this.ctx.perms = normPerms(meta.perms);
      this.ctx.sharedDir = meta.sharedDir || '';
      this.viewer.ctx.sharedDir = meta.sharedDir || '';
      var missing = PERM_KEYS.filter(function (k) {
        return (k === 'sys.storage' || k === 'cap.file_app') && !self.ctx.perms[k];
      });
      if (!this.ctx.perms['sys.storage']) {
        this.banner('没有「共享存储」权限，只能浏览本程序私有目录。到宿主「权限中心 → 媒体库」开启系统存储后重新进入。', true);
      } else if (missing.length) {
        this.banner('部分权限未开启：' + missing.join('、'), false);
      }
    }
    await loadIndex();
    await loadFavorites();
    await loadProgress();
    if (index.root == null) index.root = settings.root;
  }

  bindChrome() {
    var self = this;
    $('btnScan').addEventListener('click', function () {
      if (self.scanning) {
        if (self.scanCancel && !self.scanCancel.cancelled) {
          self.scanCancel.cancelled = true;
          self.toast('正在停止扫描…');
        }
        return;
      }
      self.startScan(settings.root);
    });
    $('btnSet').addEventListener('click', function () { self.settingsView.open(); });
    $('bannerBtn').addEventListener('click', function () { $('banner').classList.remove('on'); });
    $$('.tab').forEach(function (t) {
      t.addEventListener('click', function () { self.switchTab(t.dataset.tab); });
    });
    this.sub = $('sub');
  }

  switchTab(tab, silent) {
    if (!tab) tab = 'media';
    this.state.tab = tab;
    settings.tab = tab;
    saveSettings();
    $$('.tab').forEach(function (t) { t.classList.toggle('on', t.dataset.tab === tab); });
    $$('.pane').forEach(function (p) { p.classList.toggle('on', p.id === 'pane-' + tab); });
    if (tab === 'dir') this.dir.render();
    if (tab === 'find' && !silent) this.find.run();
    if (tab === 'find' && silent && index.files.length) this.find.run();
  }

  refreshAll() {
    this.paintSub();
    this.media.render();
    if (this.state.tab === 'dir') this.dir.render();
    if (this.state.tab === 'find') this.find.run();
  }

  counts() {
    var c = { image: 0, video: 0, audio: 0 };
    index.files.forEach(function (f) { c[f.k] = (c[f.k] || 0) + 1; });
    return c;
  }

  paintSub() {
    var c = this.counts();
    var n = index.files.length;
    var text;
    if (!n) {
      text = '还没有索引 · 点右上角 ⟳ 扫描共享存储';
    } else {
      text = '图片 ' + c.image + ' · 视频 ' + c.video + ' · 音频 ' + c.audio + ' · ' + this.ago(index.scannedAt);
    }
    if (text !== this.lastSub) {
      this.sub.textContent = text;
      this.lastSub = text;
    }
  }

  ago(ms) {
    if (!ms) return '未扫描';
    var d = Date.now() - ms;
    if (d < 60000) return '刚刚扫描';
    if (d < 3600000) return Math.floor(d / 60000) + ' 分钟前扫描';
    if (d < 86400000) return Math.floor(d / 3600000) + ' 小时前扫描';
    var dt = new Date(ms);
    return (dt.getMonth() + 1) + '月' + dt.getDate() + '日扫描';
  }

  async startScan(root) {
    if (this.scanning) return;
    this.scanning = true;
    var self = this;
    var bar = $('scanbar');
    var fill = $('scanFill');
    var txt = $('scanTxt');
    bar.classList.add('on');
    $('btnScan').classList.add('busy');
    fill.style.width = '2%';
    txt.textContent = '准备扫描…';
    var t0 = Date.now();
    this.scanCancel = { cancelled: false };
    try {
      var r = await scan({
        root: root == null ? settings.root : root,
        maxDepth: settings.maxDepth,
        maxFiles: settings.maxFiles,
        includeHidden: settings.includeHidden,
        timeLimit: 180000
      }, function (p) {
        var pct = Math.min(94, (p.dirs / (p.dirs + 25)) * 100);
        fill.style.width = Math.max(2, pct).toFixed(1) + '%';
        txt.textContent = '已遍历 ' + p.dirs + ' 个目录 · 命中 ' + p.files + ' 个媒体';
      }, this.scanCancel);
      index.files = r.files;
      index.dirs = r.dirs;
      index.errors = r.errors;
      index.truncated = r.truncated || '';
      index.scannedAt = Date.now();
      index.elapsed = Date.now() - t0;
      index.root = root == null ? settings.root : root;
      await saveIndex();
      fill.style.width = '100%';
      var c = this.counts();
      var stopped = index.truncated === 'cancelled';
      txt.textContent = (stopped ? '已停止：' : '完成：') + '图片 ' + c.image + ' · 视频 ' + c.video + ' · 音频 ' + c.audio + ' · ' + (index.elapsed / 1000).toFixed(1) + 's';
      this.refreshAll();
      pruneThumbs(settings.cacheMax).catch(function () { });
      if (stopped) this.toast('已停止扫描，保留已扫到的 ' + index.files.length + ' 个媒体');
      else if (index.truncated === 'timeout') this.toast('扫描超时，结果可能不全，可缩小范围或调大深度/数量');
      else if (index.truncated === 'files') this.toast('达到文件上限 ' + settings.maxFiles + '，可在设置里调大');
    } catch (e) {
      txt.textContent = '扫描失败：' + errText(e);
      this.toast('扫描失败：' + errText(e));
    } finally {
      this.scanning = false;
      $('btnScan').classList.remove('busy');
      setTimeout(function () { bar.classList.remove('on'); }, 1600);
    }
  }

  openViewer(list, i, infoFirst) {
    this.viewer.show(list || index.files, i || 0, !!infoFirst);
  }

  async copyPath(item) {
    var p = this.viewer.absPath(item.p);
    try {
      await copyText(p);
      this.toast('已复制：' + p);
    } catch (e) {
      this.toast('复制失败：' + errText(e));
    }
  }

  banner(text, sticky) {
    var b = $('banner');
    $('bannerTxt').textContent = text;
    b.classList.toggle('sticky', !!sticky);
    b.classList.add('on');
  }

  toast(text) {
    var t = $('toast');
    if (!t) return;
    t.textContent = text;
    t.classList.add('on');
    clearTimeout(this.toastTimer);
    this.toastTimer = setTimeout(function () { t.classList.remove('on'); }, 1900);
  }
}
