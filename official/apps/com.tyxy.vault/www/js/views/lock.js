import { el, clear } from '../kit/dom.js';
import { toast } from '../kit/sheet.js';
import { isSetup, unlock, setup } from '../services/vault.js';

export function renderLock(root, onDone) {
  clear(root);
  var wrap = el('div', 'lock-wrap');
  var setupMode = !isSetup();
  wrap.appendChild(el('div', 'lock-badge', setupMode ? '✦' : '🔒'));
  wrap.appendChild(el('div', 'lock-title', setupMode ? '设置主密码' : '解锁密码本'));
  wrap.appendChild(el('div', 'lock-sub', setupMode
    ? '主密码只在设备上参与加密，不上传、不保存。忘记后只能清除全部数据重来，请记牢。'
    : '输入主密码进入。离开程序超过设定时间会自动上锁。'));

  var p1 = inputPass(setupMode ? '设置主密码（至少 6 位）' : '主密码');
  wrap.appendChild(p1);
  var p2 = null;
  if (setupMode) {
    p2 = inputPass('再输一次确认');
    wrap.appendChild(p2);
  }
  var err = el('div', 'lock-err');
  wrap.appendChild(err);
  var btn = el('button', 'btn wide', setupMode ? '创建密码本' : '解锁');
  btn.type = 'button';
  wrap.appendChild(btn);

  if (!setupMode) {
    var tip = el('div', 'kq-hint', '连续试错不会锁死本机，但会越来越慢，建议慢慢回忆。');
    tip.style.textAlign = 'center';
    tip.style.marginTop = '14px';
    wrap.appendChild(tip);
  }

  root.appendChild(wrap);

  var tries = 0;
  function fail(msg) {
    err.textContent = msg;
    wrap.classList.add('shake');
    setTimeout(function () {
      wrap.classList.remove('shake');
    }, 380);
    if (window.kq && kq.toast) kq.toast(msg);
  }

  btn.addEventListener('click', async function () {
    var a = p1.value || '';
    var b = p2 ? p2.value || '' : a;
    err.textContent = '';
    if (a.length < 6) return fail('至少 6 位');
    if (a !== b) return fail('两次输入不一致');
    btn.disabled = true;
    btn.textContent = setupMode ? '创建中…' : '解锁中…';
    try {
      if (setupMode) {
        await setup(a);
        toast('密码本已创建');
      } else {
        await unlock(a);
      }
      p1.value = '';
      if (p2) p2.value = '';
      onDone();
    } catch (e) {
      tries++;
      btn.disabled = false;
      btn.textContent = setupMode ? '创建密码本' : '解锁';
      var msg = e && e.message ? e.message : '解锁失败';
      err.textContent = msg;
      wrap.classList.add('shake');
      setTimeout(function () {
        wrap.classList.remove('shake');
      }, 380);
      if (tries >= 3) err.textContent = msg + ' · 已试 ' + tries + ' 次';
    }
  });

  p1.addEventListener('keydown', function (e) {
    if (e.key === 'Enter') {
      if (p2 && !p2.value) p2.focus();
      else btn.click();
    }
  });
  if (p2) p2.addEventListener('keydown', function (e) {
    if (e.key === 'Enter') btn.click();
  });
  setTimeout(function () {
    p1.focus();
  }, 260);
}

function inputPass(ph) {
  var n = el('input', 'kq-input');
  n.type = 'password';
  n.placeholder = ph;
  n.autocomplete = 'off';
  n.setAttribute('autocapitalize', 'off');
  n.setAttribute('autocorrect', 'off');
  n.style.marginBottom = '10px';
  return n;
}
