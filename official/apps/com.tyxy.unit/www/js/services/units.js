export var CATS = {
  '长度': { base: 'm', u: { '毫米 mm': 0.001, '厘米 cm': 0.01, '分米 dm': 0.1, '米 m': 1, '千米 km': 1000, '英寸 in': 0.0254, '英尺 ft': 0.3048, '码 yd': 0.9144, '英里 mi': 1609.344, '海里 nmi': 1852, '里': 500, '丈': 3.3333, '尺': 0.3333, '寸': 0.0333 } },
  '质量': { base: 'kg', u: { '毫克 mg': 1e-6, '克 g': 0.001, '千克 kg': 1, '吨 t': 1000, '斤': 0.5, '两': 0.05, '磅 lb': 0.453592, '盎司 oz': 0.0283495, '克拉': 0.0002 } },
  '面积': { base: 'm²', u: { '平方厘米 cm²': 1e-4, '平方米 m²': 1, '平方千米 km²': 1e6, '公顷 ha': 1e4, '亩': 666.6667, '平方英尺 ft²': 0.092903, '平方英里 mi²': 2589988 } },
  '体积': { base: 'L', u: { '毫升 mL': 0.001, '升 L': 1, '立方米 m³': 1000, '立方厘米 cm³': 0.001, '加仑(美) gal': 3.78541, '品脱(美) pt': 0.473176, '立方英尺 ft³': 28.3168 } },
  '温度': { base: '℃', temp: true, u: { '摄氏度 ℃': 1, '华氏度 ℉': 1, '开尔文 K': 1 } },
  '速度': { base: 'm/s', u: { '米/秒 m/s': 1, '千米/时 km/h': 1 / 3.6, '英里/时 mph': 0.44704, '节 kn': 0.514444, '马赫 Ma': 340.3 } },
  '数据': { base: 'MB', u: { '字节 B': 1 / 1048576, '千字节 KB': 1 / 1024, '兆字节 MB': 1, '吉字节 GB': 1024, '太字节 TB': 1048576, '比特 bit': 1 / 8388608 } },
  '时间': { base: '秒', u: { '毫秒 ms': 0.001, '秒 s': 1, '分钟 min': 60, '小时 h': 3600, '天 d': 86400, '周': 604800, '月(30天)': 2592000, '年(365天)': 31536000 } },
  '货币': { base: 'CNY', note: '按固定参考汇率估算，实际以银行牌价为准', u: { '人民币 CNY': 1, '美元 USD': 7.2, '欧元 EUR': 7.85, '英镑 GBP': 9.1, '日元 JPY': 0.047, '港币 HKD': 0.92, '韩元 KRW': 0.0052 } }
};

export function toBase(v, unit, cat) {
  var c = CATS[cat];
  if (c.temp) {
    if (unit.indexOf('华氏') === 0) return (v - 32) * 5 / 9;
    if (unit.indexOf('开尔文') === 0) return v - 273.15;
    return v;
  }
  return v * c.u[unit];
}

export function fromBase(v, unit, cat) {
  var c = CATS[cat];
  if (c.temp) {
    if (unit.indexOf('华氏') === 0) return v * 9 / 5 + 32;
    if (unit.indexOf('开尔文') === 0) return v + 273.15;
    return v;
  }
  return v / c.u[unit];
}

export function fmtVal(x) {
  if (Math.abs(x) !== 0 && (Math.abs(x) < 1e-4 || Math.abs(x) >= 1e9)) return x.toExponential(5);
  return String(Math.round(x * 1e8) / 1e8);
}
