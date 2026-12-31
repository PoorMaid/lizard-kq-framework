import { el, on } from '../kit/dom.js';
import { toast, openSheet, closeSheet, buildSheet, confirmSheet, promptSheet, menu } from '../kit/sheet.js';
import { field, input, seg } from '../kit/ui.js';
import { backup, listBackups, importBackup, replaceAll, changePass, saveMeta, items } from '../services/vault.js';
import { fmtSize, fmtTime } from '../kit/fmt.js';

var LOCKS = [
  { v: 0, label: '立刻' },
  { v: 60, label: '1 分钟' },
  { v: 300, label: '5 分钟' },
  { v: 1800, label: '30 分钟' },
  { v: -1, label: '不自动' }
];

export function openSettings(ctx) {
  var node = buildSheet();
  var body = node.querySelector('.kq-sheet-body');
  body.appendChild(el('div', 'kq-confirm-title', '设置'));
  var meta = ctx.meta();
  var wrap = el('div');
  body.appendChild(wrap);

  var lockLabel = el('div', 'kq-field-label', '离开程序后自动上锁');
  wrap.appendChild(lockLabel);
  var segNode = el('div', 'kq-seg');
  wrap.appendChild(segNode);
  seg(segNode, LOCKS.map(function (x) {
    return { value: String(x.v), label: x.label };
  }), String(meta.lock == null ? 60 : meta.lock), async function (v) {
    await saveMeta({ lock: Number(v) });
    ctx.updateLock();
    toast('已设为 ' + (Number(v) < 0 ? '不自动上锁' : (Number(v) === 0 ? '离开立刻上锁' : '离开 ' + labelOf(Number(v)) + ' 上锁')));
  });

  var row = el('div', 'kq-switch-row');
  row.innerHTML = '<div class="kq-row-mid"><div class="kq-row-title">复制密码后清空剪贴板</div><div class="kq-row-sub">30 秒后若剪贴板还是这条密码，自动清掉</div></div>';
  var sw = el('button', 'kq-switch' + (ctx.cfg.get('clearClip', true) ? ' on' : ''));
  sw.type = 'button';
  on(sw, 'click', function () {
    var next = !ctx.cfg.get('clearClip', true);
    ctx.cfg.set('clearClip', next);
    sw.classList.toggle('on', next);
  });
  row.appendChild(sw);
  wrap.appendChild(row);

  var acts = el('div');
  acts.style.marginTop = '14px';
  wrap.appendChild(acts);
  acts.appendChild(actionRow('修改主密码', '重新用新密码加密全部数据', function () {
    changePassSheet(ctx, node);
  }));
  acts.appendChild(actionRow('导出加密备份', '导出仍经主密码加密，可直接存网盘', async function () {
    try {
      var r = await backup();
      toast('已导出到 ' + r.where);
    } catch (e) {
      toast('导出失败：' + (e && e.message ? e.message : '未知'));
    }
  }));
  acts.appendChild(actionRow('从备份恢复', '会先校验备份的主密码，再覆盖本机', function () {
    restoreSheet(ctx, node);
  }));
  acts.appendChild(actionRow('清空全部数据', '不可恢复，请先导出备份', async function () {
    var ok = await confirmSheet({ title: '清空所有条目？', text: '本机全部账号密码会被删除，且无法撤销。', ok: '继续', danger: true });
    if (!ok) return;
    var word = await promptSheet({ title: '再确认一次', label: '输入「删除」两个字', placeholder: '删除', ok: '清空' });
    if (word !== '删除') return toast('已取消');
    ctx.wipe();
  }));

  var info = el('div');
  info.style.marginTop = '16px';
  info.appendChild(el('div', 'kq-field-label', '加密信息'));
  info.appendChild(infoLine('加密方式', ctx.cryptoNote()));
  info.appendChild(infoLine('条目数量', items().length + ' 条'));
  info.appendChild(infoLine('创建时间', meta.created ? fmtTime(meta.created) : '—'));
  var warn = el('div', 'kq-hint', '主密码无法找回。忘记主密码时，只能清空数据重新开始，导出的备份也一样。');
  warn.style.marginTop = '10px';
  info.appendChild(warn);
  wrap.appendChild(info);

  var footer = el('div', 'kq-confirm-row');
  var close = el('button', 'btn', '完成');
  close.type = 'button';
  on(close, 'click', function () {
    closeSheet(node);
    setTimeout(function () {
      if (node.parentNode) node.parentNode.removeChild(node);
    }, 240);
  });
  footer.appendChild(close);
  wrap.appendChild(footer);

  openSheet(node);
  on(node, 'click', function (e) {
    if (e.target === node) closeSheet(node);
  });
}

function labelOf(v) {
  for (var i = 0; i < LOCKS.length; i++) if (LOCKS[i].v === v) return LOCKS[i].label;
  return v + ' 秒';
}

function infoLine(k, v) {
  var l = el('div', 'info-line');
  l.appendChild(el('span', '', k));
  l.appendChild(el('span', '', v));
  return l;
}

function actionRow(title, sub, onClick) {
  var r = el('div', 'kq-switch-row');
  var mid = el('div', 'kq-row-mid');
  mid.appendChild(el('div', 'kq-row-title', title));
  mid.appendChild(el('div', 'kq-row-sub', sub));
  r.appendChild(mid);
  var go = el('div', 'kq-row-right', '›');
  r.appendChild(go);
  on(r, 'click', onClick);
  return r;
}

function changePassSheet(ctx, parent) {
  var node = buildSheet();
  var body = node.querySelector('.kq-sheet-body');
  body.appendChild(el('div', 'kq-confirm-title', '修改主密码'));
  var w = el('div');
  body.appendChild(w);
  var a = input({ type: 'password', placeholder: '新主密码（至少 6 位）' });
  var b = input({ type: 'password', placeholder: '再输一次' });
  field(w, '新密码', a);
  field(w, '确认', b);
  w.appendChild(el('div', 'kq-hint', '修改后会立刻用新密码重新加密，旧密码立即失效。'));
  var row = el('div', 'kq-confirm-row');
  var no = el('button', 'btn ghost', '取消');
  no.type = 'button';
  on(no, 'click', function () {
    closeSheet(node);
    setTimeout(function () {
      if (node.parentNode) node.parentNode.removeChild(node);
    }, 240);
  });
  var yes = el('button', 'btn', '确认修改');
  yes.type = 'button';
  on(yes, 'click', async function () {
    if ((a.value || '').length < 6) return toast('至少 6 位');
    if (a.value !== b.value) return toast('两次输入不一致');
    yes.disabled = true;
    yes.textContent = '加密中…';
    try {
      await changePass(a.value);
      toast('主密码已更新');
      closeSheet(node);
      setTimeout(function () {
        if (node.parentNode) node.parentNode.removeChild(node);
      }, 240);
    } catch (e) {
      yes.disabled = false;
      yes.textContent = '确认修改';
      toast('失败：' + (e && e.message ? e.message : '未知'));
    }
  });
  row.appendChild(no);
  row.appendChild(yes);
  w.appendChild(row);
  openSheet(node);
}

async function restoreSheet(ctx, parent) {
  var list = await listBackups();
  var node = buildSheet();
  var body = node.querySelector('.kq-sheet-body');
  body.appendChild(el('div', 'kq-confirm-title', '从备份恢复'));
  if (!list.length) {
    body.appendChild(el('div', 'kq-hint', '共享存储的 Download/密码本 里没有找到 .kqv 备份。先把备份文件放进去，或改用程序私有目录中的备份。'));
  } else {
    body.appendChild(el('div', 'kq-hint', '选择一个备份，输入那个备份当时的主密码。恢复会覆盖本机现有全部条目。'));
    list.forEach(function (f) {
      var r = el('div', 'item');
      r.appendChild(el('div', 'item-ic', '⇩'));
      var mid = el('div', 'item-mid');
      mid.appendChild(el('div', 'item-t', f.name));
      mid.appendChild(el('div', 'item-s', fmtSize(f.size) + ' · ' + fmtTime(f.time)));
      r.appendChild(mid);
      on(r, 'click', async function () {
        closeSheet(node);
        setTimeout(function () {
          if (node.parentNode) node.parentNode.removeChild(node);
        }, 240);
        var pass = await promptSheet({ title: '备份主密码', label: '这个备份当时的主密码', type: 'password', ok: '校验并恢复' });
        if (!pass) return;
        try {
          var r2 = await importBackup(f.name, f.where, pass);
          var ok = await confirmSheet({
            title: '用备份覆盖本机？',
            text: '备份共 ' + r2.data.items.length + ' 条，本机当前 ' + items().length + ' 条。覆盖后本机原数据不可恢复。',
            ok: '覆盖恢复',
            danger: true
          });
          if (!ok) return;
          await replaceAll(r2.data);
          toast('已恢复 ' + r2.data.items.length + ' 条');
          ctx.refresh();
          closeSheet(parent);
        } catch (e) {
          toast(e && e.message ? e.message : '恢复失败');
        }
      });
      body.appendChild(r);
    });
  }
  var row = el('div', 'kq-confirm-row');
  var close = el('button', 'btn ghost', '关闭');
  close.type = 'button';
  on(close, 'click', function () {
    closeSheet(node);
    setTimeout(function () {
      if (node.parentNode) node.parentNode.removeChild(node);
    }, 240);
  });
  row.appendChild(close);
  body.appendChild(row);
  openSheet(node);
}
