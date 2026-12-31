function fnum(n, p) {
  p = p == null ? 2 : p;
  n = Number(n);
  if (!isFinite(n)) return '0';
  var s = n.toFixed(p);
  return s.replace(/\.?0+$/, '') || '0';
}

var DEFAULTS = {
  '速度':{s:100,t:10}, '密度':{m:1,V:0.001}, '固体压强':{F:100,S:0.02}, '浮力':{V:0.001},
  '功':{F:10,s:5}, '功率':{W:50,t:10}, '机械效率':{y:400,z:500}, '滑轮组效率':{G:100,F:60},
  '欧姆定律':{U:3,R:10}, '电功率':{U:220,I:0.5}, '电功':{U:220,I:1,t:60}, '电热':{I:2,R:10,t:60},
  '吸放热':{m:1,dt:20}, '杠杆平衡':{F1:10,L1:0.5,L2:0.2}, '物质的量':{m:36}, '浓度':{n:0.5,V:1},
  '溶质质量分数':{a:10,b:100}, '溶液稀释':{c1:1,V1:0.1,c2:0.5}, '勾股定理':{a:3,b:4}, '扇形面积':{r:2}
};

var CALCS = [
 {n:"速度", f:"v = s ÷ t", cat:"物理", d:"s 路程(m)，t 时间(s)，v 速度(m/s)", k:[["s","路程","m"],["t","时间","s"]], calc:function(v){ return fnum(v.s/v.t,3)+" m/s（"+(v.s/v.t*3.6).toFixed(2)+" km/h）"; }},
 {n:"密度", f:"ρ = m ÷ V", cat:"物理", d:"m 质量(kg)，V 体积(m³)", k:[["m","质量","kg"],["V","体积","m³"]], calc:function(v){ return fnum(v.m/v.V,3)+" kg/m³"; }},
 {n:"重力", f:"G = m × g", cat:"物理", d:"g 取 10 N/kg", k:[["m","质量","kg"],["g","g","N/kg"]], init:{g:10}, calc:function(v){ return fnum(v.m*v.g,2)+" N"; }},
 {n:"固体压强", f:"p = F ÷ S", cat:"物理", d:"F 压力(N)，S 受力面积(m²)，1 Pa = 1 N/m²", k:[["F","压力","N"],["S","受力面积","m²"]], calc:function(v){ return fnum(v.F/v.S,2)+" Pa"; }},
 {n:"液体压强", f:"p = ρgh", cat:"物理", d:"ρ 液体密度，h 深度(m)，g 取 10", k:[["r","密度","kg/m³"],["h","深度","m"],["g","g","N/kg"]], init:{r:1000,g:10}, calc:function(v){ return fnum(v.r*v.g*v.h,2)+" Pa"; }},
 {n:"浮力", f:"F浮 = ρ液 g V排", cat:"物理", d:"V排 排开液体体积(m³)", k:[["r","液体密度","kg/m³"],["V","V排","m³"],["g","g","N/kg"]], init:{r:1000,g:10}, calc:function(v){ return fnum(v.r*v.g*v.V,2)+" N"; }},
 {n:"功", f:"W = F × s", cat:"物理", d:"F 力(N)，s 沿力方向位移(m)", k:[["F","力","N"],["s","位移","m"]], calc:function(v){ return fnum(v.F*v.s,2)+" J"; }},
 {n:"功率", f:"P = W ÷ t", cat:"物理", d:"W 功(J)，t 时间(s)", k:[["W","功","J"],["t","时间","s"]], calc:function(v){ return fnum(v.W/v.t,2)+" W"; }},
 {n:"机械效率", f:"η = W有 ÷ W总", cat:"物理", d:"结果按百分数显示，η 一定小于 100%", k:[["y","W有","J"],["z","W总","J"]], calc:function(v){ return fnum(v.y/v.z*100,1)+" %"; }},
 {n:"滑轮组效率", f:"η = G ÷ (nF)", cat:"物理", d:"n 承担物重的绳子段数，F 拉力", k:[["G","物重","N"],["n","段数 n","段"],["F","拉力","N"]], init:{n:2}, calc:function(v){ return fnum(v.G/(v.n*v.F)*100,1)+" %"; }},
 {n:"欧姆定律", f:"I = U ÷ R", cat:"物理", d:"U 电压(V)，R 电阻(Ω)", k:[["U","电压","V"],["R","电阻","Ω"]], calc:function(v){ return fnum(v.U/v.R,3)+" A"; }},
 {n:"电功率", f:"P = U × I", cat:"物理", d:"纯电阻电路还可用 P = I²R、P = U²/R", k:[["U","电压","V"],["I","电流","A"]], calc:function(v){ return fnum(v.U*v.I,2)+" W"; }},
 {n:"电功", f:"W = U I t", cat:"物理", d:"t 用秒；1 kW·h = 3.6×10⁶ J", k:[["U","电压","V"],["I","电流","A"],["t","时间","s"]], calc:function(v){ return fnum(v.U*v.I*v.t,1)+" J（"+fnum(v.U*v.I*v.t/3600000,3)+" kW·h）"; }},
 {n:"电热", f:"Q = I² R t", cat:"物理", d:"焦耳定律，t 用秒", k:[["I","电流","A"],["R","电阻","Ω"],["t","时间","s"]], calc:function(v){ return fnum(v.I*v.I*v.R*v.t,2)+" J"; }},
 {n:"吸放热", f:"Q = c m Δt", cat:"物理", d:"水的比热容 c = 4.2×10³ J/(kg·℃)", k:[["c","比热容","J/(kg·℃)"],["m","质量","kg"],["dt","温差 Δt","℃"]], init:{c:4200}, calc:function(v){ return fnum(v.c*v.m*v.dt,0)+" J"; }},
 {n:"杠杆平衡", f:"F₁ L₁ = F₂ L₂", cat:"物理", d:"求 F₂：F₂ = F₁L₁ ÷ L₂", k:[["F1","F₁","N"],["L1","L₁","m"],["L2","L₂","m"]], calc:function(v){ return "F₂ = "+fnum(v.F1*v.L1/v.L2,2)+" N"; }},
 {n:"物质的量", f:"n = m ÷ M", cat:"化学", d:"m 质量(g)，M 摩尔质量(g/mol)", k:[["m","质量","g"],["M","摩尔质量","g/mol"]], init:{M:18}, calc:function(v){ return fnum(v.m/v.M,3)+" mol"; }},
 {n:"浓度", f:"c = n ÷ V", cat:"化学", d:"n 溶质物质的量(mol)，V 溶液体积(L)", k:[["n","n","mol"],["V","体积","L"]], calc:function(v){ return fnum(v.n/v.V,3)+" mol/L"; }},
 {n:"溶质质量分数", f:"ω = m质 ÷ m液 ×100%", cat:"化学", d:"m液 = m质 + m剂", k:[["a","溶质质量","g"],["b","溶液质量","g"]], calc:function(v){ return fnum(v.a/v.b*100,2)+" %"; }},
 {n:"溶液稀释", f:"c₁V₁ = c₂V₂", cat:"化学", d:"求 V₂：V₂ = c₁V₁ ÷ c₂", k:[["c1","c₁","mol/L"],["V1","V₁","L"],["c2","c₂","mol/L"]], calc:function(v){ return "V₂ = "+fnum(v.c1*v.V1/v.c2,3)+" L"; }},
 {n:"一元二次方程", f:"ax² + bx + c = 0", cat:"数学", d:"Δ = b²-4ac，Δ<0 无实数根", k:[["a","a",""],["b","b",""],["c","c",""]], init:{a:1,b:0,c:0}, calc:function(v){
    var a=v.a,b=v.b,c=v.c; if(!a) return "a 不能为 0";
    var d=b*b-4*a*c;
    if(d<0) return "Δ = "+fnum(d,2)+"，无实数根";
    var x1=(-b+Math.sqrt(d))/(2*a), x2=(-b-Math.sqrt(d))/(2*a);
    return "Δ = "+fnum(d,2)+"；x₁ = "+fnum(x1,4)+"，x₂ = "+fnum(x2,4);
 }},
 {n:"抛物线顶点", f:"x = -b/(2a)，y = (4ac-b²)/(4a)", cat:"数学", d:"y = ax²+bx+c 的顶点坐标", k:[["a","a",""],["b","b",""],["c","c",""]], init:{a:1,b:0,c:0}, calc:function(v){
    if(!v.a) return "a 不能为 0";
    return "顶点 ("+fnum(-v.b/(2*v.a),4)+", "+fnum((4*v.a*v.c-v.b*v.b)/(4*v.a),4)+")";
 }},
 {n:"勾股定理", f:"c = √(a² + b²)", cat:"数学", d:"直角三角形斜边", k:[["a","直角边 a",""],["b","直角边 b",""]], calc:function(v){ return "c = "+fnum(Math.sqrt(v.a*v.a+v.b*v.b),4); }},
 {n:"扇形面积", f:"S = n π r² ÷ 360", cat:"数学", d:"n 圆心角度数，r 半径", k:[["n","圆心角","°"],["r","半径",""]], init:{n:60}, calc:function(v){ return fnum(v.n*Math.PI*v.r*v.r/360,4)+" （平方单位）"; }}
];

CALCS.forEach(function(c) { if (!c.init) c.init = DEFAULTS[c.n] || {}; });

export var CALCS_LIST = CALCS;
