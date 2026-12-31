import { $, el, clear, debounce } from '../core/dom.js';
import { baseName, parentOf, fmtSize, fmtTime, esc, KIND_GLYPH } from '../core/fmt.js';
import { MAX_OPEN } from '../api/kq.js';
import { index, settings } from '../core/store.js';
import { filterFiles, sortFiles, sizeRange, timeFloor, summarize } from '../services/search.js';
import * as thumbs from '../services/thumbs.js';
import { openSheet, closeSheet, bindSheet } from '../ui/sheet.js';

export class FindView {
  constructor(app) {
    this.app = app;
    this.list = $('findList');
    this.sum = $('findSum');
    this.found = [];
    this.rendered = 0;
    this.kinds = { image: true, video: true, audio: false };
    this.q = '';
    this.size = 'any';
    this.time = 'any';
    this.scope = 'all';
    this.sort = 'time';
    this.batch = 120;
  }

  bind() {
    var self = this;
    this.buildDrawer();
    $('btnFilters').addEventListener('click', function () {
      self.paintDrawer();
      openSheet($('filters'));
    });
    $('btnFind').addEventListener('click', function () {
      self.q = $('fq').value.trim();
      self.run();
      self.app.toast('命中 ' + self.found.length + ' 个');
    });
    this.applyQ = debounce(function (v) {
      self.q = v;
      var dq = $('fq2');
      if (dq && dq.value !== self.q) dq.value = self.q;
      self.run();
    }, 240);
    $('fq').addEventListener('input', function (e) {
      self.applyQ(e.target.value.trim());
    });
    this.list.addEventListener('scroll', function () {
      if (self.rendered >= self.found.length) return;
      if (self.list.scrollTop + self.list.clientHeight > self.list.scrollHeight - 400) {
        self.append(self.rendered + self.batch);
      }
    });
    bindSheet($('filters'));
  }

  buildDrawer() {
    var self = this;
    var box = document.querySelector('#filters .sheet-in');
    box.innerHTML =
      '<div class="sheet-head"><b>筛选条件</b><button class="linkbtn" id="fReset">重置</button></div>' +
      '<div class="chips" id="findKinds">' +
      '<div class="chip on" data-fk="image">图片</div>' +
      '<div class="chip on" data-fk="video">视频</div>' +
      '<div class="chip" data-fk="audio">音频</div>' +
      '</div>' +
      '<div class="field"><label>关键词</label><input id="fq2" type="search" placeholder="文件名包含，空格分隔多个条件" autocomplete="off"></div>' +
      '<div class="field sel"><label>大小</label><select id="fsize">' +
      '<option value="any">不限</option><option value="s">小于 1 MB</option><option value="m">1 – 10 MB</option>' +
      '<option value="l">10 – 100 MB</option><option value="xl">大于 100 MB</option><option value="ok">不超过 16 MB（可直接读）</option>' +
      '</select></div>' +
      '<div class="field sel"><label>时间</label><select id="ftime">' +
      '<option value="any">不限</option><option value="today">今天</option><option value="week">最近 7 天</option>' +
      '<option value="month">最近 30 天</option><option value="year">今年</option>' +
      '</select></div>' +
      '<div class="field sel"><label>范围</label><select id="fscope">' +
      '<option value="all">全部索引</option><option value="cur">当前目录及其子目录</option>' +
      '</select></div>' +
      '<div class="field sel"><label>排序</label><select id="fsort">' +
      '<option value="time">时间从新到旧</option><option value="size">大小从大到小</option><option value="name">名称</option>' +
      '</select></div>' +
      '<button class="primary" id="fApply">应用并检索</button>';

    box.querySelector('#findKinds').addEventListener('click', function (e) {
      var chip = e.target.closest('.chip');
      if (!chip) return;
      var k = chip.dataset.fk;
      self.kinds[k] = !self.kinds[k];
      if (!self.kinds.image && !self.kinds.video && !self.kinds.audio) {
        self.kinds[k] = true;
      }
      self.paintDrawer();
      self.run();
    });
    box.querySelector('#fq2').addEventListener('input', function (e) {
      var v = e.target.value.trim();
      if ($('fq').value !== v) $('fq').value = v;
      self.applyQ(v);
    });
    ['fsize', 'ftime', 'fscope', 'fsort'].forEach(function (id) {
      box.querySelector('#' + id).addEventListener('change', function (e) {
        if (id === 'fsize') self.size = e.target.value;
        if (id === 'ftime') self.time = e.target.value;
        if (id === 'fscope') self.scope = e.target.value;
        if (id === 'fsort') self.sort = e.target.value;
        self.paintDrawer();
        self.run();
      });
    });
    box.querySelector('#fReset').addEventListener('click', function () {
      self.kinds = { image: true, video: true, audio: false };
      self.q = '';
      self.size = 'any';
      self.time = 'any';
      self.scope = 'all';
      self.sort = 'time';
      $('fq').value = '';
      self.paintDrawer();
      self.run();
      self.app.toast('已重置筛选');
    });
    box.querySelector('#fApply').addEventListener('click', function () {
      self.q = $('fq2').value.trim();
      $('fq').value = self.q;
      closeSheet($('filters'));
      self.run();
    });
  }

  activeCount() {
    var n = 0;
    if (!this.kinds.video || !this.kinds.image || this.kinds.audio) n++;
    if (this.q) n++;
    if (this.size !== 'any') n++;
    if (this.time !== 'any') n++;
    if (this.scope !== 'all') n++;
    if (this.sort !== 'time') n++;
    return n;
  }

  paintDrawer() {
    var self = this;
    document.querySelectorAll('#findKinds .chip').forEach(function (c) {
      c.classList.toggle('on', !!self.kinds[c.dataset.fk]);
    });
    var fq2 = $('fq2');
    if (fq2 && document.activeElement !== fq2 && fq2.value !== this.q) fq2.value = this.q;
    $('fsize').value = this.size;
    $('ftime').value = this.time;
    $('fscope').value = this.scope;
    $('fsort').value = this.sort;
    var badge = $('fBadge');
    var n = this.activeCount();
    badge.textContent = n ? String(n) : '';
    badge.className = n ? 'on' : '';
  }

  run() {
    var kinds = {};
    if (this.kinds.image) kinds.image = 1;
    if (this.kinds.video) kinds.video = 1;
    if (this.kinds.audio) kinds.audio = 1;
    var out = filterFiles(index.files, {
      kinds: kinds,
      q: this.q,
      size: sizeRange(this.size),
      floor: timeFloor(this.time),
      scope: this.scope,
      dir: this.app.state.dir,
      showHeic: settings.showHeic
    });
    sortFiles(out, this.sort);
    this.found = out;
    this.rendered = 0;
    var s = summarize(out, MAX_OPEN);
    if (!index.files.length) {
      this.sum.textContent = '还没有索引，先扫描一次再检索';
    } else {
      this.sum.textContent = '命中 ' + s.total + ' 个文件 · ' + s.readable + ' 个可在应用内打开' +
        (s.blocked > 0 ? ' · ' + s.blocked + ' 个超过 192MB' : '');
    }
    this.paintSumState(s);
    this.paint();
    this.paintDrawer();
  }

  paintSumState(s) {
    var sum = this.sum;
    sum.classList.toggle('warnsum', s.blocked > 0);
  }

  paint() {
    clear(this.list);
    if (!this.found.length) {
      this.list.innerHTML = '<div class="empty">' + (index.files.length ? '没有符合条件的文件，放宽条件再试' : '还没有索引，先去扫描') + '</div>';
      return;
    }
    this.append(this.batch);
  }

  append(until) {
    var self = this;
    var end = Math.min(until, this.found.length);
    var frag = document.createDocumentFragment();
    for (var i = this.rendered; i < end; i++) {
      var f = this.found[i];
      var over = f.s > MAX_OPEN;
      var row = el('div', 'row');
      row.innerHTML = '<div class="ico"><span>' + (KIND_GLYPH[f.k] || '·') + '</span><img alt=""></div>' +
        '<div class="info"><b>' + esc(baseName(f.p)) + '</b><span>' + esc(parentOf(f.p) || '根目录') + ' · ' + fmtSize(f.s) + '</span></div>' +
        '<div class="meta">' + esc(fmtTime(f.t)) + (over ? '<em>超 192MB</em>' : '') + '</div>';
      this.fillThumb(row.querySelector('.ico'), f);
      (function (idx) {
        row.addEventListener('click', function () { self.app.openViewer(self.found, idx); });
      })(i);
      frag.appendChild(row);
    }
    this.list.appendChild(frag);
    this.rendered = end;
  }

  fillThumb(box, item) {
    var img = box.querySelector('img');
    if (!img || img.dataset.done) return;
    img.dataset.done = '1';
    thumbs.getThumb(item).then(function (url) {
      if (!url) return;
      img.onload = function () { img.classList.add('ready'); };
      img.src = url;
    });
  }
}
