import { el, on } from '../kit/dom.js';
import { toast } from '../kit/sheet.js';
import * as kq from '../kit/kq.js';
import { batch, summaryText, levelOf } from '../services/probe.js';

export function render(host, api) {
  var conc = Number(api.prefs.get('conc', 3)) || 3;
  var running = false;
  var stopFlag = false;
  var results = [];

  var card = el('div', 'p-card');
  var ta = el('textarea', 'kq-input area');
  ta.placeholder = '每行一个地址，例如\nexample.com\nhttps://example.com/api';
  ta.value = String(api.prefs.get('batch', '') || '');
  card.appendChild(ta);

  var crow = el('div', 'p-mrow');
  [2, 3, 5].forEach(function (n) {
    var b = el('button', 'p-m' + (conc === n ? ' on' : ''), '并发 ' + n);
    b.type = 'button';
    on(b, 'click', function () {
      conc = n;
      crow.querySelectorAll('.p-m').forEach(function (x) {
        x.classList.toggle('on', x === b);
      });
      api.prefs.set('conc', n);
    });
    crow.appendChild(b);
  });
  card.appendChild(crow);

  var run = el('button', 'kq-btn wide p-run', '开始批量探测');
  run.type = 'button';
  card.appendChild(run);
  host.appendChild(card);

  var stat = el('div', 'b-stat');
  host.appendChild(stat);
  var list = el('div', 'b-list');
  host.appendChild(list);

  var exportBtn = el('button', 'kq-btn ghost wide', '导出本次结果');
  exportBtn.type = 'button';
  exportBtn.style.marginTop = '12px';
  host.appendChild(exportBtn);

  function paintStat(done, total, okN) {
    stat.textContent = '';
    if (!total) return;
    stat.appendChild(el('span', 'b-s', '进度 ' + done + ' / ' + total));
    stat.appendChild(el('span', 'b-s good', '正常 ' + okN));
    stat.appendChild(el('span', 'b-s bad', '异常 ' + (done - okN)));
  }

  async function start() {
    if (running) {
      stopFlag = true;
      run.textContent = '正在停止…';
      return;
    }
    var urls = String(ta.value || '').split('\n').map(function (x) {
      return x.trim();
    }).filter(function (x) {
      return x && !x.startsWith('#');
    });
    if (!urls.length) {
      toast('每行填一个地址');
      return;
    }
    api.prefs.set('batch', ta.value);
    running = true;
    stopFlag = false;
    results = [];
    list.textContent = '';
    run.textContent = '停止';
    var okN = 0;
    paintStat(0, urls.length, 0);
    await batch(urls, conc, function (r, done, total) {
      if (r.ok && r.code < 400) okN++;
      paintStat(done, total, okN);
      results.push(r);
      var row = el('div', 'b-row ' + levelOf(r));
      var left = el('div', 'b-left');
      left.appendChild(el('span', 'b-code ' + (r.ok && r.code < 400 ? 'good' : r.ok && r.code < 500 ? 'warn' : 'bad'), r.ok ? String(r.code) : '×'));
      left.appendChild(el('span', 'b-url', r.url));
      row.appendChild(left);
      row.appendChild(el('span', 'b-ms', r.ms + 'ms'));
      list.appendChild(row);
      if (r.ok) {
        kq.vibrate(6).catch(function () {});
      }
    }, function () {
      return stopFlag;
    });
    running = false;
    run.textContent = '开始批量探测';
    if (stopFlag) toast('已停止，完成 ' + results.length + ' 条');
  }

  on(run, 'click', start);

  on(exportBtn, 'click', async function () {
    if (!results.length) {
      toast('先跑一轮批量探测');
      return;
    }
    var text = summaryText(results);
    var dir = 'Download/网络探测';
    var d = new Date();
    function p(n) {
      return n < 10 ? '0' + n : '' + n;
    }
    var name = '探测-' + d.getFullYear() + p(d.getMonth() + 1) + p(d.getDate()) + '-' + p(d.getHours()) + p(d.getMinutes()) + '.txt';
    try {
      var saved = await kq.exportTextSafe(dir, name, text);
      toast('已导出到 ' + saved.where);
    } catch (e) {
      kq.clipSet(text).then(function () {
        toast('目录不可写，结果已复制到剪贴板');
      }).catch(function () {
        toast('导出失败：' + kq.errText(e));
      });
    }
  });
}
