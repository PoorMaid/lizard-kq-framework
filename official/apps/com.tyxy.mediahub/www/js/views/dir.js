import { $, el, clear } from '../core/dom.js';
import { baseName, parentOf, joinPath, fmtSize, fmtTime, esc, KIND_GLYPH, KIND_NAME, kindOf, isHeic } from '../core/fmt.js';
import { listDir, errText } from '../api/kq.js';
import { index, settings } from '../core/store.js';
import * as thumbs from '../services/thumbs.js';

export class DirView {
  constructor(app) {
    this.app = app;
    this.crumbs = $('crumbs');
    this.list = $('dirlist');
    this.media = [];
    this.token = 0;
  }

  bind() {
    var self = this;
    $('onlyMedia').addEventListener('click', function () {
      self.app.state.onlyMedia = !self.app.state.onlyMedia;
      $('onlyMedia').classList.toggle('on', self.app.state.onlyMedia);
      self.render();
    });
    $('scanHere').addEventListener('click', function () { self.app.startScan(self.app.state.dir); });
    $('onlyMedia').classList.toggle('on', this.app.state.onlyMedia);
  }

  counts() {
    var map = {};
    index.files.forEach(function (f) {
      var d = parentOf(f.p);
      while (d) {
        map[d] = (map[d] || 0) + 1;
        d = parentOf(d);
      }
      map[''] = (map[''] || 0) + 1;
    });
    return map;
  }

  paintCrumbs() {
    var self = this;
    var path = this.app.state.dir;
    clear(this.crumbs);
    var root = el('div', 'crumb' + (path ? '' : ' last'), '内部存储');
    root.addEventListener('click', function () {
      self.app.state.dir = '';
      self.render();
    });
    this.crumbs.appendChild(root);
    var acc = '';
    var segments = path ? path.split('/') : [];
    segments.forEach(function (seg, i) {
      acc = acc ? acc + '/' + seg : seg;
      var target = acc;
      var c = el('div', 'crumb' + (i === segments.length - 1 ? ' last' : ''), esc(seg));
      c.addEventListener('click', function () {
        self.app.state.dir = target;
        self.render();
      });
      self.crumbs.appendChild(c);
    });
    if (path) {
      var up = el('div', 'crumb up', '↑');
      up.addEventListener('click', function () {
        self.app.state.dir = parentOf(self.app.state.dir);
        self.render();
      });
      this.crumbs.appendChild(up);
    }
  }

  async render() {
    var self = this;
    var path = this.app.state.dir;
    var token = ++this.token;
    this.paintCrumbs();
    this.list.innerHTML = '<div class="empty slim">读取中…</div>';
    var r;
    try {
      r = await listDir(path, 'shared');
    } catch (e) {
      if (token !== this.token) return;
      this.list.innerHTML = '<div class="empty"><b>读不到这个目录</b>' + esc(errText(e)) + '</div>';
      return;
    }
    if (token !== this.token) return;

    var dirs = [];
    var files = [];
    r.items.forEach(function (it) {
      if (it.dir) dirs.push(it);
      else files.push(it);
    });
    dirs.sort(function (a, b) { return a.name.localeCompare(b.name, 'zh'); });
    files.sort(function (a, b) { return b.time - a.time; });

    var counts = this.counts();
    var media = [];
    var others = [];
    files.forEach(function (f) {
      var k = kindOf(f.name);
      if (k && k === 'image' && isHeic(f.name) && !settings.showHeic) k = '';
      if (k) media.push({ p: joinPath(path, f.name), s: f.size, t: f.time, k: k });
      else others.push(f);
    });
    this.media = media;

    clear(this.list);
    dirs.forEach(function (d) {
      var p = joinPath(path, d.name);
      var n = counts[p] || 0;
      var row = el('div', 'row');
      row.innerHTML = '<div class="ico dir">D</div><div class="info"><b>' + esc(d.name) + '</b><span>' +
        (n ? n + ' 个媒体' : '空文件夹') + '</span></div><div class="meta">›</div>';
      row.addEventListener('click', function () {
        self.app.state.dir = p;
        self.render();
      });
      self.list.appendChild(row);
    });

    var list = this.app.state.onlyMedia ? media : media.concat(others.map(function (f) {
      return { p: joinPath(path, f.name), s: f.size, t: f.time, k: '' };
    }));
    list.sort(function (a, b) { return (b.t || 0) - (a.t || 0); });

    var frag = document.createDocumentFragment();
    list.forEach(function (it) {
      var row = el('div', 'row');
      var glyph = it.k ? KIND_GLYPH[it.k] : '·';
      var sub = it.k
        ? KIND_NAME[it.k] + ' · ' + fmtSize(it.s) + ' · ' + fmtTime(it.t)
        : '非媒体文件 · ' + fmtSize(it.s) + ' · ' + fmtTime(it.t);
      row.innerHTML = '<div class="ico' + (it.k ? '' : ' plain') + '"><span>' + glyph + '</span><img alt=""></div>' +
        '<div class="info"><b>' + esc(baseName(it.p)) + '</b><span>' + esc(sub) + '</span></div>';
      if (it.k) {
        self.fillThumb(row.querySelector('.ico'), it);
        row.addEventListener('click', function () {
          var at = self.media.findIndex(function (x) { return x.p === it.p; });
          self.app.openViewer(self.media, Math.max(0, at));
        });
      } else {
        row.addEventListener('click', function () { self.app.toast('这不是媒体文件'); });
      }
      frag.appendChild(row);
    });
    this.list.appendChild(frag);

    if (!this.list.children.length) {
      this.list.innerHTML = '<div class="empty">这个目录是空的' + (this.app.state.onlyMedia ? '，或者没有可识别的媒体文件' : '') + '</div>';
    }
  }

  fillThumb(box, item) {
    var img = box.querySelector('img');
    if (!img || img.dataset.done) return;
    img.dataset.done = '1';
    thumbs.getThumb(item, true).then(function (url) {
      if (!url) return;
      img.onload = function () { img.classList.add('ready'); };
      img.src = url;
    });
  }
}
