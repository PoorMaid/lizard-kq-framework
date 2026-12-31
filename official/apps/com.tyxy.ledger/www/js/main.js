import { $, $$, el, on } from './kit/dom.js';
import { fmtTime } from './kit/fmt.js';
import * as kq from './kit/kq.js';
import { toast, menu } from './kit/sheet.js';
import { repo, monthKey, ymLabel, money, catOf } from './services/repo.js';
import * as listView from './views/list.js';
import * as statsView from './views/stats.js';
import * as editView from './views/edit.js';
import { bootApp } from './kit/boot.js';
import * as more from './views/more.js';

var state = { tab: 'list', ym: monthKey(Date.now()) };

async function boot() {
  bind();
  await repo.load();
  paint();
}

function bind() {
  $$('#tabs .kq-seg-item').forEach(function (b) {
    on(b, 'click', function () {
      state.tab = b.getAttribute('data-tab');
      $$('#tabs .kq-seg-item').forEach(function (x) {
        if (x === b) x.classList.add('on');
        else x.classList.remove('on');
      });
      paint();
    });
  });
  on($('#btnPrev'), 'click', function () {
    shift(-1);
  });
  on($('#btnNext'), 'click', function () {
    shift(1);
  });
  on($('#btnMore'), 'click', function () {
    more.openMenu(state.ym, paint);
  });
  var fab = el('button', 'kq-fab', '＋ 记一笔');
  fab.type = 'button';
  on(fab, 'click', function () {
    editView.open(null, function (rec) {
      repo.add(rec);
      state.ym = monthKey(rec.at);
      paint();
      toast('已记下 ' + (rec.type === 'in' ? '+' : '-') + money(rec.amount));
    });
  });
  document.body.appendChild(fab);
}

function shift(d) {
  var y = Number(state.ym.slice(0, 4));
  var m = Number(state.ym.slice(4, 6)) + d;
  if (m === 0) {
    m = 12;
    y--;
  }
  if (m === 13) {
    m = 1;
    y++;
  }
  state.ym = String(y) + (m < 10 ? '0' : '') + m;
  paint();
}

function paint() {
  var list = repo.month(state.ym);
  var t = repo.totals(list);
  $('#monthTitle').textContent = ymLabel(state.ym);
  $('#sub').textContent = list.length + ' 笔 · 支出 ' + money(t.out) + ' · 收入 ' + money(t.inc);
  var host = $('#main');
  if (state.tab === 'list') {
    listView.render(host, list, {
      open: function (rec) {
        menu(catOf(rec.type, rec.cat).name + ' ' + money(rec.amount), [
          { label: '编辑', value: 'edit' },
          { label: '复制备注', value: 'note' },
          { label: '删除', value: 'del', danger: true }
        ]).then(function (v) {
          if (v === 'edit') {
            editView.open(rec, function (next) {
              repo.update(next);
              paint();
              toast('已保存');
            });
          }
          if (v === 'note') {
            kq.clipSet(rec.note || '').then(function () {
              toast(rec.note ? '已复制' : '没有备注');
            });
          }
          if (v === 'del') {
            editView.confirmDelete(rec);
            setTimeout(paint, 600);
          }
        });
      }
    });
  } else {
    statsView.render(host, list, state.ym);
  }
}

bootApp(boot);
