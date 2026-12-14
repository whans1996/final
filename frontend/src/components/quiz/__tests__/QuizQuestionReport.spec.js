import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import QuizQuestionReport from '@/components/quiz/QuizQuestionReport.vue'
import * as quizzesApi from '@/api/quizzes'
import { apiError } from '@/views/__tests__/viewTestUtils'

vi.mock('@/api/quizzes', async (importOriginal) => ({
  ...(await importOriginal()),
  reportQuizQuestion: vi.fn(),
}))

describe('QuizQuestionReport (UC-2 AC14)', () => {
  beforeEach(() => vi.resetAllMocks())

  it('AC14 신고 버튼 → 사유·설명을 골라 보내면 "신고했어요"로 바뀐다', async () => {
    quizzesApi.reportQuizQuestion.mockResolvedValue({ questionId: 7, status: 'OPEN' })
    const wrapper = mount(QuizQuestionReport, { props: { questionId: 7 } })

    expect(wrapper.find('[data-part="report-form"]').exists()).toBe(false)
    await wrapper.find('[data-action="open-report"]').trigger('click')
    expect(wrapper.findAll('[data-reason]')).toHaveLength(4)
    await wrapper.find('[data-reason="NOT_IN_CODE"]').setValue()
    await wrapper.find('[data-part="report-comment"]').setValue('  status(201)은 코드에 없어요 ')
    await wrapper.find('[data-part="report-form"]').trigger('submit')
    await flushPromises()

    expect(quizzesApi.reportQuizQuestion).toHaveBeenCalledWith(7, {
      reason: 'NOT_IN_CODE',
      comment: 'status(201)은 코드에 없어요',
    })
    expect(wrapper.find('[data-part="report-sent"]').text()).toContain('신고했어요')
    expect(wrapper.find('[data-action="open-report"]').exists()).toBe(false)
  })

  it('AC14 이미 처리된 신고(409 QUIZ_003)면 그 사실을 알린다', async () => {
    quizzesApi.reportQuizQuestion.mockRejectedValue(
      apiError(409, { code: 'QUIZ_003', message: '이미 처리된 신고입니다.' }),
    )
    const wrapper = mount(QuizQuestionReport, { props: { questionId: 7 } })

    await wrapper.find('[data-action="open-report"]').trigger('click')
    await wrapper.find('[data-part="report-form"]').trigger('submit')
    await flushPromises()

    expect(wrapper.find('[role="alert"]').text()).toBe('이미 처리된 신고예요.')
    expect(wrapper.find('[data-part="report-sent"]').exists()).toBe(false)
  })

  it('AC14 취소하면 폼을 닫는다', async () => {
    const wrapper = mount(QuizQuestionReport, { props: { questionId: 7 } })

    await wrapper.find('[data-action="open-report"]').trigger('click')
    await wrapper.find('[data-action="cancel-report"]').trigger('click')

    expect(wrapper.find('[data-part="report-form"]').exists()).toBe(false)
    expect(quizzesApi.reportQuizQuestion).not.toHaveBeenCalled()
  })
})
