import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import StartGuideCard from '@/components/dashboard/StartGuideCard.vue'
import * as careerApi from '@/api/career'
import * as usersApi from '@/api/users'
import * as onboardingApi from '@/api/onboarding'
import { resetCoachState } from '@/components/onboarding/useCoachMarks'
import { useAuthStore } from '@/stores/auth'
import { DIAGNOSIS_QUESTIONS, skipKey } from '@/components/dashboard/selfDiagnosis'

vi.mock('@/api/career')
vi.mock('@/api/users')
vi.mock('@/api/onboarding')

async function mountGuide() {
  const wrapper = mount(StartGuideCard)
  await flushPromises()
  return wrapper
}

const guide = (wrapper) => wrapper.find('[data-section="start-guide"]')

describe('StartGuideCard (UX-7 AC84·AC85)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    localStorage.clear()
    setActivePinia(createPinia())
    useAuthStore().setSession({
      accessToken: 'a',
      user: { id: 7, nickname: '새내기', level: 'JUNIOR', role: 'USER' },
    })
    careerApi.fetchCareerGoal.mockResolvedValue({ set: false, jobRole: null })
    resetCoachState()
    onboardingApi.fetchOnboarding.mockResolvedValue({
      welcomeDoneAt: null,
      hasProject: null,
      coachSeen: [],
    })
  })

  afterEach(() => localStorage.clear())

  it('FR-1b AC19 가입 직후 3질문을 마치거나 건너뛴 회원에게는 다시 묻지 않는다', async () => {
    onboardingApi.fetchOnboarding.mockResolvedValue({
      welcomeDoneAt: '2026-12-22T09:00:00',
      hasProject: null,
      coachSeen: [],
    })
    const wrapper = await mountGuide()
    expect(guide(wrapper).exists()).toBe(false)
    expect(careerApi.fetchCareerGoal).not.toHaveBeenCalled()
  })

  it('UX-7 AC84 목표가 없으면 3단계(직무 → 공고(선택) → 자가 진단) 안내를 보인다', async () => {
    const wrapper = await mountGuide()

    expect(guide(wrapper).exists()).toBe(true)
    expect(guide(wrapper).text()).toContain('직무')
    expect(guide(wrapper).text()).toContain('공고(선택)')
    expect(guide(wrapper).text()).toContain('자가 진단')
    expect(wrapper.find('[data-step="job"]').exists()).toBe(true)
    expect(wrapper.get('[data-action="start-guide-next"]').attributes('disabled')).toBeDefined()
  })

  it('UX-7 AC84 목표가 이미 있으면 그리지 않는다', async () => {
    careerApi.fetchCareerGoal.mockResolvedValue({ set: true, jobRole: 'DATA' })
    const wrapper = await mountGuide()
    expect(guide(wrapper).exists()).toBe(false)
  })

  it('UX-7 AC84 건너뛰면 닫고 이 회원의 다음 방문에도 뜨지 않는다', async () => {
    const wrapper = await mountGuide()
    await wrapper.get('[data-action="skip-start-guide"]').trigger('click')

    expect(guide(wrapper).exists()).toBe(false)
    expect(localStorage.getItem(skipKey(7))).toBe('1')

    const again = await mountGuide()
    expect(guide(again).exists()).toBe(false)
    expect(careerApi.fetchCareerGoal).toHaveBeenCalledTimes(1)
  })

  it('UX-7 AC84 직무를 고르고 공고를 넣으면 목표를 저장하고 done을 내보낸다', async () => {
    careerApi.saveCareerGoal.mockResolvedValue({ set: true, jobRole: 'FRONTEND' })
    const wrapper = await mountGuide()

    await wrapper.get('[data-job-option="FRONTEND"] input').setValue(true)
    await wrapper.get('[data-action="start-guide-next"]').trigger('click')
    expect(wrapper.find('[data-step="posting"]').exists()).toBe(true)
    await wrapper.get('input[name="startCompany"]').setValue('왜이코드')
    await wrapper.get('textarea[name="startPosting"]').setValue('Vue 3 경험')
    await wrapper.get('[data-action="start-guide-save-goal"]').trigger('click')
    await flushPromises()

    expect(careerApi.saveCareerGoal).toHaveBeenCalledWith({
      jobRole: 'FRONTEND',
      company: '왜이코드',
      postingText: 'Vue 3 경험',
    })
    expect(wrapper.emitted('done')).toHaveLength(1)
    expect(wrapper.find('[data-step="diagnosis"]').exists()).toBe(true)
  })

  it('UX-7 AC85 5문항에 답하면 수준을 추천하고, 고르면 학습 수준에 저장한다', async () => {
    careerApi.saveCareerGoal.mockResolvedValue({ set: true, jobRole: 'BACKEND' })
    usersApi.updateMe.mockResolvedValue({ level: 'BEGINNER' })
    const wrapper = await mountGuide()
    await wrapper.get('[data-job-option="BACKEND"] input').setValue(true)
    await wrapper.get('[data-action="start-guide-next"]').trigger('click')
    await wrapper.get('[data-action="start-guide-save-goal"]').trigger('click')
    await flushPromises()

    expect(careerApi.saveCareerGoal).toHaveBeenCalledWith({
      jobRole: 'BACKEND',
      company: null,
      postingText: null,
    })
    const questions = wrapper.findAll('[data-question]')
    expect(questions).toHaveLength(DIAGNOSIS_QUESTIONS.length)
    expect(wrapper.get('[data-action="start-guide-result"]').attributes('disabled')).toBeDefined()
    // 예 1개 → 입문 추천
    for (const [i, q] of questions.entries()) {
      await q.findAll('input')[i === 0 ? 0 : 1].setValue(true)
    }
    await wrapper.get('[data-action="start-guide-result"]').trigger('click')

    const recommended = wrapper.get('[data-role="recommended"]')
    expect(recommended.element.closest('[data-level-option]').dataset.levelOption).toBe('BEGINNER')
    expect(wrapper.get('[data-level-option="BEGINNER"] input').element.checked).toBe(true)
    await wrapper.get('[data-action="start-guide-save-level"]').trigger('click')
    await flushPromises()

    expect(usersApi.updateMe).toHaveBeenCalledWith({ level: 'BEGINNER' })
    expect(useAuthStore().user.level).toBe('BEGINNER')
    expect(guide(wrapper).exists()).toBe(false)
    expect(wrapper.emitted('done')).toHaveLength(2)
  })

  it('UX-7 AC84 목표 저장이 실패하면 서버 메시지를 보이고 그 단계에 머문다', async () => {
    careerApi.saveCareerGoal.mockRejectedValue({
      response: { status: 500, data: { code: 'COMMON_500', message: '서버 오류' } },
    })
    const wrapper = await mountGuide()
    await wrapper.get('[data-job-option="DATA"] input').setValue(true)
    await wrapper.get('[data-action="start-guide-next"]').trigger('click')
    await wrapper.get('[data-action="start-guide-save-goal"]').trigger('click')
    await flushPromises()

    expect(wrapper.get('[role="alert"]').text()).toContain('서버 오류')
    expect(wrapper.find('[data-step="posting"]').exists()).toBe(true)
  })
})
