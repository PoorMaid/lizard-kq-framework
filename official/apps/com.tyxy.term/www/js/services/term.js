export var QUICK = [
  ['设备型号', 'getprop ro.product.model'],
  ['系统版本', 'getprop ro.build.version.release'],
  ['电池', 'dumpsys battery'],
  ['存储', 'df -h /data'],
  ['内存', 'cat /proc/meminfo | head -5'],
  ['进程', 'ps -A | head -20'],
  ['已装应用', 'pm list packages -3'],
  ['网络', 'ip addr show'],
  ['CPU', 'cat /proc/cpuinfo | grep -m1 Hardware'],
  ['WiFi 信息', 'dumpsys wifi | head -12'],
  ['Top', 'top -n 1 -b | head -12']
];
