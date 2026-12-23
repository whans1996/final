import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import { createMemoryHistory, createRouter } from 'vue-router'
import ReviewHubView from '@/views/reviewplan/ReviewHubView.vue'
import * as reviewPlansApi from '@/api/reviewPlans'
import * as learningApi from '@/api/learning'
import * as quizzesApi from '@/api/quizzes'
import { routes } from '@/router'

vi.mock('@/api/reviewPlans')
vi.mock('@/api/learning')
vi.mock('@/api/quizzes')

// 복습 계획 탭은 API가 많아(챌린지·추천·NCS) 내용은 ReviewPlanView.spec이 보고, 여기서는 embedded로 품는지만 본다
const ReviewPlanStub = {
  name: 'ReviewPlanView',
  props: { embedded: Boolean },
  template: '<div data-stub="plans" :data-embedded="embedded"><h2>복습 계획</h2></div>',
}

let wrapper
async function open(path = '/review') {
  const pinia = createPinia()
  setActivePinia(pinia)
  const router = createRouter({ history: createMemoryHistory(), routes })
  await router.push(path)
  await router.isReady()
  wrapper = mount(ReviewHubView, {
    global: { plugins: [pinia, router], stubs: { ReviewPlanView: ReviewPlanStub } },
    attachTo: document.body,
  })
  await flushPromises()
  return { wrapper, router }
}

const tabs = () => wrapper.findAll('[role="tab"]')
const selected = () =>
  tabs()
    .find((t) => t.attributes('aria-selected') === 'true')
    ?.text()

beforeEach(() => {
  vi.mocked(reviewPlansApi.fetchTodayReview).mockResolvedValue({
    today: '2026-12-07',
    total: 0,
    items: [],
  })
  vi.mocked(learningApi.fetchLearningSummary).mockResolvedValue({ continueQuizzes: [] })
  vi.mocked(quizzesApi.fetchWrongNotes).mockResolvedValue({ totalCount: 0, groups: [] })
})

afterEach(() => {
  wrapper?.unmount()
  vi.clearAllMocks()
})

describe('ReviewHubView (NU-3 AC9)', () => {
  it('AC9 /review는 h1 "복습" 아래 탭 3개(오늘·복습 계획·오답 노트, AU-1 AC40)이고 기본은 오늘(쿼리 없음)이다', async () => {
    await open()

    expect(wrapper.get('h1').text()).toBe('복습')
    expect(wrapper.findAll('h1')).toHaveLength(1)
    expect(tabs().map((t) => t.text())).toEqual(['오늘', '복습 계획', '오답 노트'])
    expect(selected()).toBe('오늘')
    // 오늘 복습 내용이 h2로 들어온다 (탭 안이라 "복습 계획" 링크는 빠진다)
    expect(wrapper.get('[role="tabpanel"] h2').text()).toBe('오늘 복습')
    expect(wrapper.find('[data-action="review-plans"]').exists()).toBe(false)
    expect(reviewPlansApi.fetchTodayReview).toHaveBeenCalledTimes(1)
  })

  it('UX-8 AC45 h1 아래 안내는 한 줄 + 탭마다 한 점(3개)이다', async () => {
    await open()

    expect(wrapper.get('[data-lead]').text()).toContain('복습 계획')
    expect(wrapper.findAll('[data-points] li').map((li) => li.text().split(':')[0])).toEqual([
      '오늘',
      '복습 계획',
      '오답 노트',
    ])
  })

  it('AC9 ?tab=plans·?tab=wrong으로 열면 그 탭이고 내용을 embedded(h1 → h2)로 품는다', async () => {
    await open('/review?tab=plans')
    expect(selected()).toBe('복습 계획')
    expect(wrapper.get('[data-stub="plans"]').attributes('data-embedded')).toBe('true')
    wrapper.unmount()

    await open('/review?tab=wrong')
    expect(selected()).toBe('오답 노트')
    expect(wrapper.get('[role="tabpanel"] h2').text()).toBe('오답 노트')
    expect(quizzesApi.fetchWrongNotes).toHaveBeenCalledTimes(1)
    // 다른 탭 내용은 그리지 않는다 (오늘 복습을 부르지 않는다)
    expect(reviewPlansApi.fetchTodayReview).not.toHaveBeenCalled()
  })

  it('AC9 모르는 tab 값은 오늘 탭이다', async () => {
    await open('/review?tab=nope')
    expect(selected()).toBe('오늘')
  })

  it('AC9 탭을 바꾸면 주소 쿼리가 바뀌고 뒤로 가기로 이전 탭에 돌아온다', async () => {
    const { router } = await open('/review')

    await tabs()[2].trigger('mousedown', { button: 0 })
    await flushPromises()
    expect(router.currentRoute.value.fullPath).toBe('/review?tab=wrong')
    expect(selected()).toBe('오답 노트')

    await tabs()[1].trigger('mousedown', { button: 0 })
    await flushPromises()
    expect(router.currentRoute.value.fullPath).toBe('/review?tab=plans')

    router.back()
    await vi.waitFor(() => expect(router.currentRoute.value.fullPath).toBe('/review?tab=wrong'))
    await flushPromises()
    expect(selected()).toBe('오답 노트')

    await tabs()[0].trigger('mousedown', { button: 0 })
    await flushPromises()
    expect(router.currentRoute.value.fullPath).toBe('/review')
  })

  it('AC9 탭은 키보드 ←/→로 옮긴다', async () => {
    const { router } = await open('/review')
    tabs()[0].element.focus()

    await tabs()[0].trigger('keydown', { key: 'ArrowRight' })
    await flushPromises()
    expect(selected()).toBe('복습 계획')
    expect(router.currentRoute.value.query.tab).toBe('plans')

    await tabs()[1].trigger('keydown', { key: 'ArrowLeft' })
    await flushPromises()
    expect(selected()).toBe('오늘')
    expect(router.currentRoute.value.query.tab).toBeUndefined()
  })

  it('AC9 각 탭의 자기 쿼리는 그 탭에서만 쓴다: 계획의 기간(?from=&to=)은 지키고, 다른 탭으로 옮기면 지운다', async () => {
    const { router } = await open('/review?tab=plans&from=2026-12-04&to=2026-12-10')
    expect(selected()).toBe('복습 계획')
    expect(router.currentRoute.value.query).toMatchObject({ from: '2026-12-04', to: '2026-12-10' })

    await tabs()[2].trigger('mousedown', { button: 0 })
    await flushPromises()
    expect(router.currentRoute.value.query).toEqual({ tab: 'wrong' })
  })

  it('AC9 오늘 탭의 ?plan=(복습 계획 "평가하기")은 오늘 복습이 그대로 읽는다', async () => {
    const { router } = await open('/review?plan=5')
    expect(selected()).toBe('오늘')
    expect(router.currentRoute.value.query.plan).toBe('5')
    expect(reviewPlansApi.fetchTodayReview).toHaveBeenCalledTimes(1)
  })

  it('UX18 AC16 제목 옆에 개념 카드로 가는 링크가 있다', async () => {
    await open()
    const link = wrapper.get('[data-action="open-concepts"]')
    expect(link.text()).toBe('개념 카드')
    expect(link.attributes('href')).toBe('/concepts')
  })
})
