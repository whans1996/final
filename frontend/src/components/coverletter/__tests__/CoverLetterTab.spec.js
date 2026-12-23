import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createMemoryHistory, createRouter } from 'vue-router'
import { createPinia, setActivePinia } from 'pinia'
import CoverLetterTab from '@/components/coverletter/CoverLetterTab.vue'
import * as coverLettersApi from '@/api/coverLetters'
import * as aiUsageApi from '@/api/aiUsage'
import { apiError } from '@/views/__tests__/viewTestUtils'
import { usage } from '@/components/usage/__tests__/fixtures'
import { SAMPLE_TEXT, check, doneCheck, materialCheck, summary } from './fixtures'

vi.mock('@/api/coverLetters', async (importOriginal) => {
  const actual = await importOriginal()
  return {
    ...actual,
    requestCoverLetter: vi.fn(),
    fetchCoverLetters: vi.fn(),
    fetchCoverLetter: vi.fn(),
    deleteCoverLetter: vi.fn(),
    deleteCoverLetterOriginal: vi.fn(),
  }
})
vi.mock('@/api/aiUsage', () => ({ fetchAiUsage: vi.fn() }))

const mounted = []
afterEach(() => {
  mounted.splice(0).forEach((w) => w.unmount())
  vi.useRealTimers()
})

async function mountTab() {
  const router = createRouter({
    history: createMemoryHistory(),
    routes: [
      {
        path: '/projects/:id/interview',
        name: 'project-interview',
        component: { template: '<div />' },
      },
      { path: '/analyses/:id', name: 'analysis-detail', component: { template: '<div />' } },
      { path: '/concepts/:id', name: 'concept-detail', component: { template: '<div />' } },
      { path: '/dashboard', name: 'dashboard', component: { template: '<div />' } },
      { path: '/me/settings', name: 'my-settings', component: { template: '<div />' } },
    ],
  })
  await router.push('/projects/5/interview?tab=cover-letter')
  await router.isReady()
  const wrapper = mount(CoverLetterTab, {
    props: { analysisId: 42 },
    global: { plugins: [router] },
  })
  mounted.push(wrapper)
  await flushPromises()
  return { wrapper, router }
}

async function advance(ms) {
  await vi.advanceTimersByTimeAsync(ms)
  await flushPromises()
}

const dialog = () => document.querySelector('[role="dialog"]')
const dialogButton = (label) =>
  [...dialog().querySelectorAll('button')].find((b) => b.textContent.trim() === label)

async function fill(wrapper, text = SAMPLE_TEXT) {
  await wrapper.find('textarea[data-input="text"]').setValue(text)
}

beforeEach(() => {
  vi.resetAllMocks()
  setActivePinia(createPinia())
  vi.mocked(aiUsageApi.fetchAiUsage).mockResolvedValue(usage())
  coverLettersApi.fetchCoverLetters.mockResolvedValue([])
})

describe('CoverLetterTab 입력 (WP-9 AC22)', () => {
  it('AC22 처음 열면 입력 칸·글자 수·문장 수·원문 저장(기본 꺼짐)·동의·고지·남은 횟수·확인하기 버튼이 있다', async () => {
    const { wrapper } = await mountTab()

    expect(coverLettersApi.fetchCoverLetters).toHaveBeenCalledWith(42, {
      signal: expect.any(AbortSignal),
    })
    expect(wrapper.find('[data-count="chars"]').text()).toBe('0 / 3000')
    await fill(wrapper)
    expect(wrapper.find('[data-count="chars"]').text()).toBe(`${[...SAMPLE_TEXT].length} / 3000`)
    expect(wrapper.find('[data-count="sentences"]').text()).toContain('문장 3개')

    const save = wrapper.find('input[data-input="save-original"]')
    expect(save.element.checked).toBe(false)
    expect(wrapper.text()).toContain('끄면 확인이 끝난 뒤 원문을 지워요')
    expect(wrapper.text()).toContain('자소서가 AI(외부 LLM)로 보내져요. 결과는 나만 봐요')
    expect(wrapper.find('[data-notice="limits"]').text()).toContain(
      'AI 확인은 틀릴 수 있어요. 문장을 고쳐 주거나 대신 쓰지 않아요',
    )
    expect(wrapper.find('[data-remaining="COVER_LETTER"]').text()).toContain(
      '오늘 자소서 확인 4회 남음',
    )
    expect(wrapper.find('[data-action="submit"]').text()).toContain('확인하기')
  })

  it('AC22 동의를 켜야 버튼이 켜지고, 누르면 mode CHECK·원문 저장 값·동의를 보낸다', async () => {
    coverLettersApi.requestCoverLetter.mockResolvedValue({ id: 31, status: 'PENDING' })
    coverLettersApi.fetchCoverLetter.mockResolvedValue(check())
    const { wrapper } = await mountTab()
    await fill(wrapper)

    const submit = () => wrapper.find('[data-action="submit"]')
    expect(submit().attributes('disabled')).toBeDefined()
    await wrapper.find('input[data-input="consent"]').setValue(true)
    expect(submit().attributes('disabled')).toBeUndefined()
    await wrapper.find('input[data-input="consent"]').setValue(false)
    expect(submit().attributes('disabled')).toBeDefined()

    await wrapper.find('input[data-input="consent"]').setValue(true)
    await wrapper.find('input[data-input="save-original"]').setValue(true)
    await submit().trigger('click')
    await flushPromises()

    expect(coverLettersApi.requestCoverLetter).toHaveBeenCalledWith(42, {
      mode: 'CHECK',
      text: SAMPLE_TEXT,
      saveOriginal: true,
      consent: true,
    })
  })

  it('AC22 요청이 가는 동안 고친 글은 응답 뒤에도 지우지 않는다 (Codex 리뷰)', async () => {
    let resolveRequest
    coverLettersApi.requestCoverLetter.mockImplementation(
      () => new Promise((resolve) => (resolveRequest = resolve)),
    )
    coverLettersApi.fetchCoverLetter.mockResolvedValue(check())
    const { wrapper } = await mountTab()
    await fill(wrapper)
    await wrapper.find('input[data-input="consent"]').setValue(true)
    await wrapper.find('[data-action="submit"]').trigger('click')

    const edited = SAMPLE_TEXT + ' 보내는 동안 덧붙인 문장입니다.'
    await fill(wrapper, edited)
    resolveRequest({ id: 31, status: 'PENDING' })
    await flushPromises()

    await wrapper.find('[data-action="new-check"]').trigger('click')
    expect(wrapper.find('textarea[data-input="text"]').element.value).toBe(edited)
  })

  it('AC22 보낸 글 그대로면 응답 뒤 입력 칸을 비운다', async () => {
    coverLettersApi.requestCoverLetter.mockResolvedValue({ id: 31, status: 'PENDING' })
    coverLettersApi.fetchCoverLetter.mockResolvedValue(check())
    const { wrapper } = await mountTab()
    await fill(wrapper)
    await wrapper.find('input[data-input="consent"]').setValue(true)
    await wrapper.find('[data-action="submit"]').trigger('click')
    await flushPromises()

    await wrapper.find('[data-action="new-check"]').trigger('click')
    expect(wrapper.find('textarea[data-input="text"]').element.value).toBe('')
  })

  it('AC22 글이 50자 미만이거나 3000자를 넘으면 버튼을 끄고 이유를 보인다', async () => {
    const { wrapper } = await mountTab()
    await wrapper.find('input[data-input="consent"]').setValue(true)
    await fill(wrapper, '짧은 글입니다.')
    expect(wrapper.find('[data-action="submit"]').attributes('disabled')).toBeDefined()
    expect(wrapper.find('[data-hint="text"]').text()).toContain('50자 이상')
    await fill(wrapper, '가'.repeat(3001))
    expect(wrapper.find('[data-action="submit"]').attributes('disabled')).toBeDefined()
    expect(wrapper.find('[data-hint="text"]').text()).toContain('3000자 이하')
  })

  it('AC22 남은 횟수가 0이면 버튼을 끄고 "내일 다시"를 보인다', async () => {
    vi.mocked(aiUsageApi.fetchAiUsage).mockResolvedValue(usage({ coverLetter: 0 }))
    const { wrapper } = await mountTab()
    await fill(wrapper)
    await wrapper.find('input[data-input="consent"]').setValue(true)

    expect(wrapper.find('[data-action="submit"]').attributes('disabled')).toBeDefined()
    expect(wrapper.find('[data-remaining="COVER_LETTER"]').text()).toContain('내일 다시')
  })

  it('AC22 AI를 잠시 멈췄으면(isPaused) 버튼을 끄고 비상 문구를 보인다', async () => {
    vi.mocked(aiUsageApi.fetchAiUsage).mockResolvedValue(usage({ aiAvailable: false }))
    const { wrapper } = await mountTab()
    await fill(wrapper)
    await wrapper.find('input[data-input="consent"]').setValue(true)

    expect(wrapper.find('[data-action="submit"]').attributes('disabled')).toBeDefined()
    expect(wrapper.text()).toContain('AI 기능을 잠시 멈췄어요')
  })

  it('AC22 서버가 400이면 details.text를 입력 칸 아래에 보인다', async () => {
    coverLettersApi.requestCoverLetter.mockRejectedValue(
      apiError(400, {
        code: 'COMMON_400',
        message: '입력값이 올바르지 않아요.',
        details: { text: '문장이 40개를 넘어요' },
      }),
    )
    const { wrapper } = await mountTab()
    await fill(wrapper)
    await wrapper.find('input[data-input="consent"]').setValue(true)
    await wrapper.find('[data-action="submit"]').trigger('click')
    await flushPromises()

    expect(wrapper.text()).toContain('문장이 40개를 넘어요')
    expect(wrapper.find('textarea[data-input="text"]').element.value).toBe(SAMPLE_TEXT)
  })
})

describe('CoverLetterTab 떠나기 경고 (WP-9 AC23)', () => {
  it('AC23 글이 있고 보내지 않은 채 다른 화면으로 가면 확인창이 뜨고, 빈 칸이면 뜨지 않는다', async () => {
    const empty = await mountTab()
    await empty.router.push('/dashboard')
    expect(dialog()).toBeNull()
    expect(empty.router.currentRoute.value.path).toBe('/dashboard')
    empty.wrapper.unmount()
    mounted.splice(mounted.indexOf(empty.wrapper), 1)

    const { wrapper, router } = await mountTab()
    await fill(wrapper)
    const nav = router.push('/dashboard')
    await flushPromises()
    expect(dialog().textContent).toContain('저장하지 않은 자소서가 사라져요')
    dialogButton('머물기').click()
    await nav
    expect(router.currentRoute.value.path).toBe('/projects/5/interview')
  })

  it('AC23 보낸 뒤에는 묻지 않는다', async () => {
    coverLettersApi.requestCoverLetter.mockResolvedValue({ id: 31, status: 'PENDING' })
    coverLettersApi.fetchCoverLetter.mockResolvedValue(check())
    const { wrapper, router } = await mountTab()
    await fill(wrapper)
    await wrapper.find('input[data-input="consent"]').setValue(true)
    await wrapper.find('[data-action="submit"]').trigger('click')
    await flushPromises()

    await router.push('/dashboard')
    expect(dialog()).toBeNull()
    expect(router.currentRoute.value.path).toBe('/dashboard')
  })

  it('AC23 글이 있으면 dirty를 부모에 알린다 (탭·분석 바꾸기 확인용)', async () => {
    const { wrapper } = await mountTab()
    await fill(wrapper)
    expect(wrapper.emitted('dirty').at(-1)).toEqual([true])
    await fill(wrapper, '   ')
    expect(wrapper.emitted('dirty').at(-1)).toEqual([false])
  })

  it('AC23 쓰던 글이 남은 채 다른 결과(쓸 거리 찾기)를 봐도 dirty를 유지한다 (Codex 리뷰)', async () => {
    coverLettersApi.requestCoverLetter.mockResolvedValue({ id: 32, status: 'PENDING' })
    coverLettersApi.fetchCoverLetter.mockResolvedValue(check({ id: 32, mode: 'MATERIAL' }))
    const { wrapper } = await mountTab()
    await fill(wrapper)
    await wrapper.find('[data-action="open-material"]').trigger('click')
    await wrapper.find('[data-input="material-consent"]').setValue(true)
    await wrapper.find('[data-action="submit-material"]').trigger('click')
    await flushPromises()

    expect(wrapper.find('[data-state="pending"]').exists()).toBe(true)
    expect(wrapper.emitted('dirty').at(-1)).toEqual([true])
  })
})

describe('CoverLetterTab 처리 상태 (WP-9 AC24)', () => {
  beforeEach(() => {
    vi.useFakeTimers({ toFake: ['setTimeout', 'clearTimeout'] })
  })

  async function send(wrapper) {
    await fill(wrapper)
    await wrapper.find('input[data-input="consent"]').setValue(true)
    await wrapper.find('[data-action="submit"]').trigger('click')
    await flushPromises()
  }

  it('AC24 보낸 뒤 PENDING이면 "코드와 대조하는 중…"을 보이고 3초마다 조회해 DONE이면 결과를 보인다', async () => {
    coverLettersApi.requestCoverLetter.mockResolvedValue({ id: 31, status: 'PENDING' })
    coverLettersApi.fetchCoverLetter
      .mockResolvedValueOnce(check())
      .mockResolvedValueOnce(check())
      .mockResolvedValue(doneCheck())
    const { wrapper } = await mountTab()
    await send(wrapper)

    expect(wrapper.find('[data-state="pending"]').text()).toContain('코드와 대조하는 중…')
    expect(coverLettersApi.fetchCoverLetter).toHaveBeenCalledTimes(1)
    await advance(3000)
    expect(coverLettersApi.fetchCoverLetter).toHaveBeenCalledTimes(2)
    await advance(3000)
    expect(wrapper.find('[data-state="done"]').exists()).toBe(true)
    await advance(9000)
    expect(coverLettersApi.fetchCoverLetter).toHaveBeenCalledTimes(3)
    // 끝나면 기록과 남은 횟수를 다시 불러온다
    expect(coverLettersApi.fetchCoverLetters).toHaveBeenCalledTimes(3)
  })

  it('AC24 120회 넘게 PENDING이면 멈추고 "상태 다시 확인"을 보인다', async () => {
    coverLettersApi.requestCoverLetter.mockResolvedValue({ id: 31, status: 'PENDING' })
    coverLettersApi.fetchCoverLetter.mockResolvedValue(check())
    const { wrapper } = await mountTab()
    await send(wrapper)
    await advance(3000 * 125)

    expect(coverLettersApi.fetchCoverLetter).toHaveBeenCalledTimes(120)
    expect(wrapper.find('[data-action="recheck"]').exists()).toBe(true)
  })

  it('리뷰14 만드는 중 조회가 실패해도 이어서 조회하고, 5번 이어서 실패하면 멈춰 다시 시도를 보인다', async () => {
    const failure = apiError(500, { code: 'COMMON_500', message: '서버 오류' })
    coverLettersApi.requestCoverLetter.mockResolvedValue({ id: 31, status: 'PENDING' })
    coverLettersApi.fetchCoverLetter
      .mockRejectedValueOnce(failure)
      .mockResolvedValueOnce(check())
      .mockRejectedValue(failure)
    const { wrapper } = await mountTab()
    await send(wrapper)
    await advance(3000)
    expect(coverLettersApi.fetchCoverLetter).toHaveBeenCalledTimes(2)
    expect(wrapper.find('[data-error="load"]').exists()).toBe(false)

    await advance(30_000)
    expect(coverLettersApi.fetchCoverLetter).toHaveBeenCalledTimes(7)
    expect(wrapper.get('[data-error="load"]').text()).toContain('서버 오류')
    coverLettersApi.fetchCoverLetter.mockResolvedValue(doneCheck())
    await wrapper.get('[data-action="retry-load"]').trigger('click')
    await flushPromises()
    expect(wrapper.find('[data-state="done"]').exists()).toBe(true)
    expect(wrapper.find('[data-error="load"]').exists()).toBe(false)
  })

  it('AC24 FAILED면 errorMessage와 "다시 보내기"를 보이고, 원문을 저장하지 않았으면 빈 칸으로 돌아간다', async () => {
    coverLettersApi.requestCoverLetter.mockResolvedValue({ id: 31, status: 'PENDING' })
    coverLettersApi.fetchCoverLetter.mockResolvedValue(
      check({
        status: 'FAILED',
        errorMessage: 'AI 응답 형식이 올바르지 않아 자소서를 확인하지 못했어요. 다시 보내 주세요.',
      }),
    )
    const { wrapper } = await mountTab()
    await send(wrapper)

    expect(wrapper.find('[data-state="failed"]').text()).toContain('AI 응답 형식이 올바르지 않아')
    await wrapper.find('[data-action="resend"]').trigger('click')
    expect(wrapper.find('textarea[data-input="text"]').element.value).toBe('')
  })

  it('AC24 FAILED에서 원문을 저장했으면 "다시 보내기"가 입력 칸에 원문을 채운다', async () => {
    coverLettersApi.requestCoverLetter.mockResolvedValue({ id: 31, status: 'PENDING' })
    coverLettersApi.fetchCoverLetter.mockResolvedValue(
      check({
        status: 'FAILED',
        errorMessage: '실패',
        originalSaved: true,
        originalText: SAMPLE_TEXT,
      }),
    )
    const { wrapper } = await mountTab()
    await send(wrapper)
    await wrapper.find('[data-action="resend"]').trigger('click')

    expect(wrapper.find('textarea[data-input="text"]').element.value).toBe(SAMPLE_TEXT)
  })

  it('AC24 쓰던 새 자소서가 있으면 "다시 보내기"가 그 글을 덮어쓰지 않는다 (Codex 리뷰)', async () => {
    let resolveRequest
    coverLettersApi.requestCoverLetter.mockImplementation(
      () => new Promise((resolve) => (resolveRequest = resolve)),
    )
    coverLettersApi.fetchCoverLetter.mockResolvedValue(
      check({ status: 'FAILED', errorMessage: '실패', originalSaved: false }),
    )
    const { wrapper } = await mountTab()
    await fill(wrapper)
    await wrapper.find('input[data-input="consent"]').setValue(true)
    await wrapper.find('[data-action="submit"]').trigger('click')
    const draft = SAMPLE_TEXT + ' 보내는 동안 새로 쓴 문장입니다.'
    await fill(wrapper, draft)
    resolveRequest({ id: 31, status: 'PENDING' })
    await flushPromises()

    await wrapper.find('[data-action="resend"]').trigger('click')
    expect(wrapper.find('textarea[data-input="text"]').element.value).toBe(draft)
  })

  it('AC24 처음 열 때 이 분석에 처리 중 검증이 있으면 그 결과를 이어서 조회한다', async () => {
    coverLettersApi.fetchCoverLetters.mockResolvedValue([summary({ status: 'PENDING' })])
    coverLettersApi.fetchCoverLetter.mockResolvedValueOnce(check()).mockResolvedValue(doneCheck())
    const { wrapper } = await mountTab()

    expect(wrapper.find('[data-state="pending"]').exists()).toBe(true)
    await advance(3000)
    expect(wrapper.find('[data-state="done"]').exists()).toBe(true)
  })

  it('AC24 요청이 429·409면 서버 문구를 보이고 입력은 그대로 둔다', async () => {
    coverLettersApi.requestCoverLetter.mockRejectedValue(
      apiError(429, {
        code: 'COVER_LETTER_429',
        message: '오늘 자소서 확인 횟수(5회)를 모두 사용했습니다.',
      }),
    )
    const { wrapper } = await mountTab()
    await send(wrapper)

    expect(wrapper.find('[data-error="request"]').text()).toContain('오늘 자소서 확인 횟수(5회)')
    expect(wrapper.find('textarea[data-input="text"]').element.value).toBe(SAMPLE_TEXT)
  })
})

describe('CoverLetterTab 확인 기록 (WP-9 AC26)', () => {
  it('AC26 기록이 없으면 "아직 확인한 자소서가 없어요"를 보인다', async () => {
    const { wrapper } = await mountTab()
    expect(wrapper.find('[data-section="history"] [data-empty]').text()).toBe(
      '아직 확인한 자소서가 없어요',
    )
  })

  it('AC26 기록 항목을 누르면 그 결과를 연다', async () => {
    coverLettersApi.fetchCoverLetters.mockResolvedValue([
      summary({ id: 32, requestedAt: '2026-12-08T11:00:00' }),
      summary(),
    ])
    coverLettersApi.fetchCoverLetter.mockResolvedValue(doneCheck())
    const { wrapper } = await mountTab()

    const items = wrapper.findAll('[data-history-item]')
    expect(items).toHaveLength(2)
    expect(items[1].text()).toContain('■ 확인됨 1')
    await items[1].find('[data-action="open"]').trigger('click')
    await flushPromises()

    expect(coverLettersApi.fetchCoverLetter).toHaveBeenCalledWith(31, {
      signal: expect.any(AbortSignal),
    })
    expect(wrapper.find('[data-state="done"]').exists()).toBe(true)
    await wrapper.find('[data-action="new-check"]').trigger('click')
    expect(wrapper.find('textarea[data-input="text"]').exists()).toBe(true)
  })

  it('AC26 지우기는 danger 확인창을 거쳐 지우고 목록을 다시 부른다', async () => {
    coverLettersApi.fetchCoverLetters.mockResolvedValueOnce([summary()]).mockResolvedValue([])
    coverLettersApi.deleteCoverLetter.mockResolvedValue()
    const { wrapper } = await mountTab()

    await wrapper.find('[data-history-item="31"] [data-action="delete"]').trigger('click')
    await flushPromises()
    expect(dialog().textContent).toContain('확인 기록을 지울까요?')
    dialogButton('지우기').click()
    await flushPromises()

    expect(coverLettersApi.deleteCoverLetter).toHaveBeenCalledWith(31)
    expect(wrapper.find('[data-section="history"] [data-empty]').exists()).toBe(true)
  })

  it('AC26 원문 지우기는 원문을 저장한 기록에만 있고, 확인창을 거쳐 원문만 지운다', async () => {
    coverLettersApi.fetchCoverLetters
      .mockResolvedValueOnce([summary({ id: 33, originalSaved: true }), summary()])
      .mockResolvedValue([summary({ id: 33 }), summary()])
    coverLettersApi.deleteCoverLetterOriginal.mockResolvedValue()
    const { wrapper } = await mountTab()

    expect(wrapper.find('[data-history-item="31"] [data-action="delete-original"]').exists()).toBe(
      false,
    )
    await wrapper.find('[data-history-item="33"] [data-action="delete-original"]').trigger('click')
    await flushPromises()
    expect(dialog().textContent).toContain('원문을 지울까요?')
    dialogButton('원문 지우기').click()
    await flushPromises()

    expect(coverLettersApi.deleteCoverLetterOriginal).toHaveBeenCalledWith(33)
    expect(wrapper.find('[data-history-item="33"] [data-action="delete-original"]').exists()).toBe(
      false,
    )
  })
})

describe('CoverLetterTab 쓸 거리 찾기 (WP-9 AC38)', () => {
  it('AC38 "쓸 거리 찾기"를 열고 동의해야 보낼 수 있고, mode MATERIAL·동의만 보낸다', async () => {
    coverLettersApi.requestCoverLetter.mockResolvedValue({ id: 32, status: 'PENDING' })
    coverLettersApi.fetchCoverLetter.mockResolvedValue(check({ id: 32, mode: 'MATERIAL' }))
    const { wrapper } = await mountTab()

    await wrapper.find('[data-action="open-material"]').trigger('click')
    const submit = wrapper.find('[data-action="submit-material"]')
    expect(submit.attributes('disabled')).toBeDefined()
    await wrapper.find('[data-input="material-consent"]').setValue(true)
    expect(wrapper.find('[data-action="submit-material"]').attributes('disabled')).toBeUndefined()
    await wrapper.find('[data-action="submit-material"]').trigger('click')
    await flushPromises()

    expect(coverLettersApi.requestCoverLetter).toHaveBeenCalledWith(42, {
      mode: 'MATERIAL',
      consent: true,
    })
    expect(wrapper.find('[data-state="pending"]').text()).toContain('코드에서 쓸 거리를 찾는 중…')
  })

  it('AC38 결과는 소재 카드(근거 칩)·빈칸 질문 입력 칸(저장 안 함 안내)·STAR 표(행동·결과는 직접)다', async () => {
    coverLettersApi.fetchCoverLetters.mockResolvedValue([
      summary({ id: 32, mode: 'MATERIAL', status: 'DONE' }),
    ])
    coverLettersApi.fetchCoverLetter.mockResolvedValue(materialCheck({ id: 32 }))
    const { wrapper } = await mountTab()
    await wrapper.find('[data-history-item="32"] [data-action="open"]').trigger('click')
    await flushPromises()

    const materials = wrapper.findAll('[data-material]')
    expect(materials).toHaveLength(2)
    expect(materials[0].text()).toContain('댓글 작성자 확인')
    expect(materials[0].find('[data-evidence]').exists()).toBe(true)
    expect(wrapper.findAll('[data-blank] textarea')).toHaveLength(3)
    expect(wrapper.find('[data-message="not-saved"]').text()).toContain(
      '여기 쓴 글은 저장되지 않아요',
    )
    const row = wrapper.find('[data-star]')
    expect(row.text()).toContain('게시판 댓글을 누구나 지울 수 있는 상태')
    expect(row.text()).toContain('작성자만 지우게 막기')
    expect(row.find('[data-cell="action"]').text()).toBe('직접 써 보세요')
    expect(row.find('[data-cell="result"]').text()).toBe('직접 써 보세요')
    expect(wrapper.find('[data-section="label-summary"]').exists()).toBe(false)
  })

  it('AC38 남은 횟수가 0이면 동의해도 "쓸 거리 찾기"를 막는다', async () => {
    vi.mocked(aiUsageApi.fetchAiUsage).mockResolvedValue(usage({ coverLetter: 0 }))
    const { wrapper } = await mountTab()
    await wrapper.find('[data-action="open-material"]').trigger('click')
    await wrapper.find('[data-input="material-consent"]').setValue(true)
    expect(wrapper.find('[data-action="submit-material"]').attributes('disabled')).toBeDefined()
  })
})
