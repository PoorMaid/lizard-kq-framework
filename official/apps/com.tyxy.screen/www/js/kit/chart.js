export var PALETTE = ['#37e6d0', '#4aa8ff', '#a78bfa', '#ffb04a', '#ff6b8b', '#6be27a', '#59c2ff', '#f0d05a'];

function asCanvas(node) {
  if (!node) return null;
  if (typeof node.getContext === 'function') return node;
  var c = node.querySelector ? node.querySelector('canvas') : null;
  if (!c) {
    c = document.createElement('canvas');
    c.style.width = '100%';
    c.style.display = 'block';
    node.appendChild(c);
  }
  return c;
}

function prep(node, h) {
  var canvas = asCanvas(node);
  if (!canvas) return null;
  var dpr = Math.min(window.devicePixelRatio || 1, 3);
  var box = node && node.clientWidth ? node : canvas;
  var w = box.clientWidth || 300;
  var hh = h || node.clientHeight || canvas.clientHeight || 160;
  canvas.style.height = hh + 'px';
  canvas.style.width = '100%';
  canvas.width = Math.round(w * dpr);
  canvas.height = Math.round(hh * dpr);
  var ctx = canvas.getContext('2d');
  if (!ctx) return null;
  ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
  ctx.clearRect(0, 0, w, hh);
  return { ctx: ctx, w: w, h: hh };
}

function roundRect(ctx, x, y, w, h, r) {
  r = Math.min(r, w / 2, h / 2);
  ctx.beginPath();
  ctx.moveTo(x + r, y);
  ctx.lineTo(x + w - r, y);
  ctx.quadraticCurveTo(x + w, y, x + w, y + r);
  ctx.lineTo(x + w, y + h - r);
  ctx.quadraticCurveTo(x + w, y + h, x + w - r, y + h);
  ctx.lineTo(x + r, y + h);
  ctx.quadraticCurveTo(x, y + h, x, y + h - r);
  ctx.lineTo(x, y + r);
  ctx.quadraticCurveTo(x, y, x + r, y);
  ctx.closePath();
}

export function donut(canvas, parts, opt) {
  opt = opt || {};
  var p = prep(canvas, opt.height);
  if (!p) return;
  var ctx = p.ctx;
  var cx = opt.cx != null ? opt.cx : p.w / 2;
  var cy = p.h / 2;
  var r = Math.min(p.w, p.h) / 2 - 6;
  var thick = opt.thick || Math.max(12, r * 0.34);
  var total = 0;
  parts.forEach(function (x) {
    total += Math.max(0, x.value);
  });
  ctx.lineWidth = thick;
  if (!total) {
    ctx.strokeStyle = 'rgba(255,255,255,0.08)';
    ctx.beginPath();
    ctx.arc(cx, cy, r - thick / 2, 0, Math.PI * 2);
    ctx.stroke();
  } else {
    var a = -Math.PI / 2;
    parts.forEach(function (x, i) {
      var v = Math.max(0, x.value) / total;
      if (v <= 0) return;
      var b = a + v * Math.PI * 2;
      ctx.strokeStyle = x.color || PALETTE[i % PALETTE.length];
      ctx.lineCap = 'butt';
      ctx.beginPath();
      ctx.arc(cx, cy, r - thick / 2, a + 0.004, b - 0.004);
      ctx.stroke();
      a = b;
    });
  }
  if (opt.center) {
    ctx.fillStyle = '#e9f0fa';
    ctx.font = '600 ' + (opt.centerSize || 20) + 'px system-ui, sans-serif';
    ctx.textAlign = 'center';
    ctx.textBaseline = 'middle';
    ctx.fillText(opt.center, cx, cy - 6);
    if (opt.centerSub) {
      ctx.fillStyle = '#8b9bb4';
      ctx.font = '12px system-ui, sans-serif';
      ctx.fillText(opt.centerSub, cx, cy + 16);
    }
  }
}

export function bars(canvas, data, opt) {
  opt = opt || {};
  var p = prep(canvas, opt.height);
  if (!p) return;
  var ctx = p.ctx;
  var n = data.length || 1;
  var padL = opt.padL == null ? 8 : opt.padL;
  var padR = 8;
  var padT = 14;
  var padB = 22;
  var max = 0;
  data.forEach(function (x) {
    if (x.value > max) max = x.value;
  });
  max = max || 1;
  var gap = opt.gap == null ? 6 : opt.gap;
  var bw = (p.w - padL - padR - gap * (n - 1)) / n;
  var base = p.h - padB;
  var chartH = base - padT;
  data.forEach(function (x, i) {
    var h = Math.max(2, (x.value / max) * chartH);
    var bx = padL + i * (bw + gap);
    var by = base - h;
    ctx.fillStyle = x.color || (opt.color || '#37e6d0');
    roundRect(ctx, bx, by, bw, h, Math.min(6, bw / 2));
    ctx.fill();
    if (opt.labels !== false) {
      ctx.fillStyle = x.highlight ? '#dbe6f5' : '#7f90a8';
      ctx.font = '10px system-ui, sans-serif';
      ctx.textAlign = 'center';
      ctx.fillText(x.label || '', bx + bw / 2, p.h - 7);
    }
  });
}

export function hbars(canvas, data, opt) {
  opt = opt || {};
  var rowH = opt.rowH || 34;
  var p = prep(canvas, opt.height || data.length * rowH + 8);
  if (!p) return;
  var ctx = p.ctx;
  var max = 0;
  data.forEach(function (x) {
    if (x.value > max) max = x.value;
  });
  max = max || 1;
  var labelW = opt.labelW || 92;
  data.forEach(function (x, i) {
    var y = i * rowH;
    ctx.fillStyle = '#9fb0c7';
    ctx.font = '12px system-ui, sans-serif';
    ctx.textAlign = 'left';
    ctx.textBaseline = 'middle';
    var label = x.label || '';
    while (ctx.measureText(label).width > labelW - 8 && label.length > 2) label = label.slice(0, -2) + '…';
    ctx.fillText(label, 0, y + rowH / 2 - 6);
    var bx = labelW;
    var bw = p.w - labelW - 56;
    ctx.fillStyle = 'rgba(255,255,255,0.07)';
    roundRect(ctx, bx, y + 6, bw, 10, 5);
    ctx.fill();
    var w = Math.max(3, (x.value / max) * bw);
    ctx.fillStyle = x.color || PALETTE[i % PALETTE.length];
    roundRect(ctx, bx, y + 6, w, 10, 5);
    ctx.fill();
    ctx.fillStyle = '#dbe6f5';
    ctx.font = '11px system-ui, sans-serif';
    ctx.textAlign = 'right';
    ctx.fillText(x.text || String(x.value), p.w, y + rowH / 2 - 6);
  });
}

export function line(canvas, values, opt) {
  opt = opt || {};
  var p = prep(canvas, opt.height);
  if (!p) return;
  var ctx = p.ctx;
  var pad = 10;
  var max = 0;
  var min = 0;
  values.forEach(function (v) {
    if (v > max) max = v;
    if (v < min) min = v;
  });
  max = max || 1;
  var n = values.length;
  function px(i) {
    return pad + (n <= 1 ? 0 : (i / (n - 1)) * (p.w - pad * 2));
  }
  function py(v) {
    return p.h - pad - ((v - min) / (max - min || 1)) * (p.h - pad * 2);
  }
  var g = ctx.createLinearGradient(0, 0, 0, p.h);
  g.addColorStop(0, 'rgba(55,230,208,0.34)');
  g.addColorStop(1, 'rgba(55,230,208,0)');
  ctx.beginPath();
  values.forEach(function (v, i) {
    if (i === 0) ctx.moveTo(px(i), py(v));
    else ctx.lineTo(px(i), py(v));
  });
  ctx.lineTo(px(n - 1), p.h - pad);
  ctx.lineTo(px(0), p.h - pad);
  ctx.closePath();
  ctx.fillStyle = g;
  ctx.fill();
  ctx.beginPath();
  values.forEach(function (v, i) {
    if (i === 0) ctx.moveTo(px(i), py(v));
    else ctx.lineTo(px(i), py(v));
  });
  ctx.strokeStyle = opt.color || '#37e6d0';
  ctx.lineWidth = 2;
  ctx.lineJoin = 'round';
  ctx.stroke();
  if (opt.dots !== false) {
    values.forEach(function (v, i) {
      ctx.beginPath();
      ctx.arc(px(i), py(v), 2.6, 0, Math.PI * 2);
      ctx.fillStyle = opt.color || '#37e6d0';
      ctx.fill();
    });
  }
}

export function sparkline(canvas, values, color) {
  line(canvas, values, { height: canvas.clientHeight || 40, dots: false, color: color });
}
