import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises } from '@vue/test-utils'
import WelcomeView from '@/views/onboarding/WelcomeView.vue'
import { mountAt } from '@/views/__tests__/viewTestUtils'
import { resetCoachState } from '@/components/onboarding/useCoachMarks'
import { setMotionPreference } from '@/composables/useReducedMotion'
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
  goal = { set: false, jobRole: null, company: null, postingText: null },
) {
  onboardingApi.fetchOnboarding.mockResolvedValue(onboarding)
  onboardingApi.saveOnboarding.mockImplementation(async (patch) => ({
    ...onboarding,
    welcomeDoneAt: patch.welcomeDone ? '2026-12-22T09:00:00' : onboarding.welcomeDoneAt,
    hasProject: patch.hasProject ?? onboarding.hasProject,
  }))
  careerApi.fetchCareerGoal.mockResolvedValue(goal)
  careerApi.saveCareerGoal.mockResolvedValue({ set: true })
  usersApi.updateMe.mockImplementation(async ({ level }) => ({ level }))
  const r = await mountAt(WelcomeView, path, { beforeNavigate: login, attachTo: document.body })
  await flushPromises()
  return r
}

/** 목(mock)은 그대로 두고 화면만 다시 연다 */
async function mountAgain(path = '/welcome') {
  const r = await mountAt(WelcomeView, path, { beforeNavigate: login, attachTo: document.body })
  await flushPromises()
  return r
}

// 지연 로딩 화면으로 가는 이동은 다른 검증과 함께 돌면 기본 1초를 넘는다
const arrived = (check) => vi.waitFor(check, { timeout: 10000 })
const radio = (wrapper, name, value) => wrapper.find(`input[name="${name}"][value="${value}"]`)
/** 키보드로 고르듯: 값만 바뀌고 저절로 넘어가지 않는다 */
const choose = (wrapper, name, value) => radio(wrapper, name, value).trigger('click')
/** 마우스·터치로 카드를 누르듯 */
async function tap(wrapper, name, value) {
  const input = radio(wrapper, name, value)
  await input.element.closest('label').dispatchEvent(new Event('pointerdown', { bubbles: true }))
  await input.trigger('click')
}
const next = (wrapper) => wrapper.find('[data-action="welcome-next"]').trigger('click')

async function answerAll(wrapper, { hasProject }) {
  await choose(wrapper, 'welcome-job', 'BACKEND')
  await next(wrapper)
  await choose(wrapper, 'welcome-project', String(hasProject))
  await next(wrapper)
  await choose(wrapper, 'welcome-level', 'JUNIOR')
  await next(wrapper)
  await flushPromises()
}

describe('WelcomeView (FR-1b AC18·AC19 가입 직후 3질문)', () => {
  let wrapper
  let router
  beforeEach(() => {
    vi.resetAllMocks()
    resetCoachState()
    setMotionPreference(null)
  })
  afterEach(() => {
    wrapper?.unmount()
    vi.useRealTimers()
    setMotionPreference(null)
  })

  it('UX-17 AC39 3질문을 건너뛴 뒤 뒤로 가면 3질문이 아니라 그 앞 화면이다', async () => {
    ;({ wrapper, router } = await open('/terms'))
    await router.push('/welcome?redirect=/licenses')
    await wrapper.find('[data-action="welcome-skip"]').trigger('click')
    await arrived(() => expect(router.currentRoute.value.path).toBe('/licenses'))

    router.back()
    await arrived(() => expect(router.currentRoute.value.path).toBe('/terms'))
  })

  it('AC18 ① 직무 ② 내 프로젝트 ③ 코드 3줄 자가 진단을 차례로 묻고 답하기 전에는 다음으로 못 간다', async () => {
    ;({ wrapper } = await open())
    expect(wrapper.find('[data-question="job"]').exists()).toBe(true)
    expect(wrapper.find('[data-field="welcome-progress"]').text()).toBe('질문 1 / 3')
    expect(wrapper.find('[data-action="welcome-next"]').attributes('disabled')).toBeDefined()
    expect(wrapper.find('[data-action="welcome-back"]').exists()).toBe(false)
    await choose(wrapper, 'welcome-job', 'FRONTEND')
    await next(wrapper)
    expect(wrapper.find('[data-question="project"]').exists()).toBe(true)
    expect(wrapper.find('[data-field="welcome-progress"]').text()).toBe('질문 2 / 3')
    await choose(wrapper, 'welcome-project', 'true')
    await next(wrapper)
    const code = wrapper.find('[data-question="level"] pre').text()
    expect(code.split('\n')).toHaveLength(3)
    expect(wrapper.find('[data-action="welcome-next"]').text()).toBe('시작하기')
    // 이전으로 돌아가면 고른 답이 남아 있다
    await wrapper.find('[data-action="welcome-back"]').trigger('click')
    expect(radio(wrapper, 'welcome-project', 'true').element.checked).toBe(true)
  })

  it('AC18 카드를 눌러 고르면 0.35초 뒤 다음 질문으로 넘어가고 질문 제목으로 포커스가 간다 (키보드로 고르면 그대로)', async () => {
    ;({ wrapper } = await open())
    vi.useFakeTimers()
    // 키보드(화살표)로 고르면 저절로 넘어가지 않는다
    await choose(wrapper, 'welcome-job', 'DATA')
    await vi.advanceTimersByTimeAsync(400)
    expect(wrapper.find('[data-question="job"]').exists()).toBe(true)
    await tap(wrapper, 'welcome-job', 'BACKEND')
    await vi.advanceTimersByTimeAsync(300)
    expect(wrapper.find('[data-question="job"]').exists()).toBe(true)
    await vi.advanceTimersByTimeAsync(100)
    expect(wrapper.find('[data-question="project"]').exists()).toBe(true)
    expect(document.activeElement).toBe(wrapper.find('[data-question="project"] h2').element)
    // 마지막 질문은 저절로 끝내지 않는다 ("시작하기"를 눌러야 저장한다)
    await tap(wrapper, 'welcome-project', 'true')
    await vi.advanceTimersByTimeAsync(400)
    await tap(wrapper, 'welcome-level', 'SENIOR')
    await vi.advanceTimersByTimeAsync(400)
    expect(wrapper.find('[data-question="level"]').exists()).toBe(true)
    expect(onboardingApi.saveOnboarding).not.toHaveBeenCalled()
  })

  it('AC18 모션 끄기면 고르자마자 다음 질문으로 넘어간다', async () => {
    setMotionPreference('off')
    ;({ wrapper } = await open())
    vi.useFakeTimers()
    await tap(wrapper, 'welcome-job', 'BACKEND')
    await vi.advanceTimersByTimeAsync(0)
    expect(wrapper.find('[data-question="project"]').exists()).toBe(true)
  })

  it('AC18 프로젝트가 있으면 직무·수준·마친 시각을 저장하고 분석 시작으로 간다', async () => {
    ;({ wrapper, router } = await open())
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
    await arrived(() => expect(router.currentRoute.value.fullPath).toBe('/analyses/new'))
  })

  it('AC18 프로젝트가 없으면 샘플 흐름 체험으로 간다', async () => {
    ;({ wrapper, router } = await open())
    await answerAll(wrapper, { hasProject: false })
    expect(onboardingApi.saveOnboarding).toHaveBeenCalledWith({
      welcomeDone: true,
      hasProject: false,
    })
    await arrived(() => expect(router.currentRoute.value.path).toBe('/try'))
  })

  it('AC18 이미 정한 목표 직무가 있으면 그 직무를 골라 두고 회사·공고는 지우지 않는다', async () => {
    ;({ wrapper } = await open('/welcome', undefined, {
      set: true,
      jobRole: 'FULLSTACK',
      company: '왜이컴퍼니',
      postingText: 'Spring 경험자',
    }))
    expect(radio(wrapper, 'welcome-job', 'FULLSTACK').element.checked).toBe(true)
    await next(wrapper)
    await choose(wrapper, 'welcome-project', 'true')
    await next(wrapper)
    await choose(wrapper, 'welcome-level', 'BEGINNER')
    await next(wrapper)
    await flushPromises()
    expect(careerApi.saveCareerGoal).toHaveBeenCalledWith({
      jobRole: 'FULLSTACK',
      company: '왜이컴퍼니',
      postingText: 'Spring 경험자',
    })
  })

  it('AC18 처음에 목표를 불러오지 못했으면 저장 전에 다시 받아 회사·공고를 지우지 않는다 (reviewer)', async () => {
    ;({ wrapper } = await open())
    careerApi.fetchCareerGoal.mockReset()
    // open()이 이미 한 번 받았다. 처음 조회가 실패한 화면을 다시 연다
    wrapper.unmount()
    careerApi.fetchCareerGoal.mockRejectedValueOnce(new Error('일시 오류'))
    careerApi.fetchCareerGoal.mockResolvedValue({
      set: true,
      jobRole: 'FRONTEND',
      company: '왜이컴퍼니',
      postingText: 'Vue 경험자',
    })
    resetCoachState()
    ;({ wrapper } = await mountAgain())
    await answerAll(wrapper, { hasProject: true })
    expect(careerApi.fetchCareerGoal).toHaveBeenCalledTimes(2)
    expect(careerApi.saveCareerGoal).toHaveBeenCalledWith({
      jobRole: 'BACKEND',
      company: '왜이컴퍼니',
      postingText: 'Vue 경험자',
    })
  })

  it('AC18 목표를 다시 받는 것도 실패하면 직무를 저장하지 않고 문구를 보인다 (회사·공고를 모르는 채 덮어쓰지 않는다)', async () => {
    ;({ wrapper } = await open())
    wrapper.unmount()
    careerApi.fetchCareerGoal.mockReset()
    careerApi.fetchCareerGoal.mockRejectedValue(
      Object.assign(new Error('x'), {
        response: { data: { message: '목표를 불러오지 못했어요' } },
      }),
    )
    resetCoachState()
    ;({ wrapper } = await mountAgain())
    await answerAll(wrapper, { hasProject: true })
    expect(careerApi.saveCareerGoal).not.toHaveBeenCalled()
    expect(onboardingApi.saveOnboarding).not.toHaveBeenCalled()
    expect(wrapper.find('[role="alert"]').text()).toContain('목표를 불러오지 못했어요')
  })

  it('AC18 저장이 실패하면 문구를 보이고 그 자리에 머문다', async () => {
    ;({ wrapper, router } = await open())
    usersApi.updateMe.mockRejectedValue(
      Object.assign(new Error('x'), { response: { data: { message: '잠시 뒤 다시 해 주세요' } } }),
    )
    await answerAll(wrapper, { hasProject: true })
    expect(wrapper.find('[role="alert"]').text()).toContain('잠시 뒤 다시 해 주세요')
    expect(onboardingApi.saveOnboarding).not.toHaveBeenCalled()
    expect(router.currentRoute.value.name).toBe('welcome')
  })

  it('AC17 가입 전에 가던 체험 자리(redirect)가 있으면 3질문 뒤에도, 건너뛰어도 그리로 돌아간다', async () => {
    const back = '/try?analysis=3&unit=9&stage=explain'
    ;({ wrapper, router } = await open('/welcome?redirect=' + encodeURIComponent(back)))
    await answerAll(wrapper, { hasProject: false })
    await arrived(() => expect(router.currentRoute.value.fullPath).toBe(back))
    wrapper.unmount()
    resetCoachState()
    ;({ wrapper, router } = await open('/welcome?redirect=' + encodeURIComponent(back)))
    await wrapper.find('[data-action="welcome-skip"]').trigger('click')
    await flushPromises()
    await arrived(() => expect(router.currentRoute.value.fullPath).toBe(back))
  })

  it('TR-1 AC2 랜딩 가입(돌아갈 곳이 분석 요청)에서 프로젝트가 없다고 하면 체험으로 간다', async () => {
    ;({ wrapper, router } = await open('/welcome?redirect=' + encodeURIComponent('/analyses/new')))
    await answerAll(wrapper, { hasProject: false })
    await arrived(() => expect(router.currentRoute.value.path).toBe('/try'))
  })

  it('TR-1 AC2 랜딩 가입이어도 프로젝트가 있으면 분석 요청으로 간다', async () => {
    ;({ wrapper, router } = await open('/welcome?redirect=' + encodeURIComponent('/analyses/new')))
    await answerAll(wrapper, { hasProject: true })
    await arrived(() => expect(router.currentRoute.value.fullPath).toBe('/analyses/new'))
  })

  it('AC19 건너뛰면 마친 것으로 남기고 대시보드로 간다', async () => {
    ;({ wrapper, router } = await open())
    await wrapper.find('[data-action="welcome-skip"]').trigger('click')
    await flushPromises()
    expect(onboardingApi.saveOnboarding).toHaveBeenCalledWith({ welcomeDone: true })
    expect(careerApi.saveCareerGoal).not.toHaveBeenCalled()
    expect(usersApi.updateMe).not.toHaveBeenCalled()
    await arrived(() => expect(router.currentRoute.value.name).toBe('dashboard'))
  })

  it('AC19 이미 마쳤으면 다시 묻지 않고 대시보드로 간다', async () => {
    ;({ wrapper, router } = await open('/welcome', {
      welcomeDoneAt: '2026-12-20T10:00:00',
      hasProject: true,
      coachSeen: [],
    }))
    expect(wrapper.find('[data-question]').exists()).toBe(false)
    await arrived(() => expect(router.currentRoute.value.name).toBe('dashboard'))
  })
})
