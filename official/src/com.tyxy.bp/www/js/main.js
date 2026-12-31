import { el, bar, body, btn, store, tip, pad } from './app.js';

var root = document.getElementById('root');
var db = store('bp.json', { rows: [], mode: 'bp' });
var bodyEl;

function level(sys, dia) {
  if (sys < 90 || dia < 60) return ['偏低', '#5cc8ff'];
  if (sys < 120 && dia < 80) return ['正常', '#4be38e'];
  if (sys < 130 && dia < 85) return ['正常偏高', '#ffb457'];
  if (sys < 140 || dia < 90) return ['偏高', '#ffb457'];
  return ['高', '#ff5d7e'];
}

function stamp(t) {
  var d = new Date(t);
  return pad(d.getMonth() + 1, 2) + '-' + pad(d.getDate(), 2) + ' ' + pad(d.getHours(), 2) + ':' + pad(d.getMinutes(), 2);
}

function chart(box, values, color, lo, hi) {
  while (box.firstChild) box.removeChild(box.firstChild);
  if (values.length < 2) {
    box.appendChild(el('div', 'empty', '记两条以上看趋势'));
    return;
  }
  var w = 320;
  var h = 120;
  var svg = document.createElementNS('http://www.w3.org/2000/svg', 'svg');
  svg.setAttribute('viewBox', '0 0 ' + w + ' ' + h);
  svg.style.cssText = 'width:100%;height:120px';
  var min = Math.min.apply(null, values) - 6;
  var max = Math.max.apply(null, values) + 6;
  var span = Math.max(1, max - min);
  var pts = values.map(function (v, i) {
    var x = values.length === 1 ? w / 2 : (i * (w - 20) / (values.length - 1)) + 10;
    var y = h - 10 - ((v - min) / span) * (h - 20);
    return [x, y];
  });
  var poly = document.createElementNS('http://www.w3.org/2000/svg', 'polyline');
  poly.setAttribute('points', pts.map(function (p) {
    return p[0].toFixed(1) + ',' + p[1].toFixed(1);
  }).join(' '));
  poly.setAttribute('fill', 'none');
  poly.setAttribute('stroke', color);
  poly.setAttribute('stroke-width', '2');
  poly.setAttribute('stroke-linejoin', 'round');
  svg.appendChild(poly);
  pts.forEach(function (p) {
    var c = document.createElementNS('http://www.w3.org/2000/svg', 'circle');
    c.setAttribute('cx', p[0].toFixed(1));
    c.setAttribute('cy', p[1].toFixed(1));
    c.setAttribute('r', '2.6');
    c.setAttribute('fill', color);
    svg.appendChild(c);
  });
  box.appendChild(svg);
}

function draw() {
  while (bodyEl.firstChild) bodyEl.removeChild(bodyEl.firstChild);

  var tabs = el('div', 'chips');
  tabs.style.marginBottom = '10px';
  [['bp', '血压'], ['w', '体重']].forEach(function (x) {
    var c = el('div', 'chip' + (db.data.mode === x[0] ? ' on' : ''), x[1]);
    c.addEventListener('click', function () {
      db.data.mode = x[0];
      db.saveSoon();
      draw();
    });
    tabs.appendChild(c);
  });
  bodyEl.appendChild(tabs);

  if (db.data.mode === 'bp') {
    var rows = db.data.rows.filter(function (r) {
      return r.sys > 0;
    });
    rows.sort(function (a, b) {
      return b.at - a.at;
    });
    var last = rows[0];
    var card = el('div', 'card');
    card.style.textAlign = 'center';
    if (last) {
      var lv = level(last.sys, last.dia);
      var big = el('div', 'mono', last.sys + ' / ' + last.dia);
      big.style.cssText = 'font-size:34px;font-weight:600';
      card.appendChild(big);
      var tag = el('div', 'muted', lv[0] + ' · 脉搏 ' + last.pulse + ' · ' + stamp(last.at));
      tag.style.color = lv[1];
      card.appendChild(tag);
    } else {
      card.appendChild(el('div', 'muted', '还没有血压记录'));
    }
    bodyEl.appendChild(card);

    var chartCard = el('div', 'card');
    chartCard.appendChild(el('div', 'muted', '收缩压趋势'));
    var box = el('div');
    chartCard.appendChild(box);
    bodyEl.appendChild(chartCard);
    chart(box, rows.slice(0, 14).reverse().map(function (r) {
      return r.sys;
    }), '#ff5d7e');

    var list = el('div', 'card flat');
    if (!rows.length) list.appendChild(el('div', 'empty', '点「记录」添加第一条'));
    rows.slice(0, 20).forEach(function (r) {
      var row = el('div', 'row');
      var g = el('div', 'grow');
      g.appendChild(el('div', 't', r.sys + ' / ' + r.dia + ' mmHg'));
      g.appendChild(el('div', 's', stamp(r.at) + ' · 脉搏 ' + r.pulse));
      row.appendChild(g);
      var lv2 = level(r.sys, r.dia);
      var t = el('div', '', lv2[0]);
      t.style.cssText = 'font-size:12px;flex:0 0 auto;color:' + lv2[1];
      row.appendChild(t);
      var del = btn('删', 'small ghost', function () {
        db.data.rows = db.data.rows.filter(function (x) {
          return x.id !== r.id;
        });
        db.saveSoon();
        draw();
      });
      row.appendChild(del);
      list.appendChild(row);
    });
    bodyEl.appendChild(list);
  } else {
    var ws = db.data.rows.filter(function (r) {
      return r.kg > 0;
    });
    ws.sort(function (a, b) {
      return b.at - a.at;
    });
    var card2 = el('div', 'card');
    card2.style.textAlign = 'center';
    if (ws.length) {
      var big2 = el('div', 'mono', ws[0].kg.toFixed(1) + ' kg');
      big2.style.cssText = 'font-size:34px;font-weight:600';
      card2.appendChild(big2);
      if (ws.length > 1) {
        var diff = ws[0].kg - ws[1].kg;
        card2.appendChild(el('div', 'muted', (diff >= 0 ? '比上次增加 ' : '比上次减少 ') + Math.abs(diff).toFixed(1) + ' kg'));
      }
    } else {
      card2.appendChild(el('div', 'muted', '还没有体重记录'));
    }
    bodyEl.appendChild(card2);
    var c3 = el('div', 'card');
    c3.appendChild(el('div', 'muted', '体重趋势'));
    var box2 = el('div');
    c3.appendChild(box2);
    bodyEl.appendChild(c3);
    chart(box2, ws.slice(0, 14).reverse().map(function (r) {
      return r.kg;
    }), '#3be3c2');
    var list2 = el('div', 'card flat');
    ws.slice(0, 20).forEach(function (r) {
      var row = el('div', 'row');
      var g = el('div', 'grow');
      g.appendChild(el('div', 't', r.kg.toFixed(1) + ' kg'));
      g.appendChild(el('div', 's', stamp(r.at)));
      row.appendChild(g);
      var del2 = btn('删', 'small ghost', function () {
        db.data.rows = db.data.rows.filter(function (x) {
          return x.id !== r.id;
        });
        db.saveSoon();
        draw();
      });
      row.appendChild(del2);
      list2.appendChild(row);
    });
    bodyEl.appendChild(list2);
  }
}

function record() {
  var bpMode = db.data.mode === 'bp';
  var card = el('div', 'card');
  card.appendChild(el('div', 'muted', bpMode ? '记录血压' : '记录体重'));
  var row = el('div', 'grid');
  row.style.cssText = 'grid-template-columns:1fr 1fr;margin-top:10px';
  var a = el('input', 'input');
  a.type = 'number';
  a.placeholder = bpMode ? '收缩压' : '体重 kg';
  a.inputMode = 'decimal';
  var b = el('input', 'input');
  b.type = 'number';
  b.placeholder = bpMode ? '舒张压' : '可选';
  b.inputMode = 'decimal';
  row.appendChild(a);
  row.appendChild(b);
  card.appendChild(row);
  var c = null;
  if (bpMode) {
    c = el('input', 'input');
    c.type = 'number';
    c.placeholder = '脉搏（可选）';
    c.style.marginTop = '8px';
    card.appendChild(c);
  }
  var ops = el('div', 'grid');
  ops.style.cssText = 'grid-template-columns:1fr 1fr;margin-top:10px';
  ops.appendChild(btn('保存', 'pri', function () {
    var v1 = parseFloat(a.value);
    if (!v1) {
      tip('先填数值');
      return;
    }
    if (bpMode) {
      var v2 = parseFloat(b.value);
      if (!v2) {
        tip('舒张压也要填');
        return;
      }
      if (v1 < 60 || v1 > 260 || v2 < 30 || v2 > 160) {
        tip('数值超出常见范围，检查一下');
        return;
      }
      db.data.rows.push({ id: 'b' + Date.now().toString(36), at: Date.now(), sys: Math.round(v1), dia: Math.round(v2), pulse: Math.round(parseFloat(c.value) || 0), kg: 0 });
    } else {
      if (v1 < 20 || v1 > 300) {
        tip('体重看起来不对');
        return;
      }
      db.data.rows.push({ id: 'b' + Date.now().toString(36), at: Date.now(), sys: 0, dia: 0, pulse: 0, kg: v1 });
    }
    db.saveSoon();
    card.parentNode.removeChild(card);
    draw();
  }));
  ops.appendChild(btn('取消', 'ghost', function () {
    card.parentNode.removeChild(card);
  }));
  card.appendChild(ops);
  bodyEl.insertBefore(card, bodyEl.firstChild);
  a.focus();
}

function build() {
  root.appendChild(bar('血压记录', '血压与体重趋势', [btn('记录', 'small pri', record)]));
  bodyEl = body();
  root.appendChild(bodyEl);
  draw();
}

(async function () {
  await db.load();
  if (!Array.isArray(db.data.rows)) db.data.rows = [];
  build();
})();
