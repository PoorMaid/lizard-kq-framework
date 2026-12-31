import { panel, head } from './common.js';
import { urlEnc, urlDec } from '../../services/tools.js';

export var title = 'URL 编码';
export var desc = '百分号编码与还原';

export function render(host) {
  head(host, 'URL 编解码', '把中文、空格与符号转成 %E4%B8%AD 形式，或还原回来');
  panel(host, {
    placeholder: '输入链接、参数或需要编码的文本',
    ops: [
      {
        k: '编码',
        fn(v, api) {
          if (!v) return api.clearOut();
          api.setOut(urlEnc(v));
        }
      },
      {
        k: '解码',
        fn(v, api) {
          if (!v) return api.clearOut();
          api.setOut(urlDec(v));
        }
      },
      {
        k: '拆参数',
        fn(v, api) {
          var q = String(v || '');
          var i = q.indexOf('?');
          if (i >= 0) q = q.slice(i + 1);
          var j = q.indexOf('#');
          if (j >= 0) q = q.slice(0, j);
          if (!q) return api.setOut('没有可解析的参数');
          var box = document.createElement('div');
          q.split('&').forEach(function (pair) {
            if (!pair) return;
            var k = pair.split('=')[0];
            var val = pair.slice(k.length + 1);
            var row = document.createElement('div');
            row.className = 't-pair';
            var kk = document.createElement('span');
            kk.className = 't-pair-k';
            kk.textContent = decodeURIComponent(k);
            var vv = document.createElement('span');
            vv.className = 't-pair-v';
            vv.textContent = decodeURIComponent(val.replace(/\+/g, ' '));
            row.appendChild(kk);
            row.appendChild(vv);
            box.appendChild(row);
          });
          api.setNode(box);
        }
      },
      { spacer: true },
      { k: '复制结果', fn(v, api) { api.copyOut(); } }
    ]
  });
}
