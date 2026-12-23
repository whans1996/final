import { describe, expect, it } from 'vitest'
import { wid, wrap } from '../wrap'

const code = (rows) => rows.map(([, t]) => t.trim()).join('')

describe('코드 줄바꿈', () => {
  it('AC26 긴 줄은 창 폭 안으로 나누고 번호는 첫 줄에만 둔다', () => {
    const rows = wrap([[7, '  return userRepository.findByEmail(request.email())']], 24)
    expect(rows.length).toBeGreaterThan(1)
    expect(rows.every(([, t]) => wid(t) <= 24)).toBe(true)
    expect(rows.map(([n]) => n).filter(Boolean)).toEqual([7])
  })

  it.each([
    ['들여쓰기가 창보다 넓은 줄', `${' '.repeat(40)}return value`, 24],
    ['들여쓰기만 긴 줄', ' '.repeat(80), 24],
    ['아주 좁은 창', '    const a = 1', 3],
    ['폭이 0 이하인 창', 'const a = 1', -5],
    ['띄어쓰기 없는 한글', '가'.repeat(60), 10],
  ])('AC26 %s도 끝난다', (_, line, lim) => {
    const rows = wrap([[1, line]], lim)
    expect(rows.length).toBeLessThanOrEqual(line.length + 1)
    expect(code(rows).replaceAll(' ', '')).toBe(line.replaceAll(' ', ''))
  })
})
