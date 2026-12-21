import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises } from '@vue/test-utils'
import WelcomeView from '@/views/onboarding/WelcomeView.vue'
import { mountAt } from '@/views/__tests__/viewTestUtils'
import { resetCoachState } from '@/components/onboarding/useCoachMarks'
import { useAuthStore } from '@/stores/auth'
import * as onboardingApi from '@/api/onboarding'
import * as careerApi from '@/api/career'
import * as usersApi from '@/api/users'

vi.mock('@/api/onboarding')
vi.mock('@/api/career')
vi.mock('@/api/users')

const login = () =>
  useAuthStore().setSession({
    accessToken: 'access-1',
    user: { id: 7, nickname: '새싹', level: 'BEGINNER', role: 'USER' },
  })

async function open(
  path = '/welcome',
  onboarding = { welcomeDoneAt: null, hasProject: null, coachSeen: [] },
) {
  onboardingApi.fetchOnboarding.mockResolvedValue(onboarding)
  onboardingApi.saveOnboarding.mockImplementation(async (patch) => ({
    ...onboarding,
    welcomeDoneAt: patch.welcomeDone ? '2026-12-22T09:00:00' : onboarding.welcomeDoneAt,
    hasProject: patch.hasProject ?? onboarding.hasProject,
  }))
  careerApi.saveCareerGoal.mockResolvedValue({ set: true })
  usersApi.updateMe.mockImplementation(async ({ level }) => ({ level }))
  const r = await mountAt(WelcomeView, path, { beforeNavigate: login })
  await flushPromises()
  return r
}

async function answerAll(wrapper, { hasProject }) {
  await wrapper.find('input[name="careerRole"][value="BACKEND"]').setValue(true)
  await wrapper.find('[data-action="welcome-next"]').trigger('click')
  await wrapper.find(`input[name="has-project"][value="${hasProject}"]`).setValue(true)
  await wrapper.find('[data-action="welcome-next"]').trigger('click')
  await wrapper.find('input[name="read-level"][value="JUNIOR"]').setValue(true)
  await wrapper.find('[data-action="welcome-next"]').trigger('click')
  await flushPromises()
}

describe('WelcomeView (FR-1b AC18·AC19 가입 직후 3질문)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    resetCoachState()
  })

  it('AC18 ① 직무 ② 내 프로젝트 ③ 코드 3줄 자가 진단을 차례로 묻고 답하기 전에는 다음으로 못 간다', async () => {
    const { wrapper } = await open()
    expect(wrapper.find('[data-question="job"]').exists()).toBe(true)
    expect(wrapper.find('[data-field="welcome-progress"]').text()).toBe('1/3')
    expect(wrapper.find('[data-action="welcome-next"]').attributes('disabled')).toBeDefined()
    await wrapper.find('input[name="careerRole"][value="FRONTEND"]').setValue(true)
    await wrapper.find('[data-action="welcome-next"]').trigger('click')
    expect(wrapper.find('[data-question="project"]').exists()).toBe(true)
    await wrapper.find('input[name="has-project"][value="true"]').setValue(true)
    await wrapper.find('[data-action="welcome-next"]').trigger('click')
    expect(wrapper.find('[data-question="level"] pre').text()).toContain('@GetMapping')
    expect(wrapper.find('[data-action="welcome-next"]').text()).toBe('시작하기')
  })

  it('AC18 프로젝트가 있으면 직무·수준·마친 시각을 저장하고 분석 시작으로 간다', async () => {
    const { wrapper, router } = await open()
    await answerAll(wrapper, { hasProject: true })
    expect(careerApi.saveCareerGoal).toHaveBeenCalledWith({
      jobRole: 'BACKEND',
      company: null,
      postingText: null,
    })
    expect(usersApi.updateMe).toHaveBeenCalledWith({ level: 'JUNIOR' })
    expect(useAuthStore().level).toBe('JUNIOR')
    expect(onboardingApi.saveOnboarding).toHaveBeenCalledWith({
      welcomeDone: true,
      hasProject: true,
    })
    await vi.waitFor(() => expect(router.currentRoute.value.fullPath).toBe('/analyses/new'))
  })

  it('AC18 프로젝트가 없으면 샘플 흐름 체험으로 간다', async () => {
    const { wrapper, router } = await open()
    await answerAll(wrapper, { hasProject: false })
    await vi.waitFor(() => expect(router.currentRoute.value.path).toBe('/try'))
  })

  it('AC17 가입 전에 가던 체험 자리(redirect)가 있으면 3질문 뒤 그리로 돌아간다', async () => {
    const { wrapper, router } = await open(
      '/welcome?redirect=' + encodeURIComponent('/try?analysis=3&unit=9&stage=explain'),
    )
    await answerAll(wrapper, { hasProject: false })
    await vi.waitFor(() =>
      expect(router.currentRoute.value.fullPath).toBe('/try?analysis=3&unit=9&stage=explain'),
    )
  })

  it('AC19 건너뛰면 마친 것으로 남기고 대시보드로 간다', async () => {
    const { wrapper, router } = await open()
    await wrapper.find('[data-action="welcome-skip"]').trigger('click')
    await flushPromises()
    expect(onboardingApi.saveOnboarding).toHaveBeenCalledWith({ welcomeDone: true })
    expect(careerApi.saveCareerGoal).not.toHaveBeenCalled()
    await vi.waitFor(() => expect(router.currentRoute.value.name).toBe('dashboard'))
  })

  it('AC19 이미 마쳤으면 다시 묻지 않고 대시보드로 간다', async () => {
    const { wrapper, router } = await open('/welcome', {
      welcomeDoneAt: '2026-12-20T10:00:00',
      hasProject: true,
      coachSeen: [],
    })
    expect(wrapper.find('[data-view="welcome"]').exists()).toBe(false)
    await vi.waitFor(() => expect(router.currentRoute.value.name).toBe('dashboard'))
  })
})
