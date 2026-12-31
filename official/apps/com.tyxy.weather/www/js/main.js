import { $, el, clear, on } from './kit/dom.js';
import * as kq from './kit/kq.js';
import { toast } from './kit/sheet.js';
import { bootApp } from './kit/boot.js';
import { wmo, searchUrl, forecastUrl } from './services/weather.js';
import { repo } from './services/repo.js';

var WEEK = ['周日', '周一', '周二', '周三', '周四', '周五', '周六'];

async function boot() {
  bind();
  await repo.load();
  if (repo.city) {
    load();
  } else {
    $('#search').style.display = 'flex';
    $('#now').innerHTML = '';
    $('#now').appendChild(el('div', 'kq-empty', '先搜索并选择一个城市'));
  }
}

function bind() {
  on($('#searchBtn'), 'click', function () {
    var s = $('#search');
    var open = s.style.display !== 'flex';
    s.style.display = open ? 'flex' : 'none';
    if (open) $('#q').focus();
  });
  on($('#doSearch'), 'click', search);
  on($('#q'), 'keydown', function (e) {
    if (e.key === 'Enter') search();
  });
}

async function search() {
  var q = $('#q').value.trim();
  if (!q) return;
  var now = $('#now');
  clear(now);
  now.appendChild(el('div', 'kq-empty', '搜索中…'));
  try {
    var r = await kq.http(searchUrl(q), { method: 'GET' });
    var d = JSON.parse(r.text || '{}');
    if (!d.results || !d.results.length) {
      toast('没找到这个城市');
      clear(now);
      now.appendChild(el('div', 'kq-empty', '换个名字试试'));
      return;
    }
    var x = d.results[0];
    repo.save({ name: x.name, lat: x.latitude, lon: x.longitude, admin: x.admin1 || '', country: x.country || '' });
    load();
  } catch (e) {
    toast('搜索失败');
    clear(now);
    now.appendChild(el('div', 'kq-empty', '搜索失败：' + (kq.errText(e) || '检查网络')));
  }
}

async function load() {
  var city = repo.city;
  if (!city) return;
  $('#city').textContent = city.name + ' · ' + (city.admin || '') + (city.country || '');
  var now = $('#now');
  clear(now);
  now.appendChild(el('div', 'kq-empty', '加载中…'));
  try {
    var r = await kq.http(forecastUrl(city), { method: 'GET' });
    var d = JSON.parse(r.text || '{}');
    if (!d || !d.current) throw new Error('数据为空');
    renderNow(d.current);
    renderDays(d.daily);
  } catch (e) {
    clear(now);
    now.appendChild(el('div', 'kq-empty', '加载失败：' + (kq.errText(e) || '检查网络与网络权限')));
    clear($('#days'));
  }
}

function renderNow(c) {
  var info = wmo(c.weather_code);
  var now = $('#now');
  clear(now);
  var row = el('div', 'now-row');
  row.appendChild(el('div', 'now-icon', info[1]));
  var grow = el('div', 'now-grow');
  grow.appendChild(el('div', 'now-temp', Math.round(c.temperature_2m) + '°'));
  grow.appendChild(el('div', 'now-desc', info[0] + ' · 体感 ' + Math.round(c.apparent_temperature) + '°'));
  row.appendChild(grow);
  now.appendChild(row);

  var grid = el('div', 'now-grid');
  [
    ['湿度', c.relative_humidity_2m + '%'],
    ['风速', Math.round(c.wind_speed_10m) + ' km/h'],
    ['降水', (c.precipitation || 0) + ' mm'],
    ['更新', (c.time || '').slice(11, 16) || '—']
  ].forEach(function (kv) {
    var cell = el('div', 'now-cell');
    cell.appendChild(el('span', 'k', kv[0]));
    cell.appendChild(el('span', '', kv[1]));
    grid.appendChild(cell);
  });
  now.appendChild(grid);
}

function renderDays(day) {
  var box = $('#days');
  clear(box);
  if (!day || !day.time) return;
  for (var i = 0; i < day.time.length; i++) {
    var t = day.time[i];
    var wi = wmo(day.weather_code[i]);
    var dt = new Date(t + 'T00:00:00');
    var label = i === 0 ? '今天' : (i === 1 ? '明天' : WEEK[dt.getDay()]);
    var item = el('div', 'day-item');
    item.appendChild(el('div', 'day-label', label));
    item.appendChild(el('div', 'day-icon', wi[1]));
    item.appendChild(el('div', 'day-desc', wi[0]));
    item.appendChild(el('div', 'day-pop', (day.precipitation_probability_max[i] || 0) + '%'));
    var temp = el('div', 'day-temp');
    temp.appendChild(document.createTextNode(Math.round(day.temperature_2m_max[i]) + '° '));
    var low = el('span', 'low', Math.round(day.temperature_2m_min[i]) + '°');
    temp.appendChild(low);
    item.appendChild(temp);
    box.appendChild(item);
  }
}

bootApp(boot);
