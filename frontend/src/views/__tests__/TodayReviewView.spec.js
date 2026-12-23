import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import { createMemoryHistory, createRouter } from 'vue-router'
import { routes } from '@/router'
import SelfExplainPanel from '@/components/concept/SelfExplainPanel.vue'
import TodayReviewView from '@/views/reviewplan/TodayReviewView.vue'
import { useAuthStore } from '@/stores/auth'
import * as reviewPlansApi from '@/api/reviewPlans'
import * as learningApi from '@/api/learning'
import * as analysesApi from '@/api/analyses'
import { apiError, mountAt } from './viewTestUtils'
import {
  mockMatchMedia,
  REDUCED,
  restoreBrowserMocks,
} from '@/components/motion/__tests__/motionEnv'

vi.mock('@/api/reviewPlans')
vi.mock('@/api/learning')
vi.mock('@/api/analyses')

const preview = { AGAIN: '2026-12-08', HARD: '2026-12-14', GOOD: '2026-12-21', EASY: '2027-01-06' }

function item(id, partial = {}) {
  return {
    plan: { id, planDate: '2026-12-07', status: 'TODO', step: 2, concept: { id: 100 + id } },
    overdue: false,
    concept: {
      id: 100 + id,
      name: `카드${id}`,
      category: 'spring',
      difficulty: 'JUNIOR',
      summary: `카드${id} 요약`,
      body: `카드${id} 본문`,
      exampleCode: null,
    },
    gradePreview: preview,
    prerequisites: [],
    myQuestions: [],
    ...partial,
  }
}

let wrapper
// 기존 테스트는 4버튼(주니어)을 본다. 입문 두 버튼은 UX-7 AC61 묶음
async function open(path = '/review', level = 'JUNIOR') {
  ;({ wrapper } = await mountAt(TodayReviewView, path, {
    attachTo: document.body,
    beforeNavigate: () =>
      useAuthStore().setSession({
        accessToken: 't',
        user: { id: 1, nickname: 'n', level, role: 'USER' },
      }),
  }))
  await flushPromises()
  return wrapper
}

function key(k, code) {
  document.body.dispatchEvent(new KeyboardEvent('keydown', { key: k, code, bubbles: true }))
}

beforeEach(() => {
  vi.mocked(reviewPlansApi.fetchTodayReview).mockResolvedValue({
    today: '2026-12-07',
    total: 2,
    items: [item(1, { overdue: true, plan: { id: 1, planDate: '2026-12-05', step: 0 } }), item(2)],
  })
  vi.mocked(reviewPlansApi.gradeReviewPlan).mockResolvedValue({
    plan: { id: 1, status: 'DONE', grade: 'GOOD' },
    nextPlan: { id: 9, planDate: '2026-12-21' },
  })
  vi.mocked(reviewPlansApi.undoGrade).mockResolvedValue({ plan: { id: 1 }, nextPlan: null })
  vi.mocked(learningApi.fetchLearningSummary).mockResolvedValue({ continueQuizzes: [] })
})

afterEach(() => {
  wrapper?.unmount()
  vi.useRealTimers()
  vi.clearAllMocks()
})

describe('TodayReviewView (WP-7 AC10)', () => {
  it('WP-7 AC10 NU-3 AC6 한 장씩 "1 / 2", 이름이 보이고(요약은 뒷면) 본문은 접혀 있다가 스페이스로 펼친다', async () => {
    await open()

    expect(wrapper.find('[data-position]').text()).toBe('1 / 2')
    expect(wrapper.find('[data-card]').text()).toContain('밀린 복습 · 12월 5일')
    expect(wrapper.find('h2').text()).toBe('카드1')
    expect(wrapper.get('[data-face="front"]').text()).not.toContain('카드1 요약')
    expect(wrapper.find('[data-answer]').exists()).toBe(false)

    key(' ', 'Space')
    await flushPromises()
    expect(wrapper.find('[data-answer]').text()).toContain('카드1 본문')
  })

  it('NU-3 복습 한 화면의 오늘 탭(embedded)이면 내 말로 설명 칸이 탭 쿼리(?tab) 이동도 떠나기로 묻는다 (Codex P2)', async () => {
    for (const [embedded, expected] of [
      [true, ['tab']],
      [false, []],
    ]) {
      setActivePinia(createPinia())
      const router = createRouter({ history: createMemoryHistory(), routes })
      await router.push('/review')
      await router.isReady()
      const view = mount(TodayReviewView, {
        props: { embedded },
        global: { plugins: [router] },
        attachTo: document.body,
      })
      await flushPromises()
      await view.get('[data-action="reveal"]').trigger('click')
      await flushPromises()
      expect(view.getComponent(SelfExplainPanel).props('guardQuery')).toEqual(expected)
      view.unmount()
    }
  })

  it('WP-7 AC10 "답 보기" 버튼으로도 펼친다', async () => {
    await open()

    await wrapper.find('[data-action="reveal"]').trigger('click')
    expect(wrapper.find('[data-answer]').exists()).toBe(true)
  })

  it('WP-7 AC10 3 키로 알았음 평가하면 다음 카드로 가고 다음 날짜와 되돌리기가 3초 보인다', async () => {
    await open()
    vi.useFakeTimers()

    key('3', 'Digit3')
    await flushPromises()

    expect(reviewPlansApi.gradeReviewPlan).toHaveBeenCalledWith(1, 'GOOD')
    expect(wrapper.find('[data-position]').text()).toBe('2 / 2')
    expect(wrapper.find('h2').text()).toBe('카드2')
    expect(wrapper.find('[data-undo]').text()).toContain(
      '알았음으로 평가했어요 · 12월 21일에 다시 볼게요',
    )

    vi.advanceTimersByTime(3000)
    await flushPromises()
    expect(wrapper.find('[data-undo]').exists()).toBe(false)
  })

  it('WP-7 AC10 되돌리기를 누르면 평가를 취소하고 그 카드로 돌아간다', async () => {
    await open()

    await wrapper.find('[data-grade="AGAIN"]').trigger('click')
    await flushPromises()
    await wrapper.find('[data-undo] button').trigger('click')
    await flushPromises()

    expect(reviewPlansApi.undoGrade).toHaveBeenCalledWith(1)
    expect(wrapper.find('h2').text()).toBe('카드1')
    expect(wrapper.find('[data-undo]').exists()).toBe(false)
  })

  it('WP-7 AC10 마지막 카드 뒤에는 오늘 복습 완료 배너가 보인다', async () => {
    await open()

    await wrapper.find('[data-grade="GOOD"]').trigger('click')
    await flushPromises()
    await wrapper.find('[data-grade="EASY"]').trigger('click')
    await flushPromises()

    expect(wrapper.find('[data-finished]').exists()).toBe(true)
    expect(wrapper.find('[data-message="today-done"]').exists()).toBe(true)
    expect(wrapper.find('[data-card]').exists()).toBe(false)
  })

  it('WP-7 AC24 다 마친 뒤 연속 학습 기념일이면 글자 배지가 보이고, 아니면 없다', async () => {
    await open()
    vi.mocked(learningApi.fetchLearningSummary).mockResolvedValue({
      continueQuizzes: [],
      milestone: 7,
    })

    await wrapper.find('[data-grade="GOOD"]').trigger('click')
    await flushPromises()
    await wrapper.find('[data-grade="EASY"]').trigger('click')
    await flushPromises()

    expect(wrapper.find('[data-milestone]').text()).toBe('7일 연속 학습했어요')
  })

  it('WP-7 AC24 기념일이 아니면 완료 화면에 배지가 없다', async () => {
    await open()

    await wrapper.find('[data-grade="GOOD"]').trigger('click')
    await flushPromises()
    await wrapper.find('[data-grade="EASY"]').trigger('click')
    await flushPromises()

    expect(wrapper.find('[data-finished]').exists()).toBe(true)
    expect(wrapper.find('[data-milestone]').exists()).toBe(false)
  })

  it('WP-7 AC10 평가가 실패하면 그 카드에 남아 메시지를 보인다', async () => {
    vi.mocked(reviewPlansApi.gradeReviewPlan).mockRejectedValue(
      apiError(500, { message: '서버 오류' }),
    )
    await open()

    await wrapper.find('[data-grade="GOOD"]').trigger('click')
    await flushPromises()

    expect(wrapper.find('[role="alert"]').text()).toBe('서버 오류')
    expect(wrapper.find('h2').text()).toBe('카드1')
  })

  it('WP-7 AC10 다른 화면에서 이미 평가한 카드(409 REVIEW_PLAN_002)면 다음 카드로 넘어간다', async () => {
    vi.mocked(reviewPlansApi.gradeReviewPlan).mockRejectedValue(
      apiError(409, { code: 'REVIEW_PLAN_002', message: '이미 평가한 복습입니다.' }),
    )
    await open()

    await wrapper.find('[data-grade="GOOD"]').trigger('click')
    await flushPromises()

    expect(wrapper.find('h2').text()).toBe('카드2')
    expect(wrapper.find('[role="alert"]').text()).toContain('이미 평가한 카드라 다음 카드로')
  })

  it('WP-7 AC10 버튼에 포커스가 있으면 스페이스로 펼치지 않고, 펼친 뒤에는 스페이스를 받지 않는다', async () => {
    await open()

    wrapper
      .find('[data-grade="GOOD"]')
      .element.dispatchEvent(
        new KeyboardEvent('keydown', { key: ' ', code: 'Space', bubbles: true }),
      )
    await flushPromises()
    expect(wrapper.find('[data-answer]').exists()).toBe(false)

    key(' ', 'Space')
    await flushPromises()
    expect(wrapper.find('[data-answer]').exists()).toBe(true)
    const event = new KeyboardEvent('keydown', {
      key: ' ',
      code: 'Space',
      bubbles: true,
      cancelable: true,
    })
    document.body.dispatchEvent(event)
    expect(event.defaultPrevented).toBe(false)
  })

  it('WP-7 AC10 빈 상태는 안내와 이어서 풀 퀴즈 링크를 보인다', async () => {
    vi.mocked(reviewPlansApi.fetchTodayReview).mockResolvedValue({
      today: '2026-12-07',
      total: 0,
      items: [],
    })
    vi.mocked(learningApi.fetchLearningSummary).mockResolvedValue({
      continueQuizzes: [{ analysisId: 7, analysisTitle: 'todo-app', quizId: 3 }],
    })
    await open()

    expect(wrapper.text()).toContain('오늘 복습할 카드가 없어요')
    const link = wrapper.find('[data-action="continue-quiz"]')
    expect(link.text()).toContain('퀴즈 이어서 풀기 · todo-app')
    expect(link.attributes('href')).toBe('/analyses/7/quiz')
  })

  it('이슈466_AC2 빈 오늘 복습은 이어서 풀 퀴즈가 없으면 분석 목록 대신 면접 준비와 복습 계획을 권한다', async () => {
    vi.mocked(reviewPlansApi.fetchTodayReview).mockResolvedValue({
      today: '2026-12-07',
      total: 0,
      items: [],
    })
    vi.mocked(learningApi.fetchLearningSummary).mockResolvedValue({ continueQuizzes: [] })
    await open()

    expect(wrapper.find('[data-action="continue-quiz"]').exists()).toBe(false)
    expect(wrapper.find('[data-action="empty-interview"]').attributes('href')).toBe('/interview')
    // NU-3 AC10: 새 주소(복습 한 화면의 복습 계획 탭)를 직접 가리킨다
    expect(wrapper.find('[data-action="review-plans"]').attributes('href')).toBe(
      '/review?tab=plans',
    )
  })

  it.each([
    [{ analyzed: false, quizzed: false }, 'empty-analyze', '/analyses/new', false],
    [{ analyzed: true, quizzed: false }, 'empty-quiz', '/analyses', true],
    [{ analyzed: true, quizzed: true }, 'empty-wrong', '/review?tab=wrong', true],
  ])(
    'AU-1 AC39 빈 오늘 복습은 진행 상태 %o에 따라 %s(%s)를 권하고, 면접은 분석이 있을 때만 권한다',
    async (onboarding, action, href, interview) => {
      vi.mocked(reviewPlansApi.fetchTodayReview).mockResolvedValue({
        today: '2026-12-07',
        total: 0,
        items: [],
      })
      vi.mocked(learningApi.fetchLearningSummary).mockResolvedValue({
        continueQuizzes: [],
        onboarding: { ...onboarding, reviewed: false },
      })
      await open()

      const next = wrapper.get('[data-role="empty-next"]')
      expect(next.get(`[data-action="${action}"]`).attributes('href')).toBe(href)
      expect(next.find('[data-action="empty-interview"]').exists()).toBe(interview)
    },
  )

  it('UX-7 AC20 오늘 복습이 0이면 다음 복습 예고와 "새 개념 1장 배우기"가 보인다', async () => {
    vi.mocked(reviewPlansApi.fetchTodayReview).mockResolvedValue({
      today: '2026-12-20',
      total: 0,
      items: [],
    })
    vi.mocked(learningApi.fetchLearningSummary).mockResolvedValue({
      continueQuizzes: [],
      onboarding: { analyzed: true, quizzed: true, reviewed: true },
      nextReview: { date: '2026-12-22', count: 2 },
      nextConcept: { concept: { id: 35, name: '트랜잭션' } },
    })
    await open()

    expect(wrapper.get('[data-message="next-review"]').text()).toBe(
      '다음 복습은 12월 22일 · 2장이에요.',
    )
    expect(wrapper.get('[data-action="empty-new-concept"]').attributes('href')).toBe('/concepts/35')
  })

  it('WP-7 AC10 불러오기에 실패하면 오류와 다시 시도를 보인다', async () => {
    vi.mocked(reviewPlansApi.fetchTodayReview).mockRejectedValue(
      apiError(500, { message: '서버 오류' }),
    )
    await open()

    expect(wrapper.find('[role="alert"]').text()).toContain('서버 오류')
  })
})

describe('TodayReviewView ?plan= (WP-7b AC31 복습 계획의 "평가하기")', () => {
  it('WP-7b AC31 ?plan=id면 그 카드부터 보이고 나머지는 원래 순서로 뒤에 둔다', async () => {
    await open('/review?plan=2')

    expect(wrapper.text()).toContain('1 / 2')
    expect(wrapper.text()).toContain('카드2')
    expect(wrapper.text()).not.toContain('카드1 요약')
  })

  it('WP-7b AC31 오늘 복습에 없는 plan이면 무시하고 처음부터 보인다', async () => {
    await open('/review?plan=99')

    expect(wrapper.text()).toContain('카드1')
  })
})

describe('TodayReviewView 선수 개념 (WP-7b AC12)', () => {
  it('WP-7b AC12 카드에 학습하지 않은 선수 개념이 있으면 요약 아래 "먼저 보면 좋은 카드"가 보인다', async () => {
    vi.mocked(reviewPlansApi.fetchTodayReview).mockResolvedValue({
      today: '2026-12-07',
      total: 1,
      items: [item(1, { prerequisites: [{ id: 12, name: 'HTTP 헤더', learned: false }] })],
    })
    await open()

    expect(wrapper.find('[data-role="prerequisites"]').text()).toContain('HTTP 헤더')
  })
})

describe('TodayReviewView 내 문항 (WP-7b AC13)', () => {
  it('WP-7b AC13 펼치면 그 카드의 내 문항을 풀어 볼 수 있고 맞힘·틀림만 보인다 (저장 없음)', async () => {
    vi.mocked(reviewPlansApi.fetchTodayReview).mockResolvedValue({
      today: '2026-12-07',
      total: 1,
      items: [
        item(1, {
          myQuestions: [
            {
              id: 4,
              type: 'OX',
              question: 'JWT는 서버에 세션을 저장한다.',
              choices: ['맞다', '아니다'],
              answerIndex: 1,
              explanation: '서명으로 검증한다.',
            },
          ],
        }),
      ],
    })
    await open()
    expect(wrapper.find('[data-section="my-questions"]').exists()).toBe(false)

    await wrapper.find('[data-action="reveal"]').trigger('click')
    const choices = wrapper.findAll('[data-action="try-choice"]')
    expect(choices.map((c) => c.text())).toEqual(['맞다', '아니다'])
    await choices[0].trigger('click')

    expect(wrapper.find('[data-message="try-result"]').text()).toContain('틀렸어요 · 정답: 아니다')
    expect(wrapper.findAll('[data-action="try-choice"]')[1].attributes('disabled')).toBeDefined()
  })
})

describe('TodayReviewView 3D 카드·오늘 복습 순서 (NU-1f AC-F2)', () => {
  afterEach(() => restoreBrowserMocks())

  const face = (side) => wrapper.get(`[data-card] [data-face="${side}"]`)

  it('NU1f AC-F2 답 보기를 누르면 카드가 뒤집히고 보이지 않는 면은 aria-hidden이다', async () => {
    await open()
    const card = wrapper.get('[data-card]')
    expect(card.attributes('data-revealed')).toBe('false')
    expect(card.classes()).not.toContain('rotate-y-180')
    expect(face('front').attributes('aria-hidden')).toBeUndefined()
    expect(face('back').attributes('aria-hidden')).toBe('true')
    expect(face('back').attributes('inert')).toBeDefined()

    await wrapper.get('[data-action="reveal"]').trigger('click')

    expect(card.attributes('data-revealed')).toBe('true')
    expect(card.classes()).toContain('rotate-y-180')
    expect(face('front').attributes('aria-hidden')).toBe('true')
    expect(face('front').attributes('inert')).toBeDefined()
    expect(face('back').attributes('aria-hidden')).toBeUndefined()
    expect(face('back').find('[data-answer]').text()).toContain('카드1 본문')
    // 대표 연출은 누를 때 한 번 도는 전환이다
    expect(card.attributes('data-motion')).toBe('flip')
    expect(card.classes()).toContain('transition-transform')
  })

  it('NU1f AC-F2 답 보기·평가 버튼은 카드 밖에 있고, 펼치면 답 보기 버튼이 빠지고 포커스가 카드 영역으로 간다', async () => {
    await open()
    const card = wrapper.get('[data-card]')
    expect(card.find('[data-action="reveal"]').exists()).toBe(false)
    expect(card.find('[role="group"][aria-label="복습 평가"]').exists()).toBe(false)
    expect(wrapper.find('[role="group"][aria-label="복습 평가"]').exists()).toBe(true)

    key(' ', 'Space')
    await flushPromises()

    expect(wrapper.find('[data-action="reveal"]').exists()).toBe(false)
    expect(document.activeElement).toBe(wrapper.get('[role="region"]').element)
  })

  it('NU1f AC-F2 Space·1~4는 입력·버튼에 포커스가 있으면 무시한다', async () => {
    await open()
    const reveal = wrapper.get('[data-action="reveal"]').element
    reveal.focus()
    reveal.dispatchEvent(new KeyboardEvent('keydown', { key: ' ', code: 'Space', bubbles: true }))
    reveal.dispatchEvent(new KeyboardEvent('keydown', { key: '3', code: 'Digit3', bubbles: true }))
    await flushPromises()
    expect(wrapper.find('[data-answer]').exists()).toBe(false)
    expect(reviewPlansApi.gradeReviewPlan).not.toHaveBeenCalled()

    const input = document.createElement('textarea')
    wrapper.get('[role="region"]').element.appendChild(input)
    input.dispatchEvent(new KeyboardEvent('keydown', { key: ' ', code: 'Space', bubbles: true }))
    input.dispatchEvent(new KeyboardEvent('keydown', { key: '3', code: 'Digit3', bubbles: true }))
    await flushPromises()
    expect(wrapper.find('[data-answer]').exists()).toBe(false)
    expect(reviewPlansApi.gradeReviewPlan).not.toHaveBeenCalled()
    input.remove()
  })

  it('NU1f AC-F2 평가하면 포커스가 카드 영역으로 가서 다음 카드의 Space·1~4를 바로 받는다', async () => {
    await open()
    const good = wrapper.get('[data-grade="GOOD"]').element
    good.focus()
    good.click()
    await flushPromises()
    expect(document.activeElement).toBe(wrapper.get('[role="region"]').element)

    key('2', 'Digit2')
    await flushPromises()
    expect(reviewPlansApi.gradeReviewPlan).toHaveBeenLastCalledWith(2, 'HARD')
  })

  it('NU1f AC-F2 오른쪽 "오늘 복습 순서"는 받은 오늘 목록을 체크 원 평가함·▶지금·빈 원 남음(AU-1 AC51)으로 보인다 (새 요청 없음)', async () => {
    await open()
    const aside = wrapper.get('aside[data-section="today-order"]')
    expect(aside.get('h2').text()).toBe('오늘 복습 순서')
    let rows = aside.findAll('li')
    expect(rows.map((r) => r.text())).toEqual(['▶카드1지금', '카드2오늘'])
    expect(rows[1].find('[data-state-icon="todo"]').exists()).toBe(true)
    expect(rows[0].attributes('aria-current')).toBe('step')

    await wrapper.get('[data-grade="GOOD"]').trigger('click')
    await flushPromises()

    rows = aside.findAll('li')
    expect(rows.map((r) => r.attributes('data-order-state'))).toEqual(['done', 'current'])
    expect(rows[0].text()).toBe('카드1평가함')
    expect(rows[0].find('[data-state-icon="done"]').exists()).toBe(true)
    expect(reviewPlansApi.fetchTodayReview).toHaveBeenCalledTimes(1)
  })

  it('NU1f AC-F2 1024 이상 "오늘 복습 순서" 칸은 17.5rem으로 고정하고 헤더(56px) 아래에 붙는다', async () => {
    await open()
    const layout = wrapper.get('[data-role="today-layout"]').classes()
    expect(layout).toContain('lg:grid-cols-[minmax(0,1fr)_17.5rem]')
    const aside = wrapper.get('aside[data-section="today-order"]').classes()
    expect(aside).toContain('lg:top-18')
    expect(aside).not.toContain('lg:top-4')
  })

  it('NU1f AC-F2 되돌리기에 성공하면 포커스가 카드 영역으로 간다 (body·사라진 버튼에 남지 않게)', async () => {
    await open()
    await wrapper.get('[data-grade="AGAIN"]').trigger('click')
    await flushPromises()
    const undo = wrapper.get('[data-undo] button').element
    undo.focus()
    undo.click()
    await flushPromises()

    expect(wrapper.find('h2').text()).toBe('카드1')
    expect(document.activeElement).toBe(wrapper.get('[role="region"]').element)
  })

  it('NU1f AC-F2 이미 평가한 카드(REVIEW_PLAN_002)로 다음 카드에 넘어가도 포커스가 평가 버튼에 남지 않고 카드 영역으로 간다', async () => {
    vi.mocked(reviewPlansApi.gradeReviewPlan).mockRejectedValueOnce(
      apiError(409, { code: 'REVIEW_PLAN_002', message: '이미 평가한 복습입니다.' }),
    )
    await open()
    const good = wrapper.get('[data-grade="GOOD"]').element
    good.focus()
    good.click()
    await flushPromises()

    expect(wrapper.find('h2').text()).toBe('카드2')
    expect(document.activeElement).toBe(wrapper.get('[role="region"]').element)
    // 버튼에 포커스가 남았다면 1~4를 받지 않는다 (GradeButtons). 카드 영역이라 바로 받는다
    key('2', 'Digit2')
    await flushPromises()
    expect(reviewPlansApi.gradeReviewPlan).toHaveBeenLastCalledWith(2, 'HARD')
  })

  it('NU1f AC-F2 답을 펼치면 보이는 뒷면에도 카드 이름 제목(h2)이 있다 (앞면은 inert)', async () => {
    await open()
    expect(face('back').find('h2').exists()).toBe(false)

    await wrapper.get('[data-action="reveal"]').trigger('click')

    expect(face('back').get('h2').text()).toBe('카드1')
  })

  it('NU1f AC-G3 동작 줄이기면 전환 없이 바로 뒷면으로 바뀐다', async () => {
    mockMatchMedia(REDUCED)
    await open()
    const card = wrapper.get('[data-card]')
    expect(card.attributes('data-motion')).toBe('instant')
    expect(card.classes()).not.toContain('transition-transform')

    await wrapper.get('[data-action="reveal"]').trigger('click')
    expect(card.attributes('data-revealed')).toBe('true')
    expect(face('back').find('[data-answer]').exists()).toBe(true)
  })
})

describe('TodayReviewView 앞면 가리기·내 코드 (NU-3 AC6)', () => {
  const MY_CODE = {
    analysisId: 31,
    analysisTitle: 'studymate',
    fileId: 412,
    filePath: 'src/main/java/com/studymate/auth/JwtProvider.java',
    startLine: 24,
    endLine: 40,
  }
  const front = () => wrapper.get('[data-card] [data-face="front"]')
  const back = () => wrapper.get('[data-card] [data-face="back"]')

  it('AC6 myCode가 있으면 앞면은 제목과 "내 코드의 이 줄은 왜 이렇게 썼을까?"·파일이름:a–b만 보이고 요약은 없다', async () => {
    vi.mocked(reviewPlansApi.fetchTodayReview).mockResolvedValue({
      today: '2026-12-07',
      total: 1,
      items: [item(1, { myCode: MY_CODE })],
    })
    await open()

    expect(front().find('h2').text()).toBe('카드1')
    const prompt = front().get('[data-part="front-prompt"]')
    expect(prompt.text()).toContain('내 코드의 이 줄은 왜 이렇게 썼을까?')
    expect(prompt.get('[data-part="my-code-ref"]').text()).toBe('JwtProvider.java:24–40')
    expect(prompt.get('[data-part="my-code-ref"]').attributes('title')).toBe(MY_CODE.filePath)
    expect(front().text()).not.toContain('카드1 요약')
  })

  it('UX18 AC16 앞면에 내 코드 줄을 함께 보이고, 답을 보기 전에는 평가 버튼이 숨어 있다', async () => {
    const lines = Array.from({ length: 40 }, (_, i) => `    line ${i + 1}`)
    vi.mocked(analysesApi.fetchAnalysisFile).mockResolvedValue({ content: lines.join('\n') })
    vi.mocked(reviewPlansApi.fetchTodayReview).mockResolvedValue({
      today: '2026-12-07',
      total: 1,
      items: [item(1, { myCode: MY_CODE })],
    })
    await open()

    expect(analysesApi.fetchAnalysisFile).toHaveBeenCalledWith(31, 412)
    expect(front().get('[data-part="my-code-lines"]').text()).toBe(
      ['line 24', 'line 25', 'line 26', 'line 27', 'line 28'].join('\n'),
    )
    expect(wrapper.get('[data-role="grade-bar"]').isVisible()).toBe(false)
    await wrapper.get('[data-action="reveal"]').trigger('click')
    expect(wrapper.get('[data-role="grade-bar"]').isVisible()).toBe(true)
  })

  it('UX18 AC16 코드를 못 불러오면 코드 줄만 빠지고 질문과 파일 이름은 남는다', async () => {
    vi.mocked(analysesApi.fetchAnalysisFile).mockRejectedValue(new Error('x'))
    vi.mocked(reviewPlansApi.fetchTodayReview).mockResolvedValue({
      today: '2026-12-07',
      total: 1,
      items: [item(1, { myCode: MY_CODE })],
    })
    await open()

    expect(front().find('[data-part="my-code-lines"]').exists()).toBe(false)
    expect(front().get('[data-part="my-code-ref"]').text()).toBe('JwtProvider.java:24–40')
  })

  it('AC6 myCode가 없으면 앞면은 "이 개념을 내 말로 설명해 보세요"이고 요약은 없다', async () => {
    await open()

    expect(front().get('[data-part="front-prompt"]').text()).toBe('이 개념을 내 말로 설명해 보세요')
    expect(front().find('[data-part="my-code-ref"]').exists()).toBe(false)
    expect(front().text()).not.toContain('카드1 요약')
  })

  it('AC6 답 보기를 누르면 뒷면 맨 위에 요약과 "내 코드에서 보기" 링크(분석 파일 탭의 그 줄)가 보인다', async () => {
    vi.mocked(reviewPlansApi.fetchTodayReview).mockResolvedValue({
      today: '2026-12-07',
      total: 1,
      items: [item(1, { myCode: MY_CODE })],
    })
    await open()

    await wrapper.get('[data-action="reveal"]').trigger('click')

    const answer = back().get('[data-answer]')
    const summary = answer.get('[data-part="summary"]')
    expect(summary.text()).toBe('카드1 요약')
    const link = answer.get('[data-action="open-my-code"]')
    expect(link.text()).toContain('내 코드에서 보기')
    expect(link.attributes('href')).toBe('/analyses/31/map?tab=files&file=412&lines=24-40')
    // 요약·링크가 본문보다 먼저 온다
    const html = answer.html()
    expect(html.indexOf('카드1 요약')).toBeLessThan(html.indexOf('카드1 본문'))
    expect(html.indexOf('open-my-code')).toBeLessThan(html.indexOf('카드1 본문'))
  })

  it('AC6 myCode가 없으면 뒷면에 요약만 있고 내 코드 링크는 없다. 내 말로 설명하기·평가 버튼은 그대로다', async () => {
    await open()
    expect(wrapper.find('[data-action="reveal"]').exists()).toBe(true)

    await wrapper.get('[data-action="reveal"]').trigger('click')

    expect(back().get('[data-part="summary"]').text()).toBe('카드1 요약')
    expect(back().find('[data-action="open-my-code"]').exists()).toBe(false)
    expect(wrapper.find('[data-grade="GOOD"]').exists()).toBe(true)
  })
})

describe('TodayReviewView 입문 두 버튼 (UX-7 AC61)', () => {
  it('UX-7 AC61 입문 사용자는 "다시 볼래요"(AGAIN)·"알겠어요"(GOOD) 두 버튼이고 같은 평가 API를 부른다', async () => {
    await open('/review', 'BEGINNER')

    const buttons = wrapper.findAll('[data-grade]')
    expect(buttons.map((b) => b.attributes('data-grade'))).toEqual(['AGAIN', 'GOOD'])
    expect(buttons[0].text()).toContain('다시 볼래요')
    expect(buttons[1].text()).toContain('알겠어요')
    expect(wrapper.get('[data-message="grade-hint"]').text()).toContain('1·2 키')

    await buttons[1].trigger('click')
    await flushPromises()
    expect(reviewPlansApi.gradeReviewPlan).toHaveBeenCalledWith(1, 'GOOD')
    expect(wrapper.get('[data-undo]').text()).toContain('"알겠어요"를 골랐어요')

    key('1', 'Digit1')
    await flushPromises()
    expect(reviewPlansApi.gradeReviewPlan).toHaveBeenLastCalledWith(2, 'AGAIN')
  })

  it('UX-7 AC61 주니어·숙련은 지금 4버튼 그대로다', async () => {
    for (const level of ['JUNIOR', 'SENIOR']) {
      await open('/review', level)
      expect(wrapper.findAll('[data-grade]').map((b) => b.attributes('data-grade'))).toEqual([
        'AGAIN',
        'HARD',
        'GOOD',
        'EASY',
      ])
      wrapper.unmount()
      wrapper = null
    }
  })
})
