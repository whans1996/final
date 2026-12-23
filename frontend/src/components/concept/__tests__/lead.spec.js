import { describe, expect, it } from 'vitest'
import { splitLead } from '@/components/concept/lead'

describe('splitLead (UX-18 AC16)', () => {
  it('UX18 AC16 첫 문장만 앞에 두고 나머지를 버리지 않는다', () => {
    expect(splitLead('비밀번호를 바꿔 저장해요. 되돌릴 수 없어요.')).toEqual({
      lead: '비밀번호를 바꿔 저장해요.',
      rest: '되돌릴 수 없어요.',
    })
  })

  it('UX18 AC16 코드 표시 안의 마침표에서는 끊지 않는다', () => {
    const { lead, rest } = splitLead('`a. b`를 불러요. 끝이에요.')
    expect(lead).toBe('`a. b`를 불러요.')
    expect(rest).toBe('끝이에요.')
  })

  it('UX18 AC16 나눌 곳이 없거나 비어 있으면 그대로 둔다', () => {
    expect(splitLead('한 문장이에요')).toEqual({ lead: '한 문장이에요', rest: '' })
    expect(splitLead(null)).toEqual({ lead: '', rest: '' })
  })
})
