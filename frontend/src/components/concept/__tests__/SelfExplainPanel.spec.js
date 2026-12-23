import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import SelfExplainPanel from '@/components/concept/SelfExplainPanel.vue'
import GradeButtons from '@/components/reviewplan/GradeButtons.vue'
import * as conceptsApi from '@/api/concepts'
import * as aiUsageApi from '@/api/aiUsage'
import { apiError } from '@/views/__tests__/viewTestUtils'

vi.mock('@/api/concepts')
vi.mock('@/api/aiUsage', () => ({ fetchAiUsage: vi.fn() }))

const TEXT = 'JWT는 서버가 세션을 저장하지 않고 토큰의 서명으로 요청한 사람을 확인하는 방식이다.'

function usage(remaining = 18) {
  return {
    date: '2026-12-08',
    // 지난 resetsAt이면 aiUsage 스토어가 값을 버려 남은 횟수가 숨는다. 실제 날짜가 지나도 깨지지 않게 먼 미래로 둔다
    resetsAt: '2099-01-01T00:00:00+09:00',
    aiAvailable: true,
    items: [{ kind: 'SELF_EXPLANATION', limit: 20, used: 20 - remaining, remaining }],
  }
}

const pending = {
  id: 9,
  conceptId: 57,
  status: 'PENDING',
  text: TEXT,
  result: null,
  errorCode: null,
}
const done = {
  ...pending,
  status: 'DONE',
  result: {
    covered: ['서버가 상태를 저장하지 않는다'],
    missing: ['토큰 만료'],
    incorrect: ['세션 쿠키가 필요하다고 함'],
    suggestedGrade: 'HARD',
    feedback: '만료와 재발급도 설명해 보세요.',
  },
}

async function mountPanel(props = {}) {
  const wrapper = mount(SelfExplainPanel, { props: { conceptId: 57, ...props } })
  await flushPromises()
  return wrapper
}

describe('SelfExplainPanel (WP-7 AC32·AC33)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    setActivePinia(createPinia())
    vi.mocked(aiUsageApi.fetchAiUsage).mockResolvedValue(usage())
    conceptsApi.fetchMySelfExplanations.mockResolvedValue({ items: [] })
  })

  afterEach(() => {
    vi.useRealTimers()
  })

  it('WP-7 AC33 30자 미만이면 보낼 수 없고 글자 수와 남은 횟수를 보인다', async () => {
    const wrapper = await mountPanel()

    await wrapper.find('textarea').setValue('짧은 설명')
    expect(wrapper.find('[data-action="self-explain"]').attributes('disabled')).toBeDefined()
    expect(wrapper.text()).toContain('5/1000자')
    expect(wrapper.find('[data-remaining="SELF_EXPLANATION"]').text()).toContain('18회 남음')
  })

  it('WP-7 AC32 보내면 PENDING을 2초마다 다시 불러 DONE 결과와 제안 평가를 보이고 알린다', async () => {
    vi.useFakeTimers()
    conceptsApi.requestSelfExplanation.mockResolvedValue({ id: 9, status: 'PENDING' })
    conceptsApi.fetchSelfExplanation.mockResolvedValueOnce(pending).mockResolvedValueOnce(done)
    const wrapper = await mountPanel()

    await wrapper.find('textarea').setValue(`  ${TEXT}  `)
    await wrapper.find('[data-action="self-explain"]').trigger('click')
    await flushPromises()

    expect(conceptsApi.requestSelfExplanation).toHaveBeenCalledWith(57, TEXT)
    expect(wrapper.find('[data-self-explanation]').attributes('data-status')).toBe('PENDING')
    expect(wrapper.text()).toContain('AI가 설명을 읽는 중')

    await vi.advanceTimersByTimeAsync(2000)
    await flushPromises()

    const box = wrapper.find('[data-self-explanation]')
    expect(box.attributes('data-status')).toBe('DONE')
    expect(box.find('[data-suggested-grade]').text()).toContain('어려움')
    expect(box.find('[data-list="covered"]').text()).toContain('서버가 상태를 저장하지 않는다')
    expect(box.find('[data-list="missing"]').text()).toContain('토큰 만료')
    expect(box.find('[data-list="incorrect"]').text()).toContain('세션 쿠키')
    expect(box.text()).toContain('만료와 재발급도 설명해 보세요.')
    expect(wrapper.emitted('suggest').at(-1)).toEqual(['HARD'])
    expect(conceptsApi.fetchSelfExplanation).toHaveBeenCalledTimes(2)
  })

  it('WP-7 AC32 지난 설명이 있으면 불러오고, 지우면 사라지며 제안을 거둔다', async () => {
    conceptsApi.fetchMySelfExplanations.mockResolvedValue({ items: [done] })
    conceptsApi.deleteSelfExplanation.mockResolvedValue(undefined)
    const wrapper = await mountPanel()

    expect(conceptsApi.fetchMySelfExplanations).toHaveBeenCalledWith(57)
    expect(wrapper.find('[data-self-explanation]').text()).toContain(TEXT)

    await wrapper.find('[data-action="self-explain-delete"]').trigger('click')
    await flushPromises()

    expect(conceptsApi.deleteSelfExplanation).toHaveBeenCalledWith(9)
    expect(wrapper.find('[data-self-explanation]').exists()).toBe(false)
    expect(wrapper.emitted('suggest').at(-1)).toEqual([null])
  })

  it('WP-7 AC32 지난 설명을 지우는 동안에는 새로 보낼 수 없다 (#431)', async () => {
    conceptsApi.fetchMySelfExplanations.mockResolvedValue({ items: [done] })
    conceptsApi.deleteSelfExplanation.mockReturnValue(new Promise(() => {}))
    const wrapper = await mountPanel()

    await wrapper.find('textarea').setValue(TEXT)
    await wrapper.find('[data-action="self-explain-delete"]').trigger('click')
    await flushPromises()

    expect(wrapper.find('[data-action="self-explain"]').attributes('disabled')).toBeDefined()
    await wrapper.find('[data-action="self-explain"]').trigger('click')
    expect(conceptsApi.requestSelfExplanation).not.toHaveBeenCalled()
  })

  it('WP-7 AC32 보내는 사이 늦게 끝난 지난 설명 삭제가 새 설명을 지우지 않는다 (#431)', async () => {
    vi.useFakeTimers()
    conceptsApi.fetchMySelfExplanations.mockResolvedValue({ items: [done] })
    let resolveRequest
    conceptsApi.requestSelfExplanation.mockReturnValue(
      new Promise((resolve) => {
        resolveRequest = resolve
      }),
    )
    conceptsApi.fetchSelfExplanation.mockResolvedValue({ ...pending, id: 10 })
    let resolveDelete
    conceptsApi.deleteSelfExplanation.mockReturnValue(
      new Promise((resolve) => {
        resolveDelete = resolve
      }),
    )
    const wrapper = await mountPanel()

    await wrapper.find('textarea').setValue(TEXT)
    await wrapper.find('[data-action="self-explain"]').trigger('click')
    await wrapper.find('[data-action="self-explain-delete"]').trigger('click')
    resolveRequest({ id: 10, status: 'PENDING' })
    await flushPromises()
    expect(wrapper.find('[data-self-explanation]').attributes('data-status')).toBe('PENDING')

    resolveDelete(undefined)
    await flushPromises()

    expect(conceptsApi.deleteSelfExplanation).toHaveBeenCalledWith(9)
    expect(wrapper.find('[data-self-explanation]').attributes('data-status')).toBe('PENDING')
    expect(wrapper.text()).toContain('AI가 설명을 읽는 중')

    // 새 설명의 폴링도 멈추지 않는다
    conceptsApi.fetchSelfExplanation.mockClear()
    await vi.advanceTimersByTimeAsync(2000)
    await flushPromises()
    expect(conceptsApi.fetchSelfExplanation).toHaveBeenCalledWith(10)
  })

  it('WP-7 AC32 보내는 사이 지난 설명 삭제가 실패해도 새 설명 아래에 삭제 오류를 띄우지 않는다 (#431)', async () => {
    conceptsApi.fetchMySelfExplanations.mockResolvedValue({ items: [done] })
    let resolveRequest
    conceptsApi.requestSelfExplanation.mockReturnValue(
      new Promise((resolve) => {
        resolveRequest = resolve
      }),
    )
    conceptsApi.fetchSelfExplanation.mockResolvedValue({ ...pending, id: 10 })
    let rejectDelete
    conceptsApi.deleteSelfExplanation.mockReturnValue(
      new Promise((_, reject) => {
        rejectDelete = reject
      }),
    )
    const wrapper = await mountPanel()

    await wrapper.find('textarea').setValue(TEXT)
    await wrapper.find('[data-action="self-explain"]').trigger('click')
    await wrapper.find('[data-action="self-explain-delete"]').trigger('click')
    resolveRequest({ id: 10, status: 'PENDING' })
    await flushPromises()

    rejectDelete(apiError(500, { code: 'COMMON_500', message: '서버 오류' }))
    await flushPromises()

    expect(wrapper.find('[data-self-explanation]').attributes('data-status')).toBe('PENDING')
    expect(wrapper.find('[role="alert"]').exists()).toBe(false)
  })

  it('WP-7 AC32 오늘 복습(compact)은 오늘 쓴 설명만 불러오고 지난 결과·제안은 보이지 않는다', async () => {
    const d = new Date()
    const pad = (n) => String(n).padStart(2, '0')
    const today = `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`
    conceptsApi.fetchMySelfExplanations.mockResolvedValue({
      items: [{ ...done, requestedAt: '2020-01-01T10:00:00' }],
    })
    const old = await mountPanel({ compact: true })
    expect(old.find('[data-self-explanation]').exists()).toBe(false)
    expect(old.emitted('suggest')).toBeUndefined()

    conceptsApi.fetchMySelfExplanations.mockResolvedValue({
      items: [{ ...done, requestedAt: `${today}T00:30:00` }],
    })
    const fresh = await mountPanel({ compact: true })
    expect(fresh.find('[data-self-explanation]').exists()).toBe(true)
    expect(fresh.emitted('suggest').at(-1)).toEqual(['HARD'])
  })

  it('WP-7 AC32 접수 뒤 첫 조회가 실패해도 처리 중으로 두고 다시 불러 결과를 보인다', async () => {
    vi.useFakeTimers()
    conceptsApi.requestSelfExplanation.mockResolvedValue({ id: 9, status: 'PENDING' })
    conceptsApi.fetchSelfExplanation
      .mockRejectedValueOnce(apiError(500, { code: 'COMMON_500', message: '서버 오류' }))
      .mockRejectedValueOnce(apiError(500, { code: 'COMMON_500', message: '서버 오류' }))
      .mockResolvedValueOnce(done)
    const wrapper = await mountPanel()

    await wrapper.find('textarea').setValue(TEXT)
    await wrapper.find('[data-action="self-explain"]').trigger('click')
    await flushPromises()
    expect(wrapper.find('[data-self-explanation]').attributes('data-status')).toBe('PENDING')
    expect(wrapper.find('[role="alert"]').exists()).toBe(false)

    // 폴링 중 오류 한 번은 다시 부른다
    await vi.advanceTimersByTimeAsync(2000)
    await flushPromises()
    await vi.advanceTimersByTimeAsync(2000)
    await flushPromises()

    expect(wrapper.find('[data-self-explanation]').attributes('data-status')).toBe('DONE')
    expect(conceptsApi.fetchSelfExplanation).toHaveBeenCalledTimes(3)
  })

  it('WP-7 AC32 늦게 도착한 지난 목록이 방금 보낸 설명을 덮어쓰지 않는다 (Codex 리뷰)', async () => {
    vi.useFakeTimers()
    let resolveList
    conceptsApi.fetchMySelfExplanations.mockReturnValue(
      new Promise((resolve) => {
        resolveList = resolve
      }),
    )
    conceptsApi.requestSelfExplanation.mockResolvedValue({ id: 10, status: 'PENDING' })
    conceptsApi.fetchSelfExplanation.mockResolvedValue({ ...pending, id: 10 })
    const wrapper = await mountPanel()

    await wrapper.find('textarea').setValue(TEXT)
    await wrapper.find('[data-action="self-explain"]').trigger('click')
    await flushPromises()
    resolveList({ items: [done] })
    await flushPromises()

    expect(wrapper.find('[data-self-explanation]').attributes('data-status')).toBe('PENDING')
    expect(wrapper.emitted('suggest').flat()).not.toContain('HARD')
  })

  it('WP-7 AC32 다시 시도까지 실패해 멈춘 처리 중 설명은 다시 불러오기로 이어서 본다 (Codex 리뷰)', async () => {
    vi.useFakeTimers()
    const fail = apiError(500, { code: 'COMMON_500', message: '서버 오류' })
    conceptsApi.fetchMySelfExplanations.mockResolvedValue({ items: [pending] })
    conceptsApi.fetchSelfExplanation
      .mockRejectedValueOnce(fail)
      .mockRejectedValueOnce(fail)
      .mockResolvedValueOnce(done)
    const wrapper = await mountPanel()

    await vi.advanceTimersByTimeAsync(2000)
    await flushPromises()
    await vi.advanceTimersByTimeAsync(2000)
    await flushPromises()
    expect(wrapper.find('[role="alert"]').text()).toContain('서버 오류')

    await wrapper.find('[data-action="self-explain-resume"]').trigger('click')
    await vi.advanceTimersByTimeAsync(0)
    await flushPromises()

    expect(wrapper.find('[data-self-explanation]').attributes('data-status')).toBe('DONE')
    expect(wrapper.find('[role="alert"]').exists()).toBe(false)
  })

  it('WP-7 AC33 하루 한도 429는 서버 문구를 보이고, 다 썼으면 버튼을 막는다', async () => {
    conceptsApi.requestSelfExplanation.mockRejectedValue(
      apiError(429, {
        code: 'CONCEPT_004',
        message: '오늘 설명 피드백 횟수(20회)를 모두 썼어요. 내일 다시 받을 수 있어요.',
      }),
    )
    const wrapper = await mountPanel()
    await wrapper.find('textarea').setValue(TEXT)
    await wrapper.find('[data-action="self-explain"]').trigger('click')
    await flushPromises()
    expect(wrapper.find('[role="alert"]').text()).toContain('모두 썼어요')

    // 다른 화면에서 다 쓴 상태로 새로 들어온다
    setActivePinia(createPinia())
    vi.mocked(aiUsageApi.fetchAiUsage).mockResolvedValue(usage(0))
    const exhausted = await mountPanel({ conceptId: 58 })
    await exhausted.find('textarea').setValue(TEXT)
    expect(exhausted.find('[data-action="self-explain"]').attributes('disabled')).toBeDefined()
    expect(exhausted.text()).toContain('오늘 설명 피드백 횟수를 모두 썼어요')
  })

  it('WP-7 AC33 400 details.text는 입력 아래에 보인다', async () => {
    conceptsApi.requestSelfExplanation.mockRejectedValue(
      apiError(400, {
        code: 'COMMON_400',
        message: '요청 값이 올바르지 않아요.',
        details: { text: '설명은 30자 이상 써 주세요.' },
      }),
    )
    const wrapper = await mountPanel()
    await wrapper.find('textarea').setValue(TEXT)
    await wrapper.find('[data-action="self-explain"]').trigger('click')
    await flushPromises()

    expect(wrapper.find('[data-field-error="text"]').text()).toBe('설명은 30자 이상 써 주세요.')
  })

  it('WP-7 AC33 FAILED면 다시 요청하라는 안내를 보이고 제안하지 않는다', async () => {
    conceptsApi.fetchMySelfExplanations.mockResolvedValue({
      items: [{ ...pending, status: 'FAILED', errorCode: 'LLM_502' }],
    })
    const wrapper = await mountPanel()

    expect(wrapper.find('[data-self-explanation]').text()).toContain('횟수는 차감하지 않았어요')
    expect(wrapper.emitted('suggest').at(-1)).toEqual([null])
  })
})

describe('GradeButtons 제안 강조 (WP-7 AC32)', () => {
  it('WP-7 AC32 suggested 버튼만 강조하고 누르지 않는다', () => {
    const wrapper = mount(GradeButtons, { props: { suggested: 'HARD' } })

    expect(wrapper.find('[data-grade="HARD"]').attributes('data-suggested')).toBe('true')
    expect(wrapper.find('[data-grade="HARD"]').text()).toContain('제안')
    expect(wrapper.find('[data-grade="GOOD"]').attributes('data-suggested')).toBeUndefined()
    expect(wrapper.emitted('grade')).toBeUndefined()
  })
})

describe('SelfExplainPanel 떠나기 경고 (UC-5 P2)', () => {
  it('UC-5 AC15 보내지 않은 설명이 있으면 다른 화면으로 갈 때 확인창을 띄운다', async () => {
    const { createMemoryHistory, createRouter } = await import('vue-router')
    const router = createRouter({
      history: createMemoryHistory(),
      routes: [
        { path: '/concepts/:id', component: { template: '<div />' } },
        { path: '/dashboard', component: { template: '<div />' } },
      ],
    })
    await router.push('/concepts/57')
    const wrapper = mount(SelfExplainPanel, {
      props: { conceptId: 57 },
      global: { plugins: [router] },
    })
    await flushPromises()
    await wrapper.find('textarea').setValue('트랜잭션은 한 묶음으로 처리하는 것')
    router.push('/dashboard')
    await flushPromises()
    expect(router.currentRoute.value.path).toBe('/concepts/57')
    expect(wrapper.findComponent({ name: 'ConfirmDialog' }).props('open')).toBe(true)
    wrapper.unmount()
  })
})

// NU-3 AC34: 지난 설명 보기(DONE 기록 목록)와 설명 기록 비교
describe('SelfExplainPanel 지난 설명·기록 비교 (NU-3 AC34)', () => {
  const older = {
    ...done,
    id: 7,
    text: '토큰은 세션 쿠키가 꼭 필요하다',
    requestedAt: '2026-12-08T10:30:00+09:00',
    result: { ...done.result, suggestedGrade: 'AGAIN' },
  }
  const newer = { ...done, requestedAt: '2026-12-16T21:05:00+09:00' }
  const failed = {
    ...done,
    id: 8,
    status: 'FAILED',
    result: null,
    errorCode: 'LLM_502',
    requestedAt: '2026-12-10T09:00:00+09:00',
  }

  beforeEach(() => {
    vi.resetAllMocks()
    setActivePinia(createPinia())
    vi.mocked(aiUsageApi.fetchAiUsage).mockResolvedValue(usage())
  })

  afterEach(() => {
    vi.useRealTimers()
  })

  it('AC34 "지난 설명 보기""를 펼치면 피드백을 받은(DONE) 기록만 날짜·제안 평가와 함께 보인다', async () => {
    conceptsApi.fetchMySelfExplanations.mockResolvedValue({ items: [newer, failed, older] })
    const wrapper = await mountPanel()

    const history = wrapper.get('details[data-section="self-explain-history"]')
    expect(history.attributes('open')).toBeUndefined()
    expect(history.get('summary').text()).toContain('지난 설명 보기')
    const rows = history.findAll('[data-history-id]')
    expect(rows.map((r) => r.attributes('data-history-id'))).toEqual(['9', '7'])
    expect(rows[0].text()).toContain('12월 16일')
    expect(rows[0].text()).toContain('어려움')
    expect(rows[1].text()).toContain('12월 8일')
    expect(rows[1].text()).toContain('다시')
  })

  it('AC34 DONE 기록이 2개 이상이면 "설명 기록 비교"로 ExplanationDiff를 연다 (기본 오래된 것 ↔ 최근 것)', async () => {
    conceptsApi.fetchMySelfExplanations.mockResolvedValue({ items: [newer, failed, older] })
    const wrapper = await mountPanel()

    const button = wrapper.get('[data-action="compare-explanations"]')
    expect(button.attributes('disabled')).toBeUndefined()
    expect(button.attributes('aria-expanded')).toBe('false')
    expect(wrapper.find('[data-section="explanation-diff"]').exists()).toBe(false)

    await button.trigger('click')

    expect(button.attributes('aria-expanded')).toBe('true')
    const diff = wrapper.get('[data-section="explanation-diff"]')
    expect(diff.get('select[name="before"]').element.value).toBe('7')
    expect(diff.get('select[name="after"]').element.value).toBe('9')
  })

  it('AC34 DONE 기록이 1개면 비교 버튼이 비활성이고 이유를 적는다', async () => {
    conceptsApi.fetchMySelfExplanations.mockResolvedValue({ items: [newer, failed] })
    const wrapper = await mountPanel()

    const button = wrapper.get('[data-action="compare-explanations"]')
    expect(button.attributes('disabled')).toBeDefined()
    const reason = wrapper.get(`#${button.attributes('aria-describedby')}`)
    expect(reason.text()).toContain('2개 이상')
  })

  it('AC34 지난 설명이 없으면 지난 설명 보기가 없다', async () => {
    conceptsApi.fetchMySelfExplanations.mockResolvedValue({ items: [] })
    const wrapper = await mountPanel()

    expect(wrapper.find('[data-section="self-explain-history"]').exists()).toBe(false)
  })

  it('AC34 지금 기록을 지우면 지난 설명 목록에서도 빠진다', async () => {
    conceptsApi.fetchMySelfExplanations.mockResolvedValue({ items: [newer, older] })
    conceptsApi.deleteSelfExplanation.mockResolvedValue(undefined)
    const wrapper = await mountPanel()

    await wrapper.find('[data-action="self-explain-delete"]').trigger('click')
    await flushPromises()

    const rows = wrapper.findAll('[data-history-id]')
    expect(rows.map((r) => r.attributes('data-history-id'))).toEqual(['7'])
    expect(wrapper.get('[data-action="compare-explanations"]').attributes('disabled')).toBeDefined()
  })

  it('AC34 새로 보낸 설명이 DONE이 되면 지난 설명 맨 앞에 더한다', async () => {
    vi.useFakeTimers()
    conceptsApi.fetchMySelfExplanations.mockResolvedValue({ items: [older] })
    conceptsApi.requestSelfExplanation.mockResolvedValue({ id: 9, status: 'PENDING' })
    conceptsApi.fetchSelfExplanation.mockResolvedValueOnce(pending).mockResolvedValueOnce(newer)
    const wrapper = await mountPanel()

    await wrapper.find('textarea').setValue(TEXT)
    await wrapper.find('[data-action="self-explain"]').trigger('click')
    await flushPromises()
    // 폴링 한 주기를 더 넘긴다: 부하가 큰 전체 검증에서 첫 주기가 PENDING 응답에 걸려 흔들렸다 (DONE이면 폴링이 멈춰 더 넘겨도 같다)
    for (let i = 0; i < 2; i++) {
      await vi.advanceTimersByTimeAsync(2000)
      await flushPromises()
    }

    const rows = wrapper.findAll('[data-history-id]')
    expect(rows.map((r) => r.attributes('data-history-id'))).toEqual(['9', '7'])
    expect(
      wrapper.get('[data-action="compare-explanations"]').attributes('disabled'),
    ).toBeUndefined()
  })

  it('AC34 오늘 복습(compact)에는 지난 설명 보기·비교가 없다', async () => {
    conceptsApi.fetchMySelfExplanations.mockResolvedValue({ items: [newer, older] })
    const wrapper = await mountPanel({ compact: true })

    expect(wrapper.find('[data-section="self-explain-history"]').exists()).toBe(false)
    expect(wrapper.find('[data-action="compare-explanations"]').exists()).toBe(false)
  })
})
