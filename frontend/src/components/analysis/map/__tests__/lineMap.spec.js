// UX-17 노선도 배치 (시안 Main): 흐름 = 노선, 파일 = 역, 층 = 세로 띠
import { describe, expect, it } from 'vitest'
import { NODE_H, columnOf, layoutLines, segmentCurl, segmentPath } from '../lineMap'

const step = (fileId, layer, extra = {}) => ({
  order: fileId,
  fileId,
  layer,
  path: `src/F${fileId}.java`,
  ...extra,
})
const flow = (id, steps) => ({ unit: { id }, steps })
const SIZE = { width: 1200, labelWidth: 208, rowHeight: 90 }

describe('lineMap (UX-17)', () => {
  it('층 이름을 다섯 띠로 모으고, 모르는 층은 업무 처리, 테이블이 있으면 데이터 모양', () => {
    expect(columnOf({ layer: 'VUE' })).toBe('fe')
    expect(columnOf({ layer: 'mapper' })).toBe('data')
    expect(columnOf({ layer: 'util' })).toBe('service')
    expect(columnOf({ layer: 'domain', table: { name: 'posts' } })).toBe('model')
  })

  it('같은 파일은 역 하나, 쓰는 띠만 왼쪽부터 놓고 역끼리 겹치지 않는다', () => {
    const { columns, nodes, lines, height } = layoutLines(
      [
        flow(1, [step(1, 'controller'), step(2, 'service'), step(3, 'mapper')]),
        flow(2, [step(1, 'controller'), step(2, 'service'), step(4, 'mapper')]),
        flow(3, [step(5, 'controller'), step(2, 'service'), step(6, 'mapper')]),
      ],
      SIZE,
    )
    expect(columns.map((c) => c.key)).toEqual(['controller', 'service', 'data'])
    expect(nodes).toHaveLength(6)
    expect(lines).toHaveLength(3)
    for (const a of nodes) {
      expect(a.y + NODE_H / 2).toBeLessThanOrEqual(height)
      const near = nodes.filter(
        (b) => a !== b && a.column === b.column && Math.abs(a.y - b.y) < NODE_H,
      )
      expect(near).toEqual([])
    }
  })

  it('파일이 많아도 띠 안에서 겹치지 않는다', () => {
    const { nodes, height } = layoutLines(
      [
        flow(
          1,
          Array.from({ length: 9 }, (_, i) => step(i + 1, 'service')),
        ),
      ],
      SIZE,
    )
    const ys = nodes.map((n) => n.y).sort((a, b) => a - b)
    ys.slice(1).forEach((y, i) => expect(y - ys[i]).toBeGreaterThanOrEqual(NODE_H))
    expect(ys.at(-1) + NODE_H / 2).toBeLessThanOrEqual(height)
  })

  it('역 앞 물음표는 앞으로 가는 칸에만 그린다 (같은 층으로 돌아가는 칸에는 없다)', () => {
    const { lines } = layoutLines(
      [flow(1, [step(1, 'controller'), step(2, 'service'), step(3, 'service')])],
      SIZE,
    )
    const [first, , back] = lines[0].segments
    expect(segmentCurl(first, 1)).toHaveLength(2)
    expect(back.same).toBe(true)
    expect(segmentCurl(back, 1)).toBeNull()
    expect(segmentPath(back)).toMatch(/^M[\d.]+ [\d.]+C/)
  })
})
