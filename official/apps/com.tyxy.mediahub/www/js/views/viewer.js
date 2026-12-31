import { el } from '../core/dom.js';
import { readAll, MAX_OPEN, READ_LIMIT, copyText, setWallpaper, errText, mkdir, writeB64 } from '../api/kq.js';
import { fmtSize, fmtTime, fmtFullTime, fmtDur, mimeOf, baseName, clamp, esc, KIND_NAME, bytesToB64 } from '../core/fmt.js';
import { getProgress, setProgress, isFav, toggleFav } from '../core/store.js';

export class Viewer {
  constructor(ctx) {
    this.ctx = ctx || {};
    this.items = [];
    this.i = 0;
    this.zoom = 1;
    this.tx = 0;
    this.ty = 0;
    this.rot = 0;
    this.open = false;
    this.media = null;
    this.urls = new Map();
    this.urlMax = 6;
    this.savedAt = 0;
    this.build();
  }

  build() {
    var self = this;
    var root = el('div', 'viewer');
    root.innerHTML =
      '<div class="v-top">' +
      '<button class="v-btn v-close" aria-label="关闭">✕</button>' +
      '<div class="v-head"><div class="v-title"></div><div class="v-idx"></div></div>' +
      '<button class="v-btn v-fav" aria-label="收藏">☆</button>' +
      '<button class="v-btn v-info" aria-label="详情">i</button>' +
      '</div>' +
      '<div class="v-stage"></div>' +
      '<div class="v-bar"><div class="v-meta"></div><div class="v-acts"></div></div>' +
      '<div class="v-sheet"><div class="v-sheet-in"></div></div>' +
      '<button class="v-nav prev" aria-label="上一张">‹</button>' +
      '<button class="v-nav next" aria-label="下一张">›</button>';
    document.body.appendChild(root);
    this.root = root;
    this.stage = root.querySelector('.v-stage');
    this.titleEl = root.querySelector('.v-title');
    this.idxEl = root.querySelector('.v-idx');
    this.metaEl = root.querySelector('.v-meta');
    this.actsEl = root.querySelector('.v-acts');
    this.sheet = root.querySelector('.v-sheet');
    this.sheetIn = root.querySelector('.v-sheet-in');
    this.favBtn = root.querySelector('.v-fav');

    root.querySelector('.v-close').addEventListener('click', function () { self.close(); });
    root.querySelector('.v-nav.prev').addEventListener('click', function () { self.step(-1); });
    root.querySelector('.v-nav.next').addEventListener('click', function () { self.step(1); });
    root.querySelector('.v-info').addEventListener('click', function () { self.toggleInfo(); });
    this.favBtn.addEventListener('click', function () { self.toggleFavorite(); });
    this.sheet.addEventListener('click', function (e) {
      if (e.target === self.sheet) self.sheet.classList.remove('on');
    });
    this.bindGestures();
    document.addEventListener('keydown', function (e) {
      if (!self.open) return;
      if (e.key === 'Escape') self.close();
      if (e.key === 'ArrowLeft') self.step(-1);
      if (e.key === 'ArrowRight') self.step(1);
    });
  }

  bindGestures() {
    var self = this;
    var t0 = 0;
    var lastTap = 0;
    var startX = 0, startY = 0, startTx = 0, startTy = 0;
    var startDist = 0, startZoom = 1;
    var moved = false;

    function dist(a, b) {
      var dx = a.clientX - b.clientX;
      var dy = a.clientY - b.clientY;
      return Math.sqrt(dx * dx + dy * dy);
    }

    this.stage.addEventListener('touchstart', function (e) {
      if (self.media !== 'image') return;
      moved = false;
      t0 = Date.now();
      if (e.touches.length === 2) {
        startDist = dist(e.touches[0], e.touches[1]);
        startZoom = self.zoom;
      } else if (e.touches.length === 1) {
        startX = e.touches[0].clientX;
        startY = e.touches[0].clientY;
        startTx = self.tx;
        startTy = self.ty;
      }
    }, { passive: true });

    this.stage.addEventListener('touchmove', function (e) {
      if (self.media !== 'image') return;
      if (e.touches.length === 2 && startDist > 0) {
        e.preventDefault();
        var d = dist(e.touches[0], e.touches[1]);
        self.zoom = clamp(startZoom * (d / startDist), 1, 4);
        if (self.zoom === 1) { self.tx = 0; self.ty = 0; }
        self.apply();
        moved = true;
        return;
      }
      if (e.touches.length === 1) {
        var dx = e.touches[0].clientX - startX;
        var dy = e.touches[0].clientY - startY;
        if (Math.abs(dx) > 6 || Math.abs(dy) > 6) moved = true;
        if (self.zoom > 1) {
          e.preventDefault();
          self.tx = startTx + dx;
          self.ty = startTy + dy;
          self.apply();
        } else if (Math.abs(dx) > 8) {
          e.preventDefault();
          self.tx = dx * 0.35;
          if (self.img) self.img.style.opacity = String(clamp(1 - Math.abs(dx) / 600, 0.4, 1));
        }
      }
    }, { passive: false });

    this.stage.addEventListener('touchend', function (e) {
      if (self.media !== 'image') return;
      if (e.touches.length !== 0) return;
      if (self.zoom <= 1.01) {
        var dx = self.tx / 0.35;
        if (Math.abs(dx) > 70 && Date.now() - t0 < 700) {
          self.step(dx < 0 ? 1 : -1);
          return;
        }
        self.tx = 0;
        self.ty = 0;
        self.apply();
        if (!moved) {
          var now = Date.now();
          if (now - lastTap < 300) {
            self.zoom = self.zoom > 2 ? 1 : 2.5;
            self.tx = 0;
            self.ty = 0;
            self.apply();
            lastTap = 0;
          } else {
            lastTap = now;
          }
        }
      }
    }, { passive: true });
  }

  apply() {
    if (!this.img) return;
    this.img.style.transform = 'translate(' + this.tx + 'px,' + this.ty + 'px) scale(' + this.zoom + ') rotate(' + this.rot + 'deg)';
  }

  absPath(p) {
    var base = this.ctx.sharedDir || '/storage/emulated/0';
    return base.replace(/\/+$/, '') + '/' + p;
  }

  show(items, i, infoFirst) {
    this.items = items || [];
    this.i = clamp(i || 0, 0, Math.max(0, this.items.length - 1));
    this.open = true;
    this.root.classList.add('on');
    this.clearMedia();
    this.paint();
    if (infoFirst) {
      var self = this;
      setTimeout(function () { self.toggleInfo(); }, 260);
    }
  }

  close() {
    this.savePos();
    this.open = false;
    this.root.classList.remove('on');
    this.sheet.classList.remove('on');
    this.clearMedia();
    this.releaseUrls();
  }

  releaseUrls() {
    var self = this;
    this.urls.forEach(function (u) {
      try { URL.revokeObjectURL(u); } catch (e) { }
    });
    this.urls.clear();
  }

  savePos() {
    if (this.media === 'video' && this.video && this.video.currentTime > 3) {
      var it = this.item();
      if (it) setProgress(it.p, this.video.currentTime, this.video.duration, it.s);
    }
    if (this.media === 'audio' && this.audio && this.audio.currentTime > 3) {
      var at = this.item();
      if (at) setProgress(at.p, this.audio.currentTime, this.audio.duration, at.s);
    }
  }

  clearMedia() {
    this.savePos();
    if (this.video) {
      try { this.video.pause(); } catch (e) { }
      this.video = null;
    }
    if (this.audio) {
      try { this.audio.pause(); } catch (e) { }
      this.audio = null;
    }
    this.img = null;
    this.media = null;
    this.stage.innerHTML = '';
    this.zoom = 1;
    this.tx = 0;
    this.ty = 0;
    this.rot = 0;
  }

  item() {
    return this.items[this.i] || null;
  }

  paint() {
    var it = this.item();
    if (!it) return;
    this.clearMedia();
    this.titleEl.textContent = baseName(it.p);
    this.idxEl.textContent = (this.i + 1) + ' / ' + this.items.length;
    this.media = it.k;
    this.metaEl.textContent = [fmtSize(it.s), fmtTime(it.t)].filter(Boolean).join(' · ');
    this.paintFav();
    var many = this.items.length > 1;
    this.root.querySelector('.v-nav.prev').classList.toggle('on', many);
    this.root.querySelector('.v-nav.next').classList.toggle('on', many);
    this.buildActs(it);
    if (it.k === 'image') this.loadImage(it);
    else if (it.k === 'video') this.loadVideo(it);
    else if (it.k === 'audio') this.loadAudio(it);
    this.sheet.classList.remove('on');
  }

  paintFav() {
    var it = this.item();
    var on = it && isFav(it.p);
    this.favBtn.textContent = on ? '★' : '☆';
    this.favBtn.classList.toggle('on', !!on);
  }

  toggleFavorite() {
    var it = this.item();
    if (!it) return;
    toggleFav(it.p);
    this.paintFav();
    this.toast(isFav(it.p) ? '已加入收藏' : '已取消收藏');
  }

  buildActs(it) {
    var self = this;
    this.actsEl.innerHTML = '';
    if (it.k === 'image') {
      var rot = el('button', 'v-btn wide', '旋转');
      rot.onclick = function () {
        self.rot = (self.rot + 90) % 360;
        self.apply();
      };
      var wall = el('button', 'v-btn wide', '设为壁纸');
      wall.onclick = async function () {
        try {
          await setWallpaper(it.p, 'shared');
          self.toast('已设为壁纸');
        } catch (e) {
          self.toast('设置失败：' + errText(e));
        }
      };
      var save = el('button', 'v-btn wide', '保存');
      save.onclick = function () { self.saveImage(it); };
      this.actsEl.appendChild(rot);
      this.actsEl.appendChild(wall);
      this.actsEl.appendChild(save);
    }
    var copy = el('button', 'v-btn wide', '复制路径');
    copy.onclick = async function () {
      try {
        await copyText(self.absPath(it.p));
        self.toast('路径已复制');
      } catch (e) {
        self.toast('复制失败：' + errText(e));
      }
    };
    this.actsEl.appendChild(copy);
  }

  async saveImage(it) {
    var url;
    try {
      url = await this.loadURL(it);
    } catch (e) {
      this.toast('保存失败：' + errText(e));
      return;
    }
    try {
      var blob = await fetch(url).then(function (r) { return r.blob(); });
      var buf = new Uint8Array(await blob.arrayBuffer());
      if (buf.length > 32 * 1024 * 1024) {
        this.toast('图片超过 32MB，无法写入');
        return;
      }
      var dir = 'Download/媒体库';
      var rel = dir + '/' + baseName(it.p);
      await mkdir(dir, 'shared');
      await writeB64(rel, bytesToB64(buf), 'shared');
      this.toast('已保存到 共享存储/' + rel);
    } catch (e) {
      this.toast('保存失败：' + errText(e));
    }
  }

  progressText(box) {
    var lk = box.querySelector('.v-loading');
    return function (done, total) {
      if (!lk || !lk.parentNode) return;
      lk.textContent = '分块读取 ' + fmtSize(done) + ' / ' + fmtSize(total);
    };
  }

  async loadURL(it, box) {
    if (this.urls.has(it.p)) return this.urls.get(it.p);
    var r = await readAll(it.p, 'shared', box ? this.progressText(box) : null);
    var blob = new Blob(r.parts, { type: mimeOf(it.p) });
    var url = URL.createObjectURL(blob);
    this.urls.set(it.p, url);
    if (this.urls.size > this.urlMax) {
      var first = this.urls.keys().next();
      if (!first.done) {
        try { URL.revokeObjectURL(this.urls.get(first.value)); } catch (e) { }
        this.urls.delete(first.value);
      }
    }
    return url;
  }

  failBox(box, e) {
    if (e && e.code === 'too_big') {
      box.innerHTML = this.blockedHTML(this.item(), e.message);
      var btn = box.querySelector('.v-open');
      var self = this;
      if (btn) btn.onclick = function () { self.toggleInfo(); };
      return;
    }
    box.innerHTML = '<div class="v-err">' + esc(errText(e)) + '</div>';
  }

  async loadImage(it) {
    var self = this;
    var box = el('div', 'v-imgwrap', '<div class="v-loading">读取中…</div>');
    this.stage.appendChild(box);
    var url;
    try {
      url = await this.loadURL(it, box);
    } catch (e) {
      this.failBox(box, e);
      return;
    }
    if (!this.open || this.item() !== it) return;
    box.innerHTML = '';
    var img = el('img', 'v-img');
    img.src = url;
    img.onload = function () {
      if (img.naturalWidth) {
        it.w = img.naturalWidth;
        it.h = img.naturalHeight;
        self.metaEl.textContent = [fmtSize(it.s), it.w + '×' + it.h, fmtTime(it.t)].filter(Boolean).join(' · ');
      }
      img.classList.add('ready');
    };
    box.appendChild(img);
    this.img = img;
    this.apply();
    this.prefetch(1);
    this.prefetch(-1);
  }

  prefetch(d) {
    var it = this.items[this.i + d];
    if (!it || it.s > MAX_OPEN || this.urls.has(it.p)) return;
    this.loadURL(it).catch(function () { });
  }

  resumeChip(box, it, el2) {
    var self = this;
    var p = getProgress(it.p, it.s);
    if (!p) return;
    if (el2.duration && p.t >= el2.duration - 2) return;
    el2.currentTime = p.t;
    var chip = el('button', 'v-chip on', '从 ' + fmtDur(p.t) + ' 继续');
    chip.onclick = function () {
      try { el2.play(); } catch (e) { }
      chip.parentNode.removeChild(chip);
    };
    box.appendChild(chip);
    this.toast('已跳到上次位置 ' + fmtDur(p.t));
  }

  async loadVideo(it) {
    var self = this;
    var box = el('div', 'v-videobox', '<div class="v-loading">读取中…</div>');
    this.stage.appendChild(box);
    var url;
    try {
      url = await this.loadURL(it, box);
    } catch (e) {
      this.failBox(box, e);
      return;
    }
    if (!this.open || this.item() !== it) return;
    box.innerHTML = '';
    var v = document.createElement('video');
    v.className = 'v-video';
    v.controls = true;
    v.playsInline = true;
    v.autoplay = true;
    v.loop = false;
    v.src = url;
    var resumed = false;
    v.addEventListener('loadedmetadata', function () {
      if (isFinite(v.duration)) {
        it.dur = v.duration;
        self.metaEl.textContent = [fmtSize(it.s), fmtDur(v.duration), fmtTime(it.t)].filter(Boolean).join(' · ');
        if (!resumed) {
          resumed = true;
          self.resumeChip(box, it, v);
        }
      }
    });
    v.addEventListener('timeupdate', function () {
      var now = Date.now();
      if (now - self.savedAt < 5000) return;
      self.savedAt = now;
      if (v.currentTime > 3) setProgress(it.p, v.currentTime, v.duration, it.s);
    });
    v.addEventListener('pause', function () {
      if (v.currentTime > 3) setProgress(it.p, v.currentTime, v.duration, it.s);
    });
    v.addEventListener('error', function () {
      box.innerHTML = '<div class="v-err">这个编码无法在网页里播放（' + esc(baseName(it.p).split('.').pop().toUpperCase()) + '）<br>可尝试 MP4 / WebM</div>';
    });
    box.appendChild(v);
    this.video = v;
    var extra = el('div', 'v-playrow');
    var speed = el('button', 'v-chip', '倍速 1×');
    var speeds = [1, 1.25, 1.5, 2, 0.5, 0.75];
    var si = 0;
    speed.onclick = function () {
      si = (si + 1) % speeds.length;
      v.playbackRate = speeds[si];
      speed.textContent = '倍速 ' + speeds[si] + '×';
    };
    var loop = el('button', 'v-chip', '循环 关');
    loop.onclick = function () {
      v.loop = !v.loop;
      loop.textContent = '循环 ' + (v.loop ? '开' : '关');
      loop.classList.toggle('on', v.loop);
    };
    extra.appendChild(speed);
    extra.appendChild(loop);
    box.appendChild(extra);
  }

  async loadAudio(it) {
    var self = this;
    var box = el('div', 'v-audiobox');
    box.innerHTML = '<div class="v-loading">读取中…</div>';
    this.stage.appendChild(box);
    var url;
    try {
      url = await this.loadURL(it, box);
    } catch (e) {
      this.failBox(box, e);
      return;
    }
    if (!this.open || this.item() !== it) return;
    box.innerHTML =
      '<div class="au-cover"><div class="au-eq"><i></i><i></i><i></i><i></i></div><span>♪</span></div>' +
      '<div class="au-name">' + esc(baseName(it.p)) + '</div>' +
      '<div class="au-bar"><div class="au-fill"></div><div class="au-knob"></div></div>' +
      '<div class="au-time"><span class="au-cur">0:00</span><span class="au-dur">--:--</span></div>' +
      '<div class="au-ctrl"><button class="au-btn au-back">−15s</button><button class="au-btn au-play">播放</button><button class="au-btn au-fwd">+15s</button></div>';
    var a = document.createElement('audio');
    a.src = url;
    a.autoplay = true;
    a.style.display = 'none';
    box.appendChild(a);
    this.audio = a;
    var play = box.querySelector('.au-play');
    var fill = box.querySelector('.au-fill');
    var knob = box.querySelector('.au-knob');
    var cur = box.querySelector('.au-cur');
    var dur = box.querySelector('.au-dur');
    var bar = box.querySelector('.au-bar');
    var cover = box.querySelector('.au-cover');
    function paint() {
      var d = isFinite(a.duration) ? a.duration : 0;
      var pct = d ? clamp(a.currentTime / d, 0, 1) : 0;
      fill.style.width = (pct * 100).toFixed(2) + '%';
      knob.style.left = (pct * 100).toFixed(2) + '%';
      cur.textContent = fmtDur(a.currentTime) || '0:00';
      dur.textContent = fmtDur(d) || '--:--';
      if (d) {
        it.dur = d;
        self.metaEl.textContent = [fmtSize(it.s), fmtDur(d), fmtTime(it.t)].filter(Boolean).join(' · ');
      }
    }
    function setPlaying(on) {
      play.textContent = on ? '暂停' : '播放';
      cover.classList.toggle('playing', on);
    }
    play.onclick = function () { if (a.paused) a.play().catch(function () { }); else a.pause(); };
    box.querySelector('.au-back').onclick = function () { a.currentTime = Math.max(0, a.currentTime - 15); };
    box.querySelector('.au-fwd').onclick = function () { a.currentTime = Math.min(a.duration || 0, a.currentTime + 15); };
    bar.addEventListener('click', function (e) {
      var r = bar.getBoundingClientRect();
      var pct = clamp((e.clientX - r.left) / r.width, 0, 1);
      if (isFinite(a.duration) && a.duration > 0) a.currentTime = a.duration * pct;
    });
    a.addEventListener('timeupdate', paint);
    a.addEventListener('loadedmetadata', function () {
      paint();
      self.resumeChip(box, it, a);
    });
    a.addEventListener('play', function () { setPlaying(true); });
    a.addEventListener('pause', function () { setPlaying(false); });
    a.addEventListener('ended', function () {
      setPlaying(false);
      setProgress(it.p, 0, a.duration, it.s);
    });
    a.addEventListener('error', function () {
      box.innerHTML = '<div class="v-err">这个音频编码无法在网页里播放</div>';
    });
    setPlaying(!a.paused);
    paint();
  }

  blockedHTML(it, msg) {
    var size = it ? fmtSize(it.s) : '';
    return '<div class="v-err v-block">' +
      '<div class="big">超过应用内打开上限</div>' +
      '<div>' + esc(msg || ('这个文件有 ' + size + '，超过 192MB 上限')) + '。</div>' +
      '<div class="hint">16MB ~ 192MB 的文件会按框架的 offset / length 分段读进来，再拼成 Blob 播放；超过 192MB 建议复制路径用系统相册或播放器打开。</div>' +
      '<button class="v-open">查看文件详情</button>' +
      '</div>';
  }

  step(d) {
    if (this.items.length < 2) return;
    var n = this.i + d;
    if (n < 0) n = this.items.length - 1;
    if (n >= this.items.length) n = 0;
    this.i = n;
    this.paint();
  }

  toggleInfo() {
    var it = this.item();
    if (!it) return;
    var rows = [
      ['文件名', baseName(it.p)],
      ['类型', KIND_NAME[it.k] || '文件'],
      ['大小', fmtSize(it.s)],
      ['修改时间', fmtFullTime(it.t)]
    ];
    if (it.w && it.h) rows.push(['分辨率', it.w + ' × ' + it.h]);
    if (it.dur) rows.push(['时长', fmtDur(it.dur)]);
    var pg = getProgress(it.p, it.s);
    if (pg) rows.push(['上次看到', fmtDur(pg.t)]);
    rows.push(['完整路径', this.absPath(it.p)]);
    rows.push(['可读状态', it.s > MAX_OPEN ? '超过 192MB，应用内不打开' : (it.s > READ_LIMIT ? '分段读取' : '直接读取')]);
    var html = rows.map(function (r) {
      return '<div class="kv"><span>' + esc(r[0]) + '</span><b>' + esc(r[1]) + '</b></div>';
    }).join('');
    html += '<div class="v-sheet-hint">框架单次读取上限 16MB（宿主「我的」里可开到 192MB），媒体库按 file.read 的 meta / offset / length 分段读取，超过 192MB 才放弃应用内打开。</div>';
    this.sheetIn.innerHTML = html;
    this.sheet.classList.add('on');
  }

  toast(text) {
    if (this.ctx.onToast) this.ctx.onToast(text);
  }
}
