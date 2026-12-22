import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount, RouterLinkStub } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import StartGuideCard from '@/components/dashboard/StartGuideCard.vue'
import * as careerApi from '@/api/career'
import * as onboardingApi from '@/api/onboarding'
import { resetCoachState, useCoachMarks } from '@/components/onboarding/useCoachMarks'
import { useAuthStore } from '@/stores/auth'

vi.mock('@/api/career')
vi.mock('@/api/onboarding')

const NOT_YET = { welcomeDoneAt: null, hasProject: null, coachSeen: [] }
const LEGACY_SKIP_KEY = 'vibenote.startGuide.skipped.7'

async function mountGuide() {
  const wrapper = mount(StartGuideCard, { global: { stubs: { RouterLink: RouterLinkStub } } })
  await flushPromises()
  return wrapper
}

const guide = (wrapper) => wrapper.find('[data-section="start-guide"]')

describe('StartGuideCard (FR-1b AC18·AC19, UX-7 AC84 시작 안내를 3질문으로 대체)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    setActivePinia(createPinia())
    localStorage.clear()
    resetCoachState()
    useAuthStore().setSession({
      accessToken: 'a',
      user: { id: 7, nickname: '새내기', level: 'JUNIOR', role: 'USER' },
    })
    careerApi.fetchCareerGoal.mockResolvedValue({ set: false, jobRole: null })
    onboardingApi.fetchOnboarding.mockResolvedValue(NOT_YET)
    onboardingApi.saveOnboarding.mockImplementation(async (patch) => ({
      ...NOT_YET,
      welcomeDoneAt: patch.welcomeDone ? '2026-12-22T09:00:00' : null,
    }))
  })

  afterEach(() => localStorage.clear())

  it('AC18 3질문에 답하지 않았고 목표 직무도 없으면 3질문(/welcome)으로 가는 카드를 보인다', async () => {
    const wrapper = await mountGuide()
    expect(guide(wrapper).exists()).toBe(true)
    const go = wrapper.findComponent('[data-action="start-guide-go"]')
    expect(go.findComponent(RouterLinkStub).props('to')).toEqual({ name: 'welcome' })
    // 질문은 /welcome 한 곳에만 있다 (예전 3단계·5문항은 그리지 않는다)
    expect(wrapper.find('input').exists()).toBe(false)
  })

  it('AC19 3질문을 마치거나 건너뛴 회원에게는 다시 묻지 않는다', async () => {
    onboardingApi.fetchOnboarding.mockResolvedValue({
      ...NOT_YET,
      welcomeDoneAt: '2026-12-22T09:00:00',
    })
    const wrapper = await mountGuide()
    expect(guide(wrapper).exists()).toBe(false)
    expect(careerApi.fetchCareerGoal).not.toHaveBeenCalled()
  })

  it('AC18 목표 직무가 이미 있으면 그리지 않는다 (FR-1b 전에 정한 회원)', async () => {
    careerApi.fetchCareerGoal.mockResolvedValue({ set: true, jobRole: 'BACKEND' })
    const wrapper = await mountGuide()
    expect(guide(wrapper).exists()).toBe(false)
  })

  it('AC19 건너뛰면 BE에 마친 것으로 남기고 닫으며, 그때부터 말풍선 도움말이 켜진다', async () => {
    const wrapper = await mountGuide()
    await wrapper.find('[data-action="skip-start-guide"]').trigger('click')
    await flushPromises()
    expect(onboardingApi.saveOnboarding).toHaveBeenCalledWith({ welcomeDone: true })
    expect(guide(wrapper).exists()).toBe(false)
    expect(useCoachMarks().active.value).toBe(true)
  })

  it('AC19 BE에 남기지 못하면 이 브라우저에 남겨 다시 묻지 않는다', async () => {
    onboardingApi.saveOnboarding.mockRejectedValue(new Error('x'))
    const wrapper = await mountGuide()
    await wrapper.find('[data-action="skip-start-guide"]').trigger('click')
    await flushPromises()
    expect(guide(wrapper).exists()).toBe(false)
    expect(localStorage.getItem(LEGACY_SKIP_KEY)).toBe('1')
    resetCoachState()
    expect(guide(await mountGuide()).exists()).toBe(false)
  })

  it('AC19 예전 시작 안내에서 건너뛴 회원에게도 다시 묻지 않는다', async () => {
    localStorage.setItem(LEGACY_SKIP_KEY, '1')
    const wrapper = await mountGuide()
    expect(guide(wrapper).exists()).toBe(false)
    expect(onboardingApi.fetchOnboarding).not.toHaveBeenCalled()
  })

  it('AC18 기록이나 목표를 불러오지 못하면 그리지 않는다', async () => {
    onboardingApi.fetchOnboarding.mockRejectedValue(new Error('x'))
    expect(guide(await mountGuide()).exists()).toBe(false)
    resetCoachState()
    onboardingApi.fetchOnboarding.mockResolvedValue(NOT_YET)
    careerApi.fetchCareerGoal.mockRejectedValue(new Error('x'))
    expect(guide(await mountGuide()).exists()).toBe(false)
  })
})
