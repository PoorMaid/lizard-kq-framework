import { el, clear, on, press } from '../kit/dom.js';
import { esc, fmtTime, truncate } from '../kit/fmt.js';
import * as kq from '../kit/kq.js';
import { menu, toast, confirmSheet } from '../kit/sheet.js';
import { repo } from '../services/repo.js';

function typeOf(t) {
  var s = String(t || '').trim();
  if (/^https?:\/\/\S+$/i.test(s)) return { key: 'link', label: '链接' };
  if (/^[\d\s+\-().]{5,}$/.test(s)) return { key: 'num', label: '数字' };
  if (/^[\w.+-]+@[\w-]+\.[\w.]+$/.test(s)) return { key: 'mail', label: '邮箱' };
  if (s.indexOf('\n') >= 0) return { key: 'text', label: '多行' };
  return { key: 'text', label: '文本' };
}

export function filtered(state) {
  var list = repo.sorted();
  var q = (state.q || '').toLowerCase();
  return list.filter(function (x) {
    if (state.kind === 'pin' && !x.pin) return false;
    if (state.kind === 'link' && typeOf(x.text).key !== 'link') return false;
    if (state.kind === 'text' && typeOf(x.text).key !== 'text') return false;
    if (state.kind === 'num' && typeOf(x.text).key !== 'num') return false;
    if (q && x.text.toLowerCase().indexOf(q) < 0) return false;
    return true;
  });
}

export function render(host, state, actions) {
  clear(host);
  var list = filtered(state);
  if (!list.length) {
    var e = el('div', 'empty-tip');
    e.innerHTML = state.q || state.kind !== 'all'
      ? '没有匹配的记录<br>换个关键词或切回「全部」'
      : '复制任意文字后回到这里<br>会自动出现第一条记录<br><br>也可以点右上「读剪贴板」立刻抓一次';
    host.appendChild(e);
    return;
  }
  list.forEach(function (item) {
    var t = typeOf(item.text);
    var card = el('div', 'clip' + (item.pin ? ' pin' : '') + (item.id === state.lastId ? ' clip-new' : '') + (t.key === 'text' ? '' : ' mono'));
    var preview = item.text.length > 420 ? truncate(item.text, 420) : item.text;
    card.innerHTML = '<div class="clip-text">' + esc(preview) + '</div>' +
      '<div class="clip-foot"><span>' + t.label + ' · ' + item.text.length + ' 字</span><span class="grow"></span>' +
      '<span>' + esc(fmtTime(item.at)) + '</span></div>';
    var bar = el('div', 'clip-foot');
    bar.style.marginTop = '6px';
    var bCopy = el('button', 'clip-act', '回贴');
    var bPin = el('button', 'clip-act' + (item.pin ? ' on' : ''), item.pin ? '已置顶' : '置顶');
    var bDel = el('button', 'clip-act', '删除');
    bCopy.type = bPin.type = bDel.type = 'button';
    on(bCopy, 'click', function (ev) {
      ev.stopPropagation();
      actions.copy(item);
    });
    on(bPin, 'click', function (ev) {
      ev.stopPropagation();
      actions.pin(item);
    });
    on(bDel, 'click', function (ev) {
      ev.stopPropagation();
      actions.remove(item);
    });
    bar.appendChild(bCopy);
    bar.appendChild(bPin);
    bar.appendChild(bDel);
    card.appendChild(bar);
    on(card, 'click', function () {
      actions.copy(item);
    });
    press(card, 480, function () {
      kq.vibrate(20);
      menu('这条记录', [
        { label: '复制到剪贴板', value: 'copy' },
        { label: item.pin ? '取消置顶' : '置顶', value: 'pin' },
        { label: '只复制第一行', value: 'line' },
        { label: '发送到「速记」', value: 'note' },
        { label: '查看全文', value: 'view' },
        { label: '删除', value: 'del', danger: true }
      ]).then(function (v) {
        if (v === 'copy') actions.copy(item);
        if (v === 'pin') actions.pin(item);
        if (v === 'line') actions.copy({ text: item.text.split('\n')[0] });
        if (v === 'note') {
          kq.link('com.tyxy.note', { text: String(item.text || '') }).then(function () {
            toast('已发送到速记');
          }).catch(function (e) {
            toast(kq.errText(e) || '发送失败');
          });
        }
        if (v === 'view') actions.view(item);
        if (v === 'del') actions.remove(item);
      });
    });
    host.appendChild(card);
  });
  var more = el('div', 'kq-hint');
  more.style.textAlign = 'center';
  more.textContent = '已显示 ' + list.length + ' 条 · 长按单条可看全文';
  host.appendChild(more);
}

export { typeOf };
