import { describe, expect, it } from 'vitest'
import { isNonCodeUnit, ncsUnitName, ncsUnitTitle } from '@/utils/ncsUnitLabel'

const a6 = { code: '2001020105_15v3', name: 'SW아키텍처 설계', level: 6 }
const a7 = { code: '2001020112_19v5', name: 'SW아키텍처 설계', level: 7 }
const other = { code: '2001020106_19v4', name: 'SW아키텍처 이행', level: 6 }

describe('ncsUnitLabel (UC-6)', () => {
  it('UC-6 AC7 같은 이름 단위가 둘이면 둘 다 수준을 붙이고, 겹치지 않는 이름은 그대로 둔다', () => {
    const units = [a6, a7, other]
    expect(ncsUnitName(a6, units)).toBe('SW아키텍처 설계 · 6수준')
    expect(ncsUnitName(a7, units)).toBe('SW아키텍처 설계 · 7수준')
    expect(ncsUnitName(other, units)).toBe('SW아키텍처 이행')
  })

  it('UC-6 AC6 codeCovered가 false면 코드 밖 단위이고 title이 알린다, 값이 없으면 코드로 다루는 단위로 본다', () => {
    expect(isNonCodeUnit({ ...other, codeCovered: false })).toBe(true)
    expect(ncsUnitTitle({ ...other, codeCovered: false })).toBe(
      'NCS 수준 6 · 코드로 다루지 않는 단위',
    )
    expect(isNonCodeUnit(other)).toBe(false)
    expect(ncsUnitTitle({ ...other, codeCovered: true })).toBe('NCS 수준 6')
  })
})
