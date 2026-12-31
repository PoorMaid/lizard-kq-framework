import { panel, head } from './common.js';
import { jsonFmt, jsonMini, jsonInfo } from '../../services/tools.js';

export var title = 'JSON';
export var desc = '格式化、压缩与结构检查';

export function render(host) {
  head(host, 'JSON 工具', '格式化会补两格缩进，压缩去掉全部空白，结构检查统计层级与字段数');
  panel(host, {
    placeholder: '粘贴 JSON',
    ops: [
      {
        k: '格式化',
        fn(v, api) {
          try {
            api.setOut(jsonFmt(v, 2));
          } catch (e) {
            api.setOut('解析失败：' + e.message);
          }
        }
      },
      {
        k: '压缩',
        fn(v, api) {
          try {
            api.setOut(jsonMini(v));
          } catch (e) {
            api.setOut('解析失败：' + e.message);
          }
        }
      },
      {
        k: '结构',
        fn(v, api) {
          try {
            var i = jsonInfo(v);
            var box = document.createElement('div');
            [
              ['根类型', i.type],
              ['字段总数', i.keys],
              ['最大层级', i.depth],
              ['数组个数', i.arrays],
              ['字符数', v.length]
            ].forEach(function (p) {
              var row = document.createElement('div');
              row.className = 't-kv';
              var k = document.createElement('span');
              k.className = 't-kv-k';
              k.textContent = p[0];
              var val = document.createElement('span');
              val.className = 't-kv-v';
              val.textContent = String(p[1]);
              row.appendChild(k);
              row.appendChild(val);
              box.appendChild(row);
            });
            api.setNode(box);
          } catch (e) {
            api.setOut('解析失败：' + e.message);
          }
        }
      },
      { spacer: true },
      { k: '复制结果', fn(v, api) { api.copyOut(); } }
    ]
  });
}
