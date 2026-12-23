import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import MyQuestionsPanel from '@/components/concept/MyQuestionsPanel.vue'
import * as conceptsApi from '@/api/concepts'
import { apiError } from '@/views/__tests__/viewTestUtils'

vi.mock('@/api/concepts')

const ox = {
  id: 4,
  type: 'OX',
  question: 'JWT는 서버에 세션을 저장한다.',
  choices: ['맞다', '아니다'],
  answerIndex: 1,
  explanation: '서명으로 검증한다.',
}

async function mountPanel() {
  const wrapper = mount(MyQuestionsPanel, { props: { conceptId: 57 } })
  await flushPromises()
  return wrapper
}

describe('MyQuestionsPanel (WP-7b AC13 I5)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  it('WP-7b AC13 내 문항을 불러와 질문·선지(정답 표시)·해설과 개수를 보인다', async () => {
    conceptsApi.fetchMyQuestions.mockResolvedValue({ items: [ox] })
    const wrapper = await mountPanel()

    expect(conceptsApi.fetchMyQuestions).toHaveBeenCalledWith(57)
    expect(wrapper.find('h2').text()).toBe('내 문항')
    expect(wrapper.find('[data-role="my-question-count"]').text()).toBe('1 / 20')
    const row = wrapper.find('[data-my-question="4"]')
    expect(row.text()).toContain('JWT는 서버에 세션을 저장한다.')
    expect(row.find('[data-answer-choice]').text()).toContain('아니다')
    expect(row.text()).toContain('서명으로 검증한다.')
  })

  it('WP-7b AC13 비었으면 안내 문구를 보인다', async () => {
    conceptsApi.fetchMyQuestions.mockResolvedValue({ items: [] })
    const wrapper = await mountPanel()

    expect(wrapper.find('[data-message="my-questions-empty"]').text()).toContain(
      '직접 문항을 만들어',
    )
  })

  it('WP-7b AC13 4지선다를 만들면 POST하고 목록 끝에 붙인다', async () => {
    conceptsApi.fetchMyQuestions.mockResolvedValue({ items: [] })
    const created = { ...ox, id: 5, type: 'MCQ', choices: ['가', '나', '다', '라'], answerIndex: 2 }
    conceptsApi.createMyQuestion.mockResolvedValue(created)
    const wrapper = await mountPanel()

    await wrapper.find('[data-action="add-my-question"]').trigger('click')
    await wrapper.find('select[data-role="type"]').setValue('MCQ')
    await wrapper.find('textarea[data-role="question"]').setValue('  빈칸에 들어갈 말은?  ')
    const choices = wrapper.findAll('input[data-role="choice"]')
    expect(choices).toHaveLength(4)
    for (const [i, value] of ['가', '나', '다', '라'].entries()) await choices[i].setValue(value)
    await wrapper.findAll('input[type="radio"]')[2].setValue(true)
    await wrapper.find('form').trigger('submit')
    await flushPromises()

    expect(conceptsApi.createMyQuestion).toHaveBeenCalledWith(57, {
      type: 'MCQ',
      question: '빈칸에 들어갈 말은?',
      choices: ['가', '나', '다', '라'],
      answerIndex: 2,
      explanation: null,
    })
    expect(wrapper.find('form').exists()).toBe(false)
    expect(wrapper.find('[data-my-question="5"]').exists()).toBe(true)
  })

  it('WP-7b AC13 OX는 선지가 "맞다·아니다" 두 개로 채워져 있고, 실패하면 서버 message를 보인다', async () => {
    conceptsApi.fetchMyQuestions.mockResolvedValue({ items: [] })
    conceptsApi.createMyQuestion.mockRejectedValue(
      apiError(409, {
        code: 'CONCEPT_005',
        message: '카드마다 내 문항은 20개까지 만들 수 있어요.',
      }),
    )
    const wrapper = await mountPanel()

    await wrapper.find('[data-action="add-my-question"]').trigger('click')
    const choices = wrapper.findAll('input[data-role="choice"]')
    expect(choices.map((c) => c.element.value)).toEqual(['맞다', '아니다'])
    await wrapper.find('textarea[data-role="question"]').setValue('JWT는 상태가 없다.')
    await wrapper.find('form').trigger('submit')
    await flushPromises()

    expect(wrapper.find('[data-message="my-question-error"]').text()).toBe(
      '카드마다 내 문항은 20개까지 만들 수 있어요.',
    )
  })

  it('WP-7b AC13 고치기는 PUT, 지우기는 DELETE 후 목록에서 뺀다', async () => {
    conceptsApi.fetchMyQuestions.mockResolvedValue({ items: [ox] })
    conceptsApi.updateMyQuestion.mockResolvedValue({ ...ox, question: 'JWT는 무상태다.' })
    conceptsApi.deleteMyQuestion.mockResolvedValue(undefined)
    const wrapper = await mountPanel()

    await wrapper.find('[data-action="edit-my-question"]').trigger('click')
    expect(wrapper.find('textarea[data-role="question"]').element.value).toBe(ox.question)
    await wrapper.find('textarea[data-role="question"]').setValue('JWT는 무상태다.')
    await wrapper.find('form').trigger('submit')
    await flushPromises()
    expect(conceptsApi.updateMyQuestion).toHaveBeenCalledWith(57, 4, {
      type: 'OX',
      question: 'JWT는 무상태다.',
      choices: ['맞다', '아니다'],
      answerIndex: 1,
      explanation: '서명으로 검증한다.',
    })
    expect(wrapper.find('[data-my-question="4"]').text()).toContain('JWT는 무상태다.')

    // 점검11 지우기 전에 확인한다: 취소하면 그대로다
    const ask = vi.spyOn(window, 'confirm').mockReturnValueOnce(false).mockReturnValue(true)
    await wrapper.find('[data-action="delete-my-question"]').trigger('click')
    await flushPromises()
    expect(ask.mock.calls[0][0]).toContain('이 문항을 지울까요?')
    expect(conceptsApi.deleteMyQuestion).not.toHaveBeenCalled()
    await wrapper.find('[data-action="delete-my-question"]').trigger('click')
    await flushPromises()
    expect(conceptsApi.deleteMyQuestion).toHaveBeenCalledWith(57, 4)
    expect(wrapper.find('[data-my-question="4"]').exists()).toBe(false)
  })

  it('WP-7b AC13 서버가 400 details를 주면 그 칸 아래에 사유를 보인다 (reviewer 권장)', async () => {
    conceptsApi.fetchMyQuestions.mockResolvedValue({ items: [] })
    conceptsApi.createMyQuestion.mockRejectedValue(
      apiError(400, {
        code: 'COMMON_400',
        message: '입력값이 올바르지 않아요.',
        details: {
          question: '질문은 5자 이상 써 주세요.',
          answerIndex: '정답은 선지 중에서 골라 주세요.',
        },
      }),
    )
    const wrapper = await mountPanel()

    await wrapper.find('[data-action="add-my-question"]').trigger('click')
    await wrapper.find('textarea[data-role="question"]').setValue('짧음')
    await wrapper.find('form').trigger('submit')
    await flushPromises()

    expect(wrapper.find('[data-error="question"]').text()).toBe('질문은 5자 이상 써 주세요.')
    expect(wrapper.find('[data-error="answerIndex"]').text()).toBe(
      '정답은 선지 중에서 골라 주세요.',
    )
    expect(wrapper.find('textarea[data-role="question"]').attributes('aria-invalid')).toBe('true')
  })
})
