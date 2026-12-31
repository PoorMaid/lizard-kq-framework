import { panel, head } from './common.js';
import { b64enc, b64dec } from '../../services/tools.js';

export var title = 'Base64';
export var desc = '文本与 Base64 互转';

export function render(host) {
  head(host, 'Base64 编解码', '按 UTF-8 处理中文，解码时自动忽略换行与空格');
  panel(host, {
    placeholder: '输入原文，或粘贴 Base64',
    ops: [
      {
        k: '编码',
        fn(v, api) {
          if (!v) return api.clearOut();
          api.setOut(b64enc(v));
        }
      },
      {
        k: '解码',
        fn(v, api) {
          if (!v.trim()) return api.clearOut();
          try {
            api.setOut(b64dec(v));
          } catch (e) {
            api.setOut('解码失败：不是合法的 Base64');
          }
        }
      },
      { spacer: true },
      { k: '复制结果', fn(v, api) { api.copyOut(); } }
    ]
  });
}
