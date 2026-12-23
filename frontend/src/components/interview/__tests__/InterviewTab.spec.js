import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createMemoryHistory, createRouter } from 'vue-router'
import InterviewTab from '@/components/interview/InterviewTab.vue'
import * as interviewsApi from '@/api/interviews'
import { apiError } from '@/views/__tests__/viewTestUtils'
import { answer, doneInterview, feedback, interview, pendingAnswer, question } from './fixtures'
import RehearsalMode from '@/components/interview/RehearsalMode.vue'
import { createPinia, setActivePinia } from 'pinia'
import * as aiUsageApi from '@/api/aiUsage'
import { useAiUsageStore } from '@/stores/aiUsage'
import { usage } from '@/components/usage/__tests__/fixtures'

vi.mock('@/api/interviews')
// UX-8 AC37: 흐름 질문 칩 이름은 흐름 목록에서 받는다
vi.mock('@/api/analyses')

async function mountTab(props = {}) {
  const router = createRouter({
    history: createMemoryHistory(),
    routes: [
      { path: '/analyses/:id', name: 'analysis-detail', component: { template: '<div />' } },
      { path: '/concepts/:id', name: 'concept-detail', component: { template: '<div />' } },
    ],
  })
  await router.push('/analyses/42?tab=interview')
  await router.isReady()
  const wrapper = mount(InterviewTab, {
    props: { analysisId: 42, ...props },
    global: { plugins: [router] },
  })
  await flushPromises()
  return wrapper
}

async function advance(ms) {
  await vi.advanceTimersByTimeAsync(ms)
  await flushPromises()
}

// resetAllMocks 뒤에도 기본 사용량을 돌려주게 구현을 vi.fn에 둔다 (Vitest는 reset 때 원래 구현으로 되돌린다)
vi.mock('@/api/aiUsage', async () => {
  const { usage } = await import('@/components/usage/__tests__/fixtures')
  return { fetchAiUsage: vi.fn(() => Promise.resolve(usage())) }
})

// F-28a: 남은 AI 횟수 store가 마운트 때 사용량을 부른다
beforeEach(() => {
  setActivePinia(createPinia())
  vi.mocked(aiUsageApi.fetchAiUsage).mockResolvedValue(usage())
})

describe('InterviewTab (I-1a AC12~AC14)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    vi.useFakeTimers({ toFake: ['setTimeout', 'clearTimeout'] })
  })

  afterEach(() => {
    vi.useRealTimers()
  })

  it('AC12 NONE이면 안내 문구와 "면접 질문 만들기" 버튼을 보이고, 누르면 요청 뒤 3초마다 조회한다', async () => {
    interviewsApi.fetchInterview
      .mockResolvedValueOnce(interview())
      .mockResolvedValueOnce(interview({ status: 'PENDING' }))
      .mockResolvedValue(doneInterview())
    interviewsApi.requestInterview.mockResolvedValue(interview({ status: 'PENDING' }))

    const wrapper = await mountTab()

    expect(interviewsApi.fetchInterview).toHaveBeenCalledWith(42, {
      signal: expect.any(AbortSignal),
    })
    expect(wrapper.text()).toContain(
      '이 프로젝트 코드로 면접 예상 질문을 만들어요. 질문마다 근거 코드와 답의 핵심 포인트를 함께 보여 드려요.',
    )

    await wrapper.find('[data-action="create"]').trigger('click')
    await flushPromises()

    expect(interviewsApi.requestInterview).toHaveBeenCalledWith(42)
    expect(wrapper.find('[data-state="pending"]').text()).toContain('면접 질문을 만드는 중이에요…')
    expect(interviewsApi.fetchInterview).toHaveBeenCalledTimes(1)

    await advance(3000)
    expect(interviewsApi.fetchInterview).toHaveBeenCalledTimes(2)
    await advance(3000)
    expect(interviewsApi.fetchInterview).toHaveBeenCalledTimes(3)
    expect(wrapper.find('[data-state="done"]').exists()).toBe(true)

    await advance(9000)
    expect(interviewsApi.fetchInterview).toHaveBeenCalledTimes(3)
  })

  it('AC12 PENDING이 120회 이어지면 멈추고 "예상보다 오래 걸리고 있어요."와 "상태 다시 확인"을 보인다', async () => {
    interviewsApi.fetchInterview.mockResolvedValue(interview({ status: 'PENDING' }))

    const wrapper = await mountTab()
    for (let i = 0; i < 125; i++) await advance(3000)

    expect(interviewsApi.fetchInterview).toHaveBeenCalledTimes(120)
    expect(wrapper.find('[data-message="timeout"]').text()).toBe('예상보다 오래 걸리고 있어요.')

    interviewsApi.fetchInterview.mockResolvedValue(doneInterview())
    await wrapper.find('[data-action="recheck"]').trigger('click')
    await flushPromises()

    expect(interviewsApi.fetchInterview).toHaveBeenCalledTimes(121)
    expect(wrapper.find('[data-state="done"]').exists()).toBe(true)
  })

  it('AC12 탭을 떠나면(unmount) 조회를 멈춘다', async () => {
    interviewsApi.fetchInterview.mockResolvedValue(interview({ status: 'PENDING' }))

    const wrapper = await mountTab()
    wrapper.unmount()
    await advance(9000)

    expect(interviewsApi.fetchInterview).toHaveBeenCalledTimes(1)
  })

  it('AC13 DONE이면 범주 순서로 묶어 보이고 다시 만들기 남은 횟수를 보인다', async () => {
    interviewsApi.fetchInterview.mockResolvedValue(doneInterview({ regenerationsLeft: 1 }))

    const wrapper = await mountTab()

    expect(wrapper.findAll('[data-category]').map((s) => s.attributes('data-category'))).toEqual([
      'STRUCTURE',
      'FLOW',
      'LIMITATION',
    ])
    expect(wrapper.find('[data-category="STRUCTURE"] h3').text()).toBe('구조')
    expect(wrapper.find('[data-category="FLOW"]').text()).toContain('흐름 질문')
    const regenerate = wrapper.find('[data-action="regenerate"]')
    expect(regenerate.text()).toBe('다시 만들기 (남은 1회)')
    expect(regenerate.attributes('disabled')).toBeUndefined()
    expect(wrapper.find('[data-message="no-regenerations"]').exists()).toBe(false)
  })

  it('AC13 다시 만들기를 0회 남기면 버튼이 비활성이고 안내를 보인다', async () => {
    interviewsApi.fetchInterview.mockResolvedValue(doneInterview({ regenerationsLeft: 0 }))

    const wrapper = await mountTab()

    expect(wrapper.find('[data-action="regenerate"]').attributes('disabled')).toBeDefined()
    expect(wrapper.find('[data-message="no-regenerations"]').text()).toBe(
      '다시 만들기 횟수를 모두 썼어요.',
    )
  })

  it('AC13 다시 만들기를 누르면 요청하고 만드는 중으로 바뀐다', async () => {
    interviewsApi.fetchInterview.mockResolvedValue(doneInterview({ regenerationsLeft: 2 }))
    interviewsApi.requestInterview.mockResolvedValue(
      interview({ status: 'PENDING', regenerationsLeft: 1 }),
    )

    const wrapper = await mountTab()
    await wrapper.find('[data-action="regenerate"]').trigger('click')
    await flushPromises()

    expect(interviewsApi.requestInterview).toHaveBeenCalledWith(42)
    expect(wrapper.find('[data-state="pending"]').exists()).toBe(true)
  })

  it('AC14 FAILED면 errorMessage와 횟수 표시 없는 "다시 만들기"를 보인다', async () => {
    interviewsApi.fetchInterview.mockResolvedValue(
      interview({
        status: 'FAILED',
        errorCode: 'LLM_503',
        errorMessage: 'AI 응답을 받지 못했어요. 잠시 후 다시 시도해 주세요.',
      }),
    )
    interviewsApi.requestInterview.mockResolvedValue(interview({ status: 'PENDING' }))

    const wrapper = await mountTab()

    const failed = wrapper.find('[data-state="failed"]')
    expect(failed.text()).toContain('AI 응답을 받지 못했어요.')
    const retry = failed.find('[data-action="retry-failed"]')
    expect(retry.text()).toBe('다시 만들기')

    await retry.trigger('click')
    await flushPromises()
    expect(interviewsApi.requestInterview).toHaveBeenCalledWith(42)
  })

  it('AC14 POST가 409·429면 서버 message와 "다시 시도"(조회 다시)를 보인다', async () => {
    const message = '이 분석의 면접 질문 다시 만들기 횟수(2회)를 모두 썼어요.'
    interviewsApi.fetchInterview.mockResolvedValue(doneInterview({ regenerationsLeft: 1 }))
    interviewsApi.requestInterview.mockRejectedValue(
      apiError(429, { code: 'INTERVIEW_429', message }),
    )

    const wrapper = await mountTab()
    await wrapper.find('[data-action="regenerate"]').trigger('click')
    await flushPromises()

    expect(wrapper.find('[data-error="request"]').text()).toContain(message)
    await wrapper.find('[data-error="request"] [data-action="retry-load"]').trigger('click')
    await flushPromises()
    expect(interviewsApi.fetchInterview).toHaveBeenCalledTimes(2)
    expect(wrapper.find('[data-error="request"]').exists()).toBe(false)
  })

  it('AC14 GET이 실패하면 서버 message와 "다시 시도"를 보이고 누르면 다시 조회한다', async () => {
    const message = '분석을 찾을 수 없어요.'
    interviewsApi.fetchInterview
      .mockRejectedValueOnce(apiError(404, { code: 'ANALYSIS_404', message }))
      .mockResolvedValue(interview())

    const wrapper = await mountTab()

    expect(wrapper.find('[role="alert"]').text()).toContain(message)
    await wrapper.find('[role="alert"] button').trigger('click')
    await flushPromises()
    expect(wrapper.find('[data-state="none"]').exists()).toBe(true)
  })

  it('AC14 PENDING 폴링 중 조회가 한 번 실패하면 알리지 않고 이어서 조회한다 (강사 리뷰 14)', async () => {
    interviewsApi.fetchInterview
      .mockResolvedValueOnce(interview({ status: 'PENDING' }))
      .mockRejectedValueOnce(apiError(500, { code: 'COMMON_500', message: '서버 오류' }))
      .mockResolvedValue(doneInterview())

    const wrapper = await mountTab()
    await advance(3000)
    expect(wrapper.find('[data-state="pending"]').exists()).toBe(true)
    expect(wrapper.find('[data-error="load"]').exists()).toBe(false)

    await advance(3000)
    expect(wrapper.find('[data-state="done"]').exists()).toBe(true)
  })

  it('AC14 PENDING 폴링 중 조회가 5번 이어서 실패하면 멈추고 만드는 중 화면에 서버 message와 "다시 시도"를 보이고, 누르면 폴링을 다시 시작한다', async () => {
    const message = '서버 오류가 발생했습니다.'
    interviewsApi.fetchInterview
      .mockResolvedValueOnce(interview({ status: 'PENDING' }))
      .mockRejectedValue(apiError(500, { code: 'COMMON_500', message }))

    const wrapper = await mountTab()
    await advance(12_000)
    expect(wrapper.find('[data-error="load"]').exists()).toBe(false)
    await advance(3000)

    expect(wrapper.find('[data-state="pending"]').exists()).toBe(true)
    const alert = wrapper.find('[data-error="load"]')
    expect(alert.text()).toContain(message)
    // 멈췄다: 다시 시도 전에는 더 조회하지 않는다
    await advance(9000)
    expect(interviewsApi.fetchInterview).toHaveBeenCalledTimes(6)

    interviewsApi.fetchInterview.mockResolvedValue(doneInterview())
    await alert.find('[data-action="retry-poll"]').trigger('click')
    await flushPromises()

    expect(interviewsApi.fetchInterview).toHaveBeenCalledTimes(7)
    expect(wrapper.find('[data-state="done"]').exists()).toBe(true)
    expect(wrapper.find('[data-error="load"]').exists()).toBe(false)
  })

  it('NU-3 AC27 번호는 분류와 상관없이 Q1부터 이어지고, 첫 질문만 펼치고 나머지는 한 줄이며 여럿 펼칠 수 있다', async () => {
    interviewsApi.fetchInterview.mockResolvedValue(
      doneInterview({
        questions: [
          question({ id: 301, no: 1, category: 'STRUCTURE', question: '구조 1' }),
          question({ id: 302, no: 2, category: 'STRUCTURE', question: '구조 2' }),
          question({ id: 303, no: 3, category: 'LIMITATION', question: '한계 1\n자세히' }),
        ],
      }),
    )
    const wrapper = await mountTab()
    // AU-1 AC43: 목록(한 줄 접기)은 "전체 질문 보기"에서 보인다
    await wrapper.get('[data-action="toggle-all-questions"]').trigger('click')
    const toggles = wrapper.findAll('[data-action="toggle-question"]')
    expect(toggles.map((t) => t.text().match(/^Q\d+/)[0])).toEqual(['Q1', 'Q2', 'Q3'])
    expect(toggles.map((t) => t.attributes('aria-expanded'))).toEqual(['true', 'false', 'false'])
    expect(toggles[2].text()).toContain('개선')
    expect(toggles[2].text()).toContain('한계 1')
    expect(toggles[2].text()).not.toContain('자세히')

    await toggles[2].trigger('click')
    expect(toggles.map((t) => t.attributes('aria-expanded'))).toEqual(['true', 'false', 'true'])
  })

  it('NU-3 AC27 한 줄에는 답 상태 모양과 글자가 있고, "다시 만들기"는 목록 아래에 있다', async () => {
    interviewsApi.fetchInterview.mockResolvedValue(
      doneInterview({
        questions: [
          question({ id: 301, no: 1, category: 'STRUCTURE', question: '구조 1' }),
          question({
            id: 302,
            no: 2,
            category: 'FLOW',
            question: '흐름 1',
            answers: [answer({ id: 905, questionId: 302, feedback: feedback({ grade: 'GOOD' }) })],
          }),
          question({
            id: 303,
            no: 3,
            category: 'FLOW',
            question: '흐름 2',
            answers: [answer({ id: 906, questionId: 303 })],
          }),
        ],
      }),
    )
    const wrapper = await mountTab()
    await wrapper.get('[data-action="toggle-all-questions"]').trigger('click')
    const states = wrapper.findAll('[data-answer-state]')
    expect(states.map((s) => s.attributes('data-answer-state'))).toEqual([
      'NONE',
      'GOOD',
      'PARTIAL',
    ])
    // AU-1 AC51: 모양은 글자 ■ 대신 StateIcon(체크 원)이다
    expect(states[1].text()).toBe('잘 답함')
    expect(states[1].find('[data-state-icon="done"]').exists()).toBe(true)
    expect(states[2].text()).toBe('일부')
    expect(states[2].find('[data-state-icon="partial"]').exists()).toBe(true)

    const html = wrapper.html()
    const lastQuestion = html.lastIndexOf('data-question=')
    expect(html.indexOf('data-action="regenerate"')).toBeGreaterThan(lastQuestion)
  })

  it('T-1b AC8 담당 폴더로 만든 질문이면 "내가 안 만든 부분" 묶음과 담당 폴더 칩을 보인다', async () => {
    interviewsApi.fetchInterview.mockResolvedValue(
      doneInterview({
        ownedPaths: ['frontend/src/views', 'frontend/src/api'],
        questions: [
          question({ id: 301, no: 1, category: 'STRUCTURE', question: '구조 질문' }),
          question({ id: 302, no: 2, category: 'LIMITATION', question: '한계 질문' }),
          question({ id: 303, no: 3, category: 'NOT_MINE', question: '팀원 질문' }),
        ],
      }),
    )

    const wrapper = await mountTab()

    expect(wrapper.findAll('[data-category]').map((s) => s.attributes('data-category'))).toEqual([
      'STRUCTURE',
      'NOT_MINE',
      'LIMITATION',
    ])
    expect(wrapper.find('[data-category="NOT_MINE"] h3').text()).toBe('내가 안 만든 부분')
    const owned = wrapper.find('[data-owned-paths]')
    expect(owned.text()).toContain('담당 폴더 기준으로 만든 질문이에요')
    expect(owned.findAll('[data-owned-path]').map((c) => c.text())).toEqual([
      'frontend/src/views',
      'frontend/src/api',
    ])
    expect(wrapper.find('[data-message="no-ownership"]').exists()).toBe(false)
  })

  it('T-1b AC9 WP-9 AC27 팀 프로젝트를 담당 없이 만들었으면 담당 폴더를 고르고 다시 만들라는 안내를 보인다', async () => {
    interviewsApi.fetchInterview.mockResolvedValue(
      doneInterview({ ownedPaths: null, teamProject: true }),
    )

    const wrapper = await mountTab()

    expect(wrapper.find('[data-owned-paths]').exists()).toBe(false)
    expect(wrapper.find('[data-message="no-ownership"]').text()).toBe(
      "팀 프로젝트에서 담당 폴더를 고른 뒤 다시 만들면 '내가 안 만든 부분' 질문도 만들어요.",
    )
  })

  it.each([
    ['담당 없음', null],
    ['빈 담당', []],
  ])(
    'WP-9 AC27 개인 프로젝트(teamProject false)면 %s이어도 담당 안내가 없다',
    async (_label, owned) => {
      interviewsApi.fetchInterview.mockResolvedValue(
        doneInterview({ ownedPaths: owned, teamProject: false }),
      )
      const wrapper = await mountTab()
      expect(wrapper.find('[data-message="no-ownership"]').exists()).toBe(false)
      expect(wrapper.find('[data-owned-paths]').exists()).toBe(false)
      wrapper.unmount()
    },
  )

  it('WP-9 AC27 팀 프로젝트이고 ownedPaths가 비었으면 안내를 보인다', async () => {
    interviewsApi.fetchInterview.mockResolvedValue(
      doneInterview({ ownedPaths: [], teamProject: true }),
    )
    const wrapper = await mountTab()
    expect(wrapper.find('[data-message="no-ownership"]').exists()).toBe(true)
    wrapper.unmount()
  })

  it.each([
    ['NONE', interview({ status: 'NONE' })],
    ['PENDING', interview({ status: 'PENDING', ownedPaths: ['frontend/src/views'] })],
    [
      'FAILED',
      interview({
        status: 'FAILED',
        errorCode: 'LLM_502',
        errorMessage: '실패',
        ownedPaths: ['frontend/src/views'],
      }),
    ],
  ])('T-1b AC9 %s에는 담당 칩도 안내도 보이지 않는다', async (_status, response) => {
    interviewsApi.fetchInterview.mockResolvedValue(response)
    const wrapper = await mountTab()
    expect(wrapper.find('[data-message="no-ownership"]').exists()).toBe(false)
    expect(wrapper.find('[data-owned-paths]').exists()).toBe(false)
    wrapper.unmount()
  })
})

describe('InterviewTab 답이 있을 때 다시 만들기 (I-1b AC14)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    vi.useFakeTimers({ toFake: ['setTimeout', 'clearTimeout'] })
  })

  afterEach(() => {
    vi.useRealTimers()
  })

  function answered(questions) {
    return doneInterview({ questions, answeredQuestionCount: 1 })
  }

  it('AC14 답이 있으면 바로 요청하지 않고 "보관된다"는 안내를 보이며 "보관하고 다시 만들기"를 눌러야 요청한다 (이슈 460)', async () => {
    interviewsApi.fetchInterview.mockResolvedValue(
      answered([
        question({ id: 301, answers: [answer({ id: 902 }), answer({ id: 901 })] }),
        question({ id: 302, no: 2, category: 'FLOW' }),
      ]),
    )
    interviewsApi.requestInterview.mockResolvedValue(interview({ status: 'PENDING' }))
    const wrapper = await mountTab()

    await wrapper.find('[data-action="regenerate"]').trigger('click')
    await flushPromises()

    expect(interviewsApi.requestInterview).not.toHaveBeenCalled()
    expect(wrapper.find('[data-confirm="regenerate"]').text()).toContain(
      '작성한 답 2개와 피드백은 지우지 않고 "지난 질문 묶음"에 보관해요.',
    )
    await wrapper.find('[data-action="cancel-regenerate"]').trigger('click')
    expect(wrapper.find('[data-confirm="regenerate"]').exists()).toBe(false)

    await wrapper.find('[data-action="regenerate"]').trigger('click')
    await wrapper.find('[data-action="confirm-regenerate"]').trigger('click')
    await flushPromises()
    expect(interviewsApi.requestInterview).toHaveBeenCalledWith(42)
  })

  it('AC14 답이 없으면 지금처럼 바로 요청한다', async () => {
    interviewsApi.fetchInterview.mockResolvedValue(doneInterview())
    interviewsApi.requestInterview.mockResolvedValue(interview({ status: 'PENDING' }))
    const wrapper = await mountTab()

    await wrapper.find('[data-action="regenerate"]').trigger('click')
    await flushPromises()

    expect(interviewsApi.requestInterview).toHaveBeenCalledWith(42)
    expect(wrapper.find('[data-confirm="regenerate"]').exists()).toBe(false)
  })

  it('AC14 PENDING 답이 있으면 다시 만들기가 비활성이고 안내를 보인다', async () => {
    interviewsApi.fetchInterview.mockResolvedValue(
      answered([question({ id: 301, answers: [pendingAnswer()] })]),
    )
    interviewsApi.fetchAnswer.mockResolvedValue(pendingAnswer())
    const wrapper = await mountTab()

    expect(wrapper.find('[data-action="regenerate"]').attributes('disabled')).toBeDefined()
    expect(wrapper.find('[data-message="feedback-pending"]').text()).toBe(
      '피드백을 만드는 중에는 다시 만들 수 없어요.',
    )
  })

  it('AC12 질문마다 내 답 쓰기 영역이 있고 근거 칩은 분석 파일 탭으로 간다', async () => {
    interviewsApi.fetchInterview.mockResolvedValue(doneInterview())
    const wrapper = await mountTab()

    expect(wrapper.findAll('[data-section="answer"]')).toHaveLength(3)
    expect(wrapper.find('[data-evidence]').attributes('href')).toBe(
      '/analyses/42/map?tab=files&file=101&lines=12-30',
    )
  })
})

describe('InterviewTab 남은 피드백 횟수 (F-28a AC12, Codex P2)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  it.each([['DONE'], ['FAILED']])(
    'AC12 질문 다시 만들기가 %s로 끝나면(이전 답이 지워져 사용량이 줄어듦) 사용량을 다시 불러온다 (Codex P2)',
    async (finished) => {
      vi.useFakeTimers({ toFake: ['setTimeout', 'clearTimeout'] })
      try {
        interviewsApi.fetchInterview
          .mockResolvedValueOnce(interview({ status: 'PENDING' }))
          .mockResolvedValue(
            finished === 'DONE'
              ? doneInterview()
              : interview({ status: 'FAILED', errorCode: 'LLM_503', errorMessage: '실패' }),
          )
        const wrapper = await mountTab()
        expect(aiUsageApi.fetchAiUsage).toHaveBeenCalledTimes(1)

        await advance(3000)

        expect(aiUsageApi.fetchAiUsage).toHaveBeenCalledTimes(2)
        wrapper.unmount()
      } finally {
        vi.useRealTimers()
      }
    },
  )

  it('AC12 탭을 다시 열면 저장된 "0회" 대신 사용량을 한 번만 다시 불러온다 (탭을 떠난 사이 실패로 돌아온 횟수)', async () => {
    // 10번째 답을 보내 0회로 받아 두고 탭을 떠났는데, 그사이 피드백이 실패해 서버는 1회 남았다고 한다
    useAiUsageStore().usage = usage({ feedback: 0 })
    vi.mocked(aiUsageApi.fetchAiUsage).mockResolvedValue(usage({ feedback: 1 }))
    interviewsApi.fetchInterview.mockResolvedValue(doneInterview())

    const wrapper = await mountTab()

    // NU-2 AC4: 안내 줄은 질문 목록 위에 한 번만 있다
    const notes = wrapper.findAll('[data-remaining="INTERVIEW_FEEDBACK"]')
    expect(notes).toHaveLength(1)
    expect(notes[0].text()).toBe('오늘 피드백 1회 남음 · 실패하거나 서버 오류면 차감하지 않아요')
    expect(aiUsageApi.fetchAiUsage).toHaveBeenCalledTimes(1)
    wrapper.unmount()
  })

  it('NU-2 AC4 질문이 여러 개여도 남은 피드백 줄은 목록 위에 한 번이고, 질문마다의 보내기 버튼이 그 줄을 가리킨다', async () => {
    useAiUsageStore().usage = usage({ feedback: 10 })
    vi.mocked(aiUsageApi.fetchAiUsage).mockResolvedValue(usage({ feedback: 10 }))
    interviewsApi.fetchInterview.mockResolvedValue(doneInterview())

    const wrapper = await mountTab()

    const notes = wrapper.findAll('[data-remaining="INTERVIEW_FEEDBACK"]')
    expect(notes).toHaveLength(1)
    const noteId = notes[0].attributes('id')
    const sends = wrapper.findAll('[data-action="send"]')
    expect(sends.length).toBeGreaterThan(1)
    for (const send of sends) expect(send.attributes('aria-describedby')).toBe(noteId)
    // 목록(첫 질문 묶음)보다 앞에 있다
    const html = wrapper.html()
    expect(html.indexOf('data-remaining="INTERVIEW_FEEDBACK"')).toBeLessThan(
      html.indexOf('data-category='),
    )
    wrapper.unmount()
  })
})

describe('InterviewTab AI 잠시 멈춤 (WP-2b #383)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  it('WP-2b aiAvailable=false면 FAILED의 다시 만들기를 끄고 안내를 보인다', async () => {
    aiUsageApi.fetchAiUsage.mockResolvedValue(usage({ aiAvailable: false }))
    interviewsApi.fetchInterview.mockResolvedValue(
      interview({ status: 'FAILED', errorCode: 'LLM_503', errorMessage: '실패' }),
    )

    const wrapper = await mountTab()

    expect(wrapper.find('[data-action="retry-failed"]').attributes('disabled')).toBeDefined()
    expect(wrapper.find('[data-message="paused"]').text()).toBe(
      'AI 기능을 잠시 멈췄어요. 잠시 뒤 다시 시도해 주세요.',
    )
  })

  it('WP-2b 다시 만들기가 503 LLM_001이면 사용량을 다시 불러온다', async () => {
    interviewsApi.fetchInterview.mockResolvedValue(
      interview({ status: 'FAILED', errorCode: 'LLM_503', errorMessage: '실패' }),
    )
    interviewsApi.requestInterview.mockRejectedValueOnce(
      apiError(503, {
        code: 'LLM_001',
        message: 'AI 기능을 잠시 멈췄어요. 잠시 뒤 다시 시도해 주세요.',
      }),
    )
    const wrapper = await mountTab()
    const before = aiUsageApi.fetchAiUsage.mock.calls.length

    aiUsageApi.fetchAiUsage.mockResolvedValue(usage({ aiAvailable: false }))
    await wrapper.find('[data-action="retry-failed"]').trigger('click')
    await flushPromises()

    expect(aiUsageApi.fetchAiUsage.mock.calls.length).toBe(before + 1)
    expect(wrapper.find('[data-action="retry-failed"]').attributes('disabled')).toBeDefined()
    // 같은 안내를 두 번 보이지 않는다 (리뷰 권장 1)
    expect(wrapper.find('[data-error="request"]').exists()).toBe(false)
    expect(wrapper.findAll('[data-message="paused"]')).toHaveLength(1)
  })
})

describe('InterviewTab 이전 묶음·지난 묶음 (이슈 460)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    vi.mocked(aiUsageApi.fetchAiUsage).mockResolvedValue(usage())
  })

  it('이슈 473 FAILED로 남은 이전 묶음도 계속 답할 수 있다', async () => {
    interviewsApi.fetchInterview.mockResolvedValue(
      interview({
        status: 'FAILED',
        errorCode: 'LLM_502',
        errorMessage: 'AI 응답 형식이 올바르지 않아요.',
        questions: [question({ id: 301, answers: [answer({ id: 901 })] })],
        answeredQuestionCount: 1,
      }),
    )
    const wrapper = await mountTab()

    expect(wrapper.find('[data-state="failed"]').exists()).toBe(true)
    expect(wrapper.find('[data-message="previous-set"]').text()).toContain('이전 질문과 내 답')
    expect(wrapper.find('[data-previous] [data-my-answer]').text()).toBe(
      '컨트롤러가 받고 서비스가 처리해요.',
    )
    // 이슈 473: FAILED여도 지금 묶음에는 답할 수 있다 (읽기 전용은 다시 만드는 중 PENDING만)
    expect(wrapper.find('[data-previous] [data-action="answer-again"]').exists()).toBe(true)
  })

  it('이슈 473 다시 만들기를 지켜보다 실패해 DONE으로 돌아오면 실패 사유와 횟수를 돌려줬다는 안내를 보인다', async () => {
    vi.useFakeTimers({ toFake: ['setTimeout', 'clearTimeout'] })
    const failed = doneInterview({
      errorCode: 'LLM_503',
      errorMessage: 'AI 응답을 받지 못했어요. 잠시 후 다시 시도해 주세요.',
    })
    interviewsApi.fetchInterview
      .mockResolvedValueOnce({ ...failed, status: 'PENDING', errorCode: null, errorMessage: null })
      .mockResolvedValue(failed)
    const wrapper = await mountTab()
    await advance(10_000)
    vi.useRealTimers()

    expect(wrapper.find('[data-state="done"]').exists()).toBe(true)
    const note = wrapper.find('[data-message="regenerate-failed"]')
    expect(note.text()).toContain('AI 응답을 받지 못했어요')
    expect(note.text()).toContain('지금 질문을 그대로 두었어요. 다시 만들기 횟수는 돌려 드렸어요.')
    expect(note.attributes('role')).toBe('status')
  })

  it('이슈 473 처음 열 때 이미 DONE이면 지난 실패 errorCode가 있어도 안내를 다시 보이지 않는다', async () => {
    interviewsApi.fetchInterview.mockResolvedValue(
      doneInterview({ errorCode: 'LLM_503', errorMessage: 'AI 응답을 받지 못했어요.' }),
    )
    const wrapper = await mountTab()

    expect(wrapper.find('[data-state="done"]').exists()).toBe(true)
    expect(wrapper.find('[data-message="regenerate-failed"]').exists()).toBe(false)
  })

  it('지난 질문 묶음을 펼치면 한 번 불러와 묶음마다 질문과 답을 보인다', async () => {
    interviewsApi.fetchInterview.mockResolvedValue(doneInterview({ archivedSetCount: 1 }))
    interviewsApi.fetchInterviewArchives.mockResolvedValue([
      {
        generation: 1,
        archivedAt: '2026-12-11T15:20:00+09:00',
        questions: [
          question({ id: 201, question: '지난 질문', answers: [answer({ id: 801 })] }),
          question({ id: 202, no: 2, question: '답 안 한 질문' }),
        ],
      },
    ])
    const wrapper = await mountTab()

    expect(interviewsApi.fetchInterviewArchives).not.toHaveBeenCalled()
    const toggle = wrapper.find('[data-section="archives"] button')
    expect(toggle.text()).toContain('지난 질문 묶음 (1)')
    await toggle.trigger('click')
    await flushPromises()

    expect(interviewsApi.fetchInterviewArchives).toHaveBeenCalledWith(42)
    const set = wrapper.find('[data-archive="1"]')
    expect(set.text()).toContain('1번째 묶음')
    expect(set.text()).toContain('지난 질문')
    expect(set.find('[data-input="answer"]').exists()).toBe(false)
    expect(set.find('[data-message="no-answer"]').exists()).toBe(true)
  })

  it('지난 묶음을 펼친 채 다시 만들기가 끝나면 지난 묶음을 다시 불러온다', async () => {
    vi.useFakeTimers()
    try {
      interviewsApi.fetchInterview.mockResolvedValueOnce(
        interview({
          status: 'PENDING',
          questions: [question({ id: 301 })],
          archivedSetCount: 1,
        }),
      )
      interviewsApi.fetchInterviewArchives.mockResolvedValue([
        {
          generation: 1,
          archivedAt: '2026-12-11T15:20:00+09:00',
          questions: [question({ id: 201 })],
        },
      ])
      const wrapper = await mountTab()
      await wrapper.find('[data-section="archives"] button').trigger('click')
      await flushPromises()
      expect(interviewsApi.fetchInterviewArchives).toHaveBeenCalledTimes(1)

      interviewsApi.fetchInterview.mockResolvedValue(doneInterview({ archivedSetCount: 2 }))
      await advance(3000)
      await flushPromises()

      expect(interviewsApi.fetchInterviewArchives).toHaveBeenCalledTimes(2)
      expect(wrapper.find('[data-archive="1"]').exists()).toBe(true)
    } finally {
      vi.useRealTimers()
    }
  })

  it('보관한 묶음이 없으면 지난 질문 묶음을 보이지 않는다', async () => {
    interviewsApi.fetchInterview.mockResolvedValue(doneInterview())
    const wrapper = await mountTab()
    expect(wrapper.find('[data-section="archives"]').exists()).toBe(false)
  })
})

describe('InterviewTab 리허설 시작 (NU-3 AC32)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    vi.mocked(aiUsageApi.fetchAiUsage).mockResolvedValue(usage())
  })

  it('AC32 질문이 2개 이상이면 "리허설 시작"을 누를 수 있고, 누르면 목록 대신 리허설을 보이고 끝내면 목록을 다시 불러온다', async () => {
    interviewsApi.fetchInterview.mockResolvedValue(doneInterview())
    const wrapper = await mountTab()
    await wrapper.get('[data-action="toggle-all-questions"]').trigger('click')

    const start = wrapper.get('[data-action="start-rehearsal"]')
    expect(start.attributes('disabled')).toBeUndefined()
    await start.trigger('click')
    await flushPromises()

    const rehearsal = wrapper.getComponent(RehearsalMode)
    // 목록과 같은 순서(범주 순서)로 넘긴다
    expect(rehearsal.props('questions').map((q) => q.id)).toEqual([301, 302, 303])
    expect(wrapper.find('[data-action="toggle-question"]').exists()).toBe(false)
    expect(wrapper.find('[data-action="regenerate"]').exists()).toBe(false)

    rehearsal.vm.$emit('close')
    await flushPromises()
    expect(wrapper.findComponent(RehearsalMode).exists()).toBe(false)
    expect(wrapper.findAll('[data-action="toggle-question"]')).toHaveLength(3)
    expect(interviewsApi.fetchInterview).toHaveBeenCalledTimes(2)
    wrapper.unmount()
  })

  it('UX-17 리허설에서 보낸 답의 꼬리 초안은 목록을 다시 받기 전에 돌아와도 맥락이 남는다', async () => {
    const done = doneInterview()
    const target = done.questions[0]
    let arrive
    interviewsApi.fetchInterview
      .mockResolvedValueOnce(done)
      .mockReturnValueOnce(new Promise((resolve) => (arrive = resolve)))
    const wrapper = await mountTab()
    await wrapper.get('[data-action="start-rehearsal"]').trigger('click')
    await flushPromises()
    const sent = answer({ id: 990, questionId: target.id, feedback: feedback() })
    const context = { of: 990, question: '어떻게 확인했나요?', no: 1 }
    sessionStorage.setItem(
      `vibenote.interviewDraft.${target.id}`,
      JSON.stringify({ text: '통합 테스트로 확인했어요.', followUp: context }),
    )

    wrapper.getComponent(RehearsalMode).vm.$emit('close', [sent])
    await flushPromises()
    expect(wrapper.get('[data-section="follow-up-question"]').text()).toContain(context.question)

    arrive({
      ...done,
      questions: done.questions.map((q) => (q.id === target.id ? { ...q, answers: [sent] } : q)),
    })
    await flushPromises()
    expect(wrapper.get('[data-section="follow-up-question"]').text()).toContain(context.question)
    sessionStorage.clear()
    wrapper.unmount()
  })

  it('AC32 질문이 1개면 "리허설 시작"이 비활성이고 이유를 적는다', async () => {
    interviewsApi.fetchInterview.mockResolvedValue(doneInterview({ questions: [question()] }))
    const wrapper = await mountTab()

    const start = wrapper.get('[data-action="start-rehearsal"]')
    expect(start.attributes('disabled')).toBeDefined()
    expect(wrapper.get('[data-message="rehearsal-min"]').text()).toBe(
      '질문이 2개 이상이면 리허설을 할 수 있어요.',
    )
    wrapper.unmount()
  })
})

describe('InterviewTab 한 문제씩·생성 단계 (AU-1 AC43·AC47)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    setActivePinia(createPinia())
    vi.mocked(aiUsageApi.fetchAiUsage).mockResolvedValue(usage())
  })

  it('AU-1 AC43 질문은 한 번에 하나씩 진행 n / 전체와 "다음 질문"으로 보이고, "전체 질문 보기"로 목록을 연다', async () => {
    interviewsApi.fetchInterview.mockResolvedValue(doneInterview())
    const wrapper = await mountTab()
    const slots = () =>
      wrapper.findAll('[data-slot]').filter((s) => s.element.style.display !== 'none')

    expect(wrapper.get('[data-role="question-progress"]').text()).toBe('1 / 3')
    expect(slots().map((s) => s.attributes('data-slot'))).toEqual(['301'])
    expect(wrapper.find('[data-action="prev-question"]').exists()).toBe(false)
    // 지금 질문은 펼쳐 둔다
    expect(slots()[0].find('[data-action="toggle-question"]').exists()).toBe(false)

    await wrapper.get('[data-action="next-question"]').trigger('click')
    expect(wrapper.get('[data-role="question-progress"]').text()).toBe('2 / 3')
    expect(slots().map((s) => s.attributes('data-slot'))).toEqual(['302'])
    await wrapper.get('[data-action="next-question"]').trigger('click')
    expect(wrapper.find('[data-action="next-question"]').exists()).toBe(false)
    await wrapper.get('[data-action="prev-question"]').trigger('click')
    expect(wrapper.get('[data-role="question-progress"]').text()).toBe('2 / 3')

    await wrapper.get('[data-action="toggle-all-questions"]').trigger('click')
    expect(slots()).toHaveLength(3)
    expect(wrapper.find('[data-role="question-progress"]').exists()).toBe(false)
    expect(wrapper.get('[data-action="toggle-all-questions"]').text()).toBe('한 문제씩 보기')
    wrapper.unmount()
  })

  it('UX-17 첫 화면에서 고른 질문이나 리허설로 바로 열고, 없는 질문이면 첫 질문이다', async () => {
    interviewsApi.fetchInterview.mockResolvedValue(doneInterview())
    const picked = await mountTab({ startQuestionId: 302 })
    expect(picked.get('[data-role="question-progress"]').text()).toBe('2 / 3')
    const unknown = await mountTab({ startQuestionId: 999 })
    expect(unknown.get('[data-role="question-progress"]').text()).toBe('1 / 3')
    const rehearsal = await mountTab({ startRehearsal: true })
    expect(rehearsal.findComponent(RehearsalMode).exists()).toBe(true)
    for (const w of [picked, unknown, rehearsal]) w.unmount()
  })

  it('UX-17 한 문제 보기의 근거는 지금 질문 파일만 한 번 불러 그 줄의 코드를 보인다', async () => {
    const analysesApi = await import('@/api/analyses')
    vi.mocked(analysesApi.fetchAnalysisFile).mockResolvedValue({
      content: Array.from({ length: 80 }, (_, i) => `    line ${i + 1}`).join('\n'),
    })
    interviewsApi.fetchInterview.mockResolvedValue(
      doneInterview({
        questions: [
          question({
            id: 301,
            no: 1,
            evidence: [{ fileId: 9, path: 'src/A.java', startLine: 7, endLine: 8 }],
          }),
          question({
            id: 302,
            no: 2,
            evidence: [{ fileId: 10, path: 'src/B.java', startLine: 1, endLine: 1 }],
          }),
        ],
      }),
    )
    const wrapper = await mountTab()
    await flushPromises()
    expect(vi.mocked(analysesApi.fetchAnalysisFile).mock.calls).toEqual([[42, 9]])
    expect(wrapper.get('[data-slot="301"] [data-role="evidence-code"]').text()).toBe(
      'line 7\nline 8',
    )

    await wrapper.get('[data-action="next-question"]').trigger('click')
    expect(analysesApi.fetchAnalysisFile).toHaveBeenLastCalledWith(42, 10)
    wrapper.unmount()
  })

  it('AU-1 AC47 만드는 동안 단계(코드 읽기 → 질문 고르기 → 꼬리 질문 만들기)와 예상 시간을 보인다', async () => {
    interviewsApi.fetchInterview.mockResolvedValue(interview({ status: 'PENDING' }))
    const wrapper = await mountTab()
    const steps = wrapper.findAll('[data-role="pending-steps"] [data-step]')
    expect(steps.map((s) => s.text())).toEqual(['코드 읽기', '질문 고르기', '꼬리 질문 만들기'])
    // 지금 단계는 점선 원, 남은 단계는 빈 원 (AU-1 AC51 StateIcon)
    expect(steps.map((s) => s.get('[data-state-icon]').attributes('data-state-icon'))).toEqual([
      'partial',
      'todo',
      'todo',
    ])
    expect(steps[0].attributes('aria-current')).toBe('step')
    expect(wrapper.get('[data-message="pending-estimate"]').text()).toContain('45초')
    wrapper.unmount()
  })
})

describe('InterviewTab 흐름 칩 이름 (UX-8 AC37)', () => {
  it('AC37 흐름 목록에서 이름을 받아 흐름 질문 카드에 "할 일 추가 흐름" 칩을 붙인다', async () => {
    const analysesApi = await import('@/api/analyses')
    vi.mocked(analysesApi.fetchFlowUnits).mockResolvedValue({
      ui: 'FLOW_UNITS',
      status: 'DONE',
      summary: { total: 1, explained: 0 },
      units: [{ id: 42, no: 1, title: '할 일 추가', method: 'POST', path: '/api/todos' }],
    })
    interviewsApi.fetchInterview.mockResolvedValue(
      interview({ status: 'DONE', questions: [question({ flowUnitId: 42, category: 'FLOW' })] }),
    )
    const wrapper = await mountTab()
    await flushPromises()

    expect(analysesApi.fetchFlowUnits).toHaveBeenCalledWith(42, expect.anything())
    expect(wrapper.get('[data-flow-chip="42"]').text()).toBe('할 일 추가 흐름 →')
  })
})

describe('InterviewTab 보내지 않은 초안과 다시 만들기 (화면 점검 8)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    sessionStorage.clear()
    interviewsApi.fetchInterview.mockResolvedValue(doneInterview())
    interviewsApi.requestInterview.mockResolvedValue(interview({ status: 'PENDING' }))
  })
  afterEach(() => sessionStorage.clear())

  it('점검8 보낸 답이 없어도 쓰던 초안이 있으면 먼저 확인하고, 초안은 보관되지 않는다고 알린다', async () => {
    const wrapper = await mountTab()
    // 화면을 연 뒤에 쓴 초안도 센다
    sessionStorage.setItem(
      'vibenote.interviewDraft.301',
      JSON.stringify({ text: '쓰던 답', followUp: null, voice: null }),
    )
    await wrapper.get('[data-action="regenerate"]').trigger('click')
    await flushPromises()
    expect(interviewsApi.requestInterview).not.toHaveBeenCalled()
    const confirm = wrapper.get('[data-confirm="regenerate"]')
    expect(confirm.text()).toContain('보내지 않은 답 1개')
    expect(confirm.text()).not.toContain('작성한 답')

    await wrapper.get('[data-action="confirm-regenerate"]').trigger('click')
    await flushPromises()
    expect(interviewsApi.requestInterview).toHaveBeenCalledWith(42)
    wrapper.unmount()
  })
})
