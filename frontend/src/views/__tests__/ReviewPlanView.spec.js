import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises } from '@vue/test-utils'
import ReviewPlanView from '@/views/reviewplan/ReviewPlanView.vue'
import ReviewPlanItem from '@/components/reviewplan/ReviewPlanItem.vue'
import ChallengeProgressNotice from '@/components/challenge/ChallengeProgressNotice.vue'
import NcsPlanAdder from '@/components/reviewplan/NcsPlanAdder.vue'
import * as reviewPlansApi from '@/api/reviewPlans'
import * as recommendationsApi from '@/api/recommendations'
import * as challengesApi from '@/api/challenges'
import * as ncsApi from '@/api/ncsUnits'
import { myChallenge, page } from '@/components/challenge/__tests__/fixtures'
import { recommendation } from '@/components/recommendation/__tests__/fixtures'
import { apiError, deferred, mountAt } from './viewTestUtils'
import { PEN_MS } from '@/components/motion/RedPen.vue'

vi.mock('@/api/reviewPlans')
vi.mock('@/api/recommendations')
vi.mock('@/api/challenges')
vi.mock('@/api/ncsUnits')

function concept(id, name) {
  return {
    id,
    name,
    category: 'spring',
    difficulty: 'JUNIOR',
    summary: `${name} 요약`,
    avgRating: 4,
    wishCount: 1,
  }
}

function plan(id, planDate, partial = {}) {
  return {
    id,
    planDate,
    status: 'TODO',
    reason: 'WRONG',
    doneAt: null,
    doneVia: null,
    quizRequired: false,
    concept: concept(100 + id, `카드${id}`),
    ...partial,
  }
}

function response(partial = {}) {
  return {
    today: '2026-11-20',
    from: '2026-11-20',
    to: '2026-11-26',
    overdue: [plan(1, '2026-11-18'), plan(2, '2026-11-19', { reason: 'WISH' })],
    items: [
      plan(3, '2026-11-20', {
        status: 'DONE',
        reason: 'MANUAL',
        doneAt: '2026-11-20T09:00:00+09:00',
        doneVia: 'CHECK',
      }),
      plan(4, '2026-11-20', { reason: 'WISH' }),
      plan(5, '2026-11-22'),
    ],
    ...partial,
  }
}

/** 평가 응답 (WP-7 AC31: 오늘·밀린 TODO의 체크는 알았음 평가) */
const graded = (updated, nextPlan = null) => ({ plan: updated, nextPlan })

async function mountView() {
  const mounted = await mountAt(ReviewPlanView, '/review-plans')
  await flushPromises()
  return mounted
}

const item = (wrapper, id) => wrapper.find(`[data-plan-id="${id}"]`)
/** 항목이 완료(DONE)로 흐리게 보이는지: 상태 속성과 카드 흐림을 함께 본다 */
const isDimmedDone = (wrapper, id) =>
  item(wrapper, id).attributes('data-status') === 'DONE' &&
  item(wrapper, id).get('[data-role="plan-card"]').classes().includes('opacity-55')

describe('ReviewPlanView (F-15 SC-11)', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    recommendationsApi.fetchRecommendations.mockResolvedValue({ items: [] })
  })

  it('AC9 제목·기간·이동 버튼, 밀린 복습 개수, 날짜 머리글(오늘)과 배지를 보여 준다', async () => {
    reviewPlansApi.fetchReviewPlans.mockResolvedValue(response())
    const { wrapper } = await mountView()

    expect(reviewPlansApi.fetchReviewPlans).toHaveBeenCalledWith(undefined)
    expect(wrapper.find('h1').text()).toBe('복습 계획')
    expect(wrapper.find('[data-message="period"]').text()).toBe('11월 20일 ~ 11월 26일')
    expect(wrapper.find('[data-action="prev"]').text()).toBe('이전 7일')
    expect(wrapper.find('[data-action="today"]').text()).toBe('오늘')
    // L-1b AC13: 오답 노트 링크
    // NU-3 AC10: 앱 안 링크는 새 주소(복습 한 화면의 틀린 문항 탭)를 직접 가리킨다
    expect(wrapper.find('[data-action="wrong-notes"]').attributes('href')).toBe('/review?tab=wrong')
    expect(wrapper.find('[data-action="next"]').text()).toBe('다음 7일')
    // UX-5 금지 목록: 같은 크기 이전·다음 버튼 대신 검정 "다음" 하나 + 밑줄 글자 "이전"·"오늘"
    expect(wrapper.find('[data-action="prev"]').classes()).toContain('underline')
    expect(wrapper.find('[data-action="today"]').classes()).toContain('underline')
    expect(wrapper.find('[data-action="next"]').classes()).not.toContain('underline')

    const overdue = wrapper.find('[data-section="overdue"]')
    expect(overdue.find('h2').text()).toBe('밀린 복습 2개')
    expect(overdue.findAll('[data-plan-id]').map((w) => w.attributes('data-plan-id'))).toEqual([
      '1',
      '2',
    ])

    const days = wrapper.findAll('[data-date]')
    expect(days.map((d) => d.find('h2').text())).toEqual([
      '11월 20일 (금) · 오늘',
      '11월 22일 (일)',
    ])
    expect(days[0].findAll('[data-plan-id]')).toHaveLength(2)
    expect(item(wrapper, 3).find('[data-reason]').text()).toBe('직접')
    expect(item(wrapper, 4).find('[data-reason]').text()).toBe('찜')
    expect(item(wrapper, 5).find('[data-reason]').text()).toBe('오답')
    expect(item(wrapper, 5).find('[data-concept-id]').attributes('href')).toBe('/concepts/105')
    expect(item(wrapper, 5).find('[data-action="remove"]').text()).toBe('삭제')
  })

  it('AC9 DONE 항목은 흐리게(done) 보이고 체크되어 있다', async () => {
    reviewPlansApi.fetchReviewPlans.mockResolvedValue(response())
    const { wrapper } = await mountView()

    expect(isDimmedDone(wrapper, 3)).toBe(true)
    expect(item(wrapper, 3).find('input[type="checkbox"]').element.checked).toBe(true)
    expect(isDimmedDone(wrapper, 4)).toBe(false)
    expect(item(wrapper, 4).find('input[type="checkbox"]').element.checked).toBe(false)
  })

  it('AC9 다음·이전 7일은 응답의 from 기준으로, 오늘은 기간 없이 다시 부른다', async () => {
    reviewPlansApi.fetchReviewPlans.mockResolvedValue(response())
    const { wrapper } = await mountView()

    reviewPlansApi.fetchReviewPlans.mockResolvedValue(
      response({ from: '2026-11-27', to: '2026-12-03', items: [] }),
    )
    await wrapper.find('[data-action="next"]').trigger('click')
    await flushPromises()
    expect(reviewPlansApi.fetchReviewPlans).toHaveBeenLastCalledWith({
      from: '2026-11-27',
      to: '2026-12-03',
    })
    expect(wrapper.find('[data-message="period"]').text()).toBe('11월 27일 ~ 12월 3일')
    // 기간이 오늘부터가 아니면 밀린 복습을 숨긴다
    expect(wrapper.find('[data-section="overdue"]').exists()).toBe(false)

    await wrapper.find('[data-action="prev"]').trigger('click')
    await flushPromises()
    expect(reviewPlansApi.fetchReviewPlans).toHaveBeenLastCalledWith({
      from: '2026-11-20',
      to: '2026-11-26',
    })

    await wrapper.find('[data-action="today"]').trigger('click')
    await flushPromises()
    expect(reviewPlansApi.fetchReviewPlans).toHaveBeenLastCalledWith(undefined)
  })

  it('UC-5 AC17 기간을 옮기면 주소에 from·to가 남고, 그 주소로 열면 그 기간을 부른다. 오늘이면 지운다', async () => {
    reviewPlansApi.fetchReviewPlans.mockResolvedValue(response())
    const { wrapper, router } = await mountView()
    reviewPlansApi.fetchReviewPlans.mockResolvedValue(
      response({ from: '2026-11-27', to: '2026-12-03', items: [] }),
    )
    await wrapper.find('[data-action="next"]').trigger('click')
    await flushPromises()
    expect(router.currentRoute.value.query).toMatchObject({ from: '2026-11-27', to: '2026-12-03' })

    await wrapper.find('[data-action="today"]').trigger('click')
    await flushPromises()
    expect(router.currentRoute.value.query.from).toBeUndefined()
    wrapper.unmount()

    reviewPlansApi.fetchReviewPlans.mockClear()
    await mountAt(ReviewPlanView, '/review-plans?from=2026-12-04&to=2026-12-10')
    await flushPromises()
    expect(reviewPlansApi.fetchReviewPlans).toHaveBeenCalledWith({
      from: '2026-12-04',
      to: '2026-12-10',
    })
  })

  it('UC-5 AC17 같은 화면에서 주소의 기간만 바뀌면(사이드바·뒤로 가기) 그 기간을 다시 부른다 (PR #501 Codex)', async () => {
    reviewPlansApi.fetchReviewPlans.mockResolvedValue(response())
    const { wrapper, router } = await mountAt(
      ReviewPlanView,
      '/review-plans?from=2026-12-04&to=2026-12-10',
    )
    await flushPromises()
    reviewPlansApi.fetchReviewPlans.mockClear()
    await router.push('/review-plans')
    await flushPromises()
    expect(reviewPlansApi.fetchReviewPlans).toHaveBeenCalledTimes(1)
    expect(reviewPlansApi.fetchReviewPlans).toHaveBeenCalledWith(undefined)
    wrapper.unmount()
  })

  it('UC-5 AC17 되돌리기를 기다리는 삭제는 페이지를 닫을 때(pagehide) keepalive로 보낸다', async () => {
    reviewPlansApi.fetchReviewPlans.mockResolvedValue(response())
    reviewPlansApi.deleteReviewPlan.mockResolvedValue(undefined)
    const { wrapper } = await mountView()
    await item(wrapper, 4).find('[data-action="remove"]').trigger('click')
    window.dispatchEvent(new Event('pagehide'))
    expect(reviewPlansApi.deleteReviewPlan).toHaveBeenCalledWith(4, { keepalive: true })
    // 캐시에서 다시 보이면(PR #499 Codex) 되돌리기 줄 없이 지운 상태이고 목록을 다시 부른다
    await flushPromises()
    expect(item(wrapper, 4).exists()).toBe(false)
    const calls = reviewPlansApi.fetchReviewPlans.mock.calls.length
    const restored = new Event('pageshow')
    Object.defineProperty(restored, 'persisted', { value: true })
    window.dispatchEvent(restored)
    await flushPromises()
    expect(reviewPlansApi.fetchReviewPlans.mock.calls.length).toBeGreaterThan(calls)
    wrapper.unmount()
  })

  it('AC9 밀린 복습이 비면 그 절을 숨긴다', async () => {
    reviewPlansApi.fetchReviewPlans.mockResolvedValue(response({ overdue: [] }))
    const { wrapper } = await mountView()

    expect(wrapper.find('[data-section="overdue"]').exists()).toBe(false)
    expect(wrapper.findAll('[data-date]')).toHaveLength(2)
  })

  it('AC9 밀린 복습과 기간 안에 항목이 없으면 빈 상태와 개념 카드 링크를 보여 준다', async () => {
    reviewPlansApi.fetchReviewPlans.mockResolvedValue(response({ overdue: [], items: [] }))
    const { wrapper } = await mountView()

    expect(wrapper.text()).toContain('이 기간에 복습할 카드가 없어요.')
    expect(wrapper.find('[data-action="browse-concepts"]').attributes('href')).toBe('/concepts')
  })

  it('AC9 조회 중에는 "불러오는 중…", 실패하면 서버 message와 다시 시도', async () => {
    let reject
    reviewPlansApi.fetchReviewPlans.mockReturnValue(new Promise((_, r) => (reject = r)))
    const { wrapper } = await mountAt(ReviewPlanView, '/review-plans')

    expect(wrapper.text()).toContain('불러오는 중…')

    reject(apiError(500, { code: 'COMMON_500', message: '서버에서 오류가 발생했습니다.' }))
    await flushPromises()
    expect(wrapper.find('[role="alert"]').text()).toBe('서버에서 오류가 발생했습니다.')

    reviewPlansApi.fetchReviewPlans.mockResolvedValue(response())
    await wrapper.find('[data-action="retry-load"]').trigger('click')
    await flushPromises()
    expect(wrapper.find('[role="alert"]').exists()).toBe(false)
    expect(wrapper.findAll('[data-plan-id]')).toHaveLength(5)
  })

  it('AC9 기간 이동이 실패하면 다시 시도는 실패한 그 기간을 다시 부른다', async () => {
    reviewPlansApi.fetchReviewPlans.mockResolvedValue(response())
    const { wrapper } = await mountView()

    reviewPlansApi.fetchReviewPlans.mockRejectedValue(
      apiError(500, { code: 'COMMON_500', message: '서버에서 오류가 발생했습니다.' }),
    )
    await wrapper.find('[data-action="next"]').trigger('click')
    await flushPromises()
    expect(wrapper.find('[role="alert"]').exists()).toBe(true)

    reviewPlansApi.fetchReviewPlans.mockResolvedValue(
      response({ from: '2026-11-27', to: '2026-12-03', items: [] }),
    )
    await wrapper.find('[data-action="retry-load"]').trigger('click')
    await flushPromises()
    expect(reviewPlansApi.fetchReviewPlans).toHaveBeenLastCalledWith({
      from: '2026-11-27',
      to: '2026-12-03',
    })
  })

  it('AC10 체크하면 요청 중 끄고, 성공하면 응답으로 바꾸며 밀린 복습에서 빼고 개수를 줄인다', async () => {
    reviewPlansApi.fetchReviewPlans.mockResolvedValue(response())
    const { wrapper } = await mountView()
    let resolve
    reviewPlansApi.gradeReviewPlan.mockReturnValue(new Promise((r) => (resolve = r)))

    await item(wrapper, 1).find('input[type="checkbox"]').setValue(true)

    expect(reviewPlansApi.gradeReviewPlan).toHaveBeenCalledWith(1, 'GOOD')
    expect(item(wrapper, 1).find('input[type="checkbox"]').attributes('disabled')).toBeDefined()
    expect(item(wrapper, 1).find('[data-action="remove"]').attributes('disabled')).toBeDefined()

    vi.useFakeTimers({ toFake: ['setTimeout', 'clearTimeout'] })
    try {
      resolve(
        graded(plan(1, '2026-11-18', { status: 'DONE', doneAt: '2026-11-20T10:00:00+09:00' })),
      )
      await flushPromises()
      expect(wrapper.find('[data-section="overdue"] h2').text()).toBe('밀린 복습 1개')

      // U-1c AC7·NU-1f AC-F3: ○를 다 그릴 때까지 남겼다가 뺀다
      vi.advanceTimersByTime(PEN_MS.circle)
      await flushPromises()
      expect(item(wrapper, 1).exists()).toBe(false)
      expect(wrapper.find('[data-section="overdue"] h2').text()).toBe('밀린 복습 1개')
    } finally {
      vi.useRealTimers()
    }
  })

  it('#211 완료를 체크하면 진행 중인 복습 챌린지 달성도를 보여 주고, 체크할 때마다 다시 부른다', async () => {
    reviewPlansApi.fetchReviewPlans.mockResolvedValue(response())
    challengesApi.fetchMyChallenges.mockResolvedValue(
      page([myChallenge(2, { goalType: 'REVIEW_COUNT', goalValue: 5, progress: 1 })]),
    )
    const { wrapper } = await mountView()
    expect(challengesApi.fetchMyChallenges).not.toHaveBeenCalled()

    reviewPlansApi.gradeReviewPlan.mockResolvedValue(
      graded(
        plan(4, '2026-11-20', {
          reason: 'WISH',
          status: 'DONE',
          doneAt: '2026-11-20T10:00:00+09:00',
        }),
      ),
    )
    await item(wrapper, 4).find('input[type="checkbox"]').setValue(true)
    await flushPromises()
    expect(wrapper.find('[data-challenge-id="2"]').text()).toContain('1 / 5회')

    challengesApi.fetchMyChallenges.mockResolvedValue(
      page([myChallenge(2, { goalType: 'REVIEW_COUNT', goalValue: 5, progress: 2 })]),
    )
    reviewPlansApi.updateReviewPlanStatus.mockResolvedValue(
      plan(5, '2026-11-22', { status: 'DONE', doneAt: '2026-11-20T10:05:00+09:00' }),
    )
    await item(wrapper, 5).find('input[type="checkbox"]').setValue(true)
    await flushPromises()

    expect(challengesApi.fetchMyChallenges).toHaveBeenCalledTimes(2)
    expect(wrapper.find('[data-challenge-id="2"]').text()).toContain('2 / 5회')
  })

  it('#211 DONE 계획을 지우면 달성도를 다시 부르고, TODO 계획을 지우면 부르지 않는다', async () => {
    reviewPlansApi.fetchReviewPlans.mockResolvedValue(response())
    reviewPlansApi.deleteReviewPlan.mockResolvedValue(undefined)
    challengesApi.fetchMyChallenges.mockResolvedValue(
      page([myChallenge(2, { goalType: 'REVIEW_COUNT', goalValue: 5, progress: 1 })]),
    )
    const { wrapper } = await mountView()
    vi.useFakeTimers({ toFake: ['setTimeout', 'clearTimeout'] })
    try {
      await item(wrapper, 4).find('[data-action="remove"]').trigger('click')
      vi.advanceTimersByTime(5000)
      await flushPromises()
      expect(challengesApi.fetchMyChallenges).not.toHaveBeenCalled()

      await item(wrapper, 3).find('[data-action="remove"]').trigger('click')
      vi.advanceTimersByTime(5000)
      await flushPromises()
    } finally {
      vi.useRealTimers()
    }
    await flushPromises()
    expect(challengesApi.fetchMyChallenges).toHaveBeenCalledTimes(1)
    const notice = wrapper.find('[data-section="challenge-progress"]')
    expect(notice.attributes('role')).toBe('status')
    // 목록을 밀지 않게 복습 목록 뒤에 둔다
    const sections = wrapper.findAll('section.day, [data-section="challenge-progress"]')
    expect(sections.at(-1).attributes('data-section')).toBe('challenge-progress')
  })

  it('#211 체크가 실패하면 챌린지 달성도를 부르지 않는다', async () => {
    reviewPlansApi.fetchReviewPlans.mockResolvedValue(response())
    reviewPlansApi.gradeReviewPlan.mockRejectedValue(apiError(500, { message: '오류' }))
    const { wrapper } = await mountView()

    await item(wrapper, 4).find('input[type="checkbox"]').setValue(true)
    await flushPromises()

    expect(challengesApi.fetchMyChallenges).not.toHaveBeenCalled()
  })

  it('AC10 기간 안의 DONE을 풀면 TODO로 바뀐다', async () => {
    reviewPlansApi.fetchReviewPlans.mockResolvedValue(response())
    const { wrapper } = await mountView()
    reviewPlansApi.updateReviewPlanStatus.mockResolvedValue(
      plan(3, '2026-11-20', { reason: 'MANUAL' }),
    )

    await item(wrapper, 3).find('input[type="checkbox"]').setValue(false)
    await flushPromises()

    expect(reviewPlansApi.updateReviewPlanStatus).toHaveBeenCalledWith(3, 'TODO')
    expect(isDimmedDone(wrapper, 3)).toBe(false)
    expect(item(wrapper, 3).find('input[type="checkbox"]').element.checked).toBe(false)
  })

  it('AC10 체크가 실패하면 체크를 되돌리고 서버 message를 항목 아래에 보여 준다', async () => {
    reviewPlansApi.fetchReviewPlans.mockResolvedValue(response())
    const { wrapper } = await mountView()
    reviewPlansApi.gradeReviewPlan.mockRejectedValue(
      apiError(409, { code: 'REVIEW_PLAN_002', message: '이미 평가한 복습입니다.' }),
    )

    await item(wrapper, 4).find('input[type="checkbox"]').setValue(true)
    await flushPromises()

    expect(item(wrapper, 4).find('input[type="checkbox"]').element.checked).toBe(false)
    expect(item(wrapper, 4).find('input[type="checkbox"]').attributes('disabled')).toBeUndefined()
    expect(item(wrapper, 4).find('[data-message="item-error"]').text()).toBe(
      '이미 평가한 복습입니다.',
    )
  })

  it('AC10 삭제하면 대화상자 없이 (WP-7b AC31 되돌리기 5초 뒤) 지우고 목록에서 뺀다', async () => {
    reviewPlansApi.fetchReviewPlans.mockResolvedValue(response())
    const { wrapper } = await mountView()
    const confirm = vi.spyOn(window, 'confirm')
    reviewPlansApi.deleteReviewPlan.mockResolvedValue(undefined)

    vi.useFakeTimers({ toFake: ['setTimeout', 'clearTimeout'] })
    try {
      await item(wrapper, 2).find('[data-action="remove"]').trigger('click')
      vi.advanceTimersByTime(5000)
      await flushPromises()
    } finally {
      vi.useRealTimers()
    }

    expect(confirm).not.toHaveBeenCalled()
    expect(reviewPlansApi.deleteReviewPlan).toHaveBeenCalledWith(2)
    expect(item(wrapper, 2).exists()).toBe(false)
    expect(wrapper.find('[data-section="overdue"] h2').text()).toBe('밀린 복습 1개')
  })

  it('AC10 삭제가 실패하면 항목을 남기고 서버 message를 보여 준다', async () => {
    reviewPlansApi.fetchReviewPlans.mockResolvedValue(response())
    const { wrapper } = await mountView()
    reviewPlansApi.deleteReviewPlan.mockRejectedValue(
      apiError(404, { code: 'REVIEW_PLAN_404', message: '복습 계획을 찾을 수 없어요.' }),
    )

    vi.useFakeTimers({ toFake: ['setTimeout', 'clearTimeout'] })
    try {
      await item(wrapper, 5).find('[data-action="remove"]').trigger('click')
      vi.advanceTimersByTime(5000)
      await flushPromises()
    } finally {
      vi.useRealTimers()
    }

    expect(item(wrapper, 5).find('[data-message="item-error"]').text()).toBe(
      '복습 계획을 찾을 수 없어요.',
    )
  })

  // ── F-16 AC10 빈 상태 추천 ──

  it('F-16 AC10 빈 상태 아래에 추천 3개를 보여 준다', async () => {
    reviewPlansApi.fetchReviewPlans.mockResolvedValue(response({ overdue: [], items: [] }))
    recommendationsApi.fetchRecommendations.mockResolvedValue({
      items: [recommendation(61), recommendation(62), recommendation(63)],
    })
    const { wrapper } = await mountView()
    const recs = wrapper.find('[data-section="empty-recommendations"]')

    expect(recommendationsApi.fetchRecommendations).toHaveBeenCalledWith({ size: 3 })
    expect(recs.find('h2').text()).toBe('이런 카드부터 시작해 보세요')
    expect(recs.findAll('[data-concept-id]').map((c) => c.attributes('data-concept-id'))).toEqual([
      '61',
      '62',
      '63',
    ])
    expect(wrapper.text()).toContain('이 기간에 복습할 카드가 없어요.')
    expect(wrapper.find('[data-action="browse-concepts"]').exists()).toBe(true)
  })

  it('F-16 AC10 항목이 있으면 추천을 부르지 않는다', async () => {
    reviewPlansApi.fetchReviewPlans.mockResolvedValue(response())
    await mountView()

    expect(recommendationsApi.fetchRecommendations).not.toHaveBeenCalled()
  })

  it('F-16 AC10 추천은 한 번만 부르고 기간을 옮겨도 다시 부르지 않는다', async () => {
    reviewPlansApi.fetchReviewPlans.mockResolvedValue(response({ overdue: [], items: [] }))
    recommendationsApi.fetchRecommendations.mockResolvedValue({ items: [recommendation(61)] })
    const { wrapper } = await mountView()

    reviewPlansApi.fetchReviewPlans.mockResolvedValue(
      response({
        from: '2026-11-27',
        to: '2026-12-03',
        overdue: [],
        items: [plan(9, '2026-11-28')],
      }),
    )
    await wrapper.find('[data-action="next"]').trigger('click')
    await flushPromises()
    expect(wrapper.find('[data-section="empty-recommendations"]').attributes('style')).toContain(
      'display: none',
    )

    reviewPlansApi.fetchReviewPlans.mockResolvedValue(response({ overdue: [], items: [] }))
    await wrapper.find('[data-action="today"]').trigger('click')
    await flushPromises()

    expect(recommendationsApi.fetchRecommendations).toHaveBeenCalledTimes(1)
    expect(
      wrapper.find('[data-section="empty-recommendations"]').attributes('style') ?? '',
    ).not.toContain('display: none')
    expect(wrapper.find('[data-section="empty-recommendations"]').text()).toContain('카드61')
  })

  it('F-16 AC10 추천 조회가 실패하거나 비면 추천 절을 숨긴다', async () => {
    reviewPlansApi.fetchReviewPlans.mockResolvedValue(response({ overdue: [], items: [] }))
    recommendationsApi.fetchRecommendations.mockRejectedValue(
      apiError(500, { code: 'COMMON_500', message: '오류' }),
    )
    const { wrapper } = await mountView()

    expect(wrapper.text()).not.toContain('이런 카드부터 시작해 보세요')
    expect(wrapper.find('[role="alert"]').exists()).toBe(false)
    expect(wrapper.text()).toContain('이 기간에 복습할 카드가 없어요.')
  })

  describe('L-1c', () => {
    const DONE = { status: 'DONE', doneAt: '2026-11-20T09:00:00+09:00' }

    it('AC13 완료 항목에 퀴즈로 학습함 / 읽음 + 오답 노트 링크 / 학습함을 보이고 TODO에는 없다', async () => {
      reviewPlansApi.fetchReviewPlans.mockResolvedValue(
        response({
          overdue: [],
          items: [
            plan(3, '2026-11-20', { ...DONE, doneVia: 'QUIZ', quizRequired: true }),
            plan(4, '2026-11-20', { ...DONE, doneVia: 'CHECK', quizRequired: true }),
            plan(5, '2026-11-20', { ...DONE, doneVia: 'CHECK', quizRequired: false }),
            plan(6, '2026-11-21', { quizRequired: true }),
          ],
        }),
      )
      const { wrapper } = await mountView()

      expect(item(wrapper, 3).find('[data-learn-state]').text()).toBe('퀴즈로 학습함')
      expect(item(wrapper, 4).find('[data-learn-state="READ"]').text()).toContain(
        '읽음 · 퀴즈를 맞히면 학습함',
      )
      expect(item(wrapper, 4).find('[data-action="item-wrong-notes"]').attributes('href')).toBe(
        '/review?tab=wrong',
      )
      expect(item(wrapper, 5).find('[data-learn-state]').text()).toBe('학습함')
      expect(item(wrapper, 6).find('[data-learn-state]').exists()).toBe(false)
    })

    it('AC13 체크 직후 응답으로 같은 표시로 바뀐다', async () => {
      reviewPlansApi.fetchReviewPlans.mockResolvedValue(
        response({ overdue: [], items: [plan(4, '2026-11-20', { quizRequired: true })] }),
      )
      challengesApi.fetchMyChallenges.mockResolvedValue(page([]))
      reviewPlansApi.gradeReviewPlan.mockResolvedValue(
        graded(plan(4, '2026-11-20', { ...DONE, doneVia: 'CHECK', quizRequired: true })),
      )
      const { wrapper } = await mountView()
      expect(item(wrapper, 4).find('[data-learn-state]').exists()).toBe(false)

      await item(wrapper, 4).find('input[type="checkbox"]').setValue(true)
      await flushPromises()

      expect(item(wrapper, 4).find('[data-learn-state="READ"]').exists()).toBe(true)
    })
  })
  describe('U-1c 마이크로 보상', () => {
    beforeEach(() => {
      // 실패한 테스트가 남긴 응답 큐가 다음 테스트로 새지 않게 한다
      reviewPlansApi.updateReviewPlanStatus.mockReset()
      reviewPlansApi.gradeReviewPlan.mockReset()
      reviewPlansApi.undoGrade.mockReset()
      // ○를 그리는 동안 남는 밀린 항목(PEN_MS.circle 600ms)이 실제 시간에 사라지면, 부하에서 체크 뒤
      // 확인 전에 빠져 "남아 있는 동안" 검사가 흔들린다 (#288). 시간은 테스트가 advanceTimersByTime으로만 움직인다
      vi.useFakeTimers({ toFake: ['setTimeout', 'clearTimeout'] })
    })
    afterEach(() => {
      vi.useRealTimers()
    })

    const TODAY = '2026-11-20'
    const DONE_AT = '2026-11-20T10:00:00+09:00'

    /** 오늘 3은 DONE, 4는 TODO, 밀린 복습 없음 */
    function almostDone(partial = {}) {
      return response({ overdue: [], ...partial })
    }

    /** 화면과 같은 규칙으로 부를 API를 고른다 (WP-7 AC31: 오늘·밀린 TODO 체크는 평가, 평가한 항목 풀기는 평가 되돌리기) */
    async function check(wrapper, id, checked, updated) {
      const current = wrapper
        .findAllComponents(ReviewPlanItem)
        .find((c) => c.props('item').id === id)
        .props('item')
      if (checked && current.status === 'TODO' && current.planDate <= TODAY) {
        reviewPlansApi.gradeReviewPlan.mockResolvedValueOnce(graded(updated))
      } else if (!checked && current.status === 'DONE' && current.grade) {
        reviewPlansApi.undoGrade.mockResolvedValueOnce(graded(updated))
      } else {
        reviewPlansApi.updateReviewPlanStatus.mockResolvedValueOnce(updated)
      }
      await item(wrapper, id).find('input[type="checkbox"]').setValue(checked)
      await flushPromises()
    }

    const popOf = (wrapper, id) =>
      wrapper
        .findAllComponents(ReviewPlanItem)
        .find((c) => c.props('item').id === id)
        .props('pop')

    it('AC7 체크가 DONE으로 성공한 항목만 튀기고, 처음부터 DONE·실패·되돌림은 튀지 않는다', async () => {
      reviewPlansApi.fetchReviewPlans.mockResolvedValue(response())
      const { wrapper } = await mountView()
      expect(popOf(wrapper, 3)).toBeNull()

      await check(
        wrapper,
        4,
        true,
        plan(4, TODAY, { reason: 'WISH', status: 'DONE', doneAt: DONE_AT }),
      )
      expect(popOf(wrapper, 4)).not.toBeNull()
      expect(popOf(wrapper, 3)).toBeNull()

      reviewPlansApi.updateReviewPlanStatus.mockRejectedValueOnce(
        apiError(500, { message: '오류' }),
      )
      await item(wrapper, 5).find('input[type="checkbox"]').setValue(true)
      await flushPromises()
      expect(popOf(wrapper, 5)).toBeNull()

      await check(wrapper, 3, false, plan(3, TODAY, { reason: 'MANUAL' }))
      expect(popOf(wrapper, 3)).toBeNull()
      await check(wrapper, 4, false, plan(4, TODAY, { reason: 'WISH' }))
      expect(popOf(wrapper, 4)).toBeNull()
    })

    it('AC7 밀린 복습을 체크하면 튀는 동안 체크된 채 남았다가 목록에서 빠진다 (Codex 리뷰)', async () => {
      vi.useFakeTimers({ toFake: ['setTimeout', 'clearTimeout'] })
      try {
        reviewPlansApi.fetchReviewPlans.mockResolvedValue(response())
        const { wrapper } = await mountView()

        await check(wrapper, 1, true, plan(1, '2026-11-18', { status: 'DONE', doneAt: DONE_AT }))
        expect(popOf(wrapper, 1)).not.toBeNull()
        expect(item(wrapper, 1).find('input[type="checkbox"]').element.checked).toBe(true)
        expect(wrapper.find('[data-section="overdue"] h2').text()).toBe('밀린 복습 1개')

        vi.advanceTimersByTime(PEN_MS.circle)
        await flushPromises()
        expect(item(wrapper, 1).exists()).toBe(false)
      } finally {
        vi.useRealTimers()
      }
    })

    it('NU1f AC-F3 밀린 복습은 ○(PEN_MS.circle 0.6초)를 다 그린 뒤에 빠진다 (0.3초에 빠지면 ○가 그리다 만 채 사라진다)', async () => {
      reviewPlansApi.fetchReviewPlans.mockResolvedValue(response())
      const { wrapper } = await mountView()

      await check(wrapper, 1, true, plan(1, '2026-11-18', { status: 'DONE', doneAt: DONE_AT }))
      expect(PEN_MS.circle).toBe(600)
      vi.advanceTimersByTime(PEN_MS.circle - 1)
      await flushPromises()
      expect(item(wrapper, 1).exists()).toBe(true)

      vi.advanceTimersByTime(1)
      await flushPromises()
      expect(item(wrapper, 1).exists()).toBe(false)
    })

    it('AC7 튀는 동안 다시 TODO로 되돌리면 밀린 복습에 남는다', async () => {
      vi.useFakeTimers({ toFake: ['setTimeout', 'clearTimeout'] })
      try {
        reviewPlansApi.fetchReviewPlans.mockResolvedValue(response())
        const { wrapper } = await mountView()

        await check(wrapper, 1, true, plan(1, '2026-11-18', { status: 'DONE', doneAt: DONE_AT }))
        await check(wrapper, 1, false, plan(1, '2026-11-18'))
        vi.advanceTimersByTime(PEN_MS.circle)
        await flushPromises()

        expect(item(wrapper, 1).exists()).toBe(true)
        expect(wrapper.find('[data-section="overdue"] h2').text()).toBe('밀린 복습 2개')
      } finally {
        vi.useRealTimers()
      }
    })

    it('AC7 되돌리기 요청 중에는 빼지 않고, 끝난 뒤 DONE으로 남았을 때만 뺀다 (Codex 리뷰)', async () => {
      vi.useFakeTimers({ toFake: ['setTimeout', 'clearTimeout'] })
      try {
        reviewPlansApi.fetchReviewPlans.mockResolvedValue(response())
        const { wrapper } = await mountView()
        await check(wrapper, 1, true, plan(1, '2026-11-18', { status: 'DONE', doneAt: DONE_AT }))
        await check(wrapper, 2, true, plan(2, '2026-11-19', { status: 'DONE', doneAt: DONE_AT }))

        const undo = deferred()
        const fail = deferred()
        reviewPlansApi.updateReviewPlanStatus
          .mockReturnValueOnce(undo.promise)
          .mockReturnValueOnce(fail.promise)
        await item(wrapper, 1).find('input[type="checkbox"]').setValue(false)
        await item(wrapper, 2).find('input[type="checkbox"]').setValue(false)
        vi.advanceTimersByTime(PEN_MS.circle)
        await flushPromises()
        expect(item(wrapper, 1).exists()).toBe(true)
        expect(item(wrapper, 2).exists()).toBe(true)

        undo.resolve(plan(1, '2026-11-18'))
        fail.reject(apiError(500, { message: '오류' }))
        await flushPromises()
        expect(item(wrapper, 1).exists()).toBe(true)
        expect(item(wrapper, 2).exists()).toBe(false)
        expect(wrapper.find('[data-section="overdue"] h2').text()).toBe('밀린 복습 1개')
      } finally {
        vi.useRealTimers()
      }
    })

    it('AC11 동작 줄이기면 밀린 복습을 체크하자마자 뺀다', async () => {
      window.matchMedia = vi.fn(() => ({
        matches: true,
        addEventListener: vi.fn(),
        removeEventListener: vi.fn(),
      }))
      try {
        reviewPlansApi.fetchReviewPlans.mockResolvedValue(response())
        const { wrapper } = await mountView()

        await check(wrapper, 1, true, plan(1, '2026-11-18', { status: 'DONE', doneAt: DONE_AT }))
        expect(item(wrapper, 1).exists()).toBe(false)
      } finally {
        delete window.matchMedia
      }
    })

    it('AC8 마지막 밀린 복습을 체크해 오늘이 다 끝나면 남아 있는 동안에도 배너가 나온다 (NU-1f: 색종이 없음)', async () => {
      reviewPlansApi.fetchReviewPlans.mockResolvedValue(
        response({
          overdue: [plan(1, '2026-11-18')],
          items: [plan(3, TODAY, { status: 'DONE', doneAt: DONE_AT, doneVia: 'CHECK' })],
        }),
      )
      const { wrapper } = await mountView()
      expect(wrapper.find('[data-message="today-done"]').exists()).toBe(false)

      await check(wrapper, 1, true, plan(1, '2026-11-18', { status: 'DONE', doneAt: DONE_AT }))

      expect(item(wrapper, 1).exists()).toBe(true)
      expect(wrapper.find('[data-message="today-done"]').exists()).toBe(true)
      // NU-1f: 물음길 금지 목록(폭죽)에 따라 색종이를 뺐다 (#519)
      expect(wrapper.find('[data-burst]').exists()).toBe(false)
    })

    it('AC8 오늘 마지막 항목을 체크하면 오늘 묶음 위에 배너가 나온다 (NU-1f: 색종이 없음)', async () => {
      reviewPlansApi.fetchReviewPlans.mockResolvedValue(almostDone())
      const { wrapper } = await mountView()
      expect(wrapper.find('[data-message="today-done"]').exists()).toBe(false)

      await check(
        wrapper,
        4,
        true,
        plan(4, TODAY, { reason: 'WISH', status: 'DONE', doneAt: DONE_AT }),
      )

      const banner = wrapper.get(`[data-date="${TODAY}"] [data-message="today-done"]`)
      expect(banner.attributes('role')).toBe('status')
      expect(banner.text()).toContain('오늘 복습을 모두 마쳤어요')
      // NU-1f: 물음길 금지 목록(폭죽)에 따라 색종이를 뺐다 (#519)
      expect(wrapper.find('[data-burst]').exists()).toBe(false)
    })

    it('AC8 처음부터 오늘을 다 끝냈으면 배너만 보이고 색종이는 없다', async () => {
      reviewPlansApi.fetchReviewPlans.mockResolvedValue(
        almostDone({
          items: [plan(3, TODAY, { status: 'DONE', doneAt: DONE_AT, doneVia: 'CHECK' })],
        }),
      )
      const { wrapper } = await mountView()

      expect(wrapper.find('[data-message="today-done"]').exists()).toBe(true)
      expect(wrapper.find('[data-burst]').exists()).toBe(false)
    })

    it('AC8 하나를 TODO로 되돌리면 배너가 사라지고, 다른 기간으로 옮기면 배너가 없다', async () => {
      const allDone = almostDone({
        items: [plan(3, TODAY, { status: 'DONE', doneAt: DONE_AT, doneVia: 'CHECK' })],
      })
      reviewPlansApi.fetchReviewPlans.mockResolvedValue(allDone)
      const { wrapper } = await mountView()

      await check(wrapper, 3, false, plan(3, TODAY, { reason: 'WRONG' }))
      expect(wrapper.find('[data-message="today-done"]').exists()).toBe(false)

      reviewPlansApi.fetchReviewPlans.mockResolvedValue({
        ...allDone,
        from: '2026-11-27',
        to: '2026-12-03',
      })
      await wrapper.find('[data-action="next"]').trigger('click')
      await flushPromises()
      expect(wrapper.find('[data-message="today-done"]').exists()).toBe(false)
    })

    it('AC9 DONE 체크의 doneAt을 챌린지 since로 넘기고, TODO로 되돌려도 바꾸지 않는다', async () => {
      reviewPlansApi.fetchReviewPlans.mockResolvedValue(response())
      challengesApi.fetchMyChallenges.mockResolvedValue(
        page([myChallenge(2, { goalType: 'REVIEW_COUNT', goalValue: 5, progress: 1 })]),
      )
      const { wrapper } = await mountView()

      await check(
        wrapper,
        4,
        true,
        plan(4, TODAY, { reason: 'WISH', status: 'DONE', doneAt: DONE_AT }),
      )
      expect(wrapper.getComponent(ChallengeProgressNotice).props('since')).toBe(DONE_AT)

      await check(wrapper, 4, false, plan(4, TODAY, { reason: 'WISH' }))
      expect(wrapper.getComponent(ChallengeProgressNotice).props('since')).toBe(DONE_AT)
    })

    it('AC9 체크로 복습 챌린지를 달성하면 오늘이 남아 있어도 "방금 달성!"이 나온다 (NU-1f: 색종이 없음)', async () => {
      reviewPlansApi.fetchReviewPlans.mockResolvedValue(response())
      challengesApi.fetchMyChallenges.mockResolvedValue(
        page([
          myChallenge(2, {
            goalType: 'REVIEW_COUNT',
            goalValue: 2,
            progress: 2,
            completedAt: DONE_AT,
          }),
        ]),
      )
      const { wrapper } = await mountView()

      await check(
        wrapper,
        4,
        true,
        plan(4, TODAY, { reason: 'WISH', status: 'DONE', doneAt: DONE_AT }),
      )

      expect(wrapper.find('[data-message="today-done"]').exists()).toBe(false)
      expect(wrapper.find('[data-badge="just-completed"]').exists()).toBe(true)
      // NU-1f: 물음길 금지 목록(폭죽)에 따라 색종이를 뺐다 (#519)
      expect(wrapper.find('[data-burst]').exists()).toBe(false)
    })

    it('NU1f AC-F3 항목을 체크하면 그 줄의 체크칸에 ○가 그려지고 DONE 줄이 그어진다', async () => {
      reviewPlansApi.fetchReviewPlans.mockResolvedValue(response())
      const { wrapper } = await mountView()
      const pen = () => item(wrapper, 4).get('[data-role="check"] [data-role="pen-stroke"]')
      expect(pen().attributes('style')).not.toContain('vn-draw')
      expect(item(wrapper, 4).find('[data-role="done-line"]').exists()).toBe(false)

      await check(
        wrapper,
        4,
        true,
        plan(4, TODAY, { reason: 'WISH', status: 'DONE', doneAt: DONE_AT }),
      )

      expect(pen().attributes('style')).toContain('vn-draw')
      expect(item(wrapper, 4).attributes('data-status')).toBe('DONE')
      expect(item(wrapper, 4).find('[data-role="done-line"]').exists()).toBe(true)
    })
  })
})

describe('ReviewPlanView 능력단위로 담기 (K-2b AC12)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  it('AC12 AU-1 AC40 직무 능력별로 담기에 서버 기준 오늘을 넘기고, 담으면 지금 기간을 다시 불러온다', async () => {
    reviewPlansApi.fetchReviewPlans.mockResolvedValue(response())
    const { wrapper } = await mountView()

    const section = wrapper.get('[data-section="ncs-add"]')
    // AU-1 AC40: "직무 능력별로 담기" + 툴팁
    expect(section.get('summary').text()).toBe('직무 능력별로 담기')
    expect(section.get('summary').attributes('title')).toBeTruthy()
    // 열기 전에는 마운트하지 않아 능력단위 목록을 부르지 않는다
    expect(wrapper.findComponent(NcsPlanAdder).exists()).toBe(false)
    expect(ncsApi.fetchNcsUnits).not.toHaveBeenCalled()

    section.element.open = true
    await section.trigger('toggle')
    const adder = wrapper.findComponent(NcsPlanAdder)
    expect(adder.props('today')).toBe('2026-11-20')
    expect(ncsApi.fetchNcsUnits).toHaveBeenCalledTimes(1)

    adder.vm.$emit('added')
    await flushPromises()
    expect(reviewPlansApi.fetchReviewPlans).toHaveBeenCalledTimes(2)
  })
})

describe('ReviewPlanView 삭제 되돌리기·체크는 알았음 평가 (WP-7b AC31)', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    recommendationsApi.fetchRecommendations.mockResolvedValue({ items: [] })
    vi.useFakeTimers({ toFake: ['setTimeout', 'clearTimeout'] })
  })
  afterEach(() => {
    vi.useRealTimers()
  })

  it('WP-7b AC31 삭제하면 그 자리에 "삭제했어요 · 되돌리기"가 5초 보이고, 되돌리면 그대로 남고 지우지 않는다', async () => {
    reviewPlansApi.fetchReviewPlans.mockResolvedValue(response())
    const { wrapper } = await mountView()

    await item(wrapper, 5).find('[data-action="remove"]').trigger('click')
    expect(item(wrapper, 5).attributes('data-deleted')).toBeDefined()
    expect(item(wrapper, 5).text()).toContain('카드5 삭제했어요 ·')
    expect(item(wrapper, 5).find('[role="status"]').exists()).toBe(true)
    vi.advanceTimersByTime(4999)
    expect(reviewPlansApi.deleteReviewPlan).not.toHaveBeenCalled()

    await item(wrapper, 5).find('[data-action="undo-remove"]').trigger('click')
    vi.advanceTimersByTime(5000)
    await flushPromises()

    expect(reviewPlansApi.deleteReviewPlan).not.toHaveBeenCalled()
    expect(item(wrapper, 5).attributes('data-deleted')).toBeUndefined()
    expect(item(wrapper, 5).find('[data-action="remove"]').exists()).toBe(true)
  })

  it('WP-7b AC31 5초 전에 화면을 떠나면 그때 지운다', async () => {
    reviewPlansApi.fetchReviewPlans.mockResolvedValue(response())
    reviewPlansApi.deleteReviewPlan.mockResolvedValue(undefined)
    const { wrapper } = await mountView()

    await item(wrapper, 5).find('[data-action="remove"]').trigger('click')
    wrapper.unmount()

    expect(reviewPlansApi.deleteReviewPlan).toHaveBeenCalledWith(5)
  })

  it('WP-7b AC31 기간을 옮기면 기다리던 삭제를 먼저 보내고 끝난 뒤 다시 부른다 (reviewer 권장)', async () => {
    reviewPlansApi.fetchReviewPlans.mockResolvedValue(response())
    const removal = deferred()
    reviewPlansApi.deleteReviewPlan.mockReturnValue(removal.promise)
    const { wrapper } = await mountView()

    await item(wrapper, 1).find('[data-action="remove"]').trigger('click')
    await wrapper.find('[data-action="next"]').trigger('click')
    await flushPromises()

    expect(reviewPlansApi.deleteReviewPlan).toHaveBeenCalledWith(1)
    // 지운 밀린 항목이 옛 GET 응답으로 다시 나타나지 않게 DELETE가 끝난 뒤에 부른다
    expect(reviewPlansApi.fetchReviewPlans).toHaveBeenCalledTimes(1)
    removal.resolve(undefined)
    await flushPromises()
    expect(reviewPlansApi.fetchReviewPlans).toHaveBeenCalledTimes(2)
    vi.advanceTimersByTime(5000)
    expect(reviewPlansApi.deleteReviewPlan).toHaveBeenCalledTimes(1)
  })

  it('WP-7b AC31 오늘 항목을 체크하면 알았음 평가이고, 기간 안의 다음 회차를 그날 묶음에 넣는다', async () => {
    reviewPlansApi.fetchReviewPlans.mockResolvedValue(response())
    reviewPlansApi.gradeReviewPlan.mockResolvedValue(
      graded(
        plan(4, '2026-11-20', {
          reason: 'WISH',
          status: 'DONE',
          grade: 'GOOD',
          doneAt: '2026-11-20T10:00:00+09:00',
        }),
        plan(9, '2026-11-23', { reason: 'WISH', step: 1, concept: concept(104, '카드4') }),
      ),
    )
    const { wrapper } = await mountView()

    const box = item(wrapper, 4).find('input[type="checkbox"]')
    expect(box.attributes('aria-label')).toBe('카드4 알았음으로 평가')
    await box.setValue(true)
    await flushPromises()

    expect(reviewPlansApi.gradeReviewPlan).toHaveBeenCalledWith(4, 'GOOD')
    expect(reviewPlansApi.updateReviewPlanStatus).not.toHaveBeenCalled()
    expect(wrapper.find('[data-date="2026-11-23"]').find('[data-plan-id="9"]').exists()).toBe(true)
  })

  it('WP-7b AC31 평가로 끝낸 항목을 풀면 평가를 되돌리고 다음 회차를 뺀다', async () => {
    reviewPlansApi.fetchReviewPlans.mockResolvedValue(
      response({
        overdue: [],
        items: [
          plan(4, '2026-11-20', {
            status: 'DONE',
            grade: 'GOOD',
            doneAt: '2026-11-20T09:00:00+09:00',
            doneVia: 'CHECK',
          }),
          plan(9, '2026-11-23', { step: 1, concept: concept(104, '카드4') }),
        ],
      }),
    )
    reviewPlansApi.undoGrade.mockResolvedValue(graded(plan(4, '2026-11-20')))
    const { wrapper } = await mountView()

    await item(wrapper, 4).find('input[type="checkbox"]').setValue(false)
    await flushPromises()

    expect(reviewPlansApi.undoGrade).toHaveBeenCalledWith(4)
    expect(reviewPlansApi.updateReviewPlanStatus).not.toHaveBeenCalled()
    expect(item(wrapper, 4).attributes('data-status')).toBe('TODO')
    expect(item(wrapper, 9).exists()).toBe(false)
  })

  it('WP-7b AC31 미래 TODO 체크는 지금처럼 완료이고, 평가하기 링크는 오늘·밀린 TODO에만 있다', async () => {
    reviewPlansApi.fetchReviewPlans.mockResolvedValue(response())
    reviewPlansApi.updateReviewPlanStatus.mockResolvedValue(
      plan(5, '2026-11-22', { status: 'DONE', doneAt: '2026-11-20T10:00:00+09:00' }),
    )
    const { wrapper } = await mountView()

    expect(item(wrapper, 1).find('[data-action="grade-plan"]').attributes('href')).toBe(
      '/review?plan=1',
    )
    expect(item(wrapper, 4).find('[data-action="grade-plan"]').attributes('href')).toBe(
      '/review?plan=4',
    )
    expect(item(wrapper, 3).find('[data-action="grade-plan"]').exists()).toBe(false)
    expect(item(wrapper, 5).find('[data-action="grade-plan"]').exists()).toBe(false)
    expect(item(wrapper, 5).find('input[type="checkbox"]').attributes('aria-label')).toBe(
      '카드5 복습 완료',
    )

    await item(wrapper, 5).find('input[type="checkbox"]').setValue(true)
    await flushPromises()

    expect(reviewPlansApi.updateReviewPlanStatus).toHaveBeenCalledWith(5, 'DONE')
    expect(reviewPlansApi.gradeReviewPlan).not.toHaveBeenCalled()
  })
})
