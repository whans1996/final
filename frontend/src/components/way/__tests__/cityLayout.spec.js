// UX-18 동네 지도 배치: 건물끼리, 건물과 큰길이 겹치지 않고 고른 흐름의 건물은 늘 보인다
import { describe, expect, it } from 'vitest'
import { buildingName, cityLayout, cityOf, stopsOf } from '../cityLayout'

const GROUPS = ['SCREEN', 'API', 'SERVICE', 'DATA', 'CONFIG', 'TEST', 'OTHER']

/** 파일 total개를 층마다 perModule개씩 묶은 지도 */
function sampleMap(total, perModule, groups = GROUPS) {
  const layers = groups.map((group) => ({ group, modules: [] }))
  for (let id = 1; id <= total; id++) {
    const layer = layers[id % groups.length]
    if (!layer.modules.length || layer.modules.at(-1).files.length >= perModule)
      layer.modules.push({ key: `${layer.group}/m${layer.modules.length}`, name: null, files: [] })
    layer.modules.at(-1).files.push({ fileId: id, name: `F${id}.java` })
  }
  return { layers }
}
const flowThrough = (map, pick = 0) => ({
  steps: ['SCREEN', 'API', 'SERVICE', 'DATA'].flatMap((g) => {
    const list = map.layers.find((l) => l.group === g)?.modules ?? []
    const m = list.at(pick)
    return m ? [{ fileId: m.files[0].fileId }] : []
  }),
})
const hit = (a, b) => a.x < b.x + b.w && b.x < a.x + a.w && a.y < b.y + b.h && b.y < a.y + a.h

const SIZES = [
  [5, 1],
  [40, 3],
  [200, 4],
  [200, 1],
]
const WIDTHS = [288, 354, 600, 760, 992, 1200, 1700]

describe('cityLayout (UX-18)', () => {
  it.each(SIZES)(
    'UX18 AC9 파일 %i개(묶음마다 %i개): 어느 폭에서도 건물이 겹치거나 지도·큰길을 벗어나지 않는다',
    (total, per) => {
      const map = sampleMap(total, per)
      const flow = flowThrough(map, -1)
      const city = cityOf(map, [flow])
      const { stops } = stopsOf(flow.steps, city.byFile)
      for (const width of WIDTHS) {
        const l = cityLayout(city, { width, stops })
        expect(l.vertical).toBe(width < 760)
        l.buildings.forEach((b, i) => {
          expect(b.w).toBeGreaterThan(90)
          expect(b.x).toBeGreaterThanOrEqual(0)
          expect(b.x + b.w).toBeLessThanOrEqual(width)
          expect(b.y).toBeGreaterThanOrEqual(0)
          expect(b.y + b.h).toBeLessThanOrEqual(l.height)
          for (const o of l.buildings.slice(i + 1))
            expect(hit(b, { ...o, h: o.h + 5 }), `${width}: ${b.key} × ${o.key}`).toBe(false)
          if (b.off) return
          // 건물 안의 어느 지점도 큰길(폭 46) 위에 있지 않다
          for (let k = 0; k <= 10; k++) {
            const t = l.vertical ? b.y + (b.h * k) / 10 : b.x + (b.w * k) / 10
            const [x, y] = l.point(t)
            const half = l.avenueWidth / 2
            const road = l.vertical
              ? { x: x - half, w: half * 2, y: t, h: 0.1 }
              : { x: t, w: 0.1, y: y - half, h: half * 2 }
            expect(hit(b, road), `${width}: ${b.key} on road`).toBe(false)
          }
        })
        for (const a of [...l.zones, l.outside].filter(Boolean))
          for (const b of l.buildings)
            expect(hit(b, { x: a.labelX, y: a.labelY, w: 60, h: 24 }), `${width} ${a.key}`).toBe(
              false,
            )
        // 자리가 모자라 접었어도 고른 흐름의 건물은 있고, 접은 수까지 더하면 전부다
        for (const s of stops) expect(l.buildings.some((b) => b.key === s.building.key)).toBe(true)
        const shown = l.buildings.reduce((n, b) => n + (b.more ?? 1), 0)
        expect(shown).toBe(city.zones.reduce((n, z) => n + z.buildings.length, 0))
      }
    },
  )

  it('UX18 AC13 멈추는 자리는 서로 떨어져 있고 큰길 위에 있다', () => {
    const map = sampleMap(200, 4)
    const flow = { steps: [...flowThrough(map, 0).steps, ...flowThrough(map, 1).steps] }
    const city = cityOf(map, [flow])
    const { stops } = stopsOf(flow.steps, city.byFile)
    for (const width of [354, 1200]) {
      const l = cityLayout(city, { width, stops })
      const sorted = [...new Set(l.stopAt)].sort((a, b) => a - b)
      expect(sorted).toHaveLength(8)
      sorted.slice(1).forEach((t, i) => expect(t - sorted[i]).toBeGreaterThan(20))
      expect(l.route).toMatch(/^M[\d.]+ [\d.]+L/)
    }
  })

  it('UX18 AC9 흐름을 바꿔 골라도 건물 자리는 그대로다', () => {
    const map = sampleMap(40, 3)
    const flows = [flowThrough(map, 0), flowThrough(map, 1)]
    const city = cityOf(map, flows)
    const spots = flows.map((f) =>
      cityLayout(city, { width: 1200, stops: stopsOf(f.steps, city.byFile).stops }).buildings.map(
        (b) => [b.key, b.x, b.y],
      ),
    )
    expect(spots[0]).toEqual(spots[1])
  })

  it('UX18 AC9 층은 구역으로, 설정·테스트·기타는 길 밖으로 간다. 빈 구역은 그리지 않는다', () => {
    const city = cityOf(sampleMap(14, 2, ['API', 'CONFIG', 'OTHER']))
    const l = cityLayout(city, { width: 1200 })
    expect(l.zones.map((z) => z.label)).toEqual(['입구'])
    expect(l.outside.buildings.length).toBeGreaterThan(1)
    expect(l.route).toBeNull()
  })

  it('UX18 AC13 이어진 단계가 같은 건물이면 한 번만 멈추고, 지도에 없는 파일은 따로 알린다', () => {
    const map = {
      layers: [{ group: 'DATA', modules: [{ key: 'd', files: [{ fileId: 1 }, { fileId: 2 }] }] }],
    }
    const { byFile } = cityOf(map)
    const { stops, missing } = stopsOf([{ fileId: 1 }, { fileId: 2 }, { fileId: 9 }], byFile)
    expect(stops).toHaveLength(1)
    expect(stops[0].steps).toHaveLength(2)
    expect(missing).toEqual([{ fileId: 9 }])
  })

  it('UX18 AC9 건물 이름에 내부 층 표시를 보이지 않고, 같은 이름은 앞 폴더를 붙인다', () => {
    expect(buildingName({ key: 'a/auth@DATA', name: 'auth@DAT' })).toBe('auth')
    expect(buildingName({ key: 'a/auth@DATA', name: null })).toBe('auth')
    expect(buildingName({ key: '(root)@CONFIG', name: null })).toBe('맨 위 폴더')
    const file = (fileId) => [{ fileId }]
    const city = cityOf({
      layers: [
        {
          group: 'DATA',
          modules: [
            { key: 'x/auth/dto', name: 'dto', files: file(1) },
            { key: 'x/study/dto', name: 'dto', files: file(2) },
          ],
        },
      ],
    })
    expect(city.zones.find((z) => z.key === 'DATA').buildings.map((b) => b.label)).toEqual([
      'auth/dto',
      'study/dto',
    ])
  })
})
