export function filterList(all, q, filter) {
  var f = q.trim().toLowerCase();
  return all.filter(function (a) {
    var name = (a.name || '').toLowerCase();
    var pkg = (a.pkg || '').toLowerCase();
    if (f && name.indexOf(f) < 0 && pkg.indexOf(f) < 0) return false;
    var sys = !!a.system;
    if (filter === 'user' && sys) return false;
    if (filter === 'sys' && !sys) return false;
    return true;
  });
}
