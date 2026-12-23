// 물음표 곡선 (UX-17 "물음표를 펴면 길이 된다"). 로고의 "?"와 같은 획을 60마디로 나눠 두고, 말린 정도 c(1 = 물음표, 0 = 곧은 길)로
// 마디마다 꺾인 각도를 줄여 편다. 두 점 사이를 늘 끊김 없이 잇는다. 그림(d 문자열)만 만들고 상태·색은 쓰는 쪽이 정한다.
const M = 60
const CURVES = [
  [24, 38, 24, 18, 40, 6, 60, 6],
  [60, 6, 80, 6, 94, 20, 94, 37],
  [94, 37, 94, 54, 80, 58, 70, 64],
  [70, 64, 62, 69, 60, 74, 60, 84],
  [60, 84, 60, 90, 60, 94, 60, 98],
  [60, 98, 60, 106, 64, 110, 72, 110],
  [72, 110, 95, 110, 115, 110, 138, 110],
]

const points = []
for (const c of CURVES) {
  for (let i = 0; i < 40; i++) {
    const t = i / 40
    const u = 1 - t
    points.push(
      [0, 1].map(
        (k) =>
          u * u * u * c[k] +
          3 * u * u * t * c[k + 2] +
          3 * u * t * t * c[k + 4] +
          t * t * t * c[k + 6],
      ),
    )
  }
}
points.push([138, 110])

const lengths = [0]
for (let i = 1; i < points.length; i++) {
  lengths.push(
    lengths[i - 1] + Math.hypot(points[i][0] - points[i - 1][0], points[i][1] - points[i - 1][1]),
  )
}
const TOTAL = lengths.at(-1)

const angles = []
for (let s = 0, j = 1, prev = -Math.PI / 2; s < M; s++) {
  while (lengths[j] < ((s + 0.5) / M) * TOTAL) j++
  let a = Math.atan2(points[j][1] - points[j - 1][1], points[j][0] - points[j - 1][0])
  while (a - prev > Math.PI) a -= 2 * Math.PI
  while (a - prev < -Math.PI) a += 2 * Math.PI
  angles.push((prev = a))
}

const toPath = (list) => 'M' + list.map(([x, y]) => `${x.toFixed(1)} ${y.toFixed(1)}`).join('L')

/**
 * 앞 역에서 다음 역 (x, y)까지의 길 한 칸. dist = 두 역 사이 거리, scale = 물음표 크기(1이면 높이 약 104).
 * @returns {[string, string]} [파란 물음표 고리, 주황 밑동] path. 펴지면(c=0) 둘이 한 줄이 된다
 */
export function curlTo(c, x, y, dist, scale) {
  const step = (TOTAL * scale + (dist - TOTAL * scale) * Math.pow(1 - c, 2.6)) / M
  const list = [[x, y]]
  for (let i = M - 1; i >= 0; i--) {
    const [px, py] = list[0]
    list.unshift([px - step * Math.cos(angles[i] * c), py - step * Math.sin(angles[i] * c)])
  }
  const cut = Math.round(M * 0.7)
  return [toPath(list.slice(0, cut + 1)), toPath(list.slice(cut))]
}

const STAND = Math.round(M * 0.6)
/** 첫 화면의 큰 물음표: 밑동 (x, y)에 서 있고, 펴지면 theta 쪽으로 곧게 선다 */
export function curlUp(c, x, y, scale, theta = Math.PI / 2) {
  const step = (TOTAL * scale) / M
  const base = Math.PI / 2 + (theta - Math.PI / 2) * (1 - c)
  const list = [[x, y]]
  for (let i = STAND - 1; i >= 0; i--) {
    const a = base + (angles[i] - Math.PI / 2) * c
    list.unshift([list[0][0] - step * Math.cos(a), list[0][1] - step * Math.sin(a)])
  }
  return toPath(list)
}
/** curlUp을 다 폈을 때의 길이 (scale 1) */
export const STAND_LENGTH = (TOTAL * STAND) / M

/** 끝에서 천천히 멎는 0→1 */
export const easeOut = (p) => 1 - Math.pow(1 - Math.max(0, Math.min(1, p)), 3.2)
