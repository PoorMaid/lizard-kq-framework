import { el, bar, body, btn, call, tip } from './app.js';

var root = document.getElementById('root');
var input;
var output;
var state = { mode: '格式化', indent: 2 };

function box(h) {
  var w = el('div', 'card');
  w.style.padding = '10px';
  w.style.height = h;
  w.style.display = 'flex';
  w.style.flexDirection = 'column';
  return w;
}

function area(placeholder, readonly) {
  var t = el('textarea', 'mono');
  t.style.cssText = 'flex:1 1 auto;resize:none;background:transparent;border:0;outline:none;color:#edf3fa;font-size:12.5px;line-height:1.5;padding:4px 6px;';
  t.placeholder = placeholder || '';
  t.spellcheck = false;
  if (readonly) t.readOnly = true;
  return t;
}

function sortKeys(v) {
  if (Array.isArray(v)) return v.map(sortKeys);
  if (v && typeof v === 'object') {
    var o = {};
    Object.keys(v).sort().forEach(function (k) {
      o[k] = sortKeys(v[k]);
    });
    return o;
  }
  return v;
}

function errText(text, e) {
  var m = /position\s+(\d+)/.exec(String(e && e.message || ''));
  if (m) {
    var p = parseInt(m[1], 10);
    var before = text.slice(0, p);
    var line = before.split('\n').length;
    var col = p - before.lastIndexOf('\n');
    return '第 ' + line + ' 行第 ' + col + ' 列：' + String(e.message).replace(/\s*\(?position.*$/, '');
  }
  return String(e && e.message || e);
}

function run() {
  var text = input.value;
  if (!text.trim()) {
    output.value = '';
    tip('先输入 JSON 内容');
    return;
  }
  var v;
  try {
    v = JSON.parse(text);
  } catch (e) {
    output.value = '';
    tip(errText(text, e));
    return;
  }
  var out;
  if (state.mode === '格式化') {
    out = JSON.stringify(v, null, state.indent);
  } else if (state.mode === '压缩') {
    out = JSON.stringify(v);
  } else if (state.mode === '排序键') {
    out = JSON.stringify(sortKeys(v), null, state.indent);
  } else if (state.mode === '转义') {
    out = JSON.stringify(JSON.stringify(v));
  } else {
    out = JSON.stringify(v, null, state.indent);
  }
  output.value = out;
  var n = out.length;
  tip('完成 · ' + n + ' 字符');
}

function copy() {
  if (!output.value) return;
  call('ui.clip.set', { text: output.value });
  tip('已复制');
}

function clearAll() {
  input.value = '';
  output.value = '';
  input.focus();
}

function modes() {
  var wrap = el('div', 'chips');
  ['格式化', '压缩', '排序键', '转义'].forEach(function (m) {
    var c = el('div', 'chip' + (state.mode === m ? ' on' : ''), m);
    c.addEventListener('click', function () {
      state.mode = m;
      boot();
      run();
    });
    wrap.appendChild(c);
  });
  var ind = el('div', 'chip' + (state.indent === 4 ? ' on' : ''), state.indent + ' 空格');
  ind.addEventListener('click', function () {
    state.indent = state.indent === 2 ? 4 : 2;
    boot();
    run();
  });
  wrap.appendChild(ind);
  return wrap;
}

function boot() {
  root.innerHTML = '';
  input = area('粘贴 JSON，或在此输入');
  output = area('结果输出在这里', true);
  root.appendChild(bar('JSON 工具', '格式化 · 压缩 · 校验', []));
  var b = body();
  var m = el('div');
  m.style.marginBottom = '10px';
  m.appendChild(modes());
  b.appendChild(m);
  var inBox = box('34vh');
  inBox.appendChild(input);
  b.appendChild(inBox);
  var ops = el('div');
  ops.style.cssText = 'display:flex;gap:8px;margin:10px 0';
  var go = btn('执行', 'pri', run);
  go.style.flex = '1 1 auto';
  ops.appendChild(go);
  ops.appendChild(btn('复制结果', 'sec', copy));
  ops.appendChild(btn('清空', 'ghost', clearAll));
  b.appendChild(ops);
  var outBox = box('34vh');
  outBox.appendChild(output);
  b.appendChild(outBox);
  root.appendChild(b);
}

boot();
