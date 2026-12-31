export function drawChart(canvas, days, habitCount) {
  if (!canvas) return;
  var w = canvas.clientWidth || 320;
  var h = 120;
  var dpr = window.devicePixelRatio || 1;
  canvas.width = w * dpr;
  canvas.height = h * dpr;
  var g = canvas.getContext('2d');
  g.scale(dpr, dpr);
  g.clearRect(0, 0, w, h);
  var max = Math.max(1, habitCount);
  var bw = (w - 16) / 7;
  days.forEach(function (d, i) {
    var ratio = d.done / max;
    var bh = Math.max(3, (h - 34) * ratio);
    var x = 8 + i * bw + bw * 0.18;
    var y = h - 22 - bh;
    var grad = g.createLinearGradient(0, y, 0, y + bh);
    grad.addColorStop(0, '#3be3c2');
    grad.addColorStop(1, '#35c9ff');
    g.fillStyle = grad;
    g.beginPath();
    if (g.roundRect) g.roundRect(x, y, bw * 0.64, bh, 6);
    else g.rect(x, y, bw * 0.64, bh);
    g.fill();
    g.fillStyle = '#8fa0b5';
    g.font = '10px sans-serif';
    g.textAlign = 'center';
    g.fillText(d.label, x + bw * 0.32, h - 7);
  });
}
