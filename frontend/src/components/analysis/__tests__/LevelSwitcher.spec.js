import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import * as api from '@/api/analysisExplanations'
import * as aiUsageApi from '@/api/aiUsage'
import { useAnalysisExplanationsStore } from '@/stores/analysisExplanations'
import { useAuthStore } from '@/stores/auth'
import { useAiUsageStore } from '@/stores/aiUsage'
import { usage } from '@/components/usage/__tests__/fixtures'
import { apiError } from '@/views/__tests__/viewTestUtils'
import LevelSwitcher from '@/components/analysis/LevelSwitcher.vue'
import { explanationsResponse, levelEntry, levelsResponse } from './levelFixtures'
import {
  mockMatchMedia,
  REDUCED,
  restoreBrowserMocks,
} from '@/components/motion/__tests__/motionEnv'

vi.mock('@/api/analysisExplanations')
vi.mock('@/api/aiUsage')

async function mountSwitcher({ levels, props = {}, loggedIn = true } = {}) {
  if (loggedIn) {
    useAuthStore().setSession({
      accessToken: 'a',
      user: { id: 1, nickname: 'n', level: 'JUNIOR', role: 'USER' },
    })
  }
  api.fetchLevels.mockResolvedValue(levels ?? levelsResponse())
  const store = useAnalysisExplanationsStore()
  await store.open(7)
  const wrapper = mount(LevelSwitcher, {
    props: { modelValue: 'JUNIOR', mine: true, focusFileId: null, ...props },
    attachTo: document.body,
  })
  await flushPromises()
  return { wrapper, store }
}

const tab = (wrapper, level) => wrapper.find(`[data-level="${level}"]`)

describe('LevelSwitcher (WP-6 AC13·AC14)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    setActivePinia(createPinia())
    aiUsageApi.fetchAiUsage.mockResolvedValue(usage({ analysis: 3 }))
    api.fetchExplanations.mockImplementation((id, level) =>
      Promise.resolve(explanationsResponse(level, { status: 'PENDING' })),
    )
  })

  afterEach(() => {
    useAnalysisExplanationsStore().leave()
    document.body.innerHTML = ''
  })

  it('NU-2 AC5 단축키 [ ] 안내는 터치 기기(pointer: coarse)에서 숨는다', async () => {
    const { wrapper } = await mountSwitcher()
    const hint = wrapper.find('[data-role="level-hotkeys"]')
    expect(hint.exists()).toBe(true)
    expect(hint.classes()).toContain('pointer-coarse:hidden')
    expect(hint.findAll('kbd').length).toBeGreaterThan(0)
    // 설명 글은 터치 기기에서도 남는다
    expect(hint.text()).not.toContain('개요·파일')
    expect(wrapper.text()).toContain('개요·파일·실행 흐름 글이 함께 바뀌어요')
    wrapper.unmount()
  })

  it('NU-2 AC1 수준 버튼은 640 미만에서 44px로 낮아지고 640 이상은 그대로다', async () => {
    const { wrapper } = await mountSwitcher()
    for (const b of wrapper.findAll('[data-level]')) {
      expect(b.classes()).toEqual(expect.arrayContaining(['min-h-11', 'sm:min-h-16']))
    }
    wrapper.unmount()
  })

  it('AC13 탭 3개에 원래 수준 표시가 있고 지금 수준이 눌린 상태다', async () => {
    const { wrapper } = await mountSwitcher()
    // NU-1e AC-E1: 버튼에 수준 설명 한 줄이 함께 있어 이름 칸(data-role=level-name)만 비교한다
    expect(
      wrapper.findAll('[data-level]').map((b) => b.find('[data-role="level-name"]').text()),
    ).toEqual(['입문', '주니어 원래', '숙련'])
    expect(tab(wrapper, 'JUNIOR').attributes('aria-pressed')).toBe('true')
    expect(tab(wrapper, 'JUNIOR').find('[data-mark="original"]').exists()).toBe(true)
  })

  it('UC-5 AC13 주인이고 만들 수 있는 수준이 있으면 분석 횟수 1회를 쓴다는 안내와 남은 횟수를 보인다', async () => {
    const { wrapper } = await mountSwitcher()
    expect(wrapper.find('[data-message="level-charge"]').text()).toBe(
      '새 수준을 만들면 오늘 분석 횟수 1회를 써요 (남은 3회)',
    )
  })

  it('UC-5 AC13 한도를 다 썼으면 안내 대신 막힌 이유만 보인다', async () => {
    aiUsageApi.fetchAiUsage.mockResolvedValue(usage({ analysis: 0 }))
    const { wrapper } = await mountSwitcher({ levels: levelsResponse({ canRequest: false }) })
    expect(wrapper.find('[data-message="level-charge"]').exists()).toBe(false)
  })

  it('AC13 만든 수준을 누르면 요청 없이 바로 바꾼다', async () => {
    const { wrapper } = await mountSwitcher({
      levels: levelsResponse({ statuses: { SENIOR: ['DONE', { doneUnits: 4, totalUnits: 4 }] } }),
    })
    await tab(wrapper, 'SENIOR').trigger('click')
    await flushPromises()
    expect(api.requestLevel).not.toHaveBeenCalled()
    expect(wrapper.emitted('update:modelValue')).toEqual([['SENIOR']])
  })

  it('AC13 없는 수준을 누르면 지금 파일을 focusFileId로 요청하고 진행 줄·취소를 보인다', async () => {
    api.requestLevel.mockResolvedValue(levelEntry('SENIOR', 'PENDING', { totalUnits: 12 }))
    const { wrapper, store } = await mountSwitcher({ props: { focusFileId: 12 } })
    await tab(wrapper, 'SENIOR').trigger('click')
    await flushPromises()
    expect(api.requestLevel).toHaveBeenCalledWith(7, 'SENIOR', { focusFileId: 12 })
    expect(wrapper.emitted('update:modelValue')).toEqual([['SENIOR']])

    store.levels = levelsResponse({
      statuses: { SENIOR: ['RUNNING', { doneUnits: 3, totalUnits: 12 }] },
    })
    await flushPromises()
    const progress = wrapper.find('[data-section="level-progress"]')
    expect(progress.text()).toContain('숙련 설명을 만드는 중… 3/12')
    expect(progress.text()).toContain('오늘 3회 남음')
    expect(progress.text()).toContain('실패하거나 서버 오류면 차감하지 않아요')

    api.cancelLevel.mockResolvedValue(undefined)
    api.fetchLevels.mockResolvedValue(
      levelsResponse({ statuses: { SENIOR: ['CANCELED', { doneUnits: 3, totalUnits: 12 }] } }),
    )
    await progress.find('[data-action="cancel-level"]').trigger('click')
    await flushPromises()
    expect(api.cancelLevel).toHaveBeenCalledWith(7, 'SENIOR')
    expect(wrapper.find('[data-section="level-progress"]').exists()).toBe(false)
  })

  it('AC13 진행 중이던 수준이 끝나면 "방금 만듦"을 보인다', async () => {
    const { wrapper, store } = await mountSwitcher({
      levels: levelsResponse({ statuses: { SENIOR: ['RUNNING', { totalUnits: 4 }] } }),
    })
    api.fetchLevels.mockResolvedValue(
      levelsResponse({ statuses: { SENIOR: ['DONE', { doneUnits: 4, totalUnits: 4 }] } }),
    )
    await store.refreshLevels()
    await flushPromises()
    expect(tab(wrapper, 'SENIOR').find('[data-mark="just-made"]').text()).toBe('방금 만듦')
  })

  it('AC14 남의 분석이면 없는 수준 탭이 비활성이고 이유 한 줄을 보인다', async () => {
    const { wrapper } = await mountSwitcher({
      levels: levelsResponse({
        canRequest: false,
        statuses: { BEGINNER: ['DONE', { doneUnits: 4, totalUnits: 4 }] },
      }),
      props: { mine: false },
      loggedIn: false,
    })
    expect(tab(wrapper, 'SENIOR').attributes('disabled')).toBeDefined()
    expect(tab(wrapper, 'BEGINNER').attributes('disabled')).toBeUndefined()
    expect(wrapper.find('[data-message="level-disabled"]').text()).toBe(
      '분석 주인만 다른 수준을 만들 수 있어요',
    )
    expect(aiUsageApi.fetchAiUsage).not.toHaveBeenCalled()
  })

  it('AC14 주인의 한도가 0이면 "오늘 분석 횟수를 모두 썼어요"', async () => {
    aiUsageApi.fetchAiUsage.mockResolvedValue(usage({ analysis: 0 }))
    const { wrapper } = await mountSwitcher({ levels: levelsResponse({ canRequest: false }) })
    expect(tab(wrapper, 'SENIOR').attributes('disabled')).toBeDefined()
    expect(wrapper.find('[data-message="level-disabled"]').text()).toBe(
      '오늘 분석 횟수를 모두 썼어요',
    )
  })

  it('WP-2 AC24 AI 기능이 멈췄으면(aiAvailable=false) 수준 요청을 끄고 "AI 기능을 잠시 멈췄어요"', async () => {
    aiUsageApi.fetchAiUsage.mockResolvedValue(usage({ aiAvailable: false }))
    const { wrapper } = await mountSwitcher({ levels: levelsResponse({ canRequest: false }) })
    expect(tab(wrapper, 'SENIOR').attributes('disabled')).toBeDefined()
    expect(wrapper.find('[data-message="level-disabled"]').text()).toBe(
      'AI 기능을 잠시 멈췄어요. 잠시 뒤 다시 시도해 주세요.',
    )
  })

  it('AC14 FAILED면 빨간 한 줄과 주인에게만 "다시 시도"', async () => {
    const failed = levelsResponse({
      statuses: { SENIOR: ['FAILED', { failedUnits: 4, totalUnits: 4, errorCode: 'LLM_502' }] },
    })
    api.requestLevel.mockResolvedValue(levelEntry('SENIOR', 'PENDING', { totalUnits: 4 }))
    const { wrapper } = await mountSwitcher({ levels: failed })
    const line = wrapper.find('[data-message="level-failed"]')
    expect(line.classes()).toContain('text-danger')
    expect(line.text()).toContain('숙련 설명을 만들지 못했어요')
    await line.find('[data-action="retry-level"]').trigger('click')
    await flushPromises()
    expect(api.requestLevel).toHaveBeenCalledWith(7, 'SENIOR', { focusFileId: null })

    wrapper.unmount()
    useAnalysisExplanationsStore().leave()
    const other = await mountSwitcher({
      levels: { ...failed, canRequest: false },
      props: { mine: false },
    })
    expect(other.wrapper.find('[data-message="level-failed"]').exists()).toBe(true)
    expect(other.wrapper.find('[data-action="retry-level"]').exists()).toBe(false)
  })

  it('AC14 요청이 거절되면 서버 메시지를 보인다', async () => {
    api.requestLevel.mockRejectedValue(
      apiError(409, { code: 'ANALYSIS_016', message: '다른 수준 설명을 만드는 중이에요' }),
    )
    const { wrapper } = await mountSwitcher()
    await tab(wrapper, 'SENIOR').trigger('click')
    await flushPromises()
    expect(wrapper.find('[data-error="level"]').text()).toBe('다른 수준 설명을 만드는 중이에요')
    expect(wrapper.emitted('update:modelValue')).toBeUndefined()
  })

  it('AC13 [·] 키는 만든 수준 사이에서만 옮기고 입력창 포커스면 무시한다', async () => {
    const { wrapper } = await mountSwitcher({
      levels: levelsResponse({ statuses: { BEGINNER: ['DONE', { doneUnits: 4 }] } }),
    })
    window.dispatchEvent(new KeyboardEvent('keydown', { key: ']' }))
    expect(wrapper.emitted('update:modelValue')).toBeUndefined() // 숙련은 만들지 않았다
    window.dispatchEvent(new KeyboardEvent('keydown', { key: '[' }))
    expect(wrapper.emitted('update:modelValue')).toEqual([['BEGINNER']])

    const input = document.createElement('input')
    document.body.appendChild(input)
    input.dispatchEvent(new KeyboardEvent('keydown', { key: '[', bubbles: true }))
    expect(wrapper.emitted('update:modelValue')).toHaveLength(1)
  })
  it('#379 일부 만들고 취소한 수준은 주인에게 n/m 만들고 멈춤 · 이어서 만들기를 보인다', async () => {
    api.requestLevel.mockResolvedValue({ level: 'SENIOR', status: 'QUEUED' })
    const stopped = levelsResponse({
      statuses: { SENIOR: ['CANCELED', { doneUnits: 2, totalUnits: 5 }] },
    })
    const { wrapper } = await mountSwitcher({ levels: stopped })

    const line = wrapper.find('[data-message="level-stopped"]')
    expect(line.text()).toContain('2/5 만들고 멈춤')
    await line.find('[data-action="resume-level"]').trigger('click')
    await flushPromises()
    expect(api.requestLevel).toHaveBeenCalledWith(7, 'SENIOR', { focusFileId: null })

    wrapper.unmount()
    useAnalysisExplanationsStore().leave()
    const other = await mountSwitcher({ levels: stopped, props: { mine: false } })
    expect(other.wrapper.find('[data-message="level-stopped"]').exists()).toBe(false)
  })

  it('#379 다 만들고 취소된 수준(doneUnits = totalUnits)에는 이어서 만들기가 없다', async () => {
    const { wrapper } = await mountSwitcher({
      levels: levelsResponse({
        statuses: { SENIOR: ['CANCELED', { doneUnits: 5, totalUnits: 5 }] },
      }),
    })
    expect(wrapper.find('[data-message="level-stopped"]').exists()).toBe(false)
  })

  it('#465 끝난 수준에 뒤에 생긴 단위가 있으면 주인에게 n개 없음 · 마저 만들기를 보인다', async () => {
    api.requestLevel.mockResolvedValue({ level: 'SENIOR', status: 'PENDING' })
    const missing = levelsResponse({
      statuses: { SENIOR: ['DONE', { doneUnits: 4, totalUnits: 6 }] },
    })
    const { wrapper } = await mountSwitcher({ levels: missing })

    const line = wrapper.find('[data-message="level-missing"]')
    expect(line.text()).toContain('숙련 설명 2개 없음')
    await line.find('[data-action="complete-level"]').trigger('click')
    await flushPromises()
    expect(api.requestLevel).toHaveBeenCalledWith(7, 'SENIOR', { focusFileId: null })

    wrapper.unmount()
    useAnalysisExplanationsStore().leave()
    const other = await mountSwitcher({ levels: missing, props: { mine: false } })
    expect(other.wrapper.find('[data-message="level-missing"]').exists()).toBe(false)
  })

  it('#465 끝난 수준에 빠진 단위가 없으면 마저 만들기가 없다', async () => {
    const { wrapper } = await mountSwitcher({
      levels: levelsResponse({ statuses: { SENIOR: ['DONE', { doneUnits: 6, totalUnits: 6 }] } }),
    })
    expect(wrapper.find('[data-message="level-missing"]').exists()).toBe(false)
  })

  it('#379 보는 수준 설명을 불러오지 못하면 다시 시도로 다시 읽는다', async () => {
    const levels = levelsResponse({ statuses: { SENIOR: ['DONE', { doneUnits: 3 }] } })
    const { wrapper, store } = await mountSwitcher({ levels })
    api.fetchExplanations.mockRejectedValue(
      apiError(500, { code: 'COMMON_500', message: '서버 오류' }),
    )
    store.setCurrent('SENIOR')
    await flushPromises()

    const error = wrapper.find('[data-error="level-explanations"]')
    expect(error.text()).toContain('설명을 불러오지 못했어요')
    api.fetchExplanations.mockResolvedValue(explanationsResponse('SENIOR'))
    await error.find('[data-action="retry-explanations"]').trigger('click')
    await flushPromises()
    expect(wrapper.find('[data-error="level-explanations"]').exists()).toBe(false)
  })

  it('#379 원래 수준 설명(문단 메타)을 불러오지 못해도 다시 시도가 보이고 다시 읽는다', async () => {
    const { wrapper, store } = await mountSwitcher()
    api.fetchExplanations.mockRejectedValue(
      apiError(500, { code: 'COMMON_500', message: '서버 오류' }),
    )
    store.setCurrent('JUNIOR')
    await flushPromises()

    const error = wrapper.find('[data-error="level-explanations"]')
    expect(error.exists()).toBe(true)
    api.fetchExplanations.mockResolvedValue(explanationsResponse('JUNIOR'))
    const before = api.fetchExplanations.mock.calls.length
    await error.find('[data-action="retry-explanations"]').trigger('click')
    await flushPromises()
    expect(api.fetchExplanations.mock.calls.length).toBe(before + 1)
    expect(api.fetchExplanations.mock.calls.at(-1)[1]).toBe('JUNIOR')
    expect(wrapper.find('[data-error="level-explanations"]').exists()).toBe(false)
  })

  it('#379 남은 분석 횟수·초기화 시각이 바뀌면 수준 목록을 다시 읽는다', async () => {
    const { store } = await mountSwitcher()
    const before = api.fetchLevels.mock.calls.length
    aiUsageApi.fetchAiUsage.mockResolvedValue(usage({ analysis: 5 }))
    await useAiUsageStore().refresh()
    await flushPromises()

    expect(api.fetchLevels.mock.calls.length).toBe(before + 1)
    expect(store.levels).not.toBeNull()
  })

  it('#379 남은 횟수가 같아도 초기화 시각(응답 최상위 resetsAt)이 바뀌면 수준 목록을 다시 읽는다 (WP-2 계약 점검)', async () => {
    await mountSwitcher()
    const before = api.fetchLevels.mock.calls.length
    const nextDay = new Date(Date.now() + 2 * 24 * 60 * 60 * 1000).toISOString()
    aiUsageApi.fetchAiUsage.mockResolvedValue(usage({ analysis: 3, resetsAt: nextDay }))
    await useAiUsageStore().refresh()
    await flushPromises()

    expect(api.fetchLevels.mock.calls.length).toBe(before + 1)
  })
})

describe('LevelSwitcher 3칸 분할 버튼 (NU-1e AC-E1)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    setActivePinia(createPinia())
    aiUsageApi.fetchAiUsage.mockResolvedValue(usage({ analysis: 3 }))
    api.fetchExplanations.mockImplementation((id, level) =>
      Promise.resolve(explanationsResponse(level, { status: 'PENDING' })),
    )
  })

  afterEach(() => {
    useAnalysisExplanationsStore().leave()
    restoreBrowserMocks()
    document.body.innerHTML = ''
  })

  it('NU1e AC-E1 세 칸에 이름과 설명이 있고 표시 막대가 지금 수준 칸에 있다', async () => {
    const { wrapper } = await mountSwitcher()
    expect(wrapper.find('[role="group"][aria-label="설명 수준"]').exists()).toBe(true)
    expect(tab(wrapper, 'BEGINNER').text()).toContain('코딩 용어부터 차근차근 알고 싶어요')
    const bar = wrapper.find('[data-role="level-indicator"]')
    expect(bar.attributes('aria-hidden')).toBe('true')
    expect(bar.attributes('style')).toContain('translateX(100%)')
    expect(wrapper.find('[data-role="level-desc"]').text()).toBe(
      '기본은 알고, 실무 코드의 흐름을 이해하고 싶어요',
    )
  })

  it('NU1e AC-E1 수준이 바뀌면 표시 막대가 그 칸으로 0.35초(--vn-dur-ui) 밀려 간다', async () => {
    const { wrapper } = await mountSwitcher()
    await wrapper.setProps({ modelValue: 'SENIOR' })
    const bar = wrapper.find('[data-role="level-indicator"]')
    expect(bar.attributes('style')).toContain('translateX(200%)')
    expect(bar.classes()).toContain('transition-transform')
    expect(bar.classes()).toContain('duration-[var(--vn-dur-ui)]')
  })

  it('NU1e AC-G3 동작 줄이기면 표시 막대가 밀리지 않고 바로 옮겨 간다', async () => {
    mockMatchMedia(REDUCED)
    const { wrapper } = await mountSwitcher()
    expect(wrapper.find('[data-role="level-indicator"]').classes()).toContain(
      'motion-reduce:transition-none',
    )
  })
})
