import { $, $$, el, clear, on } from './kit/dom.js';
import { fmtSize, fmtTime, baseName, dirName, joinPath } from './kit/fmt.js';
import * as kq from './kit/kq.js';
import { settings } from './kit/store.js';
import { menu, confirmSheet, promptSheet, buildSheet, sheetBody, openSheet, closeSheet, toast } from './kit/sheet.js';
import { list, sortItems, statOf, parentOf, makeDir, rename, remove, canText, canImage, search, TYPE } from './services/fs.js';
import * as listView from './views/list.js';
import * as preview from './views/preview.js';
import { bootApp } from './kit/boot.js';

var prefs = settings('files.json', { sort: 'name', desc: false, recent: [] });
var st = { path: '', items: [], sel: null, busy: false, search: null, token: 0, perms: {} };

var ROOTS = [
  { name: '相机', icon: '📷', path: 'DCIM/Camera' },
  { name: '下载', icon: '⬇', path: 'Download' },
  { name: '图片', icon: '🖼', path: 'Pictures' },
  { name: '文档', icon: '📄', path: 'Documents' },
  { name: '影片', icon: '🎬', path: 'Movies' },
  { name: '音乐', icon: '🎵', path: 'Music' }
];

async function boot() {
  bind();
  try {
    var info = await kq.info();
    st.perms = kq.permMap(info);
  } catch (e) {
    st.perms = {};
  }
  await go('');
}

function bind() {
  on($('#btnBack'), 'click', function () {
    if (st.search) {
      st.search = null;
      paint();
      return;
    }
    if (!st.path) {
      toast('已经在共享存储根目录');
      return;
    }
    go(parentOf(st.path));
  });
  on($('#btnSel'), 'click', function () {
    if (st.search) return;
    if (st.sel) {
      st.sel = null;
    } else {
      st.sel = new Set();
    }
    paint();
  });
  on($('#btnMore'), 'click', function () {
    menu('更多', [
      { label: '搜索文件名', value: 'search' },
      { label: '新建文件夹', value: 'mkdir' },
      { label: '排序方式', value: 'sort' },
      { label: '刷新', value: 'reload' },
      { label: '权限状态', value: 'perm' }
    ]).then(function (v) {
      if (v === 'search') askSearch();
      if (v === 'mkdir') askMkdir();
      if (v === 'sort') askSort();
      if (v === 'reload') go(st.path);
      if (v === 'perm') showPerm();
    });
  });
  on($('#selAll'), 'click', function () {
    if (!st.sel) return;
    if (st.sel.size === st.items.length) st.sel.clear();
    else st.items.forEach(function (x) { st.sel.add(x.path); });
    paint();
  });
  on($('#selOff'), 'click', function () {
    st.sel = null;
    paint();
  });
  on($('#selCopy'), 'click', function () {
    if (!st.sel || !st.sel.size) {
      toast('还没有选中文件');
      return;
    }
    var arr = [];
    st.items.forEach(function (x) {
      if (st.sel.has(x.path)) arr.push(x.path);
    });
    kq.clipSet(arr.join('\n')).then(function () {
      toast('已复制 ' + arr.length + ' 条路径');
    });
  });
  on($('#selDel'), 'click', function () {
    batchDelete();
  });
}

async function go(path) {
  var my = ++st.token;
  st.path = path;
  st.search = null;
  st.sel = null;
  st.busy = true;
  paint();
  try {
    var items = await list(path);
    if (my !== st.token) return;
    st.items = sortItems(items, prefs.get('sort', 'name'), !!prefs.get('desc', false));
    st.busy = false;
    paint();
  } catch (e) {
    if (my !== st.token) return;
    st.busy = false;
    st.items = [];
    paint();
    toast(kq.errText(e));
  }
}

function paint() {
  var title = $('#title');
  var sub = $('#sub');
  var host = $('#main');
  var crumb = $('#crumb');
  clear(host);
  clear(crumb);
  $('#btnSel').textContent = st.sel ? '完成' : '选';
  $('#selbar').classList.toggle('on', !!st.sel);
  if (st.sel) {
    $('#selCount').textContent = st.sel.size ? ('已选 ' + st.sel.size + ' 项') : '未选择';
  }
  if (st.search) {
    title.textContent = '搜索结果';
    sub.textContent = st.search.loading ? ('扫描中 · 已看 ' + st.search.seen + ' 项') : ('命中 ' + st.search.items.length + ' 项 · 共扫描 ' + st.search.seen + ' 项');
    crumb.appendChild(el('span', 'crumb-item on', '「' + st.search.kw + '」'));
    listView.render(host, {
      items: st.search.items,
      kw: st.search.kw,
      selMode: false,
      selected: new Set(),
      emptyTitle: st.search.loading ? '正在搜索…' : '没有找到匹配项',
      emptySub: st.search.loading ? '目录越多越慢，可随时返回' : '换个关键词，或缩小到子目录再搜',
      onOpen: openItem,
      onLong: longItem,
      onToggle: function () {}
    });
    return;
  }
  var dirNameNow = st.path ? baseName(st.path) : '内部存储';
  title.textContent = dirNameNow;
  var s = statOf(st.items);
  sub.textContent = st.busy ? '读取中…' : (s.dirs + ' 个文件夹 · ' + s.files + ' 个文件' + (s.files ? ' · ' + fmtSize(s.size) : ''));
  buildCrumb(crumb);
  if (!st.path) {
    listView.quick(host, ROOTS, function (p) {
      go(p);
    });
  }
  listView.render(host, {
    items: st.items,
    selMode: !!st.sel,
    selected: st.sel || new Set(),
    emptyTitle: st.busy ? '读取中…' : '这个目录是空的',
    emptySub: '右上角可以新建文件夹',
    onOpen: openItem,
    onLong: longItem,
    onToggle: function (it) {
      if (!st.sel) return;
      if (st.sel.has(it.path)) st.sel.delete(it.path);
      else st.sel.add(it.path);
      paint();
    }
  });
}

function buildCrumb(crumb) {
  var home = el('button', 'crumb-item' + (st.path ? '' : ' on'), '内部存储');
  home.type = 'button';
  on(home, 'click', function () {
    go('');
  });
  crumb.appendChild(home);
  if (!st.path) return;
  var parts = st.path.split('/');
  var acc = '';
  parts.forEach(function (p, i) {
    crumb.appendChild(el('span', 'crumb-sep', '/'));
    acc = acc ? acc + '/' + p : p;
    var target = acc;
    var b = el('button', 'crumb-item' + (i === parts.length - 1 ? ' on' : ''), p);
    b.type = 'button';
    on(b, 'click', function () {
      go(target);
    });
    crumb.appendChild(b);
  });
}

function openItem(it) {
  if (it.dir) {
    go(it.path);
    return;
  }
  if (canImage(it.name, it.size)) {
    preview.openImage(it);
    return;
  }
  if (canText(it.name, it.size)) {
    preview.openText(it);
    return;
  }
  longItem(it);
}

function longItem(it) {
  var items = [
    { label: '打开', value: 'open' },
    { label: '详情', value: 'meta' },
    { label: '复制路径', value: 'copy' }
  ];
  if (!it.dir) items.push({ label: '重命名', value: 'rename' });
  items.push({ label: '删除', value: 'del', danger: true });
  menu(it.name, items).then(function (v) {
    if (v === 'open') openItem(it);
    if (v === 'meta') preview.openMeta(it);
    if (v === 'copy') {
      kq.clipSet(it.path).then(function () {
        toast('路径已复制');
      });
    }
    if (v === 'rename') askRename(it);
    if (v === 'del') askDelete([it]);
  });
}

function askRename(it) {
  if (it.dir) {
    toast('目录重命名暂不支持，可新建同名目录后移动文件');
    return;
  }
  promptSheet({ title: '重命名', label: '新文件名', value: it.name, ok: '保存' }).then(function (name) {
    if (!name || name === it.name) return;
    if (!validName(name)) return;
    var target = joinPath(dirName(it.path), name);
    var dup = st.items.some(function (x) { return x.path === target; });
    if (dup) {
      toast('同目录已有同名文件');
      return;
    }
    rename(it.path, name).then(function () {
      toast('已重命名为 ' + name);
      go(st.path);
    }).catch(function (e) {
      toast(kq.errText(e));
    });
  });
}

function validName(name) {
  if (/[\\/:*?"<>|]/.test(name)) {
    toast('文件名不能包含 \\ / : * ? " < > |');
    return false;
  }
  if (name === '.' || name === '..') {
    toast('这个名字不能用');
    return false;
  }
  return true;
}

function askMkdir() {
  var def = '新建文件夹';
  promptSheet({ title: '新建文件夹', label: '文件夹名', value: def, ok: '创建' }).then(function (name) {
    if (!name) return;
    if (!validName(name)) return;
    var target = joinPath(st.path, name);
    if (st.items.some(function (x) { return x.name === name; })) {
      toast('已存在同名项');
      return;
    }
    makeDir(target).then(function () {
      toast('已创建 ' + name);
      go(st.path);
    }).catch(function (e) {
      toast(kq.errText(e));
    });
  });
}

function askSort() {
  var cur = prefs.get('sort', 'name');
  var desc = !!prefs.get('desc', false);
  menu('排序方式', [
    { label: (cur === 'name' ? '✓ ' : '') + '按名称', value: 'name' },
    { label: (cur === 'time' ? '✓ ' : '') + '按时间', value: 'time' },
    { label: (cur === 'size' ? '✓ ' : '') + '按大小', value: 'size' },
    { label: (cur === 'type' ? '✓ ' : '') + '按类型', value: 'type' },
    { label: desc ? '当前：降序（点一下切升序）' : '当前：升序（点一下切降序）', value: 'flip' }
  ]).then(function (v) {
    if (!v) return;
    if (v === 'flip') prefs.set('desc', !desc);
    else {
      prefs.set('sort', v);
      prefs.set('desc', v === 'time');
    }
    st.items = sortItems(st.items, prefs.get('sort', 'name'), !!prefs.get('desc', false));
    paint();
    toast('已按' + ({ name: '名称', time: '时间', size: '大小', type: '类型' }[prefs.get('sort')]) + (prefs.get('desc') ? '降序' : '升序') + '排列');
  });
}

async function askSearch() {
  var kw = await promptSheet({ title: '搜索文件', label: '文件名包含', value: '', ok: '开始搜索' });
  if (!kw) return;
  var token = { stop: false };
  st.search = { kw: kw.toLowerCase(), items: [], seen: 0, loading: true, token: token };
  paint();
  var step = function (seen) {
    if (st.search && st.search.token === token) {
      st.search.seen = seen;
      if (seen % 40 === 0) {
        var sub = $('#sub');
        if (sub) sub.textContent = '扫描中 · 已看 ' + seen + ' 项';
      }
    }
  };
  try {
    var r = await search(st.path, st.search.kw, { depth: 3, limit: 600, token: token, onStep: step });
    if (st.search && st.search.token === token) {
      st.search.items = r.items;
      st.search.seen = r.seen;
      st.search.loading = false;
      st.search.cut = r.cut;
      paint();
      if (r.cut) toast('结果较多，只显示前 600 项');
    }
  } catch (e) {
    toast(kq.errText(e));
    st.search = null;
    paint();
  }
}

function askDelete(items) {
  var names = items.slice(0, 4).map(function (x) { return x.name; }).join('、');
  var more = items.length > 4 ? (' 等 ' + items.length + ' 项') : '';
  var noPerm = kq.missingPerms(st.perms, ['cap.file_delete']);
  if (noPerm.length) {
    toast('没有删除权限：到框架应用详情里授予「删除文件」后重试');
    return;
  }
  confirmSheet({
    title: '删除' + (items.length > 1 ? (' ' + items.length + ' 项') : ''),
    text: names + more + '\n\n删除后无法在应用内恢复，确定继续？',
    ok: '删除',
    danger: true
  }).then(function (yes) {
    if (!yes) return;
    doDelete(items);
  });
}

async function doDelete(items) {
  var ok = 0;
  var fail = [];
  for (var i = 0; i < items.length; i++) {
    try {
      await remove(items[i].path);
      ok++;
    } catch (e) {
      fail.push(items[i].name);
    }
  }
  st.sel = null;
  await go(st.path);
  if (fail.length) toast('已删除 ' + ok + ' 项，' + fail.length + ' 项失败');
  else toast('已删除 ' + ok + ' 项');
}

function batchDelete() {
  if (!st.sel || !st.sel.size) {
    toast('还没有选中文件');
    return;
  }
  var arr = st.items.filter(function (x) { return st.sel.has(x.path); });
  askDelete(arr);
}

function showPerm() {
  var keys = [
    ['sys.storage', '读写共享存储'],
    ['cap.file_delete', '删除文件'],
    ['cap.clip_write', '复制路径']
  ];
  var node = buildSheet('kq-perm');
  var body = sheetBody(node);
  body.appendChild(el('div', 'kq-confirm-title', '权限状态'));
  keys.forEach(function (k) {
    var r = el('div', 'meta-line');
    r.appendChild(el('span', 'meta-k', k[1]));
    var got = st.perms[k[0]];
    r.appendChild(el('span', 'meta-v', got ? '已授予' : '未授予'));
    r.style.color = got ? 'var(--ok)' : 'var(--warn)';
    body.appendChild(r);
  });
  body.appendChild(el('div', 'kq-hint', '缺少权限时，到框架「应用 → 本应用 → 权限」里补授；本应用不会绕过框架直接访问系统。'));
  var row = el('div', 'kq-confirm-row');
  var b = el('button', 'kq-btn', '知道了');
  b.type = 'button';
  b.onclick = function () {
    closeSheet(node);
    setTimeout(function () {
      if (node.parentNode) node.parentNode.removeChild(node);
    }, 240);
  };
  row.appendChild(b);
  body.appendChild(row);
  openSheet(node);
}

bootApp(boot);
