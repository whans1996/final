import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createMemoryHistory, createRouter } from 'vue-router'
import SampleQuiz from '@/components/analysis/SampleQuiz.vue'
import * as samplesApi from '@/api/samples'
import http from '@/api/http'

// WP-4 AC16·AC17 샘플 퀴즈: 화면에서만 채점하고 서버에 아무것도 보내지 않는다

vi.mock('@/api/samples')

const quiz = {
  analysisId: 9,
  questions: [
    {
      id: 1,
      question: '질문1',
      choices: ['가', '나', '다', '라'],
      answerIndex: 1,
      explanation: '해설1',
      conceptId: 3,
    },
    {
      id: 2,
      question: '질문2',
      choices: ['A', 'B', 'C', 'D'],
      answerIndex: 0,
      explanation: null,
      conceptId: null,
    },
  ],
}

function mountQuiz(props) {
  const router = createRouter({
    history: createMemoryHistory(),
    routes: [
      { path: '/samples', name: 'samples', component: { template: '<div />' } },
      { path: '/signup', name: 'signup', component: { template: '<div />' } },
      { path: '/analyses/new', name: 'analysis-new', component: { template: '<div />' } },
      { path: '/:p(.*)*', component: { template: '<div />' } },
    ],
  })
  return mount(SampleQuiz, { props: { analysisId: 9, ...props }, global: { plugins: [router] } })
}

async function pick(wrapper, questionId, index) {
  await wrapper
    .find(`[data-question-id="${questionId}"] [data-choice="${index}"] input`)
    .trigger('change')
}

describe('SampleQuiz', () => {
  let post

  beforeEach(() => {
    vi.resetAllMocks()
    post = vi.spyOn(http, 'post')
  })

  afterEach(() => {
    vi.restoreAllMocks()
  })

  it('UX-17 AC41 흐름을 주면 그 흐름의 문항을 받고, 다음 단계 맞히기에는 지금 코드를 보인다', async () => {
    samplesApi.fetchSampleQuiz.mockResolvedValue({
      analysisId: 9,
      questions: [
        {
          ...quiz.questions[0],
          type: 'PREDICT_NEXT',
          question: '이 코드 다음에 실행되는 곳은?',
          code: 'return authService.login(request);',
        },
      ],
    })
    const wrapper = mountQuiz({ guest: true, unitId: 4 })
    await flushPromises()

    expect(samplesApi.fetchSampleQuiz).toHaveBeenCalledWith(9, 4)
    expect(wrapper.find('[data-part="code"]').text()).toContain('authService.login')
  })

  it('AC16 모두 고른 뒤 채점하면 정답·해설·점수를 보이고, 서버에 아무것도 보내지 않는다', async () => {
    samplesApi.fetchSampleQuiz.mockResolvedValue(quiz)
    const wrapper = mountQuiz({ guest: true })
    await flushPromises()

    expect(samplesApi.fetchSampleQuiz).toHaveBeenCalledWith(9, undefined)
    const grade = wrapper.find('[data-action="grade"]')
    expect(grade.attributes('disabled')).toBeDefined()
    await pick(wrapper, 1, 1)
    await pick(wrapper, 2, 3)
    expect(wrapper.find('[data-action="grade"]').attributes('disabled')).toBeUndefined()
    await wrapper.find('[data-action="grade"]').trigger('click')

    expect(wrapper.find('[data-message="score"]').text()).toBe('2문제 중 1개 맞았어요')
    const q1 = wrapper.find('[data-question-id="1"] [data-verdict]')
    expect(q1.attributes('data-verdict')).toBe('correct')
    expect(q1.text()).toContain('해설1')
    expect(wrapper.find('[data-question-id="2"] [data-verdict]').attributes('data-verdict')).toBe(
      'wrong',
    )
    expect(wrapper.find('[data-question-id="2"] [data-choice="0"]').attributes('data-result')).toBe(
      'answer',
    )
    expect(wrapper.find('[data-question-id="2"] [data-choice="3"]').attributes('data-result')).toBe(
      'wrong',
    )
    expect(wrapper.find('[data-action="sample-quiz-cta"]').text()).toBe(
      '가입하고 내 코드로 분석하기',
    )
    expect(wrapper.find('[data-action="sample-quiz-cta"]').attributes('href')).toBe(
      '/signup?redirect=/analyses/new',
    )
    expect(wrapper.find('[data-action="other-samples"]').attributes('href')).toBe('/samples')
    expect(post).not.toHaveBeenCalled()
  })

  it('AC17 회원이면 끝 버튼이 "내 코드로 분석하기"(분석 요청)이고 역시 저장하지 않는다', async () => {
    samplesApi.fetchSampleQuiz.mockResolvedValue(quiz)
    const wrapper = mountQuiz({ guest: false })
    await flushPromises()
    await pick(wrapper, 1, 1)
    await pick(wrapper, 2, 0)
    await wrapper.find('[data-action="grade"]').trigger('click')

    expect(wrapper.find('[data-message="score"]').text()).toBe('2문제 중 2개 맞았어요')
    const cta = wrapper.find('[data-action="sample-quiz-cta"]')
    expect(cta.text()).toBe('내 코드로 분석하기')
    expect(cta.attributes('href')).toBe('/analyses/new')
    expect(post).not.toHaveBeenCalled()

    await wrapper.find('[data-action="retry-quiz"]').trigger('click')
    expect(wrapper.find('[data-message="score"]').exists()).toBe(false)
  })

  it('이슈415 코드 빈칸 문항은 코드 상자를, O/X 문항은 두 칸을 한 줄에 보인다', async () => {
    samplesApi.fetchSampleQuiz.mockResolvedValue({
      analysisId: 9,
      questions: [
        {
          id: 5,
          question: '빈칸에 들어갈 것은?',
          choices: ['a', 'b', 'c', 'd'],
          answerIndex: 2,
          explanation: null,
          conceptId: null,
          type: 'CODE_BLANK',
          code: 'int x = ____;',
        },
        {
          id: 6,
          question: '맞나요?',
          choices: ['맞다', '아니다'],
          answerIndex: 0,
          explanation: null,
          conceptId: null,
          type: 'OX',
          code: null,
        },
        { ...quiz.questions[0], type: 'MCQ', code: null },
      ],
    })
    const wrapper = mountQuiz()
    await flushPromises()

    expect(wrapper.find('[data-question-id="5"] [data-part="code"]').text()).toContain(
      'int x = ____;',
    )
    expect(wrapper.find('[data-question-id="6"] [data-part="code"]').exists()).toBe(false)
    expect(wrapper.find('[data-question-id="6"] [data-choices]').classes()).toContain('grid-cols-2')
    expect(wrapper.find('[data-question-id="1"] [data-choices]').classes()).not.toContain(
      'grid-cols-2',
    )
    expect(wrapper.find('[data-question-id="1"] [data-part="code"]').exists()).toBe(false)
  })

  it('AC16 불러오기 실패면 메시지와 다시 시도를 보인다', async () => {
    samplesApi.fetchSampleQuiz.mockRejectedValueOnce(
      Object.assign(new Error('x'), {
        response: {
          status: 500,
          data: { code: 'COMMON_500', message: '서버 오류가 발생했습니다.' },
        },
      }),
    )
    const wrapper = mountQuiz()
    await flushPromises()
    expect(wrapper.find('[role="alert"]').text()).toContain('서버 오류가 발생했습니다.')

    samplesApi.fetchSampleQuiz.mockResolvedValue(quiz)
    await wrapper.find('[data-action="retry-sample-quiz"]').trigger('click')
    await flushPromises()
    expect(wrapper.findAll('[data-question-id]')).toHaveLength(2)
  })

  it('AC16 샘플이 아닌 분석(404)이면 다시 시도 대신 "샘플이 아니에요"와 샘플 목록 링크를 보인다 (리뷰 반영)', async () => {
    samplesApi.fetchSampleQuiz.mockRejectedValueOnce(
      Object.assign(new Error('x'), {
        response: {
          status: 404,
          data: { code: 'ANALYSIS_404', message: '분석을 찾을 수 없어요.' },
        },
      }),
    )
    const wrapper = mountQuiz()
    await flushPromises()
    expect(wrapper.find('[data-message="not-sample"]').text()).toContain('샘플이 아니에요')
    expect(wrapper.find('[data-action="retry-sample-quiz"]').exists()).toBe(false)
    expect(wrapper.find('[data-message="not-sample"] a').attributes('href')).toBe('/samples')
  })
})
