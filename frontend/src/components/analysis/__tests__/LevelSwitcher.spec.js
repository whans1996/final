import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import * as api from '@/api/analysisExplanations'
import * as aiUsageApi from '@/api/aiUsage'
import { useAnalysisExplanationsStore } from '@/stores/analysisExplanations'
import { useAuthStore } from '@/stores/auth'
import { usage } from '@/components/usage/__tests__/fixtures'
import { apiError } from '@/views/__tests__/viewTestUtils'
import LevelSwitcher from '@/components/analysis/LevelSwitcher.vue'
import { explanationsResponse, levelEntry, levelsResponse } from './levelFixtures'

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

  it('AC13 탭 3개에 원래 수준 표시가 있고 지금 수준이 눌린 상태다', async () => {
    const { wrapper } = await mountSwitcher()
    expect(wrapper.findAll('[data-level]').map((b) => b.text())).toEqual([
      '입문',
      '주니어 원래',
      '숙련',
    ])
    expect(tab(wrapper, 'JUNIOR').attributes('aria-pressed')).toBe('true')
    expect(tab(wrapper, 'JUNIOR').find('[data-mark="original"]').exists()).toBe(true)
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
    expect(progress.text()).toContain('남은 3회')
    expect(progress.text()).toContain('실패 시 차감 없음')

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
})
