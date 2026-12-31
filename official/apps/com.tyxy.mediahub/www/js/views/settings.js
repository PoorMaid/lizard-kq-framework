import { $ } from '../core/dom.js';
import { clamp, fmtSize, fmtTime, esc } from '../core/fmt.js';
import { PRESETS } from '../services/scanner.js';
import * as thumbs from '../services/thumbs.js';
import { openSheet, closeSheet, confirmSheet, promptSheet } from '../ui/sheet.js';
import { settings, saveSettings, index, thumbStats, clearThumbs, clearProgress, favorites } from '../core/store.js';

import { info } from '../api/kq.js';

export var PERM_NAMES = {
  'sys.storage': '共享存储',
  'cap.file_app': '私有目录',
  'sys.wallpaper': '设置壁纸',
  'cap.ui': '界面与通知',
  'cap.clip_write': '写入剪贴板',
  'cap.vibrate': '震动'
};

export class SettingsView {
  constructor(app) {
    this.app = app;
    this.sheet = $('settings');
    this.box = $('settingsIn');
  }

  open() {
    var self = this;
    var isPreset = PRESETS.some(function (p) { return p.path === settings.root; });
    var opts = PRESETS.map(function (p) {
      return '<option value="' + esc(p.path) + '"' + (settings.root === p.path ? ' selected' : '') + '>' + esc(p.label) + '</option>';
    }).join('');
    opts += '<option value="custom"' + (isPreset ? '' : ' selected') + '>自定义目录…</option>';
    var permKeys = ['sys.storage', 'cap.file_app', 'sys.wallpaper', 'cap.ui', 'cap.clip_write', 'cap.vibrate'];
    var permHtml = permKeys.map(function (k) {
      var ok = !!self.app.ctx.perms[k];
      return '<div class="permrow"><i class="' + (ok ? 'ok' : '') + '"></i>' + esc(PERM_NAMES[k]) + '<em>' + (ok ? '已开启' : '未开启') + '</em></div>';
    }).join('');
    var idxInfo = index.files.length
      ? index.files.length + ' 个媒体 · ' + index.dirs + ' 个目录 · ' + fmtTime(index.scannedAt) +
        (index.errors ? ' · ' + index.errors + ' 个目录读不到' : '') +
        (index.truncated ? ' · 上次扫描被截断' : '')
      : '还没有索引';

    this.box.innerHTML =
      '<div class="sheet-head"><b>设置</b><button class="linkbtn" id="setClose">完成</button></div>' +
      '<h3>扫描</h3>' +
      '<div class="sub">通过 file.list 逐目录遍历，目录越多越慢；深度和数量上限可以自己调。</div>' +
      '<div class="setrow"><div class="lbl">扫描范围</div><select id="setRoot">' + opts + '</select></div>' +
      '<div class="setrow"><div class="lbl">最大深度</div><input id="setDepth" type="number" min="1" max="12" value="' + settings.maxDepth + '"></div>' +
      '<div class="setrow"><div class="lbl">最多文件</div><input id="setFiles" type="number" min="200" max="50000" step="200" value="' + settings.maxFiles + '"></div>' +
      '<div class="setrow"><div class="lbl">跳过隐藏目录</div><div class="switch ' + (settings.includeHidden ? '' : 'on') + '" id="setHidden"></div></div>' +
      '<div class="setrow"><div class="lbl">显示 HEIC</div><div class="switch ' + (settings.showHeic ? 'on' : '') + '" id="setHeic"></div></div>' +
      '<div class="setrow"><div class="lbl">启动即扫描</div><div class="switch ' + (settings.autoScan ? 'on' : '') + '" id="setAuto"></div></div>' +
      '<h3>索引与缓存</h3>' +
      '<div class="setrow"><div class="lbl">索引</div><span class="setval" id="idxInfo">' + esc(idxInfo) + '</span></div>' +
      '<div class="setrow"><div class="lbl">缩略图缓存</div><span class="setval" id="cacheInfo">统计中…</span><button class="chip" id="clearCache">清空</button></div>' +
      '<div class="setrow"><div class="lbl">播放进度</div><span class="setval">记住上次看到的位置</span><button class="chip" id="clearProgress">清空</button></div>' +
      '<div class="setrow"><div class="lbl">收藏</div><span class="setval" id="favInfo">' + favorites.list.length + ' 个</span></div>' +
      '<h3>权限</h3>' +
      '<div class="sub">权限由宿主「权限中心 → 媒体库」按程序放行，这里只做检测。</div>' +
      permHtml +
      '<h3>关于</h3>' +
      '<div class="sub">媒体库 <span id="appVersion">…</span> · 快程序规范 kqp/1<br>file.read 单次上限 16MB（宿主「我的」可开到 192MB），本程序按 meta / offset / length 分块读取，16MB 以上的视频也能拼成 Blob 播放；超过 192MB 才提示用系统播放器。<br>file.write 单次上限 32MB，缩略图按数量自动清理，索引与收藏存在程序私有目录。</div>';

    this.bind();
    openSheet(this.sheet);
    thumbStats().then(function (s) {
      var elInfo = $('cacheInfo');
      if (elInfo) elInfo.textContent = s.count + ' 张 · ' + fmtSize(s.size);
    });
    info().then(function (i) {
      var v = $('appVersion');
      if (v && i && i.version) v.textContent = i.version;
    }).catch(function () {
      var v = $('appVersion');
      if (v) v.textContent = '';
    });
  }

  bind() {
    var self = this;
    $('setRoot').addEventListener('change', function (e) {
      if (e.target.value === 'custom') {
        promptSheet('自定义目录', '共享存储下的相对目录，例如 DCIM/Camera', settings.root || '', 'DCIM/Camera', function (v) {
          if (v == null) { e.target.value = settings.root; return; }
          v = String(v).replace(/^\/+/, '').replace(/\/+$/, '');
          if (!v) { e.target.value = settings.root; return; }
          settings.root = v;
          saveSettings();
        });
      } else {
        settings.root = e.target.value;
      }
      saveSettings();
    });
    $('setDepth').addEventListener('change', function (e) {
      settings.maxDepth = clamp(parseInt(e.target.value, 10) || 7, 1, 12);
      e.target.value = settings.maxDepth;
      saveSettings();
    });
    $('setFiles').addEventListener('change', function (e) {
      settings.maxFiles = clamp(parseInt(e.target.value, 10) || 8000, 200, 50000);
      e.target.value = settings.maxFiles;
      saveSettings();
    });
    $('setHidden').addEventListener('click', function (e) {
      settings.includeHidden = !settings.includeHidden;
      e.currentTarget.classList.toggle('on', !settings.includeHidden);
      saveSettings();
    });
    $('setHeic').addEventListener('click', function (e) {
      settings.showHeic = !settings.showHeic;
      e.currentTarget.classList.toggle('on', settings.showHeic);
      saveSettings();
      self.app.refreshAll();
    });
    $('setAuto').addEventListener('click', function (e) {
      settings.autoScan = !settings.autoScan;
      e.currentTarget.classList.toggle('on', settings.autoScan);
      saveSettings();
    });
    $('clearCache').addEventListener('click', function () {
      confirmSheet('清空缩略图缓存', '会删掉私有目录里所有缩略图，下次浏览重新生成。索引不受影响。', '清空', async function () {
        var n = await clearThumbs();
        thumbs.clearMem();
        var info = $('cacheInfo');
        if (info) info.textContent = '0 张 · 0 B';
        self.app.toast('已删除 ' + n + ' 张缩略图');
        self.app.refreshAll();
      });
    });
    $('clearProgress').addEventListener('click', function () {
      confirmSheet('清空播放进度', '所有视频和音频的「上次看到」记录都会清掉。', '清空', async function () {
        await clearProgress();
        self.app.toast('已清空播放进度');
      });
    });
    $('setClose').addEventListener('click', function () { closeSheet(self.sheet); });
  }
}
