import { afterEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createMemoryHistory, createRouter } from 'vue-router'
import { createPinia, setActivePinia } from 'pinia'
import TodayPath from '@/components/dashboard/TodayPath.vue'
import { useAuthStore } from '@/stores/auth'
import {
  REDUCED,
  mockIntersectionObserver,
  mockMatchMedia,
  restoreBrowserMocks,
} from '@/components/motion/__tests__/motionEnv'

function concept(id) {
  return { id, name: `개념${id}`, category: 'spring', difficulty: 'JUNIOR', summary: '요약' }
}

function summary(partial = {}) {
  return {
    learnedCount: 12,
    readCount: 3,
    wrongNoteCount: 4,
    quizAccuracy: 75,
    continueQuizzes: [{ analysisId: 41, analysisTitle: '인증 흐름', quizId: 19 }],
    continueTotal: 1,
    todayReviewCount: 2,
    dailyGoal: 3,
    todayCount: 2,
    streak: 4,
    milestone: null,
    targetDate: null,
    plansBeforeTarget: null,
    nextConcept: {
      analysisId: 42,
      analysisTitle: 'realworld',
      stage: 2,
      concept: concept(35),
      origin: 'PREREQ',
      filePath: null,
      lineHint: null,
    },
    onboarding: {
      analyzed: true,
      quizzed: true,
      reviewed: true,
      flowRead: true,
      flowExplained: true,
      reviewDone: true,
    },
    ...partial,
  }
}

const NEW_MEMBER = {
  todayReviewCount: 0,
  todayCount: 0,
  streak: 0,
  nextConcept: null,
  continueQuizzes: [],
  continueTotal: 0,
  onboarding: {
    analyzed: false,
    quizzed: false,
    reviewed: false,
    flowRead: false,
    flowExplained: false,
    reviewDone: false,
  },
}

async function mountPath(props = {}) {
  const router = createRouter({
    history: createMemoryHistory(),
    routes: [{ path: '/:p(.*)*', component: { render: () => null } }],
  })
  await router.push('/dashboard')
  await router.isReady()
  // 첫 여정 지도 칸은 회원별로 남긴다 (회원 1)
  const pinia = createPinia()
  setActivePinia(pinia)
  useAuthStore().setSession({
    accessToken: 'access-1',
    user: { id: 1, nickname: '코딩초보', level: 'JUNIOR', role: 'USER' },
  })
  const wrapper = mount(TodayPath, {
    props: { summary: summary(), loading: false, error: '', ...props },
    global: { plugins: [router, pinia] },
  })
  await flushPromises()
  return wrapper
}

describe('TodayPath (NU-3 C3 오늘의 길)', () => {
  afterEach(() => {
    restoreBrowserMocks()
    vi.useRealTimers()
  })

  it('AC15·FR-1g AC84 분석이 0개인 새 회원은 "첫 여정 5칸" 체크리스트가 첫 상태이고 주 버튼은 "내 코드 분석 요청" 하나다', async () => {
    const wrapper = await mountPath({ summary: summary(NEW_MEMBER) })

    expect(wrapper.find('h2').text()).toBe('오늘의 길')
    const checklist = wrapper.get('[data-part="onboarding"]')
    expect(checklist.text()).toContain('첫 여정 5칸')
    expect(checklist.get('[data-field="journey-count"]').text()).toBe('0/5')
    expect(checklist.findAll('[data-done]')).toHaveLength(0)

    const primary = wrapper.findAll('[data-action="new-analysis"]')
    expect(primary).toHaveLength(1)
    expect(primary[0].text()).toBe('내 코드 분석 요청')
    expect(primary[0].attributes('href')).toBe('/analyses/new')
    // BaseButton(주 버튼)은 이것 하나뿐이다
    expect(wrapper.findAll('[data-variant]').map((b) => b.attributes('data-action'))).toEqual([
      'new-analysis',
    ])
  })

  it('AC15 새 회원에게는 0만 있는 칸(오늘 복습 0개·0/3·연속 0일·진행 막대)이 없다', async () => {
    const wrapper = await mountPath({ summary: summary(NEW_MEMBER) })

    expect(wrapper.find('[data-role="today-path"]').exists()).toBe(false)
    expect(wrapper.find('[data-today-review]').exists()).toBe(false)
    expect(wrapper.find('[data-goal]').exists()).toBe(false)
    expect(wrapper.find('[role="progressbar"]').exists()).toBe(false)
    expect(wrapper.text()).not.toContain('0 / 3')
    expect(wrapper.text()).not.toContain('목표 3장')
    expect(wrapper.text()).not.toContain('연속')
    expect(wrapper.text()).not.toContain('오늘 복습 0개')
  })

  it('FR-1g AC84 첫 여정 5칸은 분석 시작 → 지도 보기 → 첫 흐름 읽기 → 첫 설명 통과 → 오늘의 길 복습 하나이고 길과 함께 보인다', async () => {
    localStorage.removeItem('vibenote.firstJourney.mapSeen.1')
    const wrapper = await mountPath({
      analysisId: 41,
      summary: summary({
        onboarding: { analyzed: true, flowRead: false, flowExplained: false, reviewDone: false },
      }),
    })

    const checklist = wrapper.get('[data-part="onboarding"]')
    expect(checklist.findAll('li').map((li) => li.attributes('data-step'))).toEqual([
      'analyze',
      'map',
      'flow-read',
      'flow-explained',
      'review',
    ])
    expect(checklist.find('[data-step="analyze"]').text()).toBe('1.분석 시작 (했어요)')
    expect(checklist.find('[data-step="analyze"] [data-state-icon="done"]').exists()).toBe(true)
    expect(checklist.get('[data-field="journey-count"]').text()).toBe('1/5')
    // 남은 첫 칸(지도 보기)이 지금 할 일이다
    const map = checklist.get('[data-step="map"] a')
    expect(map.attributes('href')).toBe('/analyses/41?tab=structure')
    expect(map.attributes('aria-current')).toBe('step')
    // 흐름 단원 목록은 분석 첫 화면 (옛 ?tab=flows는 실행 흐름 도구라 단원을 읽을 수 없다)
    expect(checklist.get('[data-step="flow-read"] a').attributes('href')).toBe('/analyses/41')
    expect(checklist.get('[data-step="flow-explained"] a').attributes('href')).toBe('/analyses/41')
    expect(checklist.get('[data-step="review"] a').attributes('href')).toBe('/review')
    expect(wrapper.find('[data-role="today-path"]').exists()).toBe(true)
    expect(wrapper.find('[data-action="new-analysis"]').exists()).toBe(false)
  })

  it('FR-1g AC84 지도 칸은 이 브라우저에서 지도 방을 열었거나 흐름을 따라 읽었으면 채워진다', async () => {
    localStorage.setItem('vibenote.firstJourney.mapSeen.1', '1')
    const seen = await mountPath({
      summary: summary({ onboarding: { analyzed: true, flowRead: false } }),
    })
    expect(seen.find('[data-step="map"][data-done]').exists()).toBe(true)
    localStorage.removeItem('vibenote.firstJourney.mapSeen.1')

    const read = await mountPath({
      summary: summary({ onboarding: { analyzed: true, flowRead: true } }),
    })
    expect(read.find('[data-step="map"][data-done]').exists()).toBe(true)
    expect(read.find('[data-step="flow-read"][data-done]').exists()).toBe(true)
  })

  it('FR-1g AC84 다섯 칸을 다 채우면 체크리스트가 접힌다(그리지 않는다)', async () => {
    const wrapper = await mountPath()
    expect(wrapper.find('[data-part="onboarding"]').exists()).toBe(false)
  })

  it('AC16 분석이 있으면 ① 오늘 복습 → ② 오늘 진행 → ③ 다음 개념 순서의 길이다', async () => {
    const wrapper = await mountPath()

    expect(wrapper.find('[data-part="onboarding"]').exists()).toBe(false)
    const stops = wrapper.findAll('[data-role="today-path"] ol > li')
    expect(stops.map((li) => li.attributes('data-stop'))).toEqual(['review', 'goal', 'next'])
    expect(stops.map((li) => li.get('span[aria-hidden="true"]').text())).toEqual(['1', '2', '3'])

    const review = wrapper.get('[data-today-review]')
    expect(review.text()).toContain('오늘 복습 2개')
    const start = review.get('[data-action="start-review"]')
    expect(start.text()).toBe('복습 시작')
    expect(start.attributes('href')).toBe('/review')
  })

  it('AC16 오늘 복습이 0이면 ①은 "오늘 복습할 카드가 없어요" 표시로 바뀌고 시작 버튼이 없다', async () => {
    const wrapper = await mountPath({ summary: summary({ todayReviewCount: 0 }) })

    const review = wrapper.get('[data-today-review]')
    expect(review.text()).toContain('오늘 복습할 카드가 없어요') // AU-1 AC59
    // 할 카드가 없는 것은 "끝냄"(done)이 아니다
    expect(review.find('[data-state-icon="done"]').exists()).toBe(false)
    expect(review.find('[data-action="start-review"]').exists()).toBe(false)
  })

  it('UX-7 AC2 오늘 복습이 0이면 ①에 "새 개념 1장 배우기"가 다음 개념 카드로 잇는다 (없으면 카드 목록)', async () => {
    const wrapper = await mountPath({ summary: summary({ todayReviewCount: 0 }) })
    const learn = wrapper.get('[data-today-review] [data-action="learn-new-concept"]')
    expect(learn.text()).toContain('새 개념 1장 배우기')
    expect(learn.attributes('href')).toBe('/concepts/35')

    const none = await mountPath({ summary: summary({ todayReviewCount: 0, nextConcept: null }) })
    expect(
      none.get('[data-today-review] [data-action="learn-new-concept"]').attributes('href'),
    ).toBe('/concepts')
  })

  it('AC16 ② 오늘 진행 막대는 "오늘 N개 했어요 / 목표 M개"(UX-7 AC3)이고 progressbar 값이 붙는다', async () => {
    const wrapper = await mountPath()

    const goal = wrapper.get('[data-goal]')
    expect(goal.text()).toContain('오늘 2개 했어요 / 목표 3개')
    expect(goal.find('[data-state-icon="todo"]').exists()).toBe(true)
    const bar = goal.get('[role="progressbar"]')
    expect(bar.attributes('aria-valuemin')).toBe('0')
    expect(bar.attributes('aria-valuemax')).toBe('3')
    expect(bar.attributes('aria-valuenow')).toBe('2')
    expect(bar.attributes('aria-valuetext')).toBe('오늘 2개 했어요 / 목표 3개')
    expect(goal.get('[data-role="goal-fill"]').attributes('style')).toContain('width: 67%')
    // FR-1g AC82: 연속 기록은 위 연속 기록 카드로 옮겼다
    expect(goal.text()).not.toContain('연속')
  })

  it('AC16 목표를 채웠으면 ■ 목표 달성이 글자로 보이고 막대는 가득 찬다', async () => {
    const wrapper = await mountPath({ summary: summary({ todayCount: 5 }) })

    const goal = wrapper.get('[data-goal]')
    expect(goal.text()).toContain('목표 달성')
    expect(goal.find('[data-state-icon="done"]').exists()).toBe(true)
    expect(goal.get('[role="progressbar"]').attributes('aria-valuenow')).toBe('3')
    expect(goal.get('[data-role="goal-fill"]').attributes('style')).toContain('width: 100%')
  })

  it('AC16 연속이 0일이면 연속 글자를 숨긴다', async () => {
    const wrapper = await mountPath({ summary: summary({ streak: 0 }) })

    expect(wrapper.get('[data-goal]').text()).not.toContain('연속')
  })

  it('AC16 ③ 다음 개념은 학습 경로 다음 카드 링크와 "학습 경로 n번째"다 (UX-7 AC3)', async () => {
    const wrapper = await mountPath()

    const next = wrapper.get('[data-next-concept]')
    expect(next.text()).toContain('다음 개념')
    expect(next.text()).toContain('realworld 학습 경로 2번째')
    const link = next.get('[data-action="next-concept"]')
    expect(link.text()).toBe('개념35')
    expect(link.attributes('href')).toBe('/concepts/35')
  })

  it('AC16 다음 개념이 없으면 ③은 개념 카드 둘러보기 링크다', async () => {
    const wrapper = await mountPath({ summary: summary({ nextConcept: null }) })

    const next = wrapper.get('[data-next-concept]')
    expect(next.find('[data-action="next-concept"]').exists()).toBe(false)
    expect(next.get('[data-action="browse-concepts"]').attributes('href')).toBe('/concepts')
  })

  it('FR-1g AC82 연속 기록·7일 축하는 위 연속 기록 카드가 맡아 오늘의 길에는 없다', async () => {
    const wrapper = await mountPath({
      summary: summary({ streak: 7, todayCount: 3, milestone: 7 }),
    })

    expect(wrapper.find('[data-milestone]').exists()).toBe(false)
    expect(wrapper.text()).not.toContain('연속 7일')
  })

  it('WP-7 AC25 면접일이 있으면 길 아래에 D-n과 그날까지 복습 수가 한 줄로 보인다', async () => {
    vi.useFakeTimers({ toFake: ['Date'] })
    vi.setSystemTime(new Date('2026-12-07T03:00:00Z'))
    const wrapper = await mountPath({
      summary: summary({ targetDate: '2026-12-15', plansBeforeTarget: 5 }),
    })

    expect(wrapper.get('[data-target]').text()).toBe('면접까지 D-8 · 그날까지 복습 5개')
  })

  it('AC16 불러오는 중이면 글자 한 줄, 실패하면 오류와 다시 시도', async () => {
    const loading = await mountPath({ summary: null, loading: true })
    expect(loading.get('[role="status"]').text()).toBe('불러오는 중…')

    const failed = await mountPath({ summary: null, error: '서버 오류' })
    expect(failed.get('[role="alert"]').text()).toBe('서버 오류')
    await failed.get('[data-action="retry-today-panel"]').trigger('click')
    expect(failed.emitted('retry')).toHaveLength(1)
  })

  describe('NU-1e AC-E5 길 연출 (들어올 때 한 번)', () => {
    it('NU1e AC-E5 길이 화면에 들어오기 전에는 그리지 않고, 들어오면 선이 한 번 그려지고 빛 점이 한 번 지나간다', async () => {
      const observers = mockIntersectionObserver()
      const wrapper = await mountPath()

      const path = wrapper.get('[data-role="today-path"]')
      expect(path.get('[data-role="today-path-line"]').attributes('style')).toContain('scaleX(0)')
      expect(path.find('[data-role="today-glow"]').exists()).toBe(false)

      observers.find((o) => o.targets.has(path.element)).emit(true)
      await flushPromises()
      const line = path.get('[data-role="today-path-line"]')
      expect(line.attributes('aria-hidden')).toBe('true')
      expect(line.attributes('style')).toContain('vn-rail-fill')
      const glowStyle = path.get('[data-role="today-glow"]').attributes('style')
      expect(glowStyle).toContain('vn-glow-once')
      expect(glowStyle).not.toContain('infinite')
    })

    it('NU1e AC-E5 동작 줄이기면 길이 다 그려진 채로 보이고 빛 점이 없다', async () => {
      mockMatchMedia(REDUCED)
      const wrapper = await mountPath()

      const path = wrapper.get('[data-role="today-path"]')
      expect(path.get('[data-role="today-path-line"]').attributes('style')).toBeUndefined()
      expect(path.find('[data-role="today-glow"]').exists()).toBe(false)
    })
  })
})
