import { el, bar, body, btn, call, tip } from './app.js';

var root = document.getElementById('root');
var input;
var output;
var state = { mode: 'Base64', dir: 'encode' };

function utf8b64(s) {
  return btoa(unescape(encodeURIComponent(s)));
}

function b64utf8(s) {
  return decodeURIComponent(escape(atob(s.replace(/\s+/g, ''))));
}

function toHex(s) {
  var out = [];
  for (var i = 0; i < s.length; i++) {
    var c = s.charCodeAt(i);
    if (c < 128) {
      out.push(c.toString(16).padStart(2, '0'));
    } else {
      var b = new TextEncoder().encode(s[i]);
      for (var k = 0; k < b.length; k++) out.push(b[k].toString(16).padStart(2, '0'));
    }
  }
  return out.join(' ');
}

function fromHex(s) {
  var bytes = [];
  var clean = s.replace(/[^0-9a-fA-F]/g, '');
  if (clean.length % 2) throw new Error('十六进制长度不是偶数');
  for (var i = 0; i < clean.length; i += 2) bytes.push(parseInt(clean.slice(i, i + 2), 16));
  return new TextDecoder().decode(new Uint8Array(bytes));
}

function toUni(s) {
  var out = '';
  for (var i = 0; i < s.length; i++) {
    var c = s.charCodeAt(i);
    if (c > 127) {
      out += '\\u' + c.toString(16).padStart(4, '0');
    } else {
      out += s[i];
    }
  }
  return out;
}

function fromUni(s) {
  return s.replace(/\\u([0-9a-fA-F]{4})/g, function (_, h) {
    return String.fromCharCode(parseInt(h, 16));
  });
}

function htmlEsc(s) {
  return s.replace(/[&<>"']/g, function (c) {
    return { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c];
  });
}

function htmlUnesc(s) {
  var d = document.createElement('textarea');
  d.innerHTML = s;
  return d.value;
}

function convert(text, mode, dir) {
  if (mode === 'Base64') return dir === 'encode' ? utf8b64(text) : b64utf8(text);
  if (mode === 'URL') return dir === 'encode' ? encodeURIComponent(text) : decodeURIComponent(text);
  if (mode === 'HTML') return dir === 'encode' ? htmlEsc(text) : htmlUnesc(text);
  if (mode === 'Hex') return dir === 'encode' ? toHex(text) : fromHex(text);
  return dir === 'encode' ? toUni(text) : fromUni(text);
}

function area(placeholder, readonly) {
  var t = el('textarea', 'mono');
  t.style.cssText = 'flex:1 1 auto;resize:none;background:transparent;border:0;outline:none;color:#edf3fa;font-size:12.5px;line-height:1.55;padding:4px 6px;';
  t.placeholder = placeholder || '';
  t.spellcheck = false;
  if (readonly) t.readOnly = true;
  return t;
}

function run() {
  var text = input.value;
  if (!text) {
    output.value = '';
    return;
  }
  try {
    output.value = convert(text, state.mode, state.dir);
  } catch (e) {
    output.value = '';
    tip('转换失败：' + (e && e.message ? e.message : e));
  }
}

function copy() {
  if (!output.value) return;
  call('ui.clip.set', { text: output.value });
  tip('已复制');
}

function chips() {
  var w = el('div', 'chips');
  ['Base64', 'URL', 'HTML', 'Hex', 'Unicode'].forEach(function (m) {
    var c = el('div', 'chip' + (state.mode === m ? ' on' : ''), m);
    c.addEventListener('click', function () {
      state.mode = m;
      boot();
      run();
    });
    w.appendChild(c);
  });
  return w;
}

function boot() {
  root.innerHTML = '';
  input = area('输入要转换的内容');
  output = area('结果', true);
  root.appendChild(bar('编码转换', state.mode + ' · ' + (state.dir === 'encode' ? '编码' : '解码'), []));
  var b = body();
  var m = el('div');
  m.style.marginBottom = '10px';
  m.appendChild(chips());
  b.appendChild(m);
  var dirRow = el('div');
  dirRow.style.cssText = 'display:flex;gap:8px;margin-bottom:10px';
  var enc = btn('编码', state.dir === 'encode' ? 'pri' : 'ghost', function () {
    state.dir = 'encode';
    boot();
    run();
  });
  enc.style.flex = '1 1 auto';
  var dec = btn('解码', state.dir === 'decode' ? 'pri' : 'ghost', function () {
    state.dir = 'decode';
    boot();
    run();
  });
  dec.style.flex = '1 1 auto';
  dirRow.appendChild(enc);
  dirRow.appendChild(dec);
  b.appendChild(dirRow);
  var inBox = el('div', 'card');
  inBox.style.cssText = 'padding:10px;height:32vh;display:flex';
  inBox.appendChild(input);
  b.appendChild(inBox);
  input.addEventListener('input', run);
  var ops = el('div');
  ops.style.cssText = 'display:flex;gap:8px;margin:10px 0';
  ops.appendChild(btn('复制结果', 'sec', copy));
  ops.appendChild(btn('结果转回输入', 'ghost', function () {
    if (!output.value) return;
    input.value = output.value;
    output.value = '';
    run();
  }));
  b.appendChild(ops);
  var outBox = el('div', 'card');
  outBox.style.cssText = 'padding:10px;height:32vh;display:flex';
  outBox.appendChild(output);
  b.appendChild(outBox);
  root.appendChild(b);
}

boot();
