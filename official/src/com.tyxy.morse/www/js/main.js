import { el, body, btn, store, tip } from './app.js';

function shell() {
  var b = body();
  root.appendChild(b);
  return b;
}

var root = document.getElementById('root');
var db = store('morse.json', { text: '', mode: 'enc', wpm: 14, last: '' });
var MAP = {
  A: '.-', B: '-...', C: '-.-.', D: '-..', E: '.', F: '..-.', G: '--.', H: '....', I: '..', J: '.---',
  K: '-.-', L: '.-..', M: '--', N: '-.', O: '---', P: '.--.', Q: '--.-', R: '.-.', S: '...', T: '-',
  U: '..-', V: '...-', W: '.--', X: '-..-', Y: '-.--', Z: '--..',
  '0': '-----', '1': '.----', '2': '..---', '3': '...--', '4': '....-',
  '5': '.....', '6': '-....', '7': '--...', '8': '---..', '9': '----.',
  '.': '.-.-.-', ',': '--..--', '?': '..--..', '/': '-..-.', '@': '.--.-.', '-': '-....-', '(': '-.--.', ')': '-.--.-'
};
var REV = null;

function rev() {
  if (REV) return REV;
  REV = {};
  for (var k in MAP) REV[MAP[k]] = k;
  return REV;
}

function enc(s) {
  var out = [];
  var up = String(s || '').toUpperCase();
  for (var i = 0; i < up.length; i++) {
    var c = up.charAt(i);
    if (c === ' ') out.push('/');
    else if (MAP[c]) out.push(MAP[c]);
    else out.push('#');
  }
  return out.join(' ');
}

function dec(s) {
  var r = rev();
  var parts = String(s || '').trim().split(/\s+/);
  var out = [];
  for (var i = 0; i < parts.length; i++) {
    var p = parts[i];
    if (!p) continue;
    if (p === '/') out.push(' ');
    else if (r[p]) out.push(r[p]);
    else out.push('?');
  }
  return out.join('');
}

function render() {
  var b = shell();
  var c1 = el('div', 'card');
  c1.appendChild(el('div', 'section-title', '输入'));
  var ta = el('textarea', 'input');
  ta.value = db.data.text;
  ta.setAttribute('rows', '4');
  ta.setAttribute('placeholder', '输入要转换的文本，或粘贴点划序列');
  c1.appendChild(ta);
  var seg = el('div', 'chips');
  var b1 = btn('文本 → 电码', 'chip' + (db.data.mode === 'enc' ? ' on' : ''));
  var b2 = btn('电码 → 文本', 'chip' + (db.data.mode === 'dec' ? ' on' : ''));
  b1.onclick = function () { db.data.mode = 'enc'; db.saveSoon(); render(); };
  b2.onclick = function () { db.data.mode = 'dec'; db.saveSoon(); render(); };
  seg.appendChild(b1);
  seg.appendChild(b2);
  c1.appendChild(seg);
  b.appendChild(c1);

  var c2 = el('div', 'card');
  c2.appendChild(el('div', 'section-title', '结果'));
  var out = el('div', 'out');
  out.textContent = db.data.mode === 'enc' ? enc(db.data.text) : dec(db.data.text);
  c2.appendChild(out);
  b.appendChild(c2);

  var c3 = el('div', 'card');
  c3.appendChild(el('div', 'section-title', '播放节奏'));
  var row = el('div', 'row');
  row.appendChild(el('div', 's grow', '速度 ' + db.data.wpm + ' WPM'));
  var slow = btn('慢', 'mini');
  var fast = btn('快', 'mini');
  slow.onclick = function () { db.data.wpm = Math.max(5, db.data.wpm - 1); db.saveSoon(); render(); };
  fast.onclick = function () { db.data.wpm = Math.min(30, db.data.wpm + 1); db.saveSoon(); render(); };
  row.appendChild(slow);
  row.appendChild(fast);
  c3.appendChild(row);
  var play = btn('按节奏播放', 'btn wide');
  play.onclick = function () { beep(out.textContent); };
  c3.appendChild(play);
  b.appendChild(c3);

  ta.addEventListener('input', function () {
    db.data.text = ta.value;
    db.saveSoon();
    out.textContent = db.data.mode === 'enc' ? enc(ta.value) : dec(ta.value);
  });
}

var ac = null;

function beep(code) {
  if (!code || code.indexOf('?') === 0) return;
  try {
    if (!ac) ac = new (window.AudioContext || window.webkitAudioContext)();
    if (ac.state === 'suspended') ac.resume();
  } catch (e) {
    tip('本机不支持音频播放');
    return;
  }
  var unit = 1.2 / db.data.wpm;
  var t = ac.currentTime + 0.08;
  for (var i = 0; i < code.length; i++) {
    var c = code.charAt(i);
    var d = c === '.' ? unit : (c === '-' ? unit * 3 : 0);
    if (d > 0) {
      var o = ac.createOscillator();
      var g = ac.createGain();
      o.type = 'sine';
      o.frequency.value = 660;
      g.gain.setValueAtTime(0.0001, t);
      g.gain.exponentialRampToValueAtTime(0.25, t + 0.01);
      g.gain.exponentialRampToValueAtTime(0.0001, t + d);
      o.connect(g);
      g.connect(ac.destination);
      o.start(t);
      o.stop(t + d + 0.01);
      t += d + unit;
    } else if (c === '/') {
      t += unit * 5;
    } else {
      t += unit * 2;
    }
  }
}

render();
db.load().then(function () {
  render();
});
