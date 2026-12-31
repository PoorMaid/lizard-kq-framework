var SAFE_RE = /^[0-9+\-*/().,%\s a-zA-Zπ√^x²e]+$/;

export function evaluate(src, opt) {
  opt = opt || {};
  var ans = Number(opt.ans) || 0;
  var s = String(src)
    .replace(/Ans/g, '(' + ans + ')')
    .replace(/×/g, '*').replace(/÷/g, '/').replace(/−/g, '-').replace(/＋/g, '+')
    .replace(/π/g, 'PI').replace(/√/g, 'sqrt').replace(/\^/g, '**')
    .replace(/x²/g, '^2');
  if (!SAFE_RE.test(String(src))) throw new Error('非法字符');
  var rest = s.replace(/sqrt|sin|cos|tan|log|ln|PI|E/g, '');
  if (/[a-zA-Z]/.test(rest)) throw new Error('非法函数');
  var rad = !opt.deg;
  var fn = new Function('sin', 'cos', 'tan', 'log', 'sqrt', 'PI', 'E',
    '"use strict";return (' + s + ')');
  return fn(
    function (x) { return Math.sin(rad ? x : x * Math.PI / 180); },
    function (x) { return Math.cos(rad ? x : x * Math.PI / 180); },
    function (x) { return Math.tan(rad ? x : x * Math.PI / 180); },
    Math.log10, Math.sqrt, Math.PI, Math.E
  );
}

export function fmt(n) {
  if (!isFinite(n)) return '∞';
  if (Math.abs(n) >= 1e12 || (Math.abs(n) < 1e-8 && n !== 0)) return n.toExponential(6);
  return String(Math.round(n * 1e10) / 1e10);
}
