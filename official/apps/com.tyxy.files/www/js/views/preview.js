import { el } from '../kit/dom.js';
import { buildSheet, sheetBody, openSheet, closeSheet, toast } from '../kit/sheet.js';
import { fmtSize, fmtFullTime } from '../kit/fmt.js';
import * as kq from '../kit/kq.js';
import { readText, readImage, TYPE } from '../services/fs.js';

export async function openText(item) {
  var node = buildSheet('kq-pv');
  var body = sheetBody(node);
  body.appendChild(el('div', 'kq-confirm-title', item.name));
  var info = el('div', 'kq-hint', '读取中…');
  body.appendChild(info);
  openSheet(node);
  try {
    var r = await readText(item.path, 65536);
    info.textContent = fmtSize(r.total) + (r.truncated ? ' · 仅显示前 64KB' : ' · 全文');
    var pre = el('div', 'pv', r.text || '(空文件)');
    body.appendChild(pre);
    var row = el('div', 'kq-confirm-row');
    var b1 = el('button', 'kq-btn ghost', '复制全文');
    b1.type = 'button';
    b1.onclick = function () {
      kq.clipSet(r.text).then(function () {
        toast('已复制');
      });
    };
    var b2 = el('button', 'kq-btn', '关闭');
    b2.type = 'button';
    b2.onclick = function () {
      closeSheet(node);
      setTimeout(function () {
        if (node.parentNode) node.parentNode.removeChild(node);
      }, 240);
    };
    row.appendChild(b1);
    row.appendChild(b2);
    body.appendChild(row);
  } catch (e) {
    info.textContent = kq.errText(e);
  }
}

export async function openImage(item) {
  var node = buildSheet('kq-pv');
  var body = sheetBody(node);
  body.appendChild(el('div', 'kq-confirm-title', item.name));
  var info = el('div', 'kq-hint', '解码中…');
  body.appendChild(info);
  openSheet(node);
  try {
    var url = await readImage(item.path);
    var img = el('img', 'pv-img');
    img.src = url;
    body.appendChild(img);
    info.textContent = fmtSize(item.size) + ' · ' + fmtFullTime(item.time);
  } catch (e) {
    info.textContent = kq.errText(e);
  }
}

export function openMeta(item, actions) {
  var node = buildSheet('kq-meta');
  var body = sheetBody(node);
  body.appendChild(el('div', 'kq-confirm-title', item.name));
  var t = TYPE[item.type] || TYPE.other;
  line(body, '类型', t.name);
  line(body, '大小', item.dir ? '—' : fmtSize(item.size));
  line(body, '修改时间', fmtFullTime(item.time));
  line(body, '所在目录', item.path);
  body.appendChild(el('div', 'kq-hint', '共享存储内的路径，其它应用可直接引用。'));
  var row = el('div', 'kq-confirm-row');
  var copy = el('button', 'kq-btn ghost', '复制路径');
  copy.type = 'button';
  copy.onclick = function () {
    kq.clipSet(item.path).then(function () {
      toast('路径已复制');
    });
  };
  row.appendChild(copy);
  var close = el('button', 'kq-btn', '关闭');
  close.type = 'button';
  close.onclick = function () {
    closeSheet(node);
    setTimeout(function () {
      if (node.parentNode) node.parentNode.removeChild(node);
    }, 240);
  };
  row.appendChild(close);
  body.appendChild(row);
  openSheet(node);
}

function line(body, k, v) {
  var r = el('div', 'meta-line');
  r.appendChild(el('span', 'meta-k', k));
  r.appendChild(el('span', 'meta-v', v));
  body.appendChild(r);
}
