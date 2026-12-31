import { el, bar, body, btn, store, tip } from './app.js';

var root = document.getElementById('root');
var db = store('urlparse.json', { text: 'https://nobady.bbroot.com/kq/index.json?v=2&lang=zh#top' });
var outEl;
var inp;

function copy(t) {
  try {
    var ta = document.createElement('textarea');
    ta.value = t;
    document.body.appendChild(ta);
    ta.select();
    document.execCommand('copy');
    document.body.removeChild(ta);
    tip('已复制');
  } catch (e) {
    tip('复制失败，可长按选择');
  }
}

function parts(s) {
  var raw = String(s || '').trim();
  if (!raw) return { err: '先粘贴一个地址' };
  var m = raw.match(/^([a-zA-Z][a-zA-Z0-9+.-]*):\/\//);
  var rest = raw;
  var proto = '';
  if (m) {
    proto = m[1].toLowerCase();
    rest = raw.slice(m[0].length);
  }
  var hash = '';
  var hi = rest.indexOf('#');
  if (hi >= 0) {
    hash = rest.slice(hi + 1);
    rest = rest.slice(0, hi);
  }
  var query = '';
  var qi = rest.indexOf('?');
  if (qi >= 0) {
    query = rest.slice(qi + 1);
    rest = rest.slice(0, qi);
  }
  var host = rest;
  var path = '';
  var pi = rest.indexOf('/');
  if (pi >= 0) {
    host = rest.slice(0, pi);
    path = rest.slice(pi);
  }
  var user = '';
  var at = host.lastIndexOf('@');
  if (at >= 0) {
    user = host.slice(0, at);
    host = host.slice(at + 1);
  }
  var port = '';
  var ci = host.lastIndexOf(':');
  if (ci >= 0) {
    port = host.slice(ci + 1);
    host = host.slice(0, ci);
  }
  var pairs = [];
  if (query) {
    query.split('&').forEach(function (kv) {
      if (!kv) return;
      var eq = kv.indexOf('=');
      var k = eq >= 0 ? kv.slice(0, eq) : kv;
      var v = eq >= 0 ? kv.slice(eq + 1) : '';
      pairs.push([safe(k), safe(v)]);
    });
  }
  return {
    proto: proto,
    host: host,
    port: port,
    path: path || '/',
    query: query,
    hash: hash,
    user: user,
    pairs: pairs
  };
}

function safe(x) {
  try {
    return decodeURIComponent(x);
  } catch (e) {
    return x;
  }
}

function line(k, v, mono) {
  if (!v) return null;
  var row = el('div', 'row');
  var key = el('div', '', k);
  key.style.cssText = 'width:74px;flex:0 0 auto;font-size:11.5px;color:#5c6a7e';
  row.appendChild(key);
  var val = el('div', 'grow ' + (mono ? 'mono' : ''), v);
  val.style.cssText = 'font-size:12.5px;word-break:break-all;line-height:1.55';
  row.appendChild(val);
  var cp = btn('复制', 'small ghost', function () {
    copy(v);
  });
  row.appendChild(cp);
  return row;
}

function paint() {
  while (outEl.firstChild) outEl.removeChild(outEl.firstChild);
  var p = parts(db.data.text);
  if (p.err) {
    outEl.appendChild(el('div', 'empty', p.err));
    return;
  }

  var card = el('div', 'card');
  card.appendChild(el('div', 'muted', '拆解'));
  var rows = [
    line('协议', p.proto, true),
    line('主机', p.host, true),
    line('端口', p.port, true),
    line('路径', p.path, true),
    line('查询串', p.query, true),
    line('片段', p.hash, true),
    line('用户信息', p.user, true)
  ];
  rows.forEach(function (r) {
    if (r) card.appendChild(r);
  });
  if (!p.proto) {
    var w = el('div', 'faint', '没有写协议，按相对地址处理');
    w.style.marginTop = '8px';
    card.appendChild(w);
  }
  outEl.appendChild(card);

  if (p.pairs.length) {
    var qc = el('div', 'card flat');
    qc.appendChild(el('div', 'muted', '查询参数 ' + p.pairs.length + ' 个'));
    p.pairs.forEach(function (kv) {
      var row = el('div', 'row');
      var g = el('div', 'grow');
      g.appendChild(el('div', 't mono', kv[0]));
      g.appendChild(el('div', 's mono', kv[1] || '（空）'));
      row.appendChild(g);
      row.appendChild(btn('复制值', 'small ghost', function () {
        copy(kv[1]);
      }));
      qc.appendChild(row);
    });
    outEl.appendChild(qc);
  }

  var tools = el('div', 'card');
  tools.appendChild(el('div', 'muted', '编码工具'));
  var ta = el('textarea', 'input');
  ta.value = db.data.text;
  ta.style.cssText = 'width:100%;min-height:70px;margin-top:10px;font-family:monospace;font-size:12px;line-height:1.6';
  tools.appendChild(ta);
  var ops = el('div', 'grid');
  ops.style.cssText = 'grid-template-columns:1fr 1fr;margin-top:10px';
  ops.appendChild(btn('编码', '', function () {
    ta.value = encodeURIComponent(ta.value);
  }));
  ops.appendChild(btn('解码', '', function () {
    try {
      ta.value = decodeURIComponent(ta.value);
    } catch (e) {
      tip('这段不是合法的编码内容');
    }
  }));
  tools.appendChild(ops);
  var ops2 = el('div', 'grid');
  ops2.style.cssText = 'grid-template-columns:1fr 1fr;margin-top:8px';
  ops2.appendChild(btn('用这段解析', 'pri', function () {
    db.data.text = ta.value;
    db.saveSoon();
    inp.value = ta.value;
    paint();
  }));
  ops2.appendChild(btn('清空', 'ghost', function () {
    ta.value = '';
  }));
  tools.appendChild(ops2);
  outEl.appendChild(tools);
}

function build() {
  root.innerHTML = '';
  root.appendChild(bar('URL 解析', '拆解地址 · 编解码', []));
  var b = body();
  var c1 = el('div', 'card');
  inp = el('input', 'input mono');
  inp.placeholder = '粘贴一个网址';
  inp.value = db.data.text;
  inp.addEventListener('input', function () {
    db.data.text = inp.value;
    db.saveSoon();
    paint();
  });
  c1.appendChild(inp);
  b.appendChild(c1);
  outEl = el('div');
  b.appendChild(outEl);
  root.appendChild(b);
  paint();
}

(async function () {
  await db.load();
  if (!db.data.text) db.data.text = '';
  build();
})();
