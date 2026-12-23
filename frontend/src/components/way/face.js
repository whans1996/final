// 이름 → 얼굴 색·꾸미기. 같은 이름은 늘 같은 얼굴이다 (UX-18)
const COLORS = ['orange', 'blue', 'peach']
const PROPS = ['sprout', 'helmet', 'scarf', 'none']
const BG = {
  orange: 'bg-(--buddy-face-orange)',
  blue: 'bg-(--buddy-face-blue)',
  peach: 'bg-(--buddy-face-peach)',
}

export function faceOf(name = '') {
  let h = 7
  for (const c of String(name)) h = (h * 31 + c.codePointAt(0)) >>> 0
  const color = COLORS[h % COLORS.length]
  return { color, prop: PROPS[(h >>> 4) % PROPS.length], bg: BG[color], palette: `buddy-${color}` }
}
