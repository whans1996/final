import { afterEach, describe, expect, it } from 'vitest'
import { quizDraft } from '@/utils/quizDraft'

// 강사 리뷰 16: 두 풀이 화면이 같은 초안을 쓴다
describe('quizDraft (강사 리뷰 16)', () => {
  afterEach(() => sessionStorage.clear())

  it('저장한 상태를 지금 있는 문항의 답만 남겨 돌려주고, 답이 없으면 지운다', () => {
    const draft = quizDraft(7, 3)
    draft.save({ answers: { 21: 0, 99: 1 }, confident: { 21: true, 99: true }, index: 2 })
    expect(sessionStorage.getItem('vibenote.quiz.7.3')).not.toBeNull()
    expect(draft.load([21, 22])).toEqual({ answers: { 21: 0 }, confident: { 21: true }, index: 2 })

    draft.save({ answers: {}, confident: {} })
    expect(sessionStorage.getItem('vibenote.quiz.7.3')).toBeNull()
    expect(draft.load([21])).toBeNull()
  })

  it('회원과 묶음(scope)마다 나뉘고, 깨진 값은 없는 것으로 본다', () => {
    quizDraft(undefined, 3).save({ answers: { 21: 0 }, confident: {} })
    expect(quizDraft(7, 3).load([21])).toBeNull()
    expect(quizDraft(undefined, 3, 'flow-5').load([21])).toBeNull()
    sessionStorage.setItem('vibenote.quiz.0.3', '{')
    expect(quizDraft(undefined, 3).load([21])).toBeNull()
  })
})
