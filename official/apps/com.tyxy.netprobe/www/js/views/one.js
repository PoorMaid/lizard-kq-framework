import { el, on } from '../kit/dom.js';
import { toast } from '../kit/sheet.js';
import { probe, normUrl, parseHeaders } from '../services/probe.js';
import * as resultView from './result.js';

var METHODS = ['GET', 'HEAD', 'POST'];

export function render(host, api, preset) {
  var st = {
    method: (api.prefs.get('method', 'GET') || 'GET').toUpperCase(),
    adv: false,
    busy: false,
    last: null
  };
  if (preset && preset.method) st.method = preset.method;

  var card = el('div', 'p-card');
  var input = el('input', 'kq-input');
  input.placeholder = 'example.com 或 https://example.com/api';
  input.value = preset && preset.url ? preset.url : String(api.prefs.get('lastUrl', '') || '');
  input.autocapitalize = 'off';
  input.spellcheck = false;
  card.appendChild(input);

  var mrow = el('div', 'p-mrow');
  METHODS.forEach(function (m) {
    var b = el('button', 'p-m' + (st.method === m ? ' on' : ''), m);
    b.type = 'button';
    on(b, 'click', function () {
      st.method = m;
      mrow.querySelectorAll('.p-m').forEach(function (x) {
        x.classList.toggle('on', x.textContent === m);
      });
      api.prefs.set('method', m);
    });
    mrow.appendChild(b);
  });
  card.appendChild(mrow);

  var advBtn = el('button', 'p-adv', '高级选项');
  advBtn.type = 'button';
  card.appendChild(advBtn);

  var adv = el('div', 'p-advbox');
  adv.style.display = 'none';
  var hLabel = el('div', 'p-lb', '请求头，每行 Key: Value');
  var hIn = el('textarea', 'kq-input area sm');
  hIn.placeholder = 'Accept: application/json\nX-Token: abc';
  hIn.value = String(api.prefs.get('headers', '') || '');
  var tLabel = el('div', 'p-lb', '超时（毫秒）');
  var tRow = el('div', 'p-mrow');
  var tVal = Number(api.prefs.get('timeout', 15000)) || 15000;
  [8000, 15000, 30000].forEach(function (ms) {
    var b = el('button', 'p-m' + (tVal === ms ? ' on' : ''), ms / 1000 + ' 秒');
    b.type = 'button';
    on(b, 'click', function () {
      tVal = ms;
      tRow.querySelectorAll('.p-m').forEach(function (x) {
        x.classList.toggle('on', x.textContent === ms / 1000 + ' 秒');
      });
      api.prefs.set('timeout', ms);
    });
    tRow.appendChild(b);
  });
  var bLabel = el('div', 'p-lb', '请求体（POST 时使用）');
  var bIn = el('textarea', 'kq-input area sm');
  bIn.placeholder = '{"hello":"world"}';
  bIn.value = String(api.prefs.get('body', '') || '');
  adv.appendChild(hLabel);
  adv.appendChild(hIn);
  adv.appendChild(tLabel);
  adv.appendChild(tRow);
  adv.appendChild(bLabel);
  adv.appendChild(bIn);
  card.appendChild(adv);

  on(advBtn, 'click', function () {
    st.adv = !st.adv;
    adv.style.display = st.adv ? 'block' : 'none';
    advBtn.textContent = st.adv ? '收起高级选项' : '高级选项';
  });

  var run = el('button', 'kq-btn wide p-run', '开始探测');
  run.type = 'button';
  card.appendChild(run);
  host.appendChild(card);

  var out = el('div', 'p-out');
  host.appendChild(out);

  if (st.last) out.appendChild(resultView.card(st.last));

  async function go(url) {
    var u = normUrl(url);
    if (!u) {
      toast('先填一个地址');
      input.focus();
      return;
    }
    if (st.busy) return;
    st.busy = true;
    run.textContent = '探测中…';
    run.disabled = true;
    out.textContent = '';
    var tip = el('div', 'p-tip', '正在请求 ' + u);
    out.appendChild(tip);
    api.prefs.set('lastUrl', input.value.trim());
    if (st.adv) {
      api.prefs.set('headers', hIn.value);
      api.prefs.set('body', bIn.value);
    }
    var r = await probe(u, {
      method: st.method,
      headers: parseHeaders(hIn.value),
      body: st.method === 'GET' || st.method === 'HEAD' ? '' : bIn.value,
      timeout: tVal,
      connectTimeout: Math.min(tVal, 12000)
    });
    out.textContent = '';
    st.last = r;
    out.appendChild(resultView.card(r, {
      onRetry: function (x) {
        input.value = x;
        go(x);
      }
    }));
    st.busy = false;
    run.textContent = '开始探测';
    run.disabled = false;
    api.addHistory(r);
  }

  on(run, 'click', function () {
    go(input.value);
  });
  on(input, 'keydown', function (e) {
    if (e.key === 'Enter') {
      e.preventDefault();
      go(input.value);
    }
  });
  if (preset && preset.auto) go(input.value);
  return {
    run: function (u) {
      input.value = u;
      go(u);
    }
  };
}
