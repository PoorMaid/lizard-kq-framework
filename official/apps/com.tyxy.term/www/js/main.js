import { $, el, clear, on } from './kit/dom.js';
import * as kq from './kit/kq.js';
import { toast } from './kit/sheet.js';
import { bootApp } from './kit/boot.js';
import { QUICK } from './services/term.js';

var hist = [];
var hi = -1;
var busy = false;

async function boot() {
  bind();
  bootBanner();
}

function bind() {
  on($('#run'), 'click', submit);
  on($('#cmd'), 'keydown', function (e) {
    if (e.key === 'Enter') submit();
  });
  on($('#prev'), 'click', function () {
    if (!hist.length) return;
    hi = Math.max(0, hi - 1);
    $('#cmd').value = hist[hi] || '';
  });
  on($('#clear'), 'click', function () {
    $('#out').textContent = '';
  });
  on($('#copy'), 'click', function () {
    var text = $('#out').textContent;
    if (!text) { toast('暂无输出'); return; }
    kq.clipSet(text).then(function () {
      toast('输出已复制');
    }).catch(function () {
      toast('复制失败');
    });
  });
  on($('#via'), 'change', function () {
    $('#status').textContent = '身份 · ' + this.value;
  });
  var chips = $('#chips');
  QUICK.forEach(function (q) {
    var c = el('button', 'kq-chip', q[0]);
    c.type = 'button';
    on(c, 'click', function () {
      $('#cmd').value = q[1];
      submit();
    });
    chips.appendChild(c);
  });
}

function bootBanner() {
  line('蜥蜴快程序 · 终端 v1.0', '#8fa0b5');
  line('可用身份：auto（自动挑最高权限）/ app / shizuku / root', '#8fa0b5');
  line('提示：先在权限中心给终端开启命令权限，否则会提示未授权。', '#8fa0b5');
}

function line(text, color) {
  var out = $('#out');
  var span = el('span', '', text + '\n');
  if (color) span.style.color = color;
  out.appendChild(span);
  out.scrollTop = out.scrollHeight;
}

function prompt(via) {
  return '[' + (via || 'app') + '] $ ';
}

function submit() {
  var c = $('#cmd').value.trim();
  if (!c) return;
  hist.push(c);
  hi = hist.length;
  $('#cmd').value = '';
  run(c, $('#via').value);
}

async function run(cmd, via) {
  if (busy) return;
  busy = true;
  $('#run').disabled = true;
  line(prompt(via === 'auto' ? 'auto' : via) + cmd, '#7fe6c4');
  try {
    var r = await kq.call('shell.exec', { cmd: cmd, via: via, timeout: 20000 });
    if (r.out) line(String(r.out).replace(/\s+$/, ''));
    if (r.err) line(String(r.err).replace(/\s+$/, ''), '#ff9db0');
    $('#meta').textContent = '退出码 ' + r.code + ' · ' + (r.via || via);
    $('#status').textContent = '就绪 · ' + (r.via || via) + ' 身份';
  } catch (e) {
    line('错误：' + (kq.errText(e) || '执行失败'), '#ff9db0');
    line('提示：sudo/root 命令需要在特权通道里授权，Shizuku 需要先启动服务。', '#ffc07a');
    $('#status').textContent = '执行失败';
  } finally {
    busy = false;
    $('#run').disabled = false;
  }
}

bootApp(boot);
