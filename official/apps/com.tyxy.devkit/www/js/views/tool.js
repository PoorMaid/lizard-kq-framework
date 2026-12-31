import * as b64 from './tools/b64.js';
import * as url from './tools/url.js';
import * as json from './tools/json.js';
import * as hash from './tools/hash.js';
import * as time from './tools/time.js';
import * as uuid from './tools/uuid.js';
import * as color from './tools/color.js';
import * as regex from './tools/regex.js';
import * as text from './tools/text.js';

export var LIST = [
  { id: 'b64', name: 'Base64', desc: '文本编解码', ch: '64', hue: '#37e6d0', mod: b64 },
  { id: 'url', name: 'URL 编码', desc: '百分号编解码', ch: '%', hue: '#4aa8ff', mod: url },
  { id: 'json', name: 'JSON', desc: '格式化与结构', ch: '{}', hue: '#a78bfa', mod: json },
  { id: 'hash', name: 'SHA-256', desc: '文本摘要', ch: '#', hue: '#ffb04a', mod: hash },
  { id: 'time', name: '时间戳', desc: '秒 / 毫秒互转', ch: 'TS', hue: '#6be27a', mod: time },
  { id: 'uuid', name: 'UUID', desc: '批量生成 v4', ch: 'ID', hue: '#59c2ff', mod: uuid },
  { id: 'color', name: '颜色', desc: 'HEX / RGB / HSL', ch: 'CL', hue: '#ff6b8b', mod: color },
  { id: 'regex', name: '正则', desc: '匹配与分组', ch: '/', hue: '#f0d05a', mod: regex },
  { id: 'text', name: '文本', desc: '统计与行处理', ch: 'TXT', hue: '#37e6d0', mod: text }
];

export function get(id) {
  return LIST.filter(function (x) {
    return x.id === id;
  })[0];
}

export function open(id, host) {
  var it = get(id);
  if (!it) return false;
  it.mod.render(host);
  return true;
}
