var SETS = {
  upper: 'ABCDEFGHJKLMNPQRSTUVWXYZ',
  lower: 'abcdefghijkmnpqrstuvwxyz',
  digit: '23456789',
  symbol: '!@#$%^&*()-_=+[]{}<>?'
};

function randBytes(n) {
  var u = new Uint8Array(n);
  crypto.getRandomValues(u);
  return u;
}

function pickIndex(len) {
  var buf = randBytes(4);
  var x = 0;
  for (var i = 0; i < 4; i++) x = x * 256 + buf[i];
  return x % len;
}

export function password(opt) {
  var pools = [];
  if (opt.upper) pools.push(SETS.upper);
  if (opt.lower) pools.push(SETS.lower);
  if (opt.digit) pools.push(SETS.digit);
  if (opt.symbol) pools.push(SETS.symbol);
  if (!pools.length) return '';
  var len = Math.max(4, Math.min(40, Number(opt.length) || 16));
  var chars = pools.join('');
  var out = [];
  pools.forEach(function (p) {
    out.push(p[pickIndex(p.length)]);
  });
  while (out.length < len) out.push(chars[pickIndex(chars.length)]);
  for (var i = out.length - 1; i > 0; i--) {
    var j = pickIndex(i + 1);
    var t = out[i];
    out[i] = out[j];
    out[j] = t;
  }
  return out.slice(0, len).join('');
}

export function strength(pw) {
  var score = 0;
  if (pw.length >= 8) score++;
  if (pw.length >= 12) score++;
  if (pw.length >= 16) score++;
  if (/[A-Z]/.test(pw)) score++;
  if (/[a-z]/.test(pw)) score++;
  if (/\d/.test(pw)) score++;
  if (/[^A-Za-z0-9]/.test(pw)) score++;
  if (score <= 3) return { level: '弱', cls: 'red' };
  if (score <= 5) return { level: '中等', cls: 'warn' };
  return { level: '强', cls: '' };
}

export function ints(min, max, count, uniq) {
  min = Math.floor(Number(min));
  max = Math.floor(Number(max));
  count = Math.max(1, Math.min(100, Number(count) || 5));
  if (isNaN(min) || isNaN(max)) return [];
  if (min > max) {
    var t = min;
    min = max;
    max = t;
  }
  if (uniq) {
    var pool = [];
    for (var v = min; v <= max; v++) pool.push(v);
    var res = [];
    for (var i = 0; i < count && pool.length; i++) {
      var idx = pickIndex(pool.length);
      res.push(pool.splice(idx, 1)[0]);
    }
    return res;
  }
  var out = [];
  var span = max - min + 1;
  for (var k = 0; k < count; k++) out.push(min + pickIndex(span));
  return out;
}

export function draw(names, n) {
  var pool = names.slice();
  var res = [];
  var count = Math.max(1, Math.min(pool.length, Number(n) || 1));
  for (var i = 0; i < count; i++) {
    var idx = pickIndex(pool.length);
    res.push(pool.splice(idx, 1)[0]);
  }
  return res;
}

export function pickOne(arr) {
  return arr[pickIndex(arr.length)];
}

export var DICE = ['⚀', '⚁', '⚂', '⚃', '⚄', '⚅'];
export var FOODS = ['兰州拉面', '麻辣烫', '黄焖鸡米饭', '沙县小吃', '煲仔饭', '寿司', '汉堡', '炒粉', '酸菜鱼', '饺子', '盖浇饭', '烧烤', '粥配小菜', '自助餐'];
