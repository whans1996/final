// 동네 지도의 배치 계산 (UX-18 AC9~AC13). 그림을 그리지 않고 숫자와 path만 돌려준다: CityMap.vue와 "보는 법"이 함께 쓴다.
// 층 = 구역, 모듈(묶음) = 건물, 고른 흐름 = 큰길 위의 주황 길. 설정·테스트·기타는 "길 밖의 건물"이다.
// 넓으면 큰길이 가로로, 좁으면(NARROW 미만) 세로로 선다. 큰길은 함수 하나(avenue)라서 캐릭터 자리는 t(가로면 x, 세로면 y) 하나로 정한다.
// 단위는 16px 기준이다. 화면은 rem으로 놓아 큰 모니터에서 글자와 같이 커진다.

export const ZONES = [
  { key: 'SCREEN', label: '화면', help: '사용자가 보는 곳', tone: 1 },
  { key: 'API', label: '입구', help: '요청을 받는 곳', tone: 2 },
  { key: 'SERVICE', label: '처리', help: '규칙을 지키는 곳', tone: 3 },
  { key: 'DATA', label: '저장', help: 'DB를 읽고 쓰는 곳', tone: 4 },
]
export const OUTSIDE = {
  key: 'OUTSIDE',
  label: '길 밖의 건물',
  help: '설정처럼 요청이 직접 지나지 않는 곳',
  tone: 0,
}
export const NARROW = 760

const BUILDING_H = 74
const OUT_H = 54
const ROAD = 46 // 큰길 폭
const LANE = 30 // 구역 사이 길 폭
const YARD = 39 // 위쪽 건물과 큰길 사이 (캐릭터가 서도 이름을 가리지 않는다)
const PAD = 22
const GAP = 16
const MIN_W = 112
const MAX_W = 152

const r1 = (n) => Math.round(n * 10) / 10
const tail = (path) =>
  String(path ?? '')
    .split('/')
    .filter(Boolean)

/** 모듈 이름에서 내부 층 표시(`auth@DATA`)를 떼고, 이름이 없으면 폴더 이름을 쓴다 */
export function buildingName(module) {
  const strip = (s) => String(s ?? '').replace(/@[A-Z_]*$/, '')
  const name = strip(module.name) || tail(strip(module.key)).at(-1) || '이름 없는 묶음'
  return name === '(root)' ? '맨 위 폴더' : name
}

/**
 * GET /map → 구역과 건물. 흐름이 지나는 건물을 지나는 차례대로 앞에 두고, 나머지는 파일이 많은 순서다.
 * 차례는 볼 수 있는 흐름 전체로 정한다: 흐름을 바꿔 골라도 건물이 자리를 옮기지 않는다.
 * @param {{ layers?: object[] } | null} map
 * @param {{ steps: { fileId: number }[] }[]} flows
 */
export function cityOf(map, flows = []) {
  const byFile = new Map()
  const zones = [...ZONES, OUTSIDE].map((z) => ({ ...z, buildings: [] }))
  for (const layer of map?.layers ?? []) {
    const zone = zones.find((z) => z.key === layer.group) ?? zones.at(-1)
    for (const m of layer.modules ?? []) {
      if (!m.files?.length) continue
      const b = {
        key: m.key,
        zone: zone.key,
        name: buildingName(m),
        summary: m.summary ?? null,
        files: m.files,
      }
      zone.buildings.push(b)
      for (const f of m.files) byFile.set(f.fileId, b)
    }
  }
  const seen = new Map()
  for (const flow of flows)
    flow.steps.forEach((s, i) => {
      const b = byFile.get(s.fileId)
      if (!b) return
      const old = seen.get(b.key) ?? { sum: 0, n: 0 }
      seen.set(b.key, { sum: old.sum + i, n: old.n + 1 })
    })
  const at = (b) => {
    const s = seen.get(b.key)
    return s ? s.sum / s.n : Infinity
  }
  for (const zone of zones) {
    zone.buildings.sort((a, b) => {
      const [x, y] = [at(a), at(b)]
      return x !== y ? x - y : b.files.length - a.files.length || a.key.localeCompare(b.key)
    })
    // 이름이 같은 건물(auth/dto·study/dto)은 앞 폴더를 붙여 나눈다
    for (const b of zone.buildings) {
      const folders = tail(b.key.replace(/@[A-Z_]*$/, ''))
      if (folders.at(-1) !== b.name) continue
      if (zone.buildings.filter((o) => o.name === b.name).length > 1)
        b.label = folders.slice(-2).join('/')
    }
    zone.used = zone.buildings.filter((b) => seen.has(b.key)).length
  }
  return { zones, byFile }
}

/**
 * 흐름 단계 → 멈추는 건물. 이어진 단계가 같은 건물이면 한 번만 멈춘다.
 * @returns {{ stops: { building: object, steps: object[] }[], missing: object[] }} missing = 지도에 없는 파일의 단계
 */
export function stopsOf(steps, byFile) {
  const stops = []
  const missing = []
  for (const step of steps ?? []) {
    const building = byFile.get(step.fileId)
    if (!building) {
      missing.push(step)
      continue
    }
    if (stops.at(-1)?.building === building) stops.at(-1).steps.push(step)
    else stops.push({ building, steps: [step] })
  }
  return { stops, missing }
}

/** 자리가 모자라면 마지막 칸을 "N개 더"로 바꾼다. 고른 흐름이 지나는 건물(must)은 늘 보인다 */
function fit(buildings, cap, must) {
  if (buildings.length <= cap) return { shown: buildings, more: 0 }
  const shown = buildings.slice(0, cap - 1)
  for (const b of buildings.slice(cap - 1).filter((x) => must.has(x.key))) {
    const at = shown.findLastIndex((x) => !must.has(x.key))
    if (at >= 0) shown[at] = b
  }
  return { shown, more: buildings.length - shown.length }
}
const moreOf = (zone, n) => ({ key: `${zone.key}:more`, zone: zone.key, more: n })

const line = (points) => `M${points.map(([x, y]) => `${r1(x)} ${r1(y)}`).join('L')}`
function sample(from, to, fn, step = 12) {
  const n = Math.max(1, Math.ceil(Math.abs(to - from) / step))
  return Array.from({ length: n + 1 }, (_, i) => fn(from + ((to - from) * i) / n))
}

/** 건물·길·이름을 피해 나무를 심는다 (자리는 늘 같다) */
function plant({ width, height, rects, avenue, vertical, lanes }) {
  const trees = []
  const want = Math.min(26, Math.round((width * height) / 21000))
  const free = (x, y) =>
    x > 14 &&
    y > 16 &&
    x < width - 14 &&
    y < height - 16 &&
    rects.every((r) => x < r.x - 13 || x > r.x + r.w + 13 || y < r.y - 15 || y > r.y + r.h + 21) &&
    Math.abs(vertical ? x - avenue(y) : y - avenue(x)) > ROAD / 2 + 16 &&
    lanes.every((f) => Math.abs(vertical ? y - f(x) : x - f(y)) > LANE / 2 + 13) &&
    trees.every(([a, b]) => Math.hypot(a - x, b - y) > 17)
  for (let k = 1; k < 420 && trees.length < want; k++) {
    const x = ((k * 0.61803) % 1) * width
    const y = ((k * 0.75488 + 0.31) % 1) * height
    if (!free(x, y)) continue
    trees.push([r1(x), r1(y)])
    if (k % 2 && free(x + 17, y + 9)) trees.push([r1(x + 17), r1(y + 9)])
  }
  return trees
}

/**
 * @param {{ zones: object[] }} city cityOf의 결과
 * @param {{ width: number, stops?: { building: object }[] }} o
 */
export function cityLayout(city, { width, stops = [] }) {
  const must = new Set(stops.map((s) => s.building.key))
  const zones = city.zones.filter((z) => z.key !== OUTSIDE.key && z.buildings.length)
  const outside = city.zones.find((z) => z.key === OUTSIDE.key && z.buildings.length) ?? null
  const args = { width, zones, outside, must }
  const plan = width < NARROW ? tall(args) : wide(args)
  const place = new Map(plan.buildings.map((b) => [b.key, b]))
  const { avenue, vertical } = plan
  const point = (t) => (vertical ? [avenue(t), t] : [t, avenue(t)])

  // 멈추는 곳마다 큰길의 자리(t)와 건물 문까지의 짧은 길
  const doors = stops.map(({ building }) => {
    // 칸이 모자라 접힌 건물이면 그 구역의 "N개 더" 앞에 선다
    const b = place.get(building.key) ?? place.get(`${building.zone}:more`)
    // 길 밖의 건물에 멈추면 큰길 끝에서 내려간다
    const [x, y] = point(b.t)
    const end = vertical
      ? [b.x + b.w / 2 < x ? b.x + b.w - 6 : b.x + 6, y]
      : [x, b.y + b.h / 2 < y ? b.y + b.h - 2 : b.y + 6]
    return { t: b.t, end }
  })
  const ts = doors.map((d) => d.t)
  const route = doors.length
    ? [
        line(sample(Math.min(...ts), Math.max(...ts), point)),
        ...doors.map((d) => line([point(d.t), d.end])),
      ].join('')
    : null
  const long = vertical ? plan.outTop : width
  return {
    vertical,
    width,
    height: plan.height,
    zones: plan.areas,
    outside: plan.outside,
    buildings: plan.buildings,
    lanes: plan.lanes.map((f) =>
      line(
        vertical
          ? sample(-20, width + 20, (x) => [x, f(x)])
          : sample(-20, plan.outTop + 8, (y) => [f(y), y]),
      ),
    ),
    // 큰길은 지도 밖으로 이어진다. 세로 길은 길 밖의 건물 앞에서 끝난다
    avenue: line(sample(-30, vertical ? long + 8 : long + 30, point)),
    avenueWidth: ROAD,
    laneWidth: LANE,
    point,
    stopAt: ts,
    route,
    trees: plant({
      width,
      height: plan.height,
      avenue: vertical ? (y) => (y > plan.outTop ? -999 : avenue(y)) : avenue,
      vertical,
      lanes: plan.lanes,
      rects: [
        ...plan.buildings.map((b) => ({ x: b.x, y: b.y - 40, w: b.w, h: b.h + 40 })),
        ...[...plan.areas, plan.outside]
          .filter(Boolean)
          .map((a) => ({ x: a.labelX, y: a.labelY, w: 108, h: 26 })),
      ],
    }),
  }
}

function wide({ width, zones, outside, must }) {
  const n = zones.length
  const room = width - n * 2 * PAD - Math.max(0, n - 1) * LANE
  const maxCols = Math.max(n, Math.floor((room + n * GAP) / (MIN_W + GAP)))
  // 한 줄 위, 한 줄 아래. 흐름이 지나는 건물이 많은 구역은 위 줄에 다 들어가게 넓힌다
  const cols = zones.map(() => 1)
  const wants = zones.map((z) =>
    Math.max(Math.ceil(z.buildings.length / 2), Math.min(3, z.used ?? 0)),
  )
  while (cols.reduce((a, b) => a + b, 0) < maxCols) {
    let pick = -1
    zones.forEach((_, i) => {
      if (cols[i] < wants[i] && (pick < 0 || wants[i] - cols[i] > wants[pick] - cols[pick]))
        pick = i
    })
    if (pick < 0) break
    cols[pick]++
  }
  const total = cols.reduce((a, b) => a + b, 0)
  const w = Math.min(MAX_W, (room - (total - n) * GAP) / Math.max(1, total))
  const spare = (room - total * w - (total - n) * GAP) / Math.max(1, total)

  const amp = Math.min(13, width / 90)
  const base = 46 + BUILDING_H + YARD + ROAD / 2 + amp
  const avenue = (x) => base + amp * Math.sin((x / width) * Math.PI * 1.9 + 3.6)
  const fits = zones.map((z, i) => fit(z.buildings, cols[i] * 2, must))
  const low = fits.some((f, i) => f.shown.length + (f.more ? 1 : 0) > cols[i])
  const outTop = n ? base + amp + ROAD / 2 + (low ? 28 + BUILDING_H + 20 : 60) : 0
  const lanes = []
  const areas = []
  const buildings = []
  let x = 0
  zones.forEach((zone, i) => {
    const inner = cols[i] * (w + spare) + (cols[i] - 1) * GAP
    const right = x + PAD * 2 + inner + (i < n - 1 ? LANE / 2 : 0)
    if (i < n - 1) {
      const c = right
      lanes.push((y) => c + 6 * Math.sin((y / outTop) * Math.PI * 1.7 + i * 1.9))
    }
    const left = x + (i ? LANE / 2 : 0) + PAD
    const start = i ? lanes[i - 1] : () => -20
    const stop = i < n - 1 ? lanes[i] : () => width + 20
    areas.push({
      ...zone,
      d: `${line([...sample(-20, outTop + 20, (y) => [start(y), y]), ...sample(outTop + 20, -20, (y) => [stop(y), y])])}Z`,
      x: x + (i ? LANE / 2 : 0),
      w: right - x - (i ? LANE / 2 : 0) - (i < n - 1 ? LANE / 2 : 0),
      y: 0,
      h: outTop,
      labelX: left,
      labelY: 13,
    })
    const { shown, more } = fits[i]
    const list = more ? [...shown, moreOf(zone, more)] : shown
    list.forEach((b, k) => {
      const col = k % cols[i]
      const upper = k < cols[i]
      const bx = left + col * (w + spare + GAP) + spare / 2
      const cx = bx + w / 2
      // 위아래 건물의 문 앞이 겹치지 않게 아래 건물은 오른쪽으로 비켜 선다
      const t = upper ? cx : cx + w * 0.3
      const y = upper ? avenue(cx) - ROAD / 2 - YARD - BUILDING_H : avenue(cx) + ROAD / 2 + 28
      buildings.push({ ...b, x: r1(bx), y: r1(y), w: r1(w), h: BUILDING_H, t: r1(t) })
    })
    x = right
  })

  let height = outTop
  let out = null
  if (outside) {
    const labelW = 128
    const cap = Math.max(1, Math.floor((width - labelW - PAD * 2 + GAP) / (128 + GAP)))
    const { shown, more } = fit(outside.buildings, cap, must)
    const list = more ? [...shown, moreOf(outside, more)] : shown
    const ow = Math.min(172, (width - labelW - PAD * 2 - (list.length - 1) * GAP) / list.length)
    const y = outTop + 14
    list.forEach((b, k) => {
      const bx = PAD + labelW + k * (ow + GAP)
      buildings.push({
        ...b,
        x: r1(bx),
        y: r1(y),
        w: r1(ow),
        h: OUT_H,
        t: r1(bx + ow / 2),
        off: true,
      })
    })
    height = outTop + 14 + OUT_H + 17
    out = {
      ...outside,
      x: 0,
      y: outTop,
      w: width,
      h: height - outTop,
      labelX: PAD,
      labelY: y + OUT_H / 2 - 13,
    }
    out.d = `${line([...sample(-20, width + 20, (px) => [px, outTop + 5 * Math.sin(px / 130)], 24), [width + 20, height + 20], [-20, height + 20]])}Z`
  }
  return {
    vertical: false,
    avenue,
    areas,
    buildings,
    lanes,
    outside: out,
    outTop,
    height: Math.ceil(height),
  }
}

function tall({ width, zones, outside, must }) {
  const side = 8
  const amp = 7
  // 좁은 화면에서는 큰길 폭에 여유를 두고 양쪽에 건물 한 칸씩
  const w = Math.min(190, width / 2 - ROAD / 2 - amp - side - 5)
  const gap = 32
  const areas = []
  const buildings = []
  const edges = []
  let y = 0
  const left = Math.max(side, width / 2 - ROAD / 2 - amp - 44 - w)
  const right = Math.min(width - side - w, width / 2 + ROAD / 2 + amp + 44)
  zones.forEach((zone) => {
    const { shown, more } = fit(zone.buildings, 4, must)
    const list = more ? [...shown, moreOf(zone, more)] : shown
    const top = y
    let bottom = top + 48
    list.forEach((b, k) => {
      const isLeft = k % 2 === 0
      const by = top + 50 + Math.floor(k / 2) * (BUILDING_H + gap) + (isLeft ? 0 : 34)
      buildings.push({
        ...b,
        x: r1(isLeft ? left : right),
        y: r1(by),
        w: r1(w),
        h: BUILDING_H,
        t: r1(by + BUILDING_H / 2 + 8),
      })
      bottom = Math.max(bottom, by + BUILDING_H)
    })
    y = bottom + 24
    areas.push({ ...zone, x: 0, y: top, w: width, h: y - top, labelX: 14, labelY: top + 14 })
    edges.push(y)
  })
  const outTop = y
  const avenue = (t) => width / 2 + amp * Math.sin((t / Math.max(1, outTop)) * Math.PI * 2.4 + 0.6)
  const lanes = edges
    .slice(0, -1)
    .map((e, i) => (x) => e + 4 * Math.sin((x / width) * Math.PI * 1.6 + i * 1.7))
  areas.forEach((a, i) => {
    const from = i ? lanes[i - 1] : () => -20
    const to = i < areas.length - 1 ? lanes[i] : () => outTop + 20
    a.d = `${line([...sample(-20, width + 20, (x) => [x, from(x)]), ...sample(width + 20, -20, (x) => [x, to(x)])])}Z`
  })
  let height = outTop
  let out = null
  if (outside) {
    const ow = (width - side * 2 - GAP) / 2
    const { shown, more } = fit(outside.buildings, 6, must)
    const list = more ? [...shown, moreOf(outside, more)] : shown
    list.forEach((b, k) =>
      buildings.push({
        ...b,
        x: r1(side + (k % 2) * (ow + GAP)),
        y: r1(outTop + 48 + Math.floor(k / 2) * (OUT_H + 18)),
        w: r1(ow),
        h: OUT_H,
        t: r1(Math.max(0, outTop - 12)),
        off: true,
      }),
    )
    height = outTop + 48 + Math.ceil(list.length / 2) * (OUT_H + 18) + 4
    out = {
      ...outside,
      x: 0,
      y: outTop,
      w: width,
      h: height - outTop,
      labelX: 14,
      labelY: outTop + 13,
      d: `${line([...sample(-20, width + 20, (x) => [x, outTop + 3 * Math.sin(x / 60)], 24), [width + 20, height + 20], [-20, height + 20]])}Z`,
    }
  }
  return {
    vertical: true,
    avenue,
    areas,
    buildings,
    lanes,
    outside: out,
    outTop,
    height: Math.ceil(height),
  }
}

/**
 * 실패하는 길에서 멈춘 건물 (UX-18 AC22). 길 위에 있는 마지막 단계의 건물이다: 저장까지 갔다가 처리에서 막히면 처리에서 멈춘다.
 * 오류 응답을 만드는 곳처럼 길에 없는 파일은 건너뛴다.
 * @returns {{ index: number, step: object } | null} index = stops의 순서
 */
export function failStop(failSteps, stops, byFile) {
  for (const step of [...(failSteps ?? [])].reverse()) {
    const building = byFile.get(step.fileId)
    const index = building ? stops.findLastIndex((s) => s.building.key === building.key) : -1
    if (index >= 0) return { index, step }
  }
  return null
}

/** 멈춘 자리에서 첫 건물까지 큰길 옆으로 돌아오는 길과 막힌 표시의 자리. 멈춘 곳이 첫 건물이면 돌아올 길이 없다(d = null) */
export function backRoad(layout, index) {
  const from = layout.stopAt[index]
  const to = layout.stopAt[0]
  const side = 17
  const at = (t, off = side) => {
    const [x, y] = layout.point(t)
    return layout.vertical ? [x + off, y] : [x, y + off]
  }
  const ahead = layout.stopAt.slice(index + 1).some((t) => t < from) ? -1 : 1
  const barrier = at(from + ahead * 46, 0)
  if (Math.abs(from - to) < 30) return { d: null, arrow: null, barrier }
  const [x, y] = at(to)
  const dir = from > to ? 1 : -1
  const arrow = layout.vertical
    ? `M${r1(x - 9)} ${r1(y + 13 * dir)}h18l-9 ${-15 * dir}z`
    : `M${r1(x + 13 * dir)} ${r1(y - 9)}v18l${-15 * dir} -9z`
  return { d: line(sample(from, to + 10 * dir, (t) => at(t))), arrow, barrier }
}
