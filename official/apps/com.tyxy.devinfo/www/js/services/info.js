import { fmtSize } from '../kit/fmt.js';

export var FIELDS = [
  'brand', 'model', 'manufacturer', 'android', 'sdk', 'abi', 'cores',
  'heapMb', 'memTotalMb', 'memFreeMb', 'lowRam', 'root', 'shizuku', 'uid', 'pkg'
];

export var LABELS = {
  brand: '品牌',
  model: '机型',
  manufacturer: '厂商',
  android: 'Android 版本',
  sdk: 'SDK 版本',
  abi: '指令集',
  cores: 'CPU 核心数',
  heapMb: '堆上限',
  memTotalMb: '总内存',
  memFreeMb: '可用内存',
  lowRam: '低内存设备',
  root: 'Root 授权',
  shizuku: 'Shizuku 授权',
  uid: '进程 UID',
  pkg: '宿主包名'
};

function mb(n) {
  var v = Number(n);
  if (!isFinite(v) || v <= 0) return '—';
  return fmtSize(v * 1048576);
}

export function formatValue(key, v) {
  if (v == null || v === '') return '—';
  if (key === 'lowRam' || key === 'root' || key === 'shizuku') {
    return v ? '是' : '否';
  }
  if (key === 'heapMb') return v ? mb(v) : '—';
  if (key === 'memTotalMb' || key === 'memFreeMb') return mb(v);
  if (typeof v === 'object') return JSON.stringify(v);
  return String(v);
}

export var SET_TARGETS = [
  ['显示', 'display'],
  ['声音', 'sound'],
  ['电池', 'battery'],
  ['存储', 'storage'],
  ['应用', 'app'],
  ['WiFi', 'wifi'],
  ['开发者', 'dev']
];
