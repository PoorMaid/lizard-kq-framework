import { el, on } from '../kit/dom.js';
import { buildSheet, openSheet, closeSheet, toast, promptSheet, confirmSheet, menu } from '../kit/sheet.js';
import { repo, money, cats, catOf } from '../services/repo.js';
import * as kq from '../kit/kq.js';

export function openMenu(ym, onChange) {
  menu('更多', [
    { label: '设置月度预算', value: 'budget' },
    { label: '导出本月 CSV', value: 'csv' },
    { label: '导出全部 CSV', value: 'csvall' },
    { label: '复制本月摘要', value: 'copy' },
    { label: '清空本月记录', value: 'clear', danger: true }
  ]).then(function (v) {
    if (v === 'budget') setBudget(onChange);
    if (v === 'csv') exportCsv(ym, false);
    if (v === 'csvall') exportCsv(ym, true);
    if (v === 'copy') copySummary(ym);
    if (v === 'clear') clearMonth(ym, onChange);
  });
}

async function setBudget(onChange) {
  var cur = Number(repo.cfg.get('budget', 0)) || 0;
  var v = await promptSheet({
    title: '月度预算',
    label: '每月支出上限（元），填 0 关闭提醒',
    value: cur ? String(cur / 100) : '',
    type: 'text',
    placeholder: '例如 3000',
    ok: '保存'
  });
  if (v == null) return;
  var n = Math.round(parseFloat(String(v).replace(/[^\d.]/g, '')) * 100);
  if (!isFinite(n) || n < 0) return toast('数字不对');
  repo.cfg.set('budget', n);
  onChange();
  toast(n ? '预算设为 ' + money(n) : '已关闭预算');
}

async function copySummary(ym) {
  var list = repo.month(ym);
  var t = repo.totals(list);
  var lines = ['记账 ' + ym.slice(0, 4) + '-' + ym.slice(4, 6), '支出 ' + money(t.out), '收入 ' + money(t.inc), '结余 ' + money(t.net)];
  repo.byCat(list, 'out').forEach(function (c) {
    lines.push(c.name + ' ' + money(c.value));
  });
  try {
    await kq.clipSet(lines.join('\n'));
    toast('摘要已复制');
  } catch (e) {
    toast(kq.errText(e));
  }
}

function csvOf(list) {
  var rows = [['日期', '类型', '分类', '金额', '备注']];
  list.slice().sort(function (a, b) {
    return a.at - b.at;
  }).forEach(function (r) {
    var d = new Date(r.at);
    rows.push([
      d.getFullYear() + '-' + pad(d.getMonth() + 1) + '-' + pad(d.getDate()) + ' ' + pad(d.getHours()) + ':' + pad(d.getMinutes()),
      r.type === 'in' ? '收入' : '支出',
      catOf(r.type, r.cat).name,
      (r.amount / 100).toFixed(2),
      r.note || ''
    ]);
  });
  return '\ufeff' + rows.map(function (r) {
    return r.map(function (x) {
      var s = String(x == null ? '' : x);
      return /[",\n]/.test(s) ? '"' + s.replace(/"/g, '""') + '"' : s;
    }).join(',');
  }).join('\r\n');
}

function pad(n) {
  return n < 10 ? '0' + n : '' + n;
}

async function exportCsv(ym, all) {
  var list = all ? repo.all() : repo.month(ym);
  if (!list.length) return toast('没有可导出的记录');
  var name = 'ledger-' + (all ? 'all' : ym) + '.csv';
  var text = csvOf(list);
  var dir = 'Download/记账';
  var saved = await kq.exportTextSafe(dir, name, text);
  await kq.clipSet(saved.where);
  toast('已导出 ' + list.length + ' 条到 ' + saved.where + '，路径已复制');
}

async function clearMonth(ym, onChange) {
  var list = repo.month(ym);
  if (!list.length) return toast('本月没有记录');
  var yes = await confirmSheet({ title: '清空本月记录？', text: '将删除 ' + list.length + ' 条记录，不能恢复。建议先导出 CSV。', ok: '清空', danger: true });
  if (!yes) return;
  var ids = {};
  list.forEach(function (x) {
    ids[x.id] = 1;
  });
  repo.store.data.list = repo.all().filter(function (x) {
    return !ids[x.id];
  });
  repo.store.saveSoon();
  onChange();
  toast('已清空 ' + list.length + ' 条');
}

export function categorySheet(onPick) {
  var node = buildSheet();
  var body = node.querySelector('.kq-sheet-body');
  body.appendChild(el('div', 'kq-confirm-title', '选择分类'));
  ['out', 'in'].forEach(function (type) {
    body.appendChild(el('div', 'kq-field-label', type === 'out' ? '支出' : '收入'));
    var box = el('div');
    box.style.display = 'flex';
    box.style.flexWrap = 'wrap';
    cats(type).forEach(function (c) {
      var b = el('button', 'kq-chip', c.name);
      b.type = 'button';
      on(b, 'click', function () {
        closeSheet(node);
        setTimeout(function () {
          if (node.parentNode) node.parentNode.removeChild(node);
        }, 220);
        onPick(type, c.key);
      });
      box.appendChild(b);
    });
    body.appendChild(box);
  });
  openSheet(node);
}
