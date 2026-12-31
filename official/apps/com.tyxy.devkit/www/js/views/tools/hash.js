import { panel, head, copy } from './common.js';
import { hashHex } from '../../services/tools.js';

export var title = 'SHA-256';
export var desc = '文本摘要';

export function render(host) {
  head(host, 'SHA-256', '本地计算，不上传任何内容');
  panel(host, {
    placeholder: '输入要计算摘要的文本',
    live: true,
    onInput(v, api) {
      if (!v) return api.clearOut();
      api.setOut(hashHex(v));
    },
    ops: [
      {
        k: '算摘要',
        fn(v, api) {
          if (!v) return api.clearOut();
          api.setOut(hashHex(v));
        }
      },
      {
        k: '逐行摘要',
        fn(v, api) {
          var lines = String(v || '').split('\n').filter(function (x) {
            return x.trim() !== '';
          });
          if (!lines.length) return api.clearOut();
          api.setOut(lines.map(function (x) {
            return hashHex(x) + '  ' + x;
          }).join('\n'));
        }
      },
      {
        k: '对比',
        fn(v, api) {
          var lines = String(v || '').split('\n').filter(function (x) {
            return x.trim() !== '';
          });
          if (lines.length < 2) return api.setOut('需要两行文本才能对比');
          var a = hashHex(lines[0]);
          var b = hashHex(lines[1]);
          api.setOut((a === b ? '一致\n' : '不一致\n') + a + '\n' + b);
        }
      },
      { spacer: true },
      { k: '复制摘要', fn(v, api) { api.copyOut(); } }
    ]
  });
}
