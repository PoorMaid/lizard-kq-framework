import { listDir } from '../api/kq.js';
import { kindOf, joinPath } from '../core/fmt.js';

export var SKIP_DIRS = ['android', '.thumbnails', '.trash', 'lost.dir', 'node_modules', '.git', '$recycle.bin', '.cache', '.temp', '.trashes', '.idea', '.gradle', '.nomedia'];

export var PRESETS = [
  { id: 'all', label: '内部存储（全部）', path: '' },
  { id: 'dcim', label: '相机 DCIM', path: 'DCIM' },
  { id: 'pictures', label: '图片 Pictures', path: 'Pictures' },
  { id: 'screenshots', label: '截图 Screenshots', path: 'Pictures/Screenshots' },
  { id: 'download', label: '下载 Download', path: 'Download' },
  { id: 'movies', label: '视频 Movies', path: 'Movies' },
  { id: 'music', label: '音乐 Music', path: 'Music' }
];

function isHidden(name) {
  return name.charAt(0) === '.';
}

function skipName(name, includeHidden) {
  var low = name.toLowerCase();
  if (SKIP_DIRS.indexOf(low) >= 0) return true;
  if (!includeHidden && isHidden(name)) return true;
  return false;
}

export async function scan(opts, onProgress, cancel) {
  var o = opts || {};
  var root = o.root == null ? '' : String(o.root);
  var maxDepth = o.maxDepth || 7;
  var maxFiles = o.maxFiles || 8000;
  var timeLimit = o.timeLimit || 180000;
  var includeHidden = !!o.includeHidden;
  var batch = 6;
  var t0 = Date.now();
  var files = [];
  var seen = new Set();
  var dirs = 0;
  var errors = 0;
  var errorSample = [];
  var truncated = '';
  var frontier = [{ p: root, d: 0 }];
  var lastReport = 0;

  function report(extra) {
    if (!onProgress) return;
    var now = Date.now();
    if (now - lastReport < 120 && !extra) return;
    lastReport = now;
    onProgress({
      dirs: dirs,
      files: files.length,
      current: extra && extra.path ? extra.path : '',
      depth: extra && extra.depth != null ? extra.depth : 0,
      elapsed: now - t0
    });
  }

  report({ path: root, depth: 0 });

  while (frontier.length) {
    if (cancel && cancel.cancelled) { truncated = 'cancelled'; break; }
    if (Date.now() - t0 > timeLimit) { truncated = 'timeout'; break; }
    if (files.length >= maxFiles) { truncated = 'files'; break; }

    var next = [];
    for (var i = 0; i < frontier.length; i += batch) {
      if (cancel && cancel.cancelled) { truncated = 'cancelled'; break; }
      if (Date.now() - t0 > timeLimit) { truncated = 'timeout'; break; }
      if (files.length >= maxFiles) { truncated = 'files'; break; }

      var slice = frontier.slice(i, i + batch);
      var results = await Promise.all(slice.map(function (job) {
        return listDir(job.p, 'shared').then(function (r) {
          return { job: job, ok: true, items: r.items };
        }).catch(function (e) {
          return { job: job, ok: false, err: e && (e.data && e.data.err ? e.data.err : e.message) };
        });
      }));

      for (var j = 0; j < results.length; j++) {
        var r0 = results[j];
        dirs++;
        if (!r0.ok) {
          errors++;
          if (errorSample.length < 6) errorSample.push(String(r0.err || '读取失败'));
          report({ path: r0.job.p, depth: r0.job.d });
          continue;
        }
        var list = r0.items.slice().sort(function (a, b) {
          return (b.dir ? 1 : 0) - (a.dir ? 1 : 0) || a.name.localeCompare(b.name);
        });
        for (var k = 0; k < list.length; k++) {
          var it = list[k];
          var p = joinPath(r0.job.p, it.name);
          if (it.dir) {
            if (r0.job.d + 1 <= maxDepth && !skipName(it.name, includeHidden)) {
              next.push({ p: p, d: r0.job.d + 1 });
            }
            continue;
          }
          if (!includeHidden && isHidden(it.name)) continue;
          var kind = kindOf(it.name);
          if (!kind) continue;
          if (seen.has(p)) continue;
          seen.add(p);
          files.push({ p: p, s: it.size, t: it.time, k: kind });
          if (files.length >= maxFiles) { truncated = 'files'; break; }
        }
        report({ path: r0.job.p, depth: r0.job.d });
      }
      if (truncated === 'files' || truncated === 'timeout' || truncated === 'cancelled') break;
    }
    if (truncated === 'files' || truncated === 'timeout' || truncated === 'cancelled') break;
    frontier = next;
  }

  report({ path: '', depth: 0 });
  return {
    files: files,
    dirs: dirs,
    errors: errors,
    errorSample: errorSample,
    truncated: truncated,
    elapsed: Date.now() - t0,
    root: root
  };
}
