import { el, clear, on, press } from '../kit/dom.js';
import { fmtSize, fmtTime, fmtNum } from '../kit/fmt.js';
import { empty, loading } from '../kit/ui.js';
import { toast, menu, confirmSheet } from '../kit/sheet.js';
import * as kq from '../kit/kq.js';
import { readBytes, urlOf, mimeOf, openFile, render as renderImage, exportCanvas, releaseFile } from '../services/media.js';

var loader = { q: [], run: 0, max: 3 };
var thumbUrls = [];

export function resetLoader() {
  loader.q = [];
  loader.run = 0;
}

function releaseThumbs() {
  thumbUrls.forEach(function (u) {
    try { URL.revokeObjectURL(u); } catch (e) {}
  });
  thumbUrls = [];
}

function enqueue(fn) {
  loader.q.push(fn);
  pump();
}

function pump() {
  while (loader.run < loader.max && loader.q.length) {
    var fn = loader.q.shift();
    loader.run++;
    fn().then(function () {
      loader.run--;
      pump();
    }).catch(function () {
      loader.run--;
      pump();
    });
  }
}

export function render(host, state, ctx) {
  resetLoader();
  releaseThumbs();
  clear(host);
  if (state.scanning) {
    loading(host, '正在扫描图片目录');
    return;
  }
  if (!state.items.length) {
    empty(host, '没有找到图片', '检查是否给了文件访问权限，或把图片放到 DCIM/Camera、Pictures、Download', {
      label: '重新扫描',
      icon: '▣',
      onClick: ctx.rescan
    });
    return;
  }
  var list = state.items.filter(function (x) {
    return state.root === 'all' || x.root === state.root;
  });
  if (!list.length) {
    empty(host, '这个目录没有图片', '换一个目录看看', { label: '看全部', icon: '◌', onClick: function () {
      state.root = 'all';
      ctx.repaint();
    } });
    return;
  }

  var tools = el('div');
  tools.style.display = 'flex';
  tools.style.margin = '0 0 8px';
  var selAll = el('button', 'btn small ghost', state.select ? '取消选择' : '选择');
  selAll.type = 'button';
  on(selAll, 'click', function () {
    state.select = !state.select;
    if (!state.select) state.picked = {};
    ctx.repaint();
  });
  tools.appendChild(selAll);
  if (state.select) {
    var doBatch = el('button', 'btn small', '批量压缩 ' + count(state.picked));
    doBatch.type = 'button';
    doBatch.style.marginLeft = '8px';
    on(doBatch, 'click', function () {
      ctx.batch();
    });
    tools.appendChild(doBatch);
  } else {
    var all = el('button', 'btn small ghost', '全选当前');
    all.type = 'button';
    all.style.marginLeft = '8px';
    on(all, 'click', function () {
      state.select = true;
      state.picked = {};
      list.forEach(function (x) {
        state.picked[x.path] = 1;
      });
      ctx.repaint();
    });
    tools.appendChild(all);
  }
  host.appendChild(tools);

  var grid = el('div', 'grid');
  host.appendChild(grid);
  list.forEach(function (it) {
    var cell = el('div', 'cell' + (state.picked[it.path] ? ' on' : ''));
    var box = el('div', 'cell-in');
    var img = el('img');
    img.alt = it.name;
    box.appendChild(img);
    var badge = el('div', 'cell-badge', fmtSize(it.size));
    box.appendChild(badge);
    if (it.heic) {
      var hb = el('div', 'cell-badge', 'HEIC');
      hb.style.right = 'auto';
      hb.style.left = '5px';
      hb.style.top = '5px';
      hb.style.bottom = 'auto';
      hb.style.background = 'rgba(255, 176, 32, 0.22)';
      box.appendChild(hb);
    }
    cell.appendChild(box);
    var sel = null;
    if (state.select) {
      sel = el('div', 'cell-sel', state.picked[it.path] ? '✓' : '');
      cell.appendChild(sel);
    }

    on(cell, 'click', function () {
      if (state.select) {
        if (state.picked[it.path]) delete state.picked[it.path];
        else state.picked[it.path] = 1;
        cell.classList.toggle('on', !!state.picked[it.path]);
        if (sel) sel.textContent = state.picked[it.path] ? '✓' : '';
        var btn = host.querySelector('.btn');
        if (btn && btn.textContent.indexOf('批量压缩') === 0) btn.textContent = '批量压缩 ' + count(state.picked);
        return;
      }
      ctx.open(it);
    });
    press(cell, function () {
      if (state.select) return;
      menu(it.name, [
        { label: '打开编辑', value: 'open' },
        { label: '复制文件名', value: 'name' },
        { label: '复制完整路径', value: 'path' },
        { label: '查看信息', value: 'info' }
      ]).then(function (v) {
        if (v === 'open') ctx.open(it);
        else if (v === 'name') kq.clipSet(it.name).then(function () {
          toast('已复制');
        });
        else if (v === 'path') kq.clipSet(it.path).then(function () {
          toast('已复制');
        });
        else if (v === 'info') {
          confirmSheet({
            title: it.name,
            text: it.path + '\n' + fmtSize(it.size) + ' · ' + fmtTime(it.time),
            ok: '好',
            cancel: '关闭'
          });
        }
      });
    });

    if (it.heic) {
      img.alt = 'HEIC 暂不支持预览';
      img.style.display = 'none';
    } else {
      enqueue(function () {
        return loadThumb(img, it);
      });
    }
    grid.appendChild(cell);
  });
  var tip = el('div', 'kq-hint', '共 ' + list.length + ' 张 · 长按可更多操作' + (state.select ? ' · 已选 ' + count(state.picked) + ' 张' : ''));
  tip.style.textAlign = 'center';
  tip.style.margin = '12px 0 6px';
  host.appendChild(tip);
}

function count(obj) {
  return Object.keys(obj || {}).length;
}

function loadThumb(img, it) {
  if (img.getAttribute('data-loaded')) return Promise.resolve();
  img.setAttribute('data-loaded', '1');
  return readBytes(it.path, 'shared').then(function (r) {
    var url = urlOf(r.bytes, mimeOf(it.name));
    if (url) {
      thumbUrls.push(url);
      img.src = url;
    }
  }).catch(function (e) {
    img.style.display = 'none';
    var bad = el('div', 'cell-badge', '读取失败');
    bad.style.left = '5px';
    bad.style.right = 'auto';
    img.parentNode.appendChild(bad);
  });
}

export async function batchCompress(list, state, ctx, onProgress) {
  var ok = 0;
  var fail = 0;
  var dir = 'Download/图片工坊/批量-' + new Date().getTime().toString(36);
  for (var i = 0; i < list.length; i++) {
    onProgress(i + 1, list.length, list[i].name);
    try {
      var f = await openFile(list[i]);
      var c = document.createElement('canvas');
      renderImage(c, f.img, { rot: 0, ratio: 'free', fx: {}, watermark: null }, 1600);
      var nm = list[i].name.replace(/\.[^.]+$/, '') + '.jpg';
      await exportCanvas(c, { format: 'jpg', quality: 0.82, dir: dir, name: nm });
      releaseFile(f);
      ok++;
    } catch (e) {
      fail++;
    }
  }
  return { ok: ok, fail: fail, dir: dir };
}
