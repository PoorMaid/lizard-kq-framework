import * as kq from '../kit/kq.js';

export function createWatcher(onNew) {
  var timer = 0;
  var last = '';
  var suppressUntil = 0;
  var running = false;
  var busy = false;
  var fails = 0;

  async function tick() {
    if (!running || document.hidden || busy) return;
    if (Date.now() < suppressUntil) return;
    busy = true;
    try {
      var text = await kq.clipGet();
      fails = 0;
      if (!text) return;
      text = String(text);
      if (text === last) return;
      last = text;
      onNew(text);
    } catch (e) {
      fails++;
      if (fails === 3 && onNew.error) onNew.error(kq.errText(e));
    } finally {
      busy = false;
    }
  }

  return {
    start(ms) {
      if (running) return;
      running = true;
      timer = setInterval(tick, ms || 1800);
      tick();
    },
    stop() {
      running = false;
      clearInterval(timer);
    },
    suppress(ms) {
      suppressUntil = Date.now() + (ms || 1200);
    },
    seen(text) {
      last = String(text || '');
    },
    async once() {
      var t = await kq.clipGet();
      last = String(t || '');
      return t;
    }
  };
}
