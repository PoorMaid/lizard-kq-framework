const $ = (id) => document.getElementById(id);

function show(v) {
  $('out').textContent = typeof v === 'string' ? v : JSON.stringify(v, null, 2);
}

async function boot() {
  try {
    const info = await kq.sys();
    $('info').textContent =
      info.brand + ' ' + info.model + '\n' +
      'Android ' + info.android + ' (API ' + info.sdk + ')\n' +
      'CPU ' + info.cores + ' 核  内存 ' + info.memTotalMb + 'MB\n' +
      'root ' + info.root + '  shizuku ' + info.shizuku;
  } catch (e) {
    $('info').textContent = '读取失败：' + e.message;
  }
}

async function toast() {
  try {
    await kq.toast('来自我的第一个快程序');
    show('已弹出提示');
  } catch (e) {
    show('失败：' + e.message);
  }
}

async function copy() {
  try {
    await kq.clip('这是被复制的文本 ' + new Date().toLocaleTimeString());
    show('已写入剪贴板');
  } catch (e) {
    show('失败：' + e.message);
  }
}

async function writeFile() {
  try {
    await kq.write('demo.txt', '写入时间 ' + new Date().toISOString());
    const r = await kq.read('demo.txt');
    show('读回来：' + r.text);
  } catch (e) {
    show('失败：' + e.message);
  }
}

boot();
