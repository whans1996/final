import { describe, expect, it } from 'vitest'
import {
  elementsMet,
  isOriginalAnswer,
  nextFollowUp,
  typeLabel,
} from '@/components/interview/interviewFlow'

const followUps = [
  { question: '왜?', intent: 'WHY', keyPoints: ['이유'] },
  { question: '대안은?', intent: 'ALTERNATIVE', keyPoints: ['대안'] },
  { question: '검증은?', intent: 'VERIFY', keyPoints: ['테스트'] },
  { question: '원리는?', intent: 'PRINCIPLE', keyPoints: ['원리'] },
]

describe('interviewFlow (AU-1 AC42·AC44·AC45)', () => {
  it('AU-1 AC42 유형 라벨은 type을 쓰고, 없으면 범주로 매핑한다', () => {
    expect(typeLabel({ type: 'TROUBLESHOOT', category: 'STRUCTURE' })).toBe('문제 해결')
    expect(typeLabel({ category: 'STRUCTURE' })).toBe('설계 이유')
    expect(typeLabel({ category: 'TECH_CHOICE' })).toBe('설계 이유')
    expect(typeLabel({ category: 'FLOW' })).toBe('기초 개념')
    expect(typeLabel({ category: 'NOT_MINE' })).toBe('기초 개념')
    expect(typeLabel({ category: 'LIMITATION' })).toBe('개선')
  })

  it('AU-1 AC44 3요소 충족 수, 3요소가 없으면 null', () => {
    expect(elementsMet({ elements: { evidence: true, alternative: false, result: true } })).toBe(2)
    expect(elementsMet({})).toBeNull()
    expect(elementsMet(null)).toBeNull()
  })

  it('AU-1 AC45 피드백 꼬리 질문이 있으면 그것을 먼저 묻는다', () => {
    expect(nextFollowUp({ followUps }, { followUp: '체크 예외면?' }, [])).toEqual({
      kind: 'feedback',
      question: '체크 예외면?',
    })
  })

  it('AU-1 AC45 저장한 꼬리 질문 중 빠진 요소를 파고드는 것을 고르고, 물은 것은 빼고 3개까지만', () => {
    const fb = { followUp: null, elements: { evidence: true, alternative: false, result: true } }
    expect(nextFollowUp({ followUps }, fb, [])).toMatchObject({ kind: 'stored', no: 2 })
    expect(nextFollowUp({ followUps }, fb, [2])).toMatchObject({ kind: 'stored', no: 1 })
    expect(nextFollowUp({ followUps }, { followUp: '꼬리' }, ['feedback'])).toMatchObject({
      no: 1,
    })
    expect(nextFollowUp({ followUps }, fb, [1, 2, 3])).toBeNull()
    expect(nextFollowUp({ followUps: [] }, fb, [])).toBeNull()
    expect(nextFollowUp({}, null, [])).toBeNull()
  })

  it('AU-1 AC45 대표 질문 답은 피드백 꼬리 답·저장 꼬리 답이 아니다', () => {
    expect(isOriginalAnswer({ followUpOf: null, followUpNo: null })).toBe(true)
    expect(isOriginalAnswer({ followUpOf: 9 })).toBe(false)
    expect(isOriginalAnswer({ followUpOf: null, followUpNo: 2 })).toBe(false)
  })
})
