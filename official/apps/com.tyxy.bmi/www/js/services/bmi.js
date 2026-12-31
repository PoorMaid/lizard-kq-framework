export var ACTIVITY = [
  { v: 1.2, name: '久坐不动' },
  { v: 1.375, name: '轻度活动（每周 1-3 次）' },
  { v: 1.55, name: '中度活动（每周 3-5 次）' },
  { v: 1.725, name: '高度活动（每周 6-7 次）' },
  { v: 1.9, name: '极高活动（体力劳动）' }
];

export function calc(input) {
  var h = Number(input.h);
  var w = Number(input.w);
  var age = Number(input.age);
  var act = Number(input.act) || 1.2;
  var m = h / 100;
  var bmi = w / (m * m);
  var tag = '正常';
  var color = '#5ee6c8';
  var advice = '体重在正常范围内，保持规律作息和运动。';
  if (bmi < 18.5) {
    tag = '偏瘦'; color = '#4fd1ff';
    advice = '偏瘦：三餐规律，增加优质蛋白与主食，配合力量训练。';
  } else if (bmi < 24) {
    tag = '正常'; color = '#5ee6c8';
  } else if (bmi < 28) {
    tag = '超重'; color = '#ffc07a';
    advice = '超重：控制精制糖和油炸食品，每周 3 次有氧，每次 30 分钟以上。';
  } else {
    tag = '肥胖'; color = '#ff8fa8';
    advice = '肥胖：建议做一次体检，循序渐进减重，每月 1-2kg 更稳。';
  }
  var bmr = 10 * w + 6.25 * h - 5 * age + (input.sex === 'm' ? 5 : -161);
  var tdee = bmr * act;
  return {
    bmi: bmi,
    tag: tag,
    color: color,
    advice: advice,
    bmr: Math.round(bmr),
    tdee: Math.round(tdee),
    water: Math.round(w * 35),
    protein: Math.round(w * 1.2),
    cut: Math.round(tdee - 400),
    bulk: Math.round(tdee + 300)
  };
}

export function bmiMarker(bmi) {
  return Math.max(0, Math.min(100, (bmi - 15) / 20 * 100));
}
