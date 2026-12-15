import { readFileSync } from 'node:fs'
import { resolve } from 'node:path'
import { describe, expect, it } from 'vitest'

// NU-1c AC-C1: 파비콘이 물음길 로고("?"가 풀려 길이 되는 선 + 끝 점)다. 경로는 헤더 로고(NU-1b QLogo.vue)와
// 같은 곡선이어야 해서 QLogo 소스에서 읽어 비교한다 (두 곳이 갈라지지 않게, NU-1c reviewer). 획·끝점·길 끝은
// QLogo의 16px 이하 규칙(획 120/6.7, r = 획 × 0.62, 끝점 앞 틈 획 × 0.35)과 같아야 한다
const qlogo = readFileSync(resolve('src/components/motion/QLogo.vue'), 'utf8') // vitest root = frontend
const PATH_HEAD = qlogo.match(/PATH_HEAD =\s*'([^']+)'/)[1]
const DOT_CX = Number(qlogo.match(/DOT_CX = (\d+)/)[1])
const round1 = (n) => Math.round(n * 10) / 10
const STROKE = 120 / 6.7
const DOT_R = STROKE * 0.62
const END = round1(DOT_CX - DOT_R - STROKE * 0.35 - STROKE / 2)
const html = readFileSync(resolve('index.html'), 'utf8')

/** ICO 머리(6바이트) + 항목(16바이트씩) → [{ w, h }] (0은 256) */
function icoSizes(buf) {
  expect(buf.readUInt16LE(0)).toBe(0) // 예약
  expect(buf.readUInt16LE(2)).toBe(1) // 1 = 아이콘
  const n = buf.readUInt16LE(4)
  return Array.from({ length: n }, (_, i) => ({
    w: buf[6 + i * 16] || 256,
    h: buf[7 + i * 16] || 256,
  }))
}

describe('파비콘 (NU-1c AC-C1)', () => {
  it('NU1c AC-C1 favicon.svg는 물음길 로고 경로와 끝 점이고, 다크 탭에서도 보이게 색을 바꾼다', () => {
    const svg = readFileSync(resolve('public/favicon.svg'), 'utf8')

    expect(svg).toContain(`d="${PATH_HEAD}L${END} 110"`)
    expect(svg).toContain(`stroke-width="${round1(STROKE)}"`)
    expect(svg).toContain(`<circle cx="${DOT_CX}" cy="110" r="${round1(DOT_R)}"/>`)
    expect(svg).toMatch(/prefers-color-scheme:\s*dark/)
  })

  it('NU1c AC-C1 favicon.ico는 32·16 두 크기를 담는다', () => {
    const sizes = icoSizes(readFileSync(resolve('public/favicon.ico')))

    expect(sizes).toEqual(
      expect.arrayContaining([
        { w: 32, h: 32 },
        { w: 16, h: 16 },
      ]),
    )
  })

  it('NU1c AC-C1 index.html은 svg 파비콘을 먼저, ico를 대체로 건다', () => {
    expect(html).toContain('<link rel="icon" href="/favicon.svg" type="image/svg+xml" />')
    expect(html).toContain('<link rel="icon" href="/favicon.ico" sizes="32x32" />')
  })
})
