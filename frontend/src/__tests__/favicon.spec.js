import { readFileSync } from 'node:fs'
import { resolve } from 'node:path'
import { describe, expect, it } from 'vitest'

// NU-1c AC-C1·UX-17: 파비콘은 두 색 물음길 로고(파란 "?" + 주황 길·점)다. 경로·viewBox는 헤더 로고(QLogo.vue)에서
// 읽어 비교한다 (두 곳이 갈라지지 않게)
const qlogo = readFileSync(resolve('src/components/motion/QLogo.vue'), 'utf8') // vitest root = frontend
const pathOf = (part) => qlogo.match(new RegExp(`data-part="${part}"\\s+d="([^"]+)"`))[1]
const VIEW_BOX = qlogo.match(/viewBox="([^"]+)"/)[1]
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
  it('NU1c AC-C1 favicon.svg는 두 색 로고이고, 다크 탭에서도 보이게 파란색을 바꾼다', () => {
    const svg = readFileSync(resolve('public/favicon.svg'), 'utf8')

    expect(svg).toContain(`viewBox="${VIEW_BOX}"`)
    expect(svg).toContain(`class="why" d="${pathOf('why')}"`)
    expect(svg).toContain(`class="way" d="${pathOf('way')}"`)
    expect(svg).toContain('stroke-width="20"')
    expect(svg).toContain('<circle cx="148" cy="110" r="12"/>')
    expect(svg).toContain('#1F46F0')
    expect(svg).toContain('#FF5C1A')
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
