import { el, clear, on } from '../kit/dom.js';
import { toast, openSheet, closeSheet, buildSheet, confirmSheet, menu } from '../kit/sheet.js';
import { field, input } from '../kit/ui.js';
import { genPassword, strength } from '../services/vault.js';

function sheet(title, bodyBuild, ctx) {
  var node = buildSheet();
  var body = node.querySelector('.kq-sheet-body');
  body.appendChild(el('div', 'kq-confirm-title', title));
  var wrap = el('div');
  body.appendChild(wrap);
  bodyBuild(wrap, node);
  openSheet(node);
  on(node, 'click', function (e) {
    if (e.target === node) closeSheet(node);
  });
  return { node: node, body: body, wrap: wrap, close: function () {
    closeSheet(node);
    setTimeout(function () {
      if (node.parentNode) node.parentNode.removeChild(node);
    }, 240);
  } };
}

export function openDetail(id, ctx) {
  var it = ctx.get(id);
  if (!it) return;
  var s = sheet(it.title || '条目', function (w) {
    if ((it.tags || []).length) {
      var tl = el('div', 'tagline');
      (it.tags || []).forEach(function (t) {
        tl.appendChild(el('span', 'pill', t));
      });
      w.appendChild(tl);
    }
    var passShown = false;
    var passVal = el('div', 'field-v mono', '••••••••');
    var pw = el('div', 'field');
    pw.appendChild(el('div', 'field-k', '密码'));
    pw.appendChild(passVal);
    var eye = el('button', 'field-act', '显示');
    eye.type = 'button';
    on(eye, 'click', function () {
      passShown = !passShown;
      passVal.textContent = passShown ? (it.pass || '（空）') : '••••••••';
      eye.textContent = passShown ? '隐藏' : '显示';
    });
    pw.appendChild(eye);
    var cp = el('button', 'field-act', '复制');
    cp.type = 'button';
    on(cp, 'click', function () {
      ctx.copy(it.pass, true);
    });
    pw.appendChild(cp);
    w.appendChild(pw);

    if (it.user) w.appendChild(rowField('账号', it.user, function () {
      ctx.copy(it.user, false);
    }));
    if (it.url) w.appendChild(rowField('网址', it.url, function () {
      ctx.copy(it.url, false);
    }));
    if (it.note) {
      var nf = el('div', 'field');
      nf.appendChild(el('div', 'field-k', '备注'));
      var nv = el('div', 'field-v', it.note);
      nv.style.whiteSpace = 'pre-wrap';
      nf.appendChild(nv);
      w.appendChild(nf);
    }
    var hint = el('div', 'kq-hint', '更新于 ' + new Date(it.upd || it.at).toLocaleString('zh-CN'));
    hint.style.margin = '10px 0 4px';
    w.appendChild(hint);

    var row = el('div', 'kq-confirm-row');
    var ed = el('button', 'btn', '编辑');
    ed.type = 'button';
    on(ed, 'click', function () {
      s.close();
      openEdit(it, ctx);
    });
    var more = el('button', 'btn ghost', '更多');
    more.type = 'button';
    on(more, 'click', function () {
      menu(it.title || '条目', [
        { label: it.fav ? '取消收藏' : '加入收藏', value: 'fav' },
        { label: '复制备注', value: 'note' },
        { label: '复制全部（标题/账号/密码/网址）', value: 'all' },
        { label: '删除条目', value: 'del', danger: true }
      ]).then(async function (v) {
        if (!v) return;
        if (v === 'fav') {
          await ctx.fav(it.id);
          s.close();
        } else if (v === 'note') {
          ctx.copy(it.note || '', false);
        } else if (v === 'all') {
          ctx.copy([it.title, it.user, it.pass, it.url, it.note].filter(Boolean).join('\n'), true);
        } else if (v === 'del') {
          var ok = await confirmSheet({ title: '删除这条记录？', text: '删除后无法恢复，除非你有加密备份。', ok: '删除', danger: true });
          if (ok) {
            await ctx.remove(it.id);
            s.close();
          }
        }
      });
    });
    row.appendChild(more);
    row.appendChild(ed);
    w.appendChild(row);
  }, ctx);
}

function rowField(k, v, onCopy) {
  var f = el('div', 'field');
  f.appendChild(el('div', 'field-k', k));
  f.appendChild(el('div', 'field-v', v));
  var b = el('button', 'field-act', '复制');
  b.type = 'button';
  on(b, 'click', onCopy);
  f.appendChild(b);
  return f;
}

export function openEdit(src, ctx) {
  var draft = src ? JSON.parse(JSON.stringify(src)) : { title: '', user: '', pass: '', url: '', note: '', tags: [], fav: false };
  var s = sheet(src ? '编辑条目' : '新建条目', function (w) {
    var t = input({ value: draft.title, placeholder: '例如 邮箱 / 微信 / 路由器管理' });
    field(w, '标题', t);
    var u = input({ value: draft.user, placeholder: '账号 / 邮箱 / 手机号' });
    field(w, '账号', u);

    var pwWrap = el('div', 'pw-line');
    var p = input({ value: draft.pass, type: 'password', placeholder: '密码' });
    p.setAttribute('autocapitalize', 'off');
    p.setAttribute('autocorrect', 'off');
    pwWrap.appendChild(p);
    var gen = el('button', 'btn small ghost', '生成');
    gen.type = 'button';
    pwWrap.appendChild(gen);
    var show = el('button', 'btn small ghost', '看');
    show.type = 'button';
    pwWrap.appendChild(show);
    var f = field(w, '密码', pwWrap);
    var bar = el('div', 'strength');
    bar.innerHTML = '<i></i>';
    w.appendChild(bar);
    var meter = bar.querySelector('i');
    var label = el('div', 'kq-hint', '');
    w.appendChild(label);

    function paintStrength() {
      var r = strength(p.value);
      var pct = [0, 22, 44, 66, 86, 100][r.score] || 0;
      meter.style.width = pct + '%';
      meter.style.background = ['#ff6b8b', '#ff6b8b', '#ffb020', '#ffd166', '#7ee787', '#37e6d0'][r.score] || '#ff6b8b';
      label.textContent = p.value ? ('强度 ' + r.text + (r.hint ? ' · ' + r.hint : '')) : '';
    }
    on(p, 'input', paintStrength);
    paintStrength();
    on(show, 'click', function () {
      p.type = p.type === 'password' ? 'text' : 'password';
      show.textContent = p.type === 'password' ? '看' : '藏';
    });
    on(gen, 'click', function () {
      genSheet(function (v) {
        p.value = v;
        draft.pass = v;
        paintStrength();
      });
    });

    var url = input({ value: draft.url, placeholder: 'https://' });
    url.setAttribute('inputmode', 'url');
    field(w, '网址', url);
    var note = input({ value: draft.note, multiline: true, placeholder: '备注、密保问题提示等' });
    field(w, '备注', note);
    var tg = input({ value: (draft.tags || []).join(' '), placeholder: '空格分隔，如 工作 邮箱' });
    field(w, '标签', tg, '用空格分开多个标签');

    var favRow = el('div', 'kq-switch-row');
    favRow.innerHTML = '<div class="kq-row-mid"><div class="kq-row-title">收藏置顶</div><div class="kq-row-sub">收藏的条目始终排在前面</div></div>';
    var sw = el('button', 'kq-switch' + (draft.fav ? ' on' : ''));
    sw.type = 'button';
    sw.innerHTML = '<i></i>';
    on(sw, 'click', function () {
      draft.fav = !draft.fav;
      if (draft.fav) sw.classList.add('on');
      else sw.classList.remove('on');
    });
    favRow.appendChild(sw);
    w.appendChild(favRow);

    var row = el('div', 'kq-confirm-row');
    var cancel = el('button', 'btn ghost', '取消');
    cancel.type = 'button';
    on(cancel, 'click', function () {
      s.close();
    });
    var save = el('button', 'btn', src ? '保存修改' : '保存');
    save.type = 'button';
    on(save, 'click', async function () {
      var title = (t.value || '').trim();
      if (!title) return toast('先填个标题');
      var rec = {
        id: draft.id,
        title: title,
        user: (u.value || '').trim(),
        pass: p.value || '',
        url: (url.value || '').trim(),
        note: (note.value || '').trim(),
        tags: (tg.value || '').split(/[\s,，]+/).filter(Boolean).slice(0, 8),
        fav: !!draft.fav,
        at: draft.at
      };
      save.disabled = true;
      try {
        await ctx.save(rec);
        s.close();
      } catch (e) {
        save.disabled = false;
        toast('保存失败：' + (e && e.message ? e.message : '未知'));
      }
    });
    row.appendChild(cancel);
    row.appendChild(save);
    w.appendChild(row);
    setTimeout(function () {
      t.focus();
    }, 260);
  }, ctx);
}

function genSheet(use) {
  var opt = { len: 16, lower: true, upper: true, digit: true, symbol: true };
  var val = genPassword(opt);
  var s = sheet('生成密码', function (w) {
    var pv = el('div', 'field-v mono');
    pv.style.fontSize = '19px';
    pv.style.padding = '10px 0';
    pv.style.wordBreak = 'break-all';
    pv.textContent = val;
    w.appendChild(pv);
    var bar = el('div', 'strength');
    bar.innerHTML = '<i></i>';
    w.appendChild(bar);
    var meter = bar.querySelector('i');

    var chips = el('div', 'kq-chips');
    w.appendChild(chips);
    [12, 16, 20, 24, 32].forEach(function (n) {
      var b = el('button', 'kq-chip' + (n === opt.len ? ' on' : ''), n + ' 位');
      b.type = 'button';
      on(b, 'click', function () {
        opt.len = n;
        Array.prototype.forEach.call(chips.children, function (x) {
          x.classList.toggle('on', x === b);
        });
        roll();
      });
      chips.appendChild(b);
    });

    var opts = el('div', 'kq-chips');
    w.appendChild(opts);
    [['upper', '大写'], ['digit', '数字'], ['symbol', '符号']].forEach(function (pair) {
      var b = el('button', 'kq-chip' + (opt[pair[0]] ? ' on' : ''), pair[1]);
      b.type = 'button';
      on(b, 'click', function () {
        opt[pair[0]] = !opt[pair[0]];
        b.classList.toggle('on', opt[pair[0]]);
        roll();
      });
      opts.appendChild(b);
    });

    function paint() {
      pv.textContent = val;
      var r = strength(val);
      meter.style.width = [0, 22, 44, 66, 86, 100][r.score] + '%';
      meter.style.background = ['#ff6b8b', '#ff6b8b', '#ffb020', '#ffd166', '#7ee787', '#37e6d0'][r.score];
    }
    function roll() {
      val = genPassword(opt);
      paint();
    }
    paint();

    var row = el('div', 'kq-confirm-row');
    var again = el('button', 'btn ghost', '换一个');
    again.type = 'button';
    on(again, 'click', roll);
    var ok = el('button', 'btn', '用这个');
    ok.type = 'button';
    on(ok, 'click', function () {
      use(val);
      s.close();
    });
    row.appendChild(again);
    row.appendChild(ok);
    w.appendChild(row);
  });
}
