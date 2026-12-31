import { el, bar, body, btn, store, tip, stamp } from './app.js';

var root = document.getElementById('root');
var db = store('md.json', { docs: [], cur: '' });
var state = { view: 'edit' };

function esc(s) {
  return String(s).replace(/[&<>"']/g, function (c) {
    return { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c];
  });
}

function inline(s) {
  s = esc(s);
  s = s.replace(/`([^`]+)`/g, '<code>$1</code>');
  s = s.replace(/\*\*([^*]+)\*\*/g, '<strong>$1</strong>');
  s = s.replace(/\*([^*]+)\*/g, '<em>$1</em>');
  s = s.replace(/\[([^\]]+)\]\(([^)]+)\)/g, '<a href="$2">$1</a>');
  return s;
}

function md(src) {
  var lines = String(src || '').split('\n');
  var out = [];
  var inCode = false;
  var listOpen = null;
  var tableBuf = [];
  function closeList() {
    if (listOpen) {
      out.push('</' + listOpen + '>');
      listOpen = null;
    }
  }
  function flushTable() {
    if (!tableBuf.length) return;
    var html = '<table>';
    tableBuf.forEach(function (row, i) {
      if (/^\s*\|[\s|:-]+\|\s*$/.test(row)) return;
      var cells = row.split('|').slice(1, -1);
      html += '<tr>';
      var head = i === 0;
      cells.forEach(function (c) {
        html += (head ? '<th>' : '<td>') + inline(c.trim()) + (head ? '</th>' : '</td>');
      });
      html += '</tr>';
    });
    html += '</table>';
    out.push(html);
    tableBuf = [];
  }
  for (var i = 0; i < lines.length; i++) {
    var line = lines[i];
    if (/^```/.test(line)) {
      closeList();
      flushTable();
      if (inCode) {
        out.push('</code></pre>');
      } else {
        out.push('<pre><code>');
      }
      inCode = !inCode;
      continue;
    }
    if (inCode) {
      out.push(esc(line) + '\n');
      continue;
    }
    if (/^\s*\|.*\|\s*$/.test(line)) {
      closeList();
      tableBuf.push(line.trim());
      continue;
    }
    flushTable();
    if (!line.trim()) {
      closeList();
      continue;
    }
    var h = /^(#{1,3})\s+(.*)$/.exec(line);
    if (h) {
      closeList();
      out.push('<h' + h[1].length + '>' + inline(h[2]) + '</h' + h[1].length + '>');
      continue;
    }
    if (/^>\s?/.test(line)) {
      closeList();
      out.push('<blockquote>' + inline(line.replace(/^>\s?/, '')) + '</blockquote>');
      continue;
    }
    if (/^(-{3,}|\*{3,})$/.test(line.trim())) {
      closeList();
      out.push('<hr>');
      continue;
    }
    var ul = /^\s*[-*]\s+(.*)$/.exec(line);
    if (ul) {
      if (listOpen !== 'ul') {
        closeList();
        out.push('<ul>');
        listOpen = 'ul';
      }
      out.push('<li>' + inline(ul[1]) + '</li>');
      continue;
    }
    var ol = /^\s*\d+\.\s+(.*)$/.exec(line);
    if (ol) {
      if (listOpen !== 'ol') {
        closeList();
        out.push('<ol>');
        listOpen = 'ol';
      }
      out.push('<li>' + inline(ol[1]) + '</li>');
      continue;
    }
    closeList();
    out.push('<p>' + inline(line) + '</p>');
  }
  closeList();
  flushTable();
  if (inCode) out.push('</code></pre>');
  return out.join('\n');
}

function cur() {
  var docs = db.data.docs || [];
  for (var i = 0; i < docs.length; i++) {
    if (docs[i].id === db.data.cur) return docs[i];
  }
  return null;
}

function saveSoon() {
  var d = cur();
  if (!d) return;
  d.at = Date.now();
  db.saveSoon();
}

function newDoc() {
  var docs = db.data.docs || [];
  var id = 'd' + Date.now().toString(36);
  docs.unshift({ id: id, title: '未命名文档', body: '# 未命名文档\n\n', at: Date.now() });
  db.data.docs = docs;
  db.data.cur = id;
  db.saveSoon();
  boot();
}

function removeDoc(id) {
  var docs = (db.data.docs || []).filter(function (d) {
    return d.id !== id;
  });
  db.data.docs = docs;
  db.data.cur = docs.length ? docs[0].id : '';
  db.saveSoon();
  boot();
}

function render() {
  root.innerHTML = '';
  var d = cur();
  var title = d ? d.title : 'Markdown 笔记';
  var actions = [];
  if (d) {
    actions.push(btn(state.view === 'edit' ? '预览' : '编辑', 'small sec', function () {
      state.view = state.view === 'edit' ? 'view' : 'edit';
      render();
    }));
  }
  root.appendChild(bar(title, d ? '更新于 ' + stamp(d.at || Date.now()) : (db.data.docs || []).length + ' 篇文档', actions));
  var b = body();
  if (!d) {
    b.appendChild(el('div', 'empty', '还没有文档'));
    var add = btn('新建文档', 'pri', newDoc);
    add.style.width = '100%';
    b.appendChild(add);
    root.appendChild(b);
    return;
  }
  if (state.view === 'edit') {
    var ti = el('input', 'input');
    ti.value = d.title;
    ti.placeholder = '标题';
    ti.style.marginBottom = '8px';
    ti.addEventListener('input', function () {
      d.title = ti.value || '未命名文档';
      saveSoon();
    });
    b.appendChild(ti);
    var ta = el('textarea', 'mono');
    ta.style.cssText = 'width:100%;height:calc(100vh - 220px);resize:none;background:rgba(0,0,0,0.25);border:1px solid rgba(255,255,255,0.09);border-radius:12px;color:#dbe4ee;font-size:13px;line-height:1.7;padding:12px;outline:none';
    ta.value = d.body || '';
    ta.addEventListener('input', function () {
      d.body = ta.value;
      saveSoon();
    });
    b.appendChild(ta);
  } else {
    var view = el('div', 'md');
    view.innerHTML = md(d.body || '');
    view.style.cssText = 'padding:2px 2px 20px';
    b.appendChild(view);
  }
  var tools = el('div');
  tools.style.cssText = 'display:flex;gap:8px;margin-top:10px';
  tools.appendChild(btn('新建', 'sec', newDoc));
  tools.appendChild(btn('删除', 'danger', function () {
    var sheet = el('div', 'sheet on');
    var panel = el('div', 'panel');
    panel.appendChild(el('h1', null, '删除这篇文档'));
    panel.appendChild(el('div', 'muted', '「' + d.title + '」删除后不可恢复。'));
    var row = el('div');
    row.style.cssText = 'display:flex;gap:8px;margin-top:16px';
    var no = btn('取消', 'ghost', function () {
      sheet.remove();
    });
    no.style.flex = '1 1 auto';
    var yes = btn('删除', 'danger', function () {
      sheet.remove();
      removeDoc(d.id);
    });
    yes.style.flex = '1 1 auto';
    row.appendChild(no);
    row.appendChild(yes);
    panel.appendChild(row);
    sheet.appendChild(panel);
    document.body.appendChild(sheet);
  }));
  b.appendChild(tools);
  b.appendChild(el('div', 'faint', '文档列表'));
  var card = el('div', 'card flat');
  (db.data.docs || []).forEach(function (doc) {
    var row = el('div', 'row');
    var g = el('div', 'grow');
    g.appendChild(el('div', 't', doc.title));
    g.appendChild(el('div', 's', (doc.body || '').replace(/\s+/g, ' ').slice(0, 40) + ' · ' + stamp(doc.at || Date.now())));
    row.appendChild(g);
    if (doc.id === db.data.cur) {
      var on = el('div', 'accent');
      on.style.fontSize = '11px';
      on.textContent = '当前';
      row.appendChild(on);
    }
    row.addEventListener('click', function () {
      db.data.cur = doc.id;
      db.saveSoon();
      state.view = 'view';
      render();
    });
    card.appendChild(row);
  });
  b.appendChild(card);
  root.appendChild(b);
}

function boot() {
  render();
}

db.load().then(function () {
  var docs = db.data.docs || [];
  if (!docs.length) {
    docs.push({
      id: 'd0',
      title: '使用说明',
      body: '# 使用说明\n\n- **编辑**：左上角切换编辑与预览\n- **自动保存**：输入即保存，退出后回来内容还在\n- **列表**：下方可切换多篇文档\n\n> 支持标题、列表、引用、代码块与表格。\n\n```\n代码块示例\n```\n',
      at: Date.now()
    });
    db.data.docs = docs;
    db.data.cur = docs[0].id;
    db.saveSoon();
  }
  if (!db.data.cur || !cur()) db.data.cur = (db.data.docs || [])[0].id;
  render();
});
