import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises } from '@vue/test-utils'
import TodayReviewView from '@/views/reviewplan/TodayReviewView.vue'
import * as reviewPlansApi from '@/api/reviewPlans'
import * as learningApi from '@/api/learning'
import { apiError, mountAt } from './viewTestUtils'

vi.mock('@/api/reviewPlans')
vi.mock('@/api/learning')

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
async function open(path = '/review') {
  ;({ wrapper } = await mountAt(TodayReviewView, path, { attachTo: document.body }))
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
  it('WP-7 AC10 한 장씩 "1 / 2", 이름·요약이 보이고 본문은 접혀 있다가 스페이스로 펼친다', async () => {
    await open()

    expect(wrapper.find('[data-position]').text()).toBe('1 / 2')
    expect(wrapper.find('[data-card]').text()).toContain('밀린 복습 · 12월 5일')
    expect(wrapper.find('h2').text()).toBe('카드1')
    expect(wrapper.text()).toContain('카드1 요약')
    expect(wrapper.find('[data-answer]').exists()).toBe(false)

    key(' ', 'Space')
    await flushPromises()
    expect(wrapper.find('[data-answer]').text()).toContain('카드1 본문')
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
    expect(wrapper.find('[data-action="review-plans"]').attributes('href')).toBe('/review-plans')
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
