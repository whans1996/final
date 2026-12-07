import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import { createMemoryHistory, createRouter } from 'vue-router'
import ReviewPlanAddButton from '@/components/reviewplan/ReviewPlanAddButton.vue'
import * as reviewPlansApi from '@/api/reviewPlans'
import { routes } from '@/router'
import { useAuthStore } from '@/stores/auth'
import { apiError } from '@/views/__tests__/viewTestUtils'
import { todayInSeoul } from '@/utils/seoulDate'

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
    expect(reviewPlansApi.fetchTodayReview).not.toHaveBeenCalled()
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
    expect(message.text()).toBe('11월 21일 복습 계획에 추가했습니다. 복습 계획 보기')
    expect(message.find('[data-action="review-plans"]').attributes('href')).toBe('/review-plans')
  })

  it('AC11 실패(409)하면 서버 message를 버튼 옆에 보여 준다', async () => {
    reviewPlansApi.addReviewPlan.mockRejectedValue(
      apiError(409, { code: 'REVIEW_PLAN_409', message: '이미 복습 계획에 있는 카드입니다.' }),
    )
    const wrapper = await mountButton()

    await button(wrapper).trigger('click')
    await flushPromises()

    expect(wrapper.find('[data-message="review-plan-error"]').text()).toBe(
      '이미 복습 계획에 있는 카드입니다.',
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
  const dueItem = {
    plan: { id: 88, planDate: '2026-12-07', step: 2 },
    overdue: false,
    concept: { id: 12, name: 'JWT' },
    gradePreview: preview,
    prerequisites: [],
    myQuestions: [],
  }

  beforeEach(() => {
    vi.clearAllMocks()
  })

  it('WP-7 AC11 오늘·밀린 TODO가 있으면 "오늘 복습할 카드예요"와 날짜가 붙은 네 평가 버튼, 오늘 복습 링크를 보인다', async () => {
    reviewPlansApi.fetchTodayReview.mockResolvedValue({
      today: '2026-12-07',
      total: 1,
      items: [dueItem],
    })
    const wrapper = await mountButton()
    await flushPromises()

    const due = wrapper.find('[data-review-due]')
    expect(due.text()).toContain('오늘 복습할 카드예요')
    expect(due.find('[data-grade="GOOD"]').text()).toContain('12월 21일')
    expect(due.find('[data-action="today-review"]').attributes('href')).toBe('/review')
    expect(button(wrapper).exists()).toBe(false)
  })

  it('WP-7 AC11 평가하면 "12월 21일에 다시 볼게요"로 바뀐다', async () => {
    reviewPlansApi.fetchTodayReview.mockResolvedValue({
      today: '2026-12-07',
      total: 1,
      items: [dueItem],
    })
    reviewPlansApi.gradeReviewPlan.mockResolvedValue({
      plan: { id: 88, status: 'DONE', grade: 'GOOD' },
      nextPlan: { id: 99, planDate: '2026-12-21' },
    })
    const wrapper = await mountButton()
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
    reviewPlansApi.fetchTodayReview.mockResolvedValue({
      today: '2026-12-07',
      total: 1,
      items: [{ ...dueItem, concept: { id: 99, name: '다른 카드' } }],
    })
    const wrapper = await mountButton()
    await flushPromises()

    expect(wrapper.find('[data-review-due]').exists()).toBe(false)
    expect(button(wrapper).text()).toBe('복습에 추가')
  })
})

describe('ReviewPlanAddButton (WP-7b AC7 날짜 바꾸기)', () => {
  const planned = { learnedAt: null, nextPlanId: 40, nextPlanDate: '2026-12-10' }

  beforeEach(() => {
    vi.clearAllMocks()
    reviewPlansApi.fetchTodayReview.mockResolvedValue({ today: '2026-12-07', total: 0, items: [] })
  })

  it('WP-7b AC7 미래 TODO가 있으면 "복습에 추가" 대신 "12월 10일 복습 예정 · 날짜 바꾸기"를 보인다', async () => {
    const wrapper = await mountButton({ myLearning: planned })
    await flushPromises()

    expect(button(wrapper).exists()).toBe(false)
    expect(wrapper.find('[data-message="review-planned"]').text()).toContain('12월 10일 복습 예정')
    expect(wrapper.find('[data-action="change-plan-date"]').text()).toBe('날짜 바꾸기')
    expect(wrapper.find('input[type="date"]').exists()).toBe(false)
  })

  it('WP-7b AC7 날짜를 골라 저장하면 PATCH하고 새 날짜와 알림 문구를 보인다', async () => {
    reviewPlansApi.changePlanDate.mockResolvedValue({
      id: 40,
      planDate: '2026-12-12',
      status: 'TODO',
    })
    const wrapper = await mountButton({ myLearning: planned })
    await flushPromises()

    await wrapper.find('[data-action="change-plan-date"]').trigger('click')
    const input = wrapper.find('input[type="date"]')
    expect(input.element.value).toBe('2026-12-10')
    expect(input.attributes('aria-label')).toBe('새 복습 날짜')
    await input.setValue('2026-12-12')
    await wrapper.find('[data-action="save-plan-date"]').trigger('click')
    await flushPromises()

    expect(reviewPlansApi.changePlanDate).toHaveBeenCalledWith(40, '2026-12-12')
    expect(wrapper.find('input[type="date"]').exists()).toBe(false)
    expect(wrapper.find('[data-message="review-planned"]').text()).toContain('12월 12일 복습 예정')
    expect(wrapper.find('[data-message="plan-date-changed"]').text()).toBe('12월 12일로 옮겼어요.')
  })

  it('WP-7b AC7 취소하면 편집을 닫고, 실패하면 서버 message를 보인다', async () => {
    reviewPlansApi.changePlanDate.mockRejectedValue(
      apiError(409, { code: 'REVIEW_PLAN_409', message: '이미 복습 계획에 있는 카드입니다.' }),
    )
    const wrapper = await mountButton({ myLearning: planned })
    await flushPromises()

    await wrapper.find('[data-action="change-plan-date"]').trigger('click')
    await wrapper.find('[data-action="cancel-plan-date"]').trigger('click')
    expect(wrapper.find('input[type="date"]').exists()).toBe(false)

    await wrapper.find('[data-action="change-plan-date"]').trigger('click')
    await wrapper.find('input[type="date"]').setValue('2026-12-15')
    await wrapper.find('[data-action="save-plan-date"]').trigger('click')
    await flushPromises()

    expect(wrapper.find('[data-message="review-plan-error"]').text()).toBe(
      '이미 복습 계획에 있는 카드입니다.',
    )
    expect(wrapper.find('[data-message="review-planned"]').text()).toContain('12월 10일 복습 예정')
  })

  it('WP-7b AC7 날짜를 오늘로 옮기면 오늘 복습을 다시 읽어 평가 버튼으로 바뀐다 (Codex 리뷰)', async () => {
    const today = todayInSeoul()
    reviewPlansApi.changePlanDate.mockResolvedValue({ id: 40, planDate: today, status: 'TODO' })
    const wrapper = await mountButton({ myLearning: planned })
    await flushPromises()
    reviewPlansApi.fetchTodayReview.mockResolvedValue({
      today,
      total: 1,
      items: [
        {
          plan: { id: 40, planDate: today, status: 'TODO', step: 0 },
          overdue: false,
          concept: { id: 12, name: 'JWT' },
          gradePreview: { AGAIN: today, HARD: today, GOOD: today, EASY: today },
        },
      ],
    })

    await wrapper.find('[data-action="change-plan-date"]').trigger('click')
    await wrapper.find('input[type="date"]').setValue(today)
    await wrapper.find('[data-action="save-plan-date"]').trigger('click')
    await flushPromises()

    expect(reviewPlansApi.fetchTodayReview).toHaveBeenCalledTimes(2)
    expect(wrapper.find('[data-review-due]').exists()).toBe(true)
    expect(wrapper.find('[data-message="review-planned"]').exists()).toBe(false)
  })

  it('WP-7b AC7 오늘 복습할 카드면 평가 버튼이 먼저다', async () => {
    reviewPlansApi.fetchTodayReview.mockResolvedValue({
      today: '2026-12-07',
      total: 1,
      items: [
        {
          plan: { id: 40, planDate: '2026-12-07', status: 'TODO', step: 0 },
          overdue: false,
          concept: { id: 12, name: 'JWT' },
          gradePreview: {
            AGAIN: '2026-12-08',
            HARD: '2026-12-08',
            GOOD: '2026-12-10',
            EASY: '2026-12-14',
          },
        },
      ],
    })
    const wrapper = await mountButton({
      myLearning: { learnedAt: null, nextPlanId: 40, nextPlanDate: '2026-12-07' },
    })
    await flushPromises()

    expect(wrapper.find('[data-review-due]').exists()).toBe(true)
    expect(wrapper.find('[data-message="review-planned"]').exists()).toBe(false)
  })
})
