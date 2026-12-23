import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount, RouterLinkStub } from '@vue/test-utils'
import QuizOneByOne from '@/components/analysis/QuizOneByOne.vue'
import * as quizzesApi from '@/api/quizzes'
import { apiError } from '@/views/__tests__/viewTestUtils'

vi.mock('@/api/quizzes')

const quiz = {
  quizId: 3,
  questions: [1, 2, 3].map((n) => ({
    id: 20 + n,
    no: n,
    question: `질문 ${n}`,
    choices: ['a', 'b', 'c', 'd'],
  })),
}

function result(id, selectedIndex, correct) {
  return {
    questionId: id,
    no: id - 20,
    question: `질문 ${id - 20}`,
    choices: ['a', 'b', 'c', 'd'],
    selectedIndex,
    answerIndex: correct ? selectedIndex : 3,
    correct,
    explanation: `해설 ${id - 20}`,
    concept: null,
    review: null,
    evidence: { fileId: 7, path: 'src/A.java', startLine: 3, endLine: 5, quote: 'int a;' },
  }
}

let wrapper
function mountOne() {
  wrapper = mount(QuizOneByOne, {
    props: { analysisId: 42, quiz },
    global: { stubs: { RouterLink: RouterLinkStub } },
  })
  return wrapper
}

async function pick(index) {
  await wrapper.find(`[data-question] input[type="radio"][value="${index}"]`).setValue(true)
}
async function next() {
  await wrapper.get('[data-action="one-next"]').trigger('click')
  await flushPromises()
}

beforeEach(() => {
  vi.resetAllMocks()
  quizzesApi.submitQuizAttempt.mockResolvedValue({
    attemptId: 9,
    score: 2,
    total: 3,
    createdAt: '2026-12-20T10:00:00+09:00',
    results: [result(21, 0, true), result(22, 1, false), result(23, 2, true)],
    reviewAdded: [{ conceptId: 5, planDate: '2026-12-21' }],
  })
})
afterEach(() => {
  wrapper?.unmount()
  sessionStorage.clear()
})

describe('QuizOneByOne (UX-7 AC59·AC60)', () => {
  it('UX-7 AC59 제출 전에 떠났다 돌아오면 고른 답과 지금 문항으로 이어 풀고, 제출하면 초안을 지운다 (PR #561 Codex)', async () => {
    mountOne()
    await pick(0)
    await next()
    await pick(1)
    wrapper.unmount()

    mountOne()
    expect(wrapper.get('[data-message="one-progress"]').text()).toContain('2 / 3')
    expect(wrapper.find('[data-question] input[value="1"]').element.checked).toBe(true)
    await wrapper.get('[data-action="one-prev"]').trigger('click')
    expect(wrapper.find('[data-question] input[value="0"]').element.checked).toBe(true)

    await next()
    await next()
    await pick(2)
    await next()
    expect(quizzesApi.submitQuizAttempt).toHaveBeenCalledWith(3, [
      { questionId: 21, selectedIndex: 0, confident: false },
      { questionId: 22, selectedIndex: 1, confident: false },
      { questionId: 23, selectedIndex: 2, confident: false },
    ])
    expect(Object.keys(sessionStorage).filter((k) => k.startsWith('vibenote.quiz.'))).toEqual([])
  })

  it('리뷰16 "한 번에 보기"(QuizView)에서 고른 답을 이어 받고, 같은 키에 저장한다', async () => {
    sessionStorage.setItem(
      'vibenote.quiz.0.3',
      JSON.stringify({ answers: { 21: 2 }, confident: { 21: true } }),
    )
    mountOne()
    expect(wrapper.get('[data-message="one-progress"]').text()).toContain('1 / 3')
    expect(wrapper.find('[data-question] input[value="2"]').element.checked).toBe(true)
    await next()
    await pick(1)
    expect(JSON.parse(sessionStorage.getItem('vibenote.quiz.0.3')).answers).toEqual({
      21: 2,
      22: 1,
    })
    expect(sessionStorage).toHaveLength(1)
  })

  it('UX-7 AC59 한 번에 한 문항만 보이고, 답을 골라야 다음으로 간다', async () => {
    mountOne()

    expect(wrapper.findAll('[data-question]')).toHaveLength(1)
    expect(wrapper.find('[data-question="21"]').exists()).toBe(true)
    expect(wrapper.get('[data-message="one-progress"]').text()).toContain('1 / 3')
    expect(wrapper.get('[data-action="one-next"]').attributes('disabled')).toBeDefined()
    expect(wrapper.find('[data-action="one-prev"]').exists()).toBe(false)

    await pick(0)
    await next()
    expect(wrapper.find('[data-question="22"]').exists()).toBe(true)
    expect(wrapper.get('[data-message="one-progress"]').text()).toContain('2 / 3')

    // 이전으로 돌아가도 고른 답이 남는다
    await wrapper.get('[data-action="one-prev"]').trigger('click')
    expect(wrapper.find('[data-question="21"] input[value="0"]').element.checked).toBe(true)
  })

  it('UX-7 AC59 마지막 문항 뒤 기존 제출 API로 한 번 제출하고, 문항마다 정답·해설·근거 코드를 차례로 보인다', async () => {
    mountOne()
    await pick(0)
    await next()
    await pick(1)
    await wrapper.find('[data-confident]').setValue(true)
    await next()
    expect(wrapper.get('[data-action="one-next"]').text()).toBe('제출하고 정답 보기')
    expect(quizzesApi.submitQuizAttempt).not.toHaveBeenCalled()
    await pick(2)
    await next()

    expect(quizzesApi.submitQuizAttempt).toHaveBeenCalledTimes(1)
    expect(quizzesApi.submitQuizAttempt).toHaveBeenCalledWith(3, [
      { questionId: 21, selectedIndex: 0, confident: false },
      { questionId: 22, selectedIndex: 1, confident: true },
      { questionId: 23, selectedIndex: 2, confident: false },
    ])
    expect(wrapper.emitted('submitted')[0][0]).toMatchObject({ partial: false })
    expect(wrapper.get('[data-message="one-score"]').text()).toBe('3문항 중 2문항 맞혔어요')

    // 첫 문항의 결과: 라디오 대신 정답·해설·근거
    expect(wrapper.findAll('[data-question]')).toHaveLength(1)
    expect(wrapper.find('input[type="radio"]').exists()).toBe(false)
    expect(wrapper.get('[data-part="explanation"]').text()).toBe('해설 1')
    expect(wrapper.find('[data-part="evidence"]').exists()).toBe(true)

    await next()
    expect(wrapper.get('[data-part="explanation"]').text()).toBe('해설 2')
    await next()
    expect(wrapper.get('[data-action="one-next"]').text()).toBe('결과 정리 보기')
    await next()
    expect(wrapper.find('[data-role="one-done"]').exists()).toBe(true)
    expect(wrapper.get('[data-message="one-review-added"]').text()).toContain('1개')
  })

  it('UX-7 AC60 결과의 "틀린 문항만 다시 풀기"는 그 문항만 한 문항씩 보이고 partial로 제출한다', async () => {
    mountOne()
    for (const i of [0, 1, 2]) {
      await pick(i)
      await next()
    }
    for (let i = 0; i < 3; i += 1) await next()

    const retry = wrapper.get('[data-action="retry-wrong"]')
    expect(retry.text()).toBe('틀린 1문항만 다시 풀기')
    await retry.trigger('click')

    expect(wrapper.find('[data-question="22"]').exists()).toBe(true)
    expect(wrapper.get('[data-message="one-progress"]').text()).toContain('1 / 1')
    expect(wrapper.find('[data-message="one-score"]').exists()).toBe(false)

    quizzesApi.submitQuizAttempt.mockResolvedValueOnce({
      attemptId: 10,
      score: 1,
      total: 1,
      createdAt: '2026-12-20T10:05:00+09:00',
      results: [result(22, 3, true)],
      reviewAdded: [],
    })
    await wrapper.find('[data-question="22"] input[value="3"]').setValue(true)
    await next()
    expect(quizzesApi.submitQuizAttempt).toHaveBeenLastCalledWith(
      3,
      [{ questionId: 22, selectedIndex: 3, confident: false }],
      { partial: true },
    )
    expect(wrapper.emitted('submitted')[1][0]).toMatchObject({ partial: true })
    await next()
    expect(wrapper.find('[data-action="retry-wrong"]').exists()).toBe(false)
    expect(wrapper.get('[data-message="one-all-correct"]').text()).toBe('모두 맞혔어요.')
  })

  it('UX-7 AC59 제출이 실패하면 메시지를 보이고 답은 그대로다', async () => {
    quizzesApi.submitQuizAttempt.mockRejectedValue(
      apiError(400, { code: 'QUIZ_400', message: '문항이 맞지 않아요.' }),
    )
    mountOne()
    for (const i of [0, 1, 2]) {
      await pick(i)
      await next()
    }
    expect(wrapper.get('[role="alert"]').text()).toContain('문항이 바뀌었어요')
    expect(wrapper.find('[data-question="23"] input[value="2"]').element.checked).toBe(true)
  })
})
