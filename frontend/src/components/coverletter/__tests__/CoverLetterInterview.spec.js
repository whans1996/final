import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createMemoryHistory, createRouter } from 'vue-router'
import CoverLetterInterview from '@/components/coverletter/CoverLetterInterview.vue'
import * as coverLettersApi from '@/api/coverLetters'
import * as interviewsApi from '@/api/interviews'
import { doneCheck, sentence } from './fixtures'

vi.mock('@/api/coverLetters', () => ({
  fetchCoverLetter: vi.fn(),
  requestCoverLetterQuestions: vi.fn(),
}))
vi.mock('@/api/interviews', () => ({ fetchInterview: vi.fn() }))

const Blank = { template: '<div />' }
const mounted = []

function apiError(message) {
  return { response: { data: { code: 'COVER_LETTER_409', message } } }
}

/** 문장 1(일부)·2(확인됨)·3(코드로 확인 불가) */
function checkWith(partial = {}) {
  return doneCheck({
    sentences: [
      sentence({ text: '저는 게시판 프로젝트에서 댓글 기능을 맡았습니다.' }),
      sentence({
        no: 2,
        claim: 'MyBatis 동적 SQL로 검색 조건 조합',
        label: 'CONFIRMED',
        evidence: [
          { fileId: 12, path: 'backend/board/BoardMapper.xml', startLine: 12, endLine: 30 },
        ],
      }),
      sentence({ no: 3, claim: '팀원과 매일 코드 리뷰', label: 'NOT_CODE', evidence: [] }),
    ],
    questionStatus: null,
    ...partial,
  })
}

function interviewQuestion(partial = {}) {
  return {
    id: 501,
    no: 1,
    category: 'TECH_CHOICE',
    question: '댓글 기능에서 트랜잭션 범위를 어떻게 정했나요?',
    keyPoints: ['서비스 메서드 단위'],
    evidence: [],
    concepts: [],
    answers: [],
    flowUnitId: null,
    coverLetterId: 31,
    coverLetterSentenceNo: 1,
    ...partial,
  }
}

function answer(partial = {}) {
  return {
    id: 901,
    questionId: 501,
    status: 'DONE',
    answer: '댓글 저장과 알림 기록을 한 트랜잭션으로 묶었습니다.',
    followUpOf: null,
    followUpNo: null,
    rubric: { evidence: 3, why: 3, tradeoff: 2, delivery: null, total: 62, consistency: 'SAME' },
    ...partial,
  }
}

function interview(questions) {
  return { analysisId: 42, status: 'NONE', questions }
}

async function mountSection(check) {
  const router = createRouter({
    history: createMemoryHistory(),
    routes: [
      { path: '/', component: Blank },
      { path: '/analyses/:id/map', component: Blank },
      { path: '/analyses/:id/talk', component: Blank },
    ],
  })
  await router.push('/')
  await router.isReady()
  const wrapper = mount(CoverLetterInterview, { props: { check }, global: { plugins: [router] } })
  mounted.push(wrapper)
  await flushPromises()
  return wrapper
}

beforeEach(() => {
  vi.resetAllMocks()
})
afterEach(() => {
  mounted.splice(0).forEach((w) => w.unmount())
  vi.useRealTimers()
})

describe('CoverLetterInterview 자소서 ↔ 코드 ↔ 면접 (FR-1f AC67·AC69)', () => {
  it('AC69 문장 ↔ 코드 근거 ↔ 내 면접 답변을 한 줄로 잇고, 코드로 확인 불가 문장은 뺀다', async () => {
    vi.mocked(interviewsApi.fetchInterview).mockResolvedValue(
      interview([
        interviewQuestion({
          answers: [
            answer({ id: 900, answer: '예전 답', rubric: null }),
            answer(),
            // 꼬리 질문 답은 최근 원래 답으로 치지 않는다
            answer({ id: 950, followUpOf: 901, answer: '꼬리 답' }),
          ],
        }),
        interviewQuestion({ id: 502, no: 2, coverLetterSentenceNo: 2, question: '동적 SQL은요?' }),
        // 다른 자소서·일반 질문은 표에 넣지 않는다
        interviewQuestion({ id: 503, coverLetterId: 99, question: '다른 자소서 질문' }),
        interviewQuestion({ id: 504, coverLetterId: null, coverLetterSentenceNo: null }),
      ]),
    )

    const wrapper = await mountSection(checkWith({ questionStatus: 'DONE' }))

    expect(interviewsApi.fetchInterview).toHaveBeenCalledWith(42, expect.anything())
    const rows = wrapper.findAll('[data-role="three-way"] tbody tr')
    expect(rows.map((r) => r.attributes('data-row-sentence'))).toEqual(['1', '2'])

    const first = rows[0]
    expect(first.text()).toContain('저는 게시판 프로젝트에서 댓글 기능을 맡았습니다.')
    expect(first.text()).toContain('일부')
    const evidence = first.get('[data-action="open-evidence"]')
    expect(evidence.text()).toBe('CommentService.java:20–41')
    expect(evidence.attributes('href')).toBe('/analyses/42/map?tab=files&file=11&lines=20-41')
    expect(first.findAll('[data-question]')).toHaveLength(1)
    expect(first.get('[data-role="answer"]').text()).toBe(
      '댓글 저장과 알림 기록을 한 트랜잭션으로 묶었습니다.',
    )
    expect(first.get('[data-role="total"]').text()).toBe('62/100점')
    expect(first.get('[data-consistency="SAME"]').text()).toContain('자소서와 같은 이야기')

    // 원문을 저장하지 않았으면 주장 요약으로 보이고, 아직 답하지 않은 질문은 말하기 방으로 잇는다
    const second = rows[1]
    expect(second.text()).toContain('MyBatis 동적 SQL로 검색 조건 조합')
    expect(second.get('[data-state="unanswered"]').text()).toContain('아직 답하지 않았어요')
    expect(second.get('[data-action="answer-in-talk"]').attributes('href')).toBe(
      '/analyses/42/talk',
    )
    expect(wrapper.text()).not.toContain('다른 자소서 질문')
    expect(wrapper.get('[data-state="done"]').text()).toContain('질문 2개')
  })

  it('AC67 "이 자소서로 면접 질문 만들기"를 누르면 요청하고, 끝날 때까지 다시 본 뒤 질문을 표에 잇는다', async () => {
    vi.useFakeTimers()
    vi.mocked(coverLettersApi.requestCoverLetterQuestions).mockResolvedValue({
      id: 31,
      questionStatus: 'PENDING',
    })
    vi.mocked(coverLettersApi.fetchCoverLetter)
      .mockResolvedValueOnce(checkWith({ questionStatus: 'PENDING' }))
      .mockResolvedValueOnce(checkWith({ questionStatus: 'DONE' }))
    vi.mocked(interviewsApi.fetchInterview).mockResolvedValue(interview([interviewQuestion()]))

    const wrapper = await mountSection(checkWith())

    // 만들기 전에는 면접 질문을 부르지 않고 표의 답 칸은 안내다
    expect(interviewsApi.fetchInterview).not.toHaveBeenCalled()
    expect(wrapper.find('[data-state="no-question"]').exists()).toBe(true)
    const button = wrapper.get('[data-action="request-questions"]')
    expect(button.text()).toBe('이 자소서로 면접 질문 만들기')

    await button.trigger('click')
    await flushPromises()

    expect(coverLettersApi.requestCoverLetterQuestions).toHaveBeenCalledWith(31)
    expect(wrapper.get('[data-state="pending"]').text()).toContain('만드는 중')
    expect(wrapper.find('[data-action="request-questions"]').exists()).toBe(false)

    await vi.advanceTimersByTimeAsync(3000)
    expect(wrapper.find('[data-state="pending"]').exists()).toBe(true)
    await vi.advanceTimersByTimeAsync(3000)
    await flushPromises()

    expect(coverLettersApi.fetchCoverLetter).toHaveBeenCalledTimes(2)
    expect(wrapper.get('[data-state="done"]').text()).toContain('질문 1개')
    expect(wrapper.get('[data-action="open-talk"]').attributes('href')).toBe('/analyses/42/talk')
    expect(wrapper.find('[data-question="501"]').exists()).toBe(true)
  })

  it('AC67 이미 만드는 중인 자소서를 열면 바로 이어서 확인한다', async () => {
    vi.mocked(coverLettersApi.fetchCoverLetter).mockResolvedValue(
      checkWith({ questionStatus: 'FAILED' }),
    )

    const wrapper = await mountSection(checkWith({ questionStatus: 'PENDING' }))

    expect(coverLettersApi.fetchCoverLetter).toHaveBeenCalledWith(31)
    // 실패로 끝나면 다시 만들기가 나온다
    expect(wrapper.get('[data-state="failed"]').text()).toContain('만들지 못했어요')
    expect(wrapper.get('[data-action="request-questions"]').text()).toBe('면접 질문 다시 만들기')
  })

  it('리뷰14 만드는 중 조회가 실패해도 이어서 확인하고, 5번 이어서 실패하면 멈춰 다시 확인을 보인다', async () => {
    vi.useFakeTimers()
    vi.mocked(interviewsApi.fetchInterview).mockResolvedValue(interview([]))
    vi.mocked(coverLettersApi.fetchCoverLetter)
      .mockRejectedValueOnce(new Error('network'))
      .mockResolvedValueOnce(checkWith({ questionStatus: 'PENDING' }))
      .mockRejectedValue(new Error('network'))
    const wrapper = await mountSection(checkWith({ questionStatus: 'PENDING' }))
    await vi.advanceTimersByTimeAsync(3000)
    expect(coverLettersApi.fetchCoverLetter).toHaveBeenCalledTimes(2)
    expect(wrapper.find('[data-error="questions"]').exists()).toBe(false)

    await vi.advanceTimersByTimeAsync(30_000)
    expect(coverLettersApi.fetchCoverLetter).toHaveBeenCalledTimes(7)
    expect(wrapper.find('[data-error="questions"]').exists()).toBe(true)
    expect(wrapper.find('[data-state="pending"]').exists()).toBe(false)

    vi.mocked(coverLettersApi.fetchCoverLetter).mockResolvedValue(
      checkWith({ questionStatus: 'DONE' }),
    )
    await wrapper.get('[data-action="recheck-questions"]').trigger('click')
    await flushPromises()
    expect(wrapper.find('[data-state="done"]').exists()).toBe(true)
    expect(wrapper.find('[data-error="questions"]').exists()).toBe(false)
  })

  it('AC67 요청이 거절되면(이미 만듦·한도) 서버 메시지를 보이고 버튼은 남는다', async () => {
    vi.mocked(coverLettersApi.requestCoverLetterQuestions).mockRejectedValue(
      apiError('이미 이 자소서로 면접 질문을 만들었거나 만드는 중입니다.'),
    )
    // 다시 읽어도 만드는 중이 아니면 처음 메시지를 그대로 보인다
    vi.mocked(coverLettersApi.fetchCoverLetter).mockResolvedValue(checkWith())

    const wrapper = await mountSection(checkWith())
    await wrapper.get('[data-action="request-questions"]').trigger('click')
    await flushPromises()

    expect(wrapper.get('[data-error="questions"]').text()).toBe(
      '이미 이 자소서로 면접 질문을 만들었거나 만드는 중입니다.',
    )
    expect(wrapper.find('[data-action="request-questions"]').exists()).toBe(true)
  })

  it('AC67 다른 탭에서 먼저 요청해 409를 받으면 상태를 다시 읽어 만드는 중을 이어 보인다', async () => {
    vi.mocked(coverLettersApi.requestCoverLetterQuestions).mockRejectedValue(
      apiError('이미 이 자소서로 면접 질문을 만들었거나 만드는 중입니다.'),
    )
    vi.mocked(coverLettersApi.fetchCoverLetter).mockResolvedValue(
      checkWith({ questionStatus: 'PENDING' }),
    )

    const wrapper = await mountSection(checkWith())
    await wrapper.get('[data-action="request-questions"]').trigger('click')
    await flushPromises()

    expect(wrapper.find('[data-error="questions"]').exists()).toBe(false)
    expect(wrapper.get('[data-state="pending"]').text()).toContain('만드는 중이에요')
  })

  it('AC67 코드로 확인할 문장이 하나도 없으면 버튼과 표 대신 안내만 보인다', async () => {
    const wrapper = await mountSection(
      checkWith({ sentences: [sentence({ label: 'NOT_CODE', evidence: [] })] }),
    )

    expect(wrapper.get('[data-state="no-sentence"]').text()).toContain('질문을 만들 수 없어요')
    expect(wrapper.find('[data-action="request-questions"]').exists()).toBe(false)
    expect(wrapper.find('[data-role="three-way"]').exists()).toBe(false)
  })

  it('AC69 면접 답을 못 불러오면 답 칸에만 에러와 다시 시도를 보인다', async () => {
    vi.mocked(interviewsApi.fetchInterview)
      .mockRejectedValueOnce({ response: { data: { message: '잠시 뒤 다시 시도해 주세요.' } } })
      .mockResolvedValueOnce(interview([interviewQuestion()]))

    const wrapper = await mountSection(checkWith({ questionStatus: 'DONE' }))

    expect(wrapper.get('[data-cell="answers"] [role="alert"]').text()).toContain(
      '잠시 뒤 다시 시도해 주세요.',
    )
    // 문장·근거 칸은 그대로 보인다
    expect(wrapper.find('[data-action="open-evidence"]').exists()).toBe(true)

    await wrapper.get('[data-action="retry-answers"]').trigger('click')
    await flushPromises()

    expect(wrapper.find('[data-question="501"]').exists()).toBe(true)
  })
})
