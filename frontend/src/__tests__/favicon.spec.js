import { readFileSync } from 'node:fs'
import { resolve } from 'node:path'
import { describe, expect, it } from 'vitest'

// NU-1c AC-C1: 파비콘이 물음길 로고("?"가 풀려 길이 되는 선 + 끝 점)다. 시안 보드 Q-Rules 01·06의 로고 경로.
const LOGO_PATH =
  'M24 38C24 18 40 6 60 6C80 6 94 20 94 37C94 54 80 58 70 64C62 69 60 74 60 82V98Q60 110 72 110L130 110'
const html = readFileSync(resolve('index.html'), 'utf8') // vitest root = frontend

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

    expect(svg).toContain(`d="${LOGO_PATH}"`)
    expect(svg).toMatch(/<circle cx="147" cy="110" r="9"/)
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
