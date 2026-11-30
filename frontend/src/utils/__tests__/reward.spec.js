import { describe, expect, it } from 'vitest'
import { justCompleted, learnedConceptCount, quizCelebration, todayAllDone } from '@/utils/reward'

function result(questionId, correct, action = null, conceptId = null) {
  return {
    questionId,
    correct,
    review: action ? { action } : null,
    concept: conceptId ? { id: conceptId } : null,
  }
}

describe('quizCelebration (U-1c AC1)', () => {
  it('AC1 모든 문항을 맞히면 PERFECT다', () => {
    const attempt = {
      score: 2,
      total: 2,
      results: [result(1, true, 'COMPLETED', 7), result(2, true)],
    }
    expect(quizCelebration(attempt)).toEqual({ kind: 'PERFECT' })
  })

  it('AC1 만점이 아니고 학습함이 된 개념이 있으면 개념 수를 센 LEARNED다', () => {
    const attempt = {
      score: 3,
      total: 4,
      results: [
        result(1, true, 'COMPLETED', 7),
        result(2, true, 'COMPLETED', 7),
        result(3, true, 'COMPLETED'),
        result(4, false, 'ADDED', 9),
      ],
    }
    // 개념 7은 한 번, 개념이 없는 문항 3은 문항으로 하나 센다 (L-1c AC12)
    expect(quizCelebration(attempt)).toEqual({ kind: 'LEARNED', count: 2 })
    expect(learnedConceptCount(attempt.results)).toBe(2)
  })

  it.each([
    [
      '일부만 맞히고 학습함 없음',
      { score: 1, total: 2, results: [result(1, true), result(2, false)] },
    ],
    ['0점', { score: 0, total: 2, results: [result(1, false), result(2, false)] }],
    ['문항 없음', { score: 0, total: 0, results: [] }],
    [
      'review가 없는 지난 풀이',
      { score: 1, total: 2, results: [result(1, true), result(2, false)] },
    ],
  ])('AC1 %s이면 null이다', (_label, attempt) => {
    expect(quizCelebration(attempt)).toBeNull()
  })

  it('AC1 attempt가 없으면 null이다', () => {
    expect(quizCelebration(null)).toBeNull()
  })
})

describe('todayAllDone (U-1c AC2)', () => {
  const TODAY = '2026-11-30'
  function plan(id, planDate, status) {
    return { id, planDate, status }
  }
  function data(partial) {
    return { today: TODAY, from: TODAY, to: '2026-12-06', items: [], overdue: [], ...partial }
  }

  it('AC2 오늘 항목이 모두 DONE이고 밀린 복습이 없으면 true다 (다른 날 TODO는 상관없다)', () => {
    const value = data({
      items: [plan(1, TODAY, 'DONE'), plan(2, TODAY, 'DONE'), plan(3, '2026-12-01', 'TODO')],
    })
    expect(todayAllDone(value)).toBe(true)
  })

  it.each([
    ['오늘 TODO가 남음', data({ items: [plan(1, TODAY, 'DONE'), plan(2, TODAY, 'TODO')] })],
    ['오늘 항목 없음', data({ items: [plan(3, '2026-12-01', 'DONE')] })],
    [
      '밀린 복습이 남음',
      data({ items: [plan(1, TODAY, 'DONE')], overdue: [plan(9, '2026-11-28', 'TODO')] }),
    ],
    [
      '다른 기간을 보는 중',
      data({ from: '2026-12-07', to: '2026-12-13', items: [plan(1, TODAY, 'DONE')] }),
    ],
  ])('AC2 %s이면 false다', (_label, value) => {
    expect(todayAllDone(value)).toBe(false)
  })

  it('AC2 data가 없으면 false다', () => {
    expect(todayAllDone(null)).toBe(false)
  })
})

describe('justCompleted (U-1c AC3)', () => {
  const SINCE = '2026-11-30T10:00:05.700+09:00'
  const items = [
    { id: 1, completedAt: '2026-11-30T10:00:05+09:00' },
    { id: 2, completedAt: '2026-11-30T10:00:04.999+09:00' },
    { id: 3, completedAt: null },
    { id: 4, completedAt: '2026-11-30T01:00:06Z' },
  ]

  it('AC3 since 이후(초 단위 내림)에 달성한 챌린지 id만 준다', () => {
    expect(justCompleted(items, SINCE)).toEqual([1, 4])
  })

  it('AC3 since가 null이면 빈 목록이다', () => {
    expect(justCompleted(items, null)).toEqual([])
  })

  it('AC3 since를 읽을 수 없으면 빈 목록이다', () => {
    expect(justCompleted(items, 'not-a-date')).toEqual([])
  })
})
