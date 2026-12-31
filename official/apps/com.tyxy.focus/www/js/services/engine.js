import { settings } from '../kit/store.js';
import * as kq from '../kit/kq.js';
import { dayKey } from '../kit/fmt.js';

export var cfg = settings('settings', {
  focus: 25,
  short: 5,
  long: 15,
  rounds: 4,
  auto: true,
  sound: true,
  vibrate: true,
  noise: 'off',
  volume: 0.35
});

export var stats = settings('stats', { records: [] });

export var S = {
  mode: 'focus',
  phase: 'idle',
  total: 25 * 60000,
  left: 25 * 60000,
  endAt: 0,
  rounds: 0,
  startedAt: 0,
  awakeAt: 0
};

export var sw = {
  run: false,
  base: 0,
  startAt: 0,
  laps: []
};

var listeners = [];
var ticker = null;
var audio = null;

export function onTick(fn) {
  listeners.push(fn);
}

export function emit() {
  for (var i = 0; i < listeners.length; i++) {
    try {
      listeners[i]();
    } catch (e) {
    }
  }
}

export async function init() {
  await cfg.load();
  await stats.load();
  restore();
  startLoop();
}

function startLoop() {
  if (ticker) return;
  ticker = setInterval(function () {
    if (S.phase === 'run') {
      S.left = S.endAt - Date.now();
      if (S.left <= 0) {
        S.left = 0;
        complete();
      } else if (Date.now() - S.awakeAt > 8 * 60000) {
        awake(true);
        S.awakeAt = Date.now();
      }
      emit();
    }
  }, 250);
}

function restore() {
  S.rounds = stats.get('todayRounds', 0);
  var saved = stats.get('timer', null);
  var day = stats.get('timerDay', '');
  if (day !== dayKey(Date.now())) {
    stats.set('todayRounds', 0);
    stats.set('todayMin', 0);
    S.rounds = 0;
    return;
  }
  if (saved && saved.phase === 'run' && saved.endAt > Date.now()) {
    S.mode = saved.mode;
    S.phase = 'run';
    S.total = saved.total;
    S.endAt = saved.endAt;
    S.left = saved.endAt - Date.now();
  } else if (saved && saved.phase === 'paused') {
    S.mode = saved.mode;
    S.phase = 'paused';
    S.total = saved.total;
    S.left = saved.left;
  } else {
    setMode(S.mode, true);
  }
}

export function persistTimer() {
  stats.set('timer', {
    mode: S.mode,
    phase: S.phase,
    total: S.total,
    endAt: S.endAt,
    left: S.left
  });
  stats.set('timerDay', dayKey(Date.now()));
}

export function setMode(mode, keepIdle) {
  S.mode = mode;
  S.phase = 'idle';
  var min = mode === 'focus' ? cfg.get('focus', 25) : (mode === 'short' ? cfg.get('short', 5) : (mode === 'long' ? cfg.get('long', 15) : 15));
  S.total = Math.max(1, Number(min)) * 60000;
  S.left = S.total;
  S.endAt = 0;
  S.startedAt = 0;
  persistTimer();
  awake(false);
  emit();
}

export function setCustom(min) {
  S.mode = 'custom';
  S.phase = 'idle';
  S.total = Math.max(1, min) * 60000;
  S.left = S.total;
  S.endAt = 0;
  persistTimer();
  emit();
}

function awake(on) {
  try {
    if (on) kq.call('dev.awake', { ms: 600000 }).catch(function () {});
  } catch (e) {
    void e;
  }
}

export function start() {
  if (S.phase === 'run') return;
  if (S.left <= 0) S.left = S.total;
  S.phase = 'run';
  S.endAt = Date.now() + S.left;
  if (!S.startedAt) S.startedAt = Date.now();
  awake(true);
  S.awakeAt = Date.now();
  persistTimer();
  emit();
}

export function pause() {
  if (S.phase !== 'run') return;
  S.left = Math.max(0, S.endAt - Date.now());
  S.phase = 'paused';
  persistTimer();
  awake(false);
  emit();
}

export function reset() {
  S.phase = 'idle';
  S.left = S.total;
  S.endAt = 0;
  S.startedAt = 0;
  persistTimer();
  awake(false);
  emit();
}

export function skip() {
  finish(false);
}

function complete() {
  finish(true);
}

function finish(notify) {
  var wasFocus = S.mode === 'focus' || S.mode === 'custom';
  var min = notify ? Math.round(S.total / 60000) : Math.round((S.total - Math.max(0, S.left)) / 60000);
  if (wasFocus) {
    if (min >= 1) {
      addRecord(min, S.mode === 'focus' ? 'focus' : 'custom');
      stats.set('todayMin', Number(stats.get('todayMin', 0)) + min);
      if (notify) {
        S.rounds = Number(stats.get('todayRounds', 0)) + 1;
        stats.set('todayRounds', S.rounds);
      }
    }
  }
  var next;
  if (wasFocus) {
    next = S.rounds > 0 && S.rounds % Math.max(2, Number(cfg.get('rounds', 4))) === 0 ? 'long' : 'short';
  } else {
    next = 'focus';
  }
  S.phase = 'idle';
  setMode(next);
  if (notify) {
    chime();
    if (cfg.get('vibrate', true)) kq.vibrate(220);
    var label = next === 'focus' ? '专注' : (next === 'long' ? '长休息' : '短休息');
    kq.notify('专注时钟', (wasFocus ? '完成一段 ' + min + ' 分钟，' : '休息结束，') + '接下来是' + label);
  }
  if (notify && cfg.get('auto', true)) start();
  else awake(false);
  persistTimer();
}

function addRecord(min, kind) {
  var list = stats.get('records', []);
  list.unshift({ at: Date.now(), min: min, kind: kind || 'focus' });
  stats.set('records', list.slice(0, 600));
}

export function todayStats() {
  var records = stats.get('records', []);
  var today = dayKey(Date.now());
  var min = 0;
  var n = 0;
  records.forEach(function (r) {
    if (dayKey(r.at) === today) {
      min += r.min;
      n++;
    }
  });
  return { min: min, count: n, rounds: S.rounds };
}

export function weekSeries() {
  var records = stats.get('records', []);
  var out = [];
  for (var i = 6; i >= 0; i--) {
    var d = new Date();
    d.setHours(0, 0, 0, 0);
    d.setDate(d.getDate() - i);
    var key = dayKey(d.getTime());
    var min = 0;
    records.forEach(function (r) {
      if (dayKey(r.at) === key) min += r.min;
    });
    out.push({ key: key, label: (d.getMonth() + 1) + '/' + d.getDate(), v: min });
  }
  return out;
}

export function streak() {
  var records = stats.get('records', []);
  var days = {};
  records.forEach(function (r) {
    days[dayKey(r.at)] = 1;
  });
  var n = 0;
  var d = new Date();
  for (var i = 0; i < 400; i++) {
    var key = dayKey(d.getTime());
    if (days[key]) n++;
    else if (i > 0) break;
    d.setDate(d.getDate() - 1);
  }
  return n;
}

export function swElapsed() {
  if (!sw.run) return sw.base;
  return sw.base + (Date.now() - sw.startAt);
}

export function swToggle() {
  if (sw.run) {
    sw.base = swElapsed();
    sw.run = false;
  } else {
    sw.startAt = Date.now();
    sw.run = true;
  }
  emit();
}

export function swReset() {
  sw.run = false;
  sw.base = 0;
  sw.laps = [];
  emit();
}

export function swLap() {
  var t = swElapsed();
  sw.laps.unshift({ n: sw.laps.length + 1, at: t, split: t - (sw.laps.length ? sw.laps[0].at : 0) });
  emit();
}

export function chime() {
  if (!cfg.get('sound', true)) return;
  try {
    var AC = window.AudioContext || window.webkitAudioContext;
    if (!AC) return;
    if (!audio) audio = new AC();
    var ctx = audio;
    if (ctx.state === 'suspended') ctx.resume();
    [0, 0.22, 0.44].forEach(function (off, i) {
      var o = ctx.createOscillator();
      var g = ctx.createGain();
      o.type = 'sine';
      o.frequency.value = [880, 1180, 1480][i];
      g.gain.value = 0.0001;
      o.connect(g);
      g.connect(ctx.destination);
      var t = ctx.currentTime + off;
      g.gain.exponentialRampToValueAtTime(0.22, t + 0.02);
      g.gain.exponentialRampToValueAtTime(0.0001, t + 0.3);
      o.start(t);
      o.stop(t + 0.32);
    });
  } catch (e) {
  }
}

var noiseNode = null;

export function setNoise(kind) {
  cfg.set('noise', kind);
  try {
    var AC = window.AudioContext || window.webkitAudioContext;
    if (!AC) return;
    if (!audio) audio = new AC();
    var ctx = audio;
    if (noiseNode) {
      try {
        noiseNode.stop();
      } catch (e) {
      }
      noiseNode = null;
    }
    if (kind === 'off') return;
    if (ctx.state === 'suspended') ctx.resume();
    var len = ctx.sampleRate * 2;
    var buf = ctx.createBuffer(1, len, ctx.sampleRate);
    var data = buf.getChannelData(0);
    var last = 0;
    for (var i = 0; i < len; i++) {
      var white = Math.random() * 2 - 1;
      if (kind === 'pink') {
        last = 0.98 * last + 0.02 * white;
        data[i] = last * 3.2;
      } else {
        data[i] = white;
      }
    }
    var src = ctx.createBufferSource();
    src.buffer = buf;
    src.loop = true;
    var g = ctx.createGain();
    g.gain.value = Number(cfg.get('volume', 0.35));
    src.connect(g);
    g.connect(ctx.destination);
    src.start();
    noiseNode = src;
  } catch (e) {
  }
}
