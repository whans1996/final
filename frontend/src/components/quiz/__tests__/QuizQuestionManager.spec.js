import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import QuizQuestionManager from '@/components/quiz/QuizQuestionManager.vue'
import * as quizzesApi from '@/api/quizzes'
import { apiError } from '@/views/__tests__/viewTestUtils'

vi.mock('@/api/quizzes')

function quiz(partial = {}) {
  return {
    quizId: 3,
    analysisId: 42,
    questions: [
      { id: 21, no: 1, question: '첫 질문', choices: ['a', 'b', 'c', 'd'] },
      { id: 22, no: 2, question: '두 번째 질문', choices: ['a', 'b', 'c', 'd'] },
    ],
    lastAttempt: null,
    owner: true,
    hiddenQuestions: [],
    ...partial,
  }
}

describe('QuizQuestionManager (WP-7 AC19)', () => {
  beforeEach(() => vi.resetAllMocks())

  it('AC19 숨기기를 누르면 PATCH hidden true를 보내고 바뀐 퀴즈를 올린다', async () => {
    const next = quiz({
      questions: [quiz().questions[0]],
      hiddenQuestions: [{ id: 22, question: '두 번째 질문' }],
    })
    quizzesApi.setQuestionHidden.mockResolvedValue(next)
    const wrapper = mount(QuizQuestionManager, { props: { analysisId: 42, quiz: quiz() } })

    await wrapper.find('[data-manage-question="22"] [data-action="hide-question"]').trigger('click')
    await flushPromises()

    expect(quizzesApi.setQuestionHidden).toHaveBeenCalledWith(42, 22, true)
    expect(wrapper.emitted('updated')).toEqual([[next]])
  })

  it('AC19 숨긴 문항은 "다시 보이기"로 되돌리고, 보이는 문항이 하나면 숨기기가 꺼진다', async () => {
    const current = quiz({
      questions: [quiz().questions[0]],
      hiddenQuestions: [{ id: 22, question: '두 번째 질문' }],
    })
    quizzesApi.setQuestionHidden.mockResolvedValue(quiz())
    const wrapper = mount(QuizQuestionManager, { props: { analysisId: 42, quiz: current } })

    expect(
      wrapper.find('[data-manage-question="21"] [data-action="hide-question"]').attributes(),
    ).toHaveProperty('disabled')
    expect(wrapper.text()).toContain('숨긴 문항 1개')
    await wrapper.find('[data-hidden-question="22"] [data-action="show-question"]').trigger('click')
    await flushPromises()
    expect(quizzesApi.setQuestionHidden).toHaveBeenCalledWith(42, 22, false)
  })

  it('AC19 서버가 거절하면 details.hidden 문구를 보인다', async () => {
    quizzesApi.setQuestionHidden.mockRejectedValue(
      apiError(409, {
        code: 'QUIZ_409',
        message: '퀴즈를 다시 만들 수 없는 상태입니다.',
        details: { hidden: '보이는 문항이 하나뿐이라 숨길 수 없어요.' },
      }),
    )
    const wrapper = mount(QuizQuestionManager, { props: { analysisId: 42, quiz: quiz() } })

    await wrapper.find('[data-manage-question="21"] [data-action="hide-question"]').trigger('click')
    await flushPromises()

    expect(wrapper.find('[role="alert"]').text()).toBe('보이는 문항이 하나뿐이라 숨길 수 없어요.')
  })

  it('UC-2 AC12 신고 인정으로 무효가 된 문항은 배지를 보이고 다시 보이기가 없다', () => {
    const current = quiz({
      questions: [quiz().questions[0]],
      hiddenQuestions: [
        { id: 22, question: '두 번째 질문', invalidated: true },
        { id: 23, question: '세 번째 질문', invalidated: false },
      ],
    })
    const wrapper = mount(QuizQuestionManager, { props: { analysisId: 42, quiz: current } })

    const invalid = wrapper.find('[data-hidden-question="22"]')
    expect(invalid.find('[data-part="invalidated"]').text()).toBe('신고 인정으로 무효')
    expect(invalid.find('[data-action="show-question"]').exists()).toBe(false)
    expect(wrapper.find('[data-hidden-question="23"] [data-action="show-question"]').exists()).toBe(
      true,
    )
  })
})
