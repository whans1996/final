import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import { createMemoryHistory, createRouter } from 'vue-router'
import ReviewPlanAddButton from '@/components/reviewplan/ReviewPlanAddButton.vue'
import * as reviewPlansApi from '@/api/reviewPlans'
import { routes } from '@/router'
import { useAuthStore } from '@/stores/auth'
import { apiError } from '@/views/__tests__/viewTestUtils'
import { addDays, todayInSeoul } from '@/utils/seoulDate'

const TODAY = todayInSeoul()
const TOMORROW = addDays(TODAY, 1)
/** planDateLabel과 같은 "12월 21일" 꼴 */
const label = (date) => `${Number(date.slice(5, 7))}월 ${Number(date.slice(8, 10))}일`

vi.mock('@/api/reviewPlans')

async function mountButton({ loggedIn = true, myLearning = null } = {}) {
  const pinia = createPinia()
  setActivePinia(pinia)
  if (loggedIn) {
    useAuthStore().setSession({
      accessToken: 'access-1',
      user: { id: 1, nickname: '코딩초보', level: 'JUNIOR', role: 'USER' },
    })
  }
  const router = createRouter({ history: createMemoryHistory(), routes })
  await router.push('/concepts/12')
  await router.isReady()
  return mount(ReviewPlanAddButton, {
    props: { conceptId: 12, myLearning },
    global: { plugins: [pinia, router] },
  })
}

const button = (wrapper) => wrapper.find('[data-action="add-review-plan"]')

describe('ReviewPlanAddButton (F-15 AC11)', () => {
  beforeEach(() => {
    vi.clearAllMocks()
  })

  it('WP-7b AC30 비로그인이면 "복습에 추가"가 로그인 화면(돌아올 주소 = 이 카드)으로 가고 안내 문구가 있다', async () => {
    const wrapper = await mountButton({ loggedIn: false })

    const login = wrapper.find('[data-action="login-to-review"]')
    expect(login.text()).toBe('복습에 추가')
    expect(login.attributes('href')).toBe('/login?redirect=/concepts/12')
    expect(wrapper.find('[data-message="login-to-review"]').text()).toBe(
      '로그인하면 복습 날짜를 잡아 드려요.',
    )
    expect(button(wrapper).exists()).toBe(false)
    expect(reviewPlansApi.fetchGradePreview).not.toHaveBeenCalled()
  })

  it('AC11 누르면 planDate 없이 추가하고, 요청 중 버튼을 끄며, 성공 문구와 링크를 보여 준다', async () => {
    let resolve
    reviewPlansApi.addReviewPlan.mockReturnValue(new Promise((r) => (resolve = r)))
    const wrapper = await mountButton()

    expect(button(wrapper).text()).toBe('복습에 추가')
    await button(wrapper).trigger('click')

    expect(reviewPlansApi.addReviewPlan).toHaveBeenCalledWith({ conceptId: 12 })
    expect(button(wrapper).attributes('disabled')).toBeDefined()

    resolve({ id: 40, planDate: '2026-11-21', status: 'TODO', reason: 'MANUAL' })
    await flushPromises()

    expect(button(wrapper).attributes('disabled')).toBeUndefined()
    const message = wrapper.find('[data-message="review-plan-added"]')
    expect(message.text()).toBe('11월 21일 복습 계획에 추가했어요. 복습 계획 보기')
    expect(message.find('[data-action="review-plans"]').attributes('href')).toBe(
      '/review?tab=plans',
    )
  })

  it('AC11 실패(409)하면 서버 message를 버튼 옆에 보여 준다', async () => {
    reviewPlansApi.addReviewPlan.mockRejectedValue(
      apiError(409, { code: 'REVIEW_PLAN_409', message: '이미 복습 계획에 있는 카드예요.' }),
    )
    const wrapper = await mountButton()

    await button(wrapper).trigger('click')
    await flushPromises()

    expect(wrapper.find('[data-message="review-plan-error"]').text()).toBe(
      '이미 복습 계획에 있는 카드예요.',
    )
    expect(wrapper.find('[data-message="review-plan-added"]').exists()).toBe(false)
    expect(button(wrapper).attributes('disabled')).toBeUndefined()
  })
})

describe('ReviewPlanAddButton (WP-7 AC11)', () => {
  const preview = {
    AGAIN: '2026-12-08',
    HARD: '2026-12-14',
    GOOD: '2026-12-21',
    EASY: '2027-01-06',
  }
  const dueLearning = { learnedAt: null, nextPlanId: 88, nextPlanDate: TODAY }
  const previewResponse = { planId: 88, step: 2, targetDate: null, dates: preview }

  beforeEach(() => {
    vi.clearAllMocks()
  })

  it('WP-7 AC11 오늘·밀린 TODO가 있으면 "오늘 복습할 카드예요"와 날짜가 붙은 네 평가 버튼, 오늘 복습 링크를 보인다', async () => {
    reviewPlansApi.fetchGradePreview.mockResolvedValue(previewResponse)
    const wrapper = await mountButton({ myLearning: dueLearning })
    await flushPromises()

    const due = wrapper.find('[data-review-due]')
    expect(due.text()).toContain('오늘 복습할 카드예요')
    expect(due.find('[data-grade="GOOD"]').text()).toContain('12월 21일')
    expect(due.find('[data-action="today-review"]').attributes('href')).toBe('/review')
    expect(button(wrapper).exists()).toBe(false)
    // 이슈403: 오늘 복습 전체를 받지 않고 그 계획의 미리보기만 읽는다
    expect(reviewPlansApi.fetchGradePreview).toHaveBeenCalledWith(88)
    expect(reviewPlansApi.fetchTodayReview).not.toHaveBeenCalled()
  })

  it('이슈403 밀린 계획(어제)도 오늘 복습이고, 미리보기를 못 읽으면 "복습 예정"으로 둔다', async () => {
    reviewPlansApi.fetchGradePreview.mockRejectedValue(apiError(404, { code: 'REVIEW_PLAN_404' }))
    const overdue = { ...dueLearning, nextPlanDate: addDays(TODAY, -1) }
    const wrapper = await mountButton({ myLearning: overdue })
    await flushPromises()

    expect(reviewPlansApi.fetchGradePreview).toHaveBeenCalledWith(88)
    expect(wrapper.find('[data-review-due]').exists()).toBe(false)
    expect(wrapper.find('[data-message="review-planned"]').exists()).toBe(true)
  })

  it('WP-7 AC11 평가하면 "12월 21일에 다시 볼게요"로 바뀐다', async () => {
    reviewPlansApi.fetchGradePreview.mockResolvedValue(previewResponse)
    reviewPlansApi.gradeReviewPlan.mockResolvedValue({
      plan: { id: 88, status: 'DONE', grade: 'GOOD' },
      nextPlan: { id: 99, planDate: '2026-12-21' },
    })
    const wrapper = await mountButton({ myLearning: dueLearning })
    await flushPromises()

    await wrapper.find('[data-grade="GOOD"]').trigger('click')
    await flushPromises()

    expect(reviewPlansApi.gradeReviewPlan).toHaveBeenCalledWith(88, 'GOOD')
    expect(wrapper.find('[data-message="review-graded"]').text()).toContain(
      '12월 21일에 다시 볼게요',
    )
    expect(wrapper.find('[data-review-due]').exists()).toBe(false)
  })

  it('WP-7 AC11 그 카드의 오늘 복습이 없으면 지금처럼 "복습에 추가"다', async () => {
    const wrapper = await mountButton()
    await flushPromises()

    expect(wrapper.find('[data-review-due]').exists()).toBe(false)
    expect(button(wrapper).text()).toBe('복습에 추가')
    expect(reviewPlansApi.fetchGradePreview).not.toHaveBeenCalled()
  })
})

describe('ReviewPlanAddButton (WP-7b AC7 날짜 바꾸기)', () => {
  const FUTURE = addDays(TODAY, 3)
  const MOVED = addDays(TODAY, 5)
  const planned = { learnedAt: null, nextPlanId: 40, nextPlanDate: FUTURE }

  beforeEach(() => {
    vi.clearAllMocks()
  })

  it('WP-7b AC7 미래 TODO가 있으면 "복습에 추가" 대신 "12월 10일 복습 예정 · 날짜 바꾸기"를 보인다', async () => {
    const wrapper = await mountButton({ myLearning: planned })
    await flushPromises()

    expect(button(wrapper).exists()).toBe(false)
    expect(wrapper.find('[data-message="review-planned"]').text()).toContain(
      `${label(FUTURE)} 복습 예정`,
    )
    expect(wrapper.find('[data-action="change-plan-date"]').text()).toBe('날짜 바꾸기')
    expect(reviewPlansApi.fetchGradePreview).not.toHaveBeenCalled()
    expect(wrapper.find('input[type="date"]').exists()).toBe(false)
  })

  it('WP-7b AC7 날짜를 골라 저장하면 PATCH하고 새 날짜와 알림 문구를 보인다', async () => {
    reviewPlansApi.changePlanDate.mockResolvedValue({
      id: 40,
      planDate: MOVED,
      status: 'TODO',
    })
    const wrapper = await mountButton({ myLearning: planned })
    await flushPromises()

    await wrapper.find('[data-action="change-plan-date"]').trigger('click')
    const input = wrapper.find('input[type="date"]')
    expect(input.element.value).toBe(FUTURE)
    expect(input.attributes('aria-label')).toBe('새 복습 날짜')
    await input.setValue(MOVED)
    await wrapper.find('[data-action="save-plan-date"]').trigger('click')
    await flushPromises()

    expect(reviewPlansApi.changePlanDate).toHaveBeenCalledWith(40, MOVED)
    expect(wrapper.find('input[type="date"]').exists()).toBe(false)
    expect(wrapper.find('[data-message="review-planned"]').text()).toContain(
      `${label(MOVED)} 복습 예정`,
    )
    expect(wrapper.find('[data-message="plan-date-changed"]').text()).toBe(
      `${label(MOVED)}로 옮겼어요.`,
    )
  })

  it('WP-7b AC7 취소하면 편집을 닫고, 실패하면 서버 message를 보인다', async () => {
    reviewPlansApi.changePlanDate.mockRejectedValue(
      apiError(409, { code: 'REVIEW_PLAN_409', message: '이미 복습 계획에 있는 카드예요.' }),
    )
    const wrapper = await mountButton({ myLearning: planned })
    await flushPromises()

    await wrapper.find('[data-action="change-plan-date"]').trigger('click')
    await wrapper.find('[data-action="cancel-plan-date"]').trigger('click')
    expect(wrapper.find('input[type="date"]').exists()).toBe(false)

    await wrapper.find('[data-action="change-plan-date"]').trigger('click')
    await wrapper.find('input[type="date"]').setValue(MOVED)
    await wrapper.find('[data-action="save-plan-date"]').trigger('click')
    await flushPromises()

    expect(wrapper.find('[data-message="review-plan-error"]').text()).toBe(
      '이미 복습 계획에 있는 카드예요.',
    )
    expect(wrapper.find('[data-message="review-planned"]').text()).toContain(
      `${label(FUTURE)} 복습 예정`,
    )
  })

  it('WP-7b AC7 날짜를 오늘로 옮기면 평가 미리보기를 읽어 평가 버튼으로 바뀐다 (Codex 리뷰)', async () => {
    const today = TODAY
    reviewPlansApi.changePlanDate.mockResolvedValue({ id: 40, planDate: today, status: 'TODO' })
    const wrapper = await mountButton({ myLearning: planned })
    await flushPromises()
    reviewPlansApi.fetchGradePreview.mockResolvedValue({
      planId: 40,
      step: 0,
      targetDate: null,
      dates: { AGAIN: TOMORROW, HARD: TOMORROW, GOOD: TOMORROW, EASY: TOMORROW },
    })

    await wrapper.find('[data-action="change-plan-date"]').trigger('click')
    await wrapper.find('input[type="date"]').setValue(today)
    await wrapper.find('[data-action="save-plan-date"]').trigger('click')
    await flushPromises()

    expect(reviewPlansApi.fetchGradePreview).toHaveBeenCalledWith(40)
    expect(wrapper.find('[data-review-due]').exists()).toBe(true)
    expect(wrapper.find('[data-message="review-planned"]').exists()).toBe(false)
  })

  it('WP-7b AC7 오늘 복습할 카드면 평가 버튼이 먼저다', async () => {
    reviewPlansApi.fetchGradePreview.mockResolvedValue({
      planId: 40,
      step: 0,
      targetDate: null,
      dates: { AGAIN: TOMORROW, HARD: TOMORROW, GOOD: TOMORROW, EASY: TOMORROW },
    })
    const wrapper = await mountButton({
      myLearning: { learnedAt: null, nextPlanId: 40, nextPlanDate: TODAY },
    })
    await flushPromises()

    expect(wrapper.find('[data-review-due]').exists()).toBe(true)
    expect(wrapper.find('[data-message="review-planned"]').exists()).toBe(false)
  })
})

// NU-1f AC-F5: 시연 장면 4(scripts/lib/demo/scenes.mjs)가 쓰는 선택자가 세 상태(계획 없음·계획 있음·오늘 복습)에서 그대로다
describe('ReviewPlanAddButton (NU-1f AC-F5 장면 4 선택자)', () => {
  beforeEach(() => {
    vi.clearAllMocks()
  })

  it('NU1f AC-F5 추가 → 날짜 바꾸기 → 오늘 복습 평가까지 장면 4 선택자가 같다', async () => {
    // 계획 없음: [data-action=add-review-plan] → [data-message=review-plan-added]
    reviewPlansApi.addReviewPlan.mockResolvedValue({ id: 40, planDate: TOMORROW })
    const none = await mountButton()
    await none.get('[data-action=add-review-plan]').trigger('click')
    await flushPromises()
    expect(none.find('[data-message=review-plan-added]').exists()).toBe(true)

    // 계획 있음: [data-review-planned] [data-action=change-plan-date] → input[data-role=plan-date] → [data-action=save-plan-date]
    reviewPlansApi.changePlanDate.mockResolvedValue({ id: 40, planDate: TODAY })
    reviewPlansApi.fetchGradePreview.mockResolvedValue({
      planId: 40,
      step: 0,
      targetDate: null,
      dates: { AGAIN: TOMORROW, HARD: TOMORROW, GOOD: TOMORROW, EASY: TOMORROW },
    })
    const planned = await mountButton({
      myLearning: { learnedAt: null, nextPlanId: 40, nextPlanDate: addDays(TODAY, 3) },
    })
    await flushPromises()
    expect(planned.find('[data-review-planned]').exists()).toBe(true)
    await planned.get('[data-action=change-plan-date]').trigger('click')
    await planned.get('input[data-role=plan-date]').setValue(TODAY)
    await planned.get('[data-action=save-plan-date]').trigger('click')
    await flushPromises()

    // 오늘 복습: [data-review-due] role=group "복습 평가" button[data-grade] 글자에 다음 날짜
    expect(planned.find('[data-review-due]').exists()).toBe(true)
    const group = planned.get('[role="group"][aria-label="복습 평가"]')
    for (const grade of ['AGAIN', 'HARD', 'GOOD', 'EASY']) {
      expect(group.get(`button[data-grade=${grade}]`).text()).toMatch(/\d/)
    }
  })
})
