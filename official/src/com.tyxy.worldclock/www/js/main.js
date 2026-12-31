import { el, bar, body, store, pad, tip } from './app.js';

var CITIES = [
  ['北京', 'Asia/Shanghai'],
  ['香港', 'Asia/Hong_Kong'],
  ['台北', 'Asia/Taipei'],
  ['东京', 'Asia/Tokyo'],
  ['首尔', 'Asia/Seoul'],
  ['新加坡', 'Asia/Singapore'],
  ['曼谷', 'Asia/Bangkok'],
  ['雅加达', 'Asia/Jakarta'],
  ['孟买', 'Asia/Kolkata'],
  ['迪拜', 'Asia/Dubai'],
  ['莫斯科', 'Europe/Moscow'],
  ['伊斯坦布尔', 'Europe/Istanbul'],
  ['开罗', 'Africa/Cairo'],
  ['约翰内斯堡', 'Africa/Johannesburg'],
  ['拉各斯', 'Africa/Lagos'],
  ['柏林', 'Europe/Berlin'],
  ['巴黎', 'Europe/Paris'],
  ['伦敦', 'Europe/London'],
  ['里斯本', 'Europe/Lisbon'],
  ['纽约', 'America/New_York'],
  ['芝加哥', 'America/Chicago'],
  ['丹佛', 'America/Denver'],
  ['洛杉矶', 'America/Los_Angeles'],
  ['温哥华', 'America/Vancouver'],
  ['墨西哥城', 'America/Mexico_City'],
  ['圣保罗', 'America/Sao_Paulo'],
  ['布宜诺斯艾利斯', 'America/Argentina/Buenos_Aires'],
  ['悉尼', 'Australia/Sydney'],
  ['墨尔本', 'Australia/Melbourne'],
  ['奥克兰', 'Pacific/Auckland']
];

var root = document.getElementById('root');
var db = store('worldclock.json', { fav: ['北京', '东京', '伦敦', '纽约'] });
var bodyEl;
var timer = 0;

function offsetOf(tz, d) {
  try {
    var parts = new Intl.DateTimeFormat('en-US', {
      timeZone: tz,
      hour12: false,
      year: 'numeric', month: '2-digit', day: '2-digit',
      hour: '2-digit', minute: '2-digit', second: '2-digit'
    }).formatToParts(d);
    var m = {};
    parts.forEach(function (p) {
      m[p.type] = p.value;
    });
    var asUtc = Date.UTC(parseInt(m.year, 10), parseInt(m.month, 10) - 1, parseInt(m.day, 10), parseInt(m.hour, 10) % 24, parseInt(m.minute, 10), parseInt(m.second, 10));
    return Math.round((asUtc - d.getTime()) / 60000);
  } catch (e) {
    return 0;
  }
}

function timeOf(tz, d) {
  try {
    return new Intl.DateTimeFormat('en-GB', {
      timeZone: tz,
      hour12: false,
      hour: '2-digit', minute: '2-digit'
    }).format(d);
  } catch (e) {
    return '--:--';
  }
}

function dateOf(tz, d) {
  try {
    return new Intl.DateTimeFormat('zh-CN', {
      timeZone: tz,
      month: '2-digit', day: '2-digit', weekday: 'short'
    }).format(d);
  } catch (e) {
    return '';
  }
}

function diffText(min) {
  if (min === 0) return '与本地相同';
  var sign = min > 0 ? '+' : '-';
  var a = Math.abs(min);
  var h = Math.floor(a / 60);
  var m = a % 60;
  return '比本地' + (min > 0 ? '快' : '慢') + ' ' + h + ' 小时' + (m ? ' ' + m + ' 分' : '');
}

function localOffset() {
  return -new Date().getTimezoneOffset();
}

function isFav(name) {
  return (db.data.fav || []).indexOf(name) >= 0;
}

function toggleFav(name) {
  var list = db.data.fav || [];
  var i = list.indexOf(name);
  if (i >= 0) {
    list.splice(i, 1);
  } else {
    list.push(name);
  }
  db.data.fav = list;
  db.saveSoon();
  render();
}

function render() {
  if (!bodyEl) return;
  bodyEl.innerHTML = '';
  var now = new Date();
  var mine = localOffset();
  var favList = db.data.fav || [];
  var favRows = CITIES.filter(function (c) {
    return favList.indexOf(c[0]) >= 0;
  });
  var rest = CITIES.filter(function (c) {
    return favList.indexOf(c[0]) < 0;
  });
  var head = el('div', 'card');
  head.style.cssText = 'display:flex;align-items:center;gap:12px';
  var hg = el('div', 'grow');
  hg.appendChild(el('div', 'faint', '本机时间'));
  var hv = el('div', 'mono');
  hv.style.cssText = 'font-size:26px;font-weight:600;letter-spacing:0.5px';
  hv.textContent = pad(now.getHours()) + ':' + pad(now.getMinutes()) + ':' + pad(now.getSeconds());
  hg.appendChild(hv);
  head.appendChild(hg);
  var tz = el('div', 'muted');
  tz.style.textAlign = 'right';
  tz.textContent = 'UTC' + (mine >= 0 ? '+' : '-') + (Math.abs(mine) / 60);
  head.appendChild(tz);
  bodyEl.appendChild(head);
  function section(title, list) {
    if (!list.length) return;
    bodyEl.appendChild(el('div', 'faint', title));
    var card = el('div', 'card flat');
    list.forEach(function (c) {
      var row = el('div', 'row');
      var g = el('div', 'grow');
      g.appendChild(el('div', 't', c[0]));
      var off = offsetOf(c[1], now);
      g.appendChild(el('div', 's', diffText(off - mine)));
      row.appendChild(g);
      var right = el('div');
      right.style.cssText = 'text-align:right;flex:0 0 auto';
      var t = el('div', 'mono');
      t.style.cssText = 'font-size:17px;font-weight:600';
      t.textContent = timeOf(c[1], now);
      right.appendChild(t);
      right.appendChild(el('div', 's', dateOf(c[1], now)));
      row.appendChild(right);
      var star = el('div');
      star.style.cssText = 'flex:0 0 auto;width:26px;text-align:center;font-size:15px;color:' + (isFav(c[0]) ? '#3be3c2' : '#5c6a7e');
      star.textContent = isFav(c[0]) ? '★' : '☆';
      star.addEventListener('click', function (ev) {
        ev.stopPropagation();
        toggleFav(c[0]);
      });
      row.appendChild(star);
      card.appendChild(row);
    });
    bodyEl.appendChild(card);
  }
  section('常用城市', favRows);
  section('全部城市', rest);
  var hint = el('div', 'faint');
  hint.style.marginTop = '6px';
  hint.textContent = '点亮星标可把城市固定在顶部';
  bodyEl.appendChild(hint);
}

function boot() {
  db.load().then(function () {
    if (!db.data.fav) db.data.fav = [];
    render();
  });
  root.innerHTML = '';
  root.appendChild(bar('世界时钟', '三十个城市 · 每次进入按当前时间刷新', []));
  bodyEl = body();
  root.appendChild(bodyEl);
  timer = setInterval(render, 1000);
  document.addEventListener('visibilitychange', function () {
    if (document.hidden) {
      render();
    }
  });
}

window.addEventListener('pagehide', function () {
  clearInterval(timer);
  db.save();
});

boot();
