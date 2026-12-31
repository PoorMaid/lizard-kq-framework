import { $, el, clear, press, debounce } from '../core/dom.js';
import { baseName, fmtDur, KIND_GLYPH, KIND_NAME, esc } from '../core/fmt.js';
import { MAX_OPEN, vibrate } from '../api/kq.js';
import { settings, saveSettings, index, isFav } from '../core/store.js';
import { filterFiles, sortFiles, groupBy } from '../services/search.js';
import * as thumbs from '../services/thumbs.js';
import { menu } from '../ui/sheet.js';

export var SORTS = [
  { v: 'time', label: '最新' },
  { v: 'name', label: '名称' },
  { v: 'size', label: '大小' },
  { v: 'kind', label: '类型' }
];

export var GROUPS = [
  { v: 'none', label: '不分' },
  { v: 'date', label: '按日期' },
  { v: 'dir', label: '按文件夹' }
];

export class MediaView {
  constructor(app) {
    this.app = app;
    this.grid = $('grid');
    this.list = [];
    this.rendered = 0;
    this.io = null;
    this.lastPress = 0;
  }

  bind() {
    var self = this;
    var chips = $('kindChips');
    chips.addEventListener('click', function (e) {
      var chip = e.target.closest('.chip');
      if (!chip) return;
      self.app.state.kind = chip.dataset.kind;
      saveSettings();
      chip.parentNode.querySelectorAll('.chip').forEach(function (c) { c.classList.toggle('on', c === chip); });
      self.render();
    });
    $('q').addEventListener('input', debounce(function (e) {
      self.app.state.q = e.target.value.trim().toLowerCase();
      self.render();
    }, 180));
    $('btnSort').addEventListener('click', function () { self.openSort(); });
    this.grid.addEventListener('scroll', function () {
      if (self.rendered >= self.list.length) return;
      if (self.grid.scrollTop + self.grid.clientHeight > self.grid.scrollHeight - 600) {
        self.append(self.rendered + 120);
      }
    });
  }

  paintToolbar() {
    var self = this;
    var s = SORTS.filter(function (x) { return x.v === settings.sort; })[0] || SORTS[0];
    $('btnSort').textContent = s.label;
    document.querySelectorAll('#kindChips .chip').forEach(function (c) {
      c.classList.toggle('on', c.dataset.kind === self.app.state.kind);
    });
  }

  openSort() {
    var self = this;
    menu('排列方式', [
      {
        label: '排序',
        items: SORTS.map(function (s) {
          return {
            label: s.label, on: settings.sort === s.v, onClick: function () {
              settings.sort = s.v;
              saveSettings();
              self.paintToolbar();
              self.render();
            }
          };
        })
      },
      {
        label: '分组',
        items: GROUPS.map(function (g) {
          return {
            label: g.label, on: settings.group === g.v, onClick: function () {
              settings.group = g.v;
              saveSettings();
              self.render();
            }
          };
        })
      }
    ]);
  }

  items() {
    var st = this.app.state;
    if (st.kind === 'fav') {
      var favSet = new Set(this.app.store.favorites.list);
      var arr = filterFiles(index.files, { kinds: { image: 1, video: 1, audio: 1 }, q: st.q, showHeic: settings.showHeic, favSet: favSet });
      return sortFiles(arr, settings.sort);
    }
    var kinds = st.kind === 'all' ? { image: 1, video: 1, audio: 1 } : { [st.kind]: 1 };
    var out = filterFiles(index.files, {
      kinds: kinds,
      q: st.q,
      showHeic: settings.showHeic
    });
    return sortFiles(out, settings.sort);
  }

  render() {
    var self = this;
    var list = this.items();
    this.list = list;
    this.rendered = 0;
    clear(this.grid);
    if (this.io) this.io.disconnect();
    this.io = new IntersectionObserver(function (entries) {
      entries.forEach(function (en) {
        if (!en.isIntersecting) return;
        var card = en.target;
        var item = self.list[Number(card.dataset.i)];
        if (!item) return;
        self.io.unobserve(card);
        self.fill(card, item);
      });
    }, { root: this.grid, rootMargin: '320px 0px' });

    if (!list.length) {
      this.grid.appendChild(this.emptyEl());
      return;
    }
    if (settings.group === 'none') {
      this.append(120);
    } else {
      this.append(Infinity);
    }
  }

  emptyEl() {
    var self = this;
    var box = el('div', 'empty');
    if (!index.files.length) {
      box.innerHTML = '<b>还没有媒体索引</b>扫描共享存储后，这里会列出图片、视频和音频<div><button id="emptyScan">开始扫描</button></div>';
      var b = box.querySelector('#emptyScan');
      if (b) b.addEventListener('click', function () { self.app.startScan(settings.root); });
    } else if (this.app.state.kind === 'fav') {
      box.innerHTML = '<b>还没有收藏</b>长按任意缩略图，选「收藏」就会出现在这里';
    } else {
      box.innerHTML = '<b>没有匹配的媒体</b>换个类型或清空筛选词试试';
    }
    return box;
  }

  append(until) {
    var list = this.list;
    var end = Math.min(until, list.length);
    var frag = document.createDocumentFragment();
    var mode = settings.group;
    if (mode === 'none') {
      for (var i = this.rendered; i < end; i++) {
        frag.appendChild(this.card(list[i], i, list));
      }
      this.rendered = end;
    } else {
      var groups = groupBy(list, mode);
      var pos = new Map();
      for (var q = 0; q < list.length; q++) pos.set(list[q].p, q);
      var flat = [];
      groups.forEach(function (g) {
        flat.push({ head: g.title, count: g.items.length });
        g.items.forEach(function (it) { flat.push({ item: it }); });
      });
      end = Math.min(until, flat.length);
      for (var k = this.rendered; k < end; k++) {
        var node = flat[k];
        if (node.head != null) {
          frag.appendChild(el('div', 'ghead', esc(node.head) + '<i>' + node.count + '</i>'));
        } else {
          frag.appendChild(this.card(node.item, pos.get(node.item.p), list));
        }
      }
      this.rendered = end;
    }
    this.grid.appendChild(frag);
  }

  card(item, idx, list) {
    var self = this;
    var card = el('div', 'card');
    card.dataset.i = String(idx);
    card.dataset.path = item.p;
    card.innerHTML = '<div class="ph">' + (KIND_GLYPH[item.k] || '·') + '<small>' + KIND_NAME[item.k] + '</small></div>' +
      '<img alt="">' +
      (item.s > MAX_OPEN ? '<div class="warn">!</div>' : '') +
      (isFav(item.p) ? '<div class="fav">★</div>' : '') +
      '<div class="tag">' + esc(baseName(item.p)) + '</div>' +
      (item.k === 'video' && item.dur ? '<div class="dur">' + fmtDur(item.dur) + '</div>' : '');
    card.querySelector('img').dataset.path = item.p;
    if (this.io) this.io.observe(card);
    card.addEventListener('click', function () {
      if (Date.now() - self.lastPress < 700) return;
      self.app.openViewer(list, list.indexOf(item));
    });
    press(card, 480, function () {
      self.lastPress = Date.now();
      vibrate(25).catch(function () { });
      self.openMenu(item, list, list.indexOf(item));
    });
    return card;
  }

  openMenu(item, list, idx) {
    var self = this;
    menu(baseName(item.p), [
      {
        items: [
          { label: '打开', onClick: function () { self.app.openViewer(list, idx); } },
          {
            label: isFav(item.p) ? '取消收藏' : '加入收藏', on: isFav(item.p), onClick: function () {
              self.toggleFav(item.p);
              self.app.toast(isFav(item.p) ? '已加入收藏' : '已取消收藏');
            }
          },
          {
            label: '复制路径', onClick: function () {
              self.app.copyPath(item);
            }
          },
          { label: '文件详情', onClick: function () { self.app.openViewer(list, idx, true); } }
        ]
      }
    ]);
  }

  toggleFav(p) {
    this.app.store.toggleFav(p);
    var cards = this.grid.querySelectorAll('.card');
    for (var i = 0; i < cards.length; i++) {
      if (cards[i].dataset.path !== p) continue;
      var star = cards[i].querySelector('.fav');
      if (isFav(p)) {
        if (!star) {
          var s = el('div', 'fav', '★');
          cards[i].appendChild(s);
        }
      } else if (star) {
        star.parentNode.removeChild(star);
      }
    }
    if (this.app.state.kind === 'fav') this.render();
  }

  fill(card, item) {
    var img = card.querySelector('img');
    if (!img || img.dataset.done) return;
    img.dataset.done = '1';
    thumbs.getThumb(item).then(function (url) {
      if (url) {
        img.onload = function () { img.classList.add('ready'); };
        img.src = url;
        var dur = card.querySelector('.dur');
        if (dur && item.dur) dur.textContent = fmtDur(item.dur);
      } else {
        var ph = card.querySelector('.ph');
        if (ph) ph.classList.add('dim');
      }
    });
  }
}
