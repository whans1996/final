// 길의 좌표 계산 (UX-18). 그림을 그리지 않고 숫자만 돌려준다: 큰 길 WayRoad.vue와 지도 CityMap.vue가 함께 쓴다.

const lerp3 = (s, t) => {
  const u = 1 - t
  return [0, 1].map(
    (k) =>
      u * u * u * s[0][k] + 3 * u * u * t * s[1][k] + 3 * u * t * t * s[2][k] + t * t * t * s[3][k],
  )
}
const r1 = (n) => Math.round(n * 10) / 10

/** 곡선 조각들 → svg path의 d */
export const pathOf = (segments) =>
  `M${segments[0][0].map(r1).join(' ')}` +
  segments
    .map(
      (s) =>
        `C${s
          .slice(1)
          .map((p) => p.map(r1).join(' '))
          .join(' ')}`,
    )
    .join('')

/**
 * 곡선 조각들을 잘게 나눠 길이를 잰다 (DOM 없이).
 * @returns {{ total: number, at: (len: number) => [number, number], ends: number[] }} ends[i] = i번째 조각 끝까지의 길이
 */
export function measure(segments, n = 40) {
  const pts = [segments[0][0]]
  const cum = [0]
  const ends = []
  for (const s of segments) {
    for (let i = 1; i <= n; i++) {
      const p = lerp3(s, i / n)
      const q = pts.at(-1)
      pts.push(p)
      cum.push(cum.at(-1) + Math.hypot(p[0] - q[0], p[1] - q[1]))
    }
    ends.push(cum.at(-1))
  }
  const total = cum.at(-1)
  const at = (len) => {
    const l = Math.max(0, Math.min(total, len))
    let lo = 0
    let hi = cum.length - 1
    while (hi - lo > 1) {
      const mid = (lo + hi) >> 1
      if (cum[mid] <= l) lo = mid
      else hi = mid
    }
    const k = (l - cum[lo]) / (cum[hi] - cum[lo] || 1)
    return [0, 1].map((i) => pts[lo][i] + (pts[hi][i] - pts[lo][i]) * k)
  }
  return { total, at, ends }
}

/** 점선이 길 양 끝에서 잘리지 않게 길이에 맞춰 나눈다 */
export function fitDash(length, dash = 18, gap = 17, edge = 6) {
  const n = Math.max(1, Math.round((length - 2 * edge + gap) / (dash + gap)))
  const k = (length - 2 * edge) / (n * dash + (n - 1) * gap)
  return { array: `${r1(dash * k)} ${r1(gap * k)}`, offset: -edge }
}

/** 두 점을 부드럽게 잇는 조각. v면 세로로 흐른다 */
const join = (a, b, v) => {
  const m = v ? (a[1] + b[1]) / 2 : (a[0] + b[0]) / 2
  return v ? [a, [a[0], m], [b[0], m], b] : [a, [m, a[1]], [m, b[1]], b]
}

/** 이보다 좁으면 세로 길 */
export const VERTICAL_UNDER = 600

/**
 * 정류장 n개짜리 큰 길의 배치. 길의 양 끝은 화면 밖으로 이어진다.
 * @param {{ count: number, width: number, goal?: boolean, buddy?: number, road?: number }} o
 */
export function roadLayout({ count, width, goal = false, buddy = 118, road = 44 }) {
  const vertical = width < VERTICAL_UNDER
  const n = Math.max(1, count)
  const segments = []
  let stops
  let height
  let end = null
  if (vertical) {
    const gap = 124
    const top = buddy + 8
    stops = Array.from({ length: n }, (_, i) => [width * (i % 2 ? 0.64 : 0.36), top + i * gap])
    const [x, y] = stops[0]
    segments.push([
      [width + 70, y - 76],
      [width * 0.6, y - 76],
      [x, y - 70],
      [x, y],
    ])
    for (let i = 1; i < n; i++) segments.push(join(stops[i - 1], stops[i], true))
    const last = stops.at(-1)
    const dir = last[0] < width / 2 ? -1 : 1
    if (goal) {
      // 도착 문은 길이 끝나는 아래 가운데에 선다 (문 높이 140 + 마지막 이름 자리)
      end = [width / 2, last[1] + 210]
      segments.push(join(last, end, true))
      height = end[1] + 64
    } else {
      segments.push([
        last,
        [last[0], last[1] + 46],
        [last[0] + dir * 14, last[1] + 56],
        [dir < 0 ? -70 : width + 70, last[1] + 56],
      ])
      height = last[1] + 56 + road / 2 + 8
    }
  } else {
    const left = Math.max(70, Math.min(110, width / (n * 2 + 1)))
    const right = goal ? 210 : left
    const step = n > 1 ? (width - left - right) / (n - 1) : 0
    const base = buddy + 34
    stops = Array.from({ length: n }, (_, i) => [
      n > 1 ? left + i * step : width * (goal ? 0.3 : 0.5),
      base + (i % 2 ? -14 : 14),
    ])
    const far = 700
    segments.push(join([-far, stops[0][1]], stops[0]))
    for (let i = 1; i < n; i++) segments.push(join(stops[i - 1], stops[i]))
    const last = stops.at(-1)
    if (goal) end = [width - 74, base]
    segments.push(join(last, [width + far, end ? end[1] : last[1]]))
    height = base + 14 + road / 2 + 8
  }
  const m = measure(segments)
  return {
    vertical,
    width,
    height: Math.ceil(height),
    stops,
    end,
    d: pathOf(segments),
    total: m.total,
    at: m.at,
    /** 정류장 i까지의 길이 */
    stopLength: stops.map((_, i) => m.ends[i]),
    dash: fitDash(m.total),
  }
}
