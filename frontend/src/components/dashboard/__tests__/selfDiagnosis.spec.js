import { describe, expect, it } from 'vitest'
import {
  DIAGNOSIS_QUESTIONS,
  allAnswered,
  recommendLevel,
  skipKey,
} from '@/components/dashboard/selfDiagnosis'

const answer = (yesCount) =>
  Object.fromEntries(DIAGNOSIS_QUESTIONS.map((q, i) => [q.key, i < yesCount]))

describe('selfDiagnosis (UX-7 AC85)', () => {
  it('UX-7 AC85 5문항이고 "예" 수로 수준을 추천한다 (0~1 입문, 2~3 주니어, 4~5 숙련)', () => {
    expect(DIAGNOSIS_QUESTIONS).toHaveLength(5)
    expect([0, 1, 2, 3, 4, 5].map((n) => recommendLevel(answer(n)))).toEqual([
      'BEGINNER',
      'BEGINNER',
      'JUNIOR',
      'JUNIOR',
      'SENIOR',
      'SENIOR',
    ])
  })

  it('UX-7 AC85 모든 문항에 답해야 결과를 낸다', () => {
    expect(allAnswered({})).toBe(false)
    const partial = answer(2)
    delete partial[DIAGNOSIS_QUESTIONS[4].key]
    expect(allAnswered(partial)).toBe(false)
    expect(allAnswered(answer(0))).toBe(true)
  })

  it('UX-7 AC84 건너뛰기는 회원마다 따로 기억한다', () => {
    expect(skipKey(1)).not.toBe(skipKey(2))
  })
})
