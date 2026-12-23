import { readFileSync } from 'node:fs'
import { resolve } from 'node:path'
import { describe, expect, it } from 'vitest'

// NU-1c AC-C1·UX-18: 파비콘은 눈이 있는 주황 물음표 + 파란 점이다. 경로·점은 헤더 로고(QLogo.vue)에서 읽어 비교한다
// (두 곳이 갈라지지 않게). 색은 way.css의 --buddy-* 값이다
const qlogo = readFileSync(resolve('src/components/motion/QLogo.vue'), 'utf8') // vitest root = frontend
const WHY = qlogo.match(/data-part="why"\s+d="([^"]+)"/)[1]
const [, CX, CY, R] = qlogo.match(/data-part="dot"\s+cx="([^"]+)"\s+cy="([^"]+)"\s+r="([^"]+)"/)
const way = readFileSync(resolve('src/assets/way.css'), 'utf8')
const color = (name) => way.match(new RegExp(`--buddy-${name}: (#\\w+)`))[1]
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
  it('NU1c AC-C1 UX18 AC4 favicon.svg는 헤더 로고와 같은 물음표·점·눈이다', () => {
    const svg = readFileSync(resolve('public/favicon.svg'), 'utf8')

    expect(svg).toContain(`d="${WHY}"`)
    expect(svg).toContain(`stroke="${color('main')}"`)
    expect(svg).toContain(`<circle cx="${CX}" cy="${CY}" r="${R}" fill="${color('dot')}"/>`)
    // 흰자 둘
    expect(svg.match(/fill="#fff"/g)).toHaveLength(2)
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
