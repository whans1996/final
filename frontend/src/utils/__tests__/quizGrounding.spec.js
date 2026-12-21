// FR-1d AC44 근거 줄이 없는 AI 문항 거르기
import { describe, expect, it } from 'vitest'
import { groundedQuestions, isGroundedQuestion } from '@/utils/quizGrounding'

describe('isGroundedQuestion (FR-1d AC44)', () => {
  it('AC44 분석 퀴즈 문항은 근거 코드 위치(evidence)가 있어야 보인다', () => {
    expect(
      isGroundedQuestion({ id: 1, type: 'MCQ', evidence: { fileId: 3, path: 'a.java' } }),
    ).toBe(true)
    expect(isGroundedQuestion({ id: 2, type: 'MCQ', evidence: null, stepOrder: null })).toBe(false)
  })

  it('AC44 흐름 확인 문항은 돌아갈 단계(stepOrder)가 있어야 보이고, 규칙으로 만든 예측 문항은 늘 보인다', () => {
    expect(isGroundedQuestion({ id: 3, type: 'MCQ', stepOrder: 2 })).toBe(true)
    expect(isGroundedQuestion({ id: 4, type: 'MCQ', stepOrder: null })).toBe(false)
    expect(isGroundedQuestion({ id: 5, type: 'PREDICT_NEXT', stepOrder: null })).toBe(true)
    expect(
      isGroundedQuestion({ id: 6, type: 'MCQ', origin: 'FLOW', evidence: null, stepOrder: 3 }),
    ).toBe(true)
  })

  it('AC44 근거 칸을 주지 않은 응답은 숨기지 않는다', () => {
    expect(isGroundedQuestion({ id: 7, type: 'OX' })).toBe(true)
  })

  it('AC44 groundedQuestions는 보일 문항과 숨긴 수를 함께 준다', () => {
    const r = groundedQuestions([
      { id: 1, evidence: null },
      { id: 2, evidence: { fileId: 1 } },
    ])
    expect(r.questions.map((q) => q.id)).toEqual([2])
    expect(r.hidden).toBe(1)
  })
})
