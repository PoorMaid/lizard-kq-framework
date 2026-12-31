import { el, clear, on, debounce } from '../kit/dom.js';
import { toast, confirmSheet, menu } from '../kit/sheet.js';
import { fmtSize, baseName, fmtNum } from '../kit/fmt.js';
import * as kq from '../kit/kq.js';
import { render, exportCanvas, outName, releaseFile } from '../services/media.js';

var RATIOS = [
  { v: 'free', label: '原比例' },
  { v: '1:1', label: '1:1' },
  { v: '4:3', label: '4:3' },
  { v: '3:4', label: '3:4' },
  { v: '16:9', label: '16:9' },
  { v: '9:16', label: '9:16' }
];

var SIZES = [
  { v: 0, label: '原尺寸' },
  { v: 4096, label: '4096' },
  { v: 2160, label: '2160' },
  { v: 1440, label: '1440' },
  { v: 1080, label: '1080' },
  { v: 720, label: '720' }
];

export function openEditor(file, onSaved) {
  var st = {
    rot: 0,
    flipX: false,
    flipY: false,
    ratio: 'free',
    fx: { b: 100, c: 100, s: 100, blur: 0, gray: false, sepia: 0 },
    watermark: { text: '', pos: 'br', opacity: 0.72, scale: 0.045 },
    out: { maxSide: 0, format: 'jpg', quality: 0.9 }
  };
  var tab = 'transform';
  var root = el('div', 'editor');
  var stage = el('canvas');
  var tools = el('div', 'ed-tools');

  var top = el('div', 'ed-top');
  var back = el('button', 'icon-btn', '‹');
  back.type = 'button';
  on(back, 'click', function () {
    root.parentNode.removeChild(root);
    releaseFile(file);
    onSaved && onSaved(null);
  });
  top.appendChild(back);
  top.appendChild(el('div', 'hd-title ed-name', file.name));
  var saveTop = el('button', 'icon-btn ed-save', '保存');
  saveTop.type = 'button';
  on(saveTop, 'click', doSave);
  top.appendChild(saveTop);
  root.appendChild(top);

  var stageWrap = el('div', 'ed-stage');
  stageWrap.appendChild(stage);
  root.appendChild(stageWrap);
  root.appendChild(tools);

  var paint = debounce(function () {
    render(stage, file.img, st, 1400);
  }, 70);

  var paintTools = function () {
    clear(tools);
    var tabs = el('div', 'tool-tabs');
    [['transform', '变换'], ['color', '调色'], ['mark', '水印'], ['out', '导出']].forEach(function (p) {
      var b = el('button', 'kq-chip' + (tab === p[0] ? ' on' : ''), p[1]);
      b.type = 'button';
      on(b, 'click', function () {
        tab = p[0];
        paintTools();
      });
      tabs.appendChild(b);
    });
    tools.appendChild(tabs);
    var panel = el('div');
    tools.appendChild(panel);
    if (tab === 'transform') buildTransform(panel);
    else if (tab === 'color') buildColor(panel);
    else if (tab === 'mark') buildMark(panel);
    else buildOut(panel);
  };

  function buildTransform(p) {
    var row = el('div', 'mini-tools');
    [['左转', function () {
      st.rot = (st.rot + 270) % 360;
      paint();
    }], ['右转', function () {
      st.rot = (st.rot + 90) % 360;
      paint();
    }], ['水平翻转', function () {
      st.flipX = !st.flipX;
      paint();
    }], ['垂直翻转', function () {
      st.flipY = !st.flipY;
      paint();
    }], ['重置', function () {
      st.rot = 0;
      st.flipX = false;
      st.flipY = false;
      st.ratio = 'free';
      st.fx = { b: 100, c: 100, s: 100, blur: 0, gray: false, sepia: 0 };
      st.watermark.text = '';
      paint();
      paintTools();
    }]].forEach(function (pair) {
      var b = el('button', 'btn ghost small', pair[0]);
      b.type = 'button';
      on(b, 'click', pair[1]);
      row.appendChild(b);
    });
    p.appendChild(row);
    p.appendChild(el('div', 'kq-field-label', '裁剪比例（居中裁切）'));
    var chips = el('div', 'mini-tools');
    RATIOS.forEach(function (r) {
      var b = el('button', 'kq-chip' + (st.ratio === r.v ? ' on' : ''), r.label);
      b.type = 'button';
      on(b, 'click', function () {
        st.ratio = r.v;
        paint();
        paintTools();
      });
      chips.appendChild(b);
    });
    p.appendChild(chips);
    p.appendChild(el('div', 'ed-hint', '旋转和裁切都在导出时按原始分辨率重算，不会先缩小再放大。'));
  }

  function slider(p, label, min, max, val, onChange) {
    var row = el('div', 'slider-row');
    row.appendChild(el('label', '', label));
    var r = el('input');
    r.type = 'range';
    r.min = String(min);
    r.max = String(max);
    r.value = String(val);
    var out = el('b', '', String(val));
    r.addEventListener('input', function () {
      out.textContent = r.value;
      onChange(Number(r.value));
    });
    row.appendChild(r);
    row.appendChild(out);
    p.appendChild(row);
    return r;
  }

  function buildColor(p) {
    slider(p, '亮度', 40, 180, st.fx.b, function (v) {
      st.fx.b = v;
      paint();
    });
    slider(p, '对比', 40, 180, st.fx.c, function (v) {
      st.fx.c = v;
      paint();
    });
    slider(p, '饱和', 0, 220, st.fx.s, function (v) {
      st.fx.s = v;
      paint();
    });
    slider(p, '模糊', 0, 14, st.fx.blur, function (v) {
      st.fx.blur = v;
      paint();
    });
    slider(p, '复古', 0, 100, st.fx.sepia, function (v) {
      st.fx.sepia = v;
      paint();
    });
    var row = el('div', 'mini-tools');
    var g = el('button', 'kq-chip' + (st.fx.gray ? ' on' : ''), '黑白');
    g.type = 'button';
    on(g, 'click', function () {
      st.fx.gray = !st.fx.gray;
      paint();
      paintTools();
    });
    row.appendChild(g);
    var rst = el('button', 'kq-chip', '还原调色');
    rst.type = 'button';
    on(rst, 'click', function () {
      st.fx.b = 100;
      st.fx.c = 100;
      st.fx.s = 100;
      st.fx.blur = 0;
      st.fx.sepia = 0;
      st.fx.gray = false;
      paint();
      paintTools();
    });
    row.appendChild(rst);
    p.appendChild(row);
  }

  function buildMark(p) {
    var inp = el('input', 'kq-input');
    inp.placeholder = '水印文字，留空则不加';
    inp.value = st.watermark.text;
    inp.addEventListener('input', function () {
      st.watermark.text = inp.value;
      paint();
    });
    p.appendChild(inp);
    var chips = el('div', 'mini-tools');
    [['br', '右下'], ['bl', '左下'], ['tr', '右上'], ['tl', '左上'], ['bc', '底部居中']].forEach(function (pair) {
      var b = el('button', 'kq-chip' + (st.watermark.pos === pair[0] ? ' on' : ''), pair[1]);
      b.type = 'button';
      on(b, 'click', function () {
        st.watermark.pos = pair[0];
        paint();
        paintTools();
      });
      chips.appendChild(b);
    });
    p.appendChild(chips);
    slider(p, '不透明', 10, 100, Math.round(st.watermark.opacity * 100), function (v) {
      st.watermark.opacity = v / 100;
      paint();
    });
  }

  function buildOut(p) {
    p.appendChild(el('div', 'kq-field-label', '最长边'));
    var s1 = el('div', 'mini-tools');
    SIZES.forEach(function (z) {
      var b = el('button', 'kq-chip' + (st.out.maxSide === z.v ? ' on' : ''), z.label);
      b.type = 'button';
      on(b, 'click', function () {
        st.out.maxSide = z.v;
        paintTools();
      });
      s1.appendChild(b);
    });
    p.appendChild(s1);

    p.appendChild(el('div', 'kq-field-label', '格式'));
    var s2 = el('div', 'mini-tools');
    [['jpg', 'JPG'], ['png', 'PNG'], ['webp', 'WEBP']].forEach(function (pair) {
      var b = el('button', 'kq-chip' + (st.out.format === pair[0] ? ' on' : ''), pair[1]);
      b.type = 'button';
      on(b, 'click', function () {
        st.out.format = pair[0];
        paintTools();
      });
      s2.appendChild(b);
    });
    p.appendChild(s2);

    if (st.out.format !== 'png') {
      slider(p, '质量', 30, 100, Math.round(st.out.quality * 100), function (v) {
        st.out.quality = v / 100;
      });
    }
    var info = el('div', 'ed-hint', '原图 ' + fmtNum(file.img.naturalWidth) + ' × ' + fmtNum(file.img.naturalHeight) + ' · ' + fmtSize(file.size));
    p.appendChild(info);

    var row = el('div', 'save-row');
    var save = el('button', 'btn', '导出到共享存储');
    save.type = 'button';
    on(save, 'click', doSave);
    var cp = el('button', 'btn ghost', '复制尺寸信息');
    cp.type = 'button';
    on(cp, 'click', function () {
      kq.clipSet(file.img.naturalWidth + 'x' + file.img.naturalHeight).then(function () {
        toast('已复制');
      });
    });
    row.appendChild(cp);
    row.appendChild(save);
    p.appendChild(row);
    p.appendChild(el('div', 'ed-hint', '目录：Download/图片工坊/日期/'));
  }

  async function doSave() {
    var btn = tools.querySelector('.save-row .btn') || saveTop;
    if (btn.disabled) return;
    btn.disabled = true;
    var old = btn.textContent;
    if (btn !== saveTop) btn.textContent = '导出中…';
    try {
      var big = document.createElement('canvas');
      render(big, file.img, st, st.out.maxSide || null);
      var r = await exportCanvas(big, {
        format: st.out.format,
        quality: st.out.quality,
        name: outName(file.name, st.out.format)
      });
      var ok = await confirmSheet({
        title: '导出完成',
        text: r.where + '\n' + fmtSize(r.size) + ' · ' + big.width + '×' + big.height,
        ok: '复制路径',
        cancel: '知道了'
      });
      if (ok) {
        await kq.clipSet(r.where);
        toast('路径已复制');
      }
      onSaved && onSaved(r);
    } catch (e) {
      toast('导出失败：' + (e && e.message ? e.message : '未知错误'));
    } finally {
      btn.disabled = false;
      if (btn !== saveTop) btn.textContent = old;
    }
  }

  document.body.appendChild(root);
  paint();
  paintTools();
}
