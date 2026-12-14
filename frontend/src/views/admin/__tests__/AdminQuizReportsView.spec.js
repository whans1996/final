import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises } from '@vue/test-utils'
import AdminQuizReportsView from '@/views/admin/AdminQuizReportsView.vue'
import * as reportsApi from '@/api/adminQuizReports'
import { useAuthStore } from '@/stores/auth'
import { routes } from '@/router'
import { mountAt } from '@/views/__tests__/viewTestUtils'

vi.mock('@/api/adminQuizReports', async (importOriginal) => ({
  ...(await importOriginal()),
  fetchQuizReports: vi.fn(),
  acceptQuizReport: vi.fn(),
  rejectQuizReport: vi.fn(),
}))

const ROWS = [
  {
    questionId: 412,
    analysisId: 87,
    type: 'OX',
    question: 'createArticle은 200을 반환한다.',
    choices: ['맞다', '아니다'],
    answerIndex: 1,
    code: null,
    explanation: 'status(201)로 201을 반환합니다.',
    evidence: { path: 'src/ArticlesApi.java', quote: 'return ResponseEntity.ok(' },
    reportCount: 2,
    reasons: { WRONG_ANSWER: 2 },
    comments: ['ok()를 반환합니다.'],
    lastReportedAt: '2026-12-15T10:21:00',
    status: 'OPEN',
  },
]

function asAdmin() {
  useAuthStore().setSession({
    accessToken: 'access-1',
    user: { id: 99, nickname: '운영자', level: 'SENIOR', role: 'ADMIN' },
  })
}

let mounted
async function mountView() {
  mounted = await mountAt(AdminQuizReportsView, '/admin/quiz-reports', {
    beforeNavigate: asAdmin,
    attachTo: document.body,
  })
  await flushPromises()
  return mounted
}

const dialogButton = (label) =>
  [...document.querySelector('[role="dialog"]').querySelectorAll('button')].find(
    (b) => b.textContent.trim() === label,
  )
const rows = (wrapper) => wrapper.findAll('[data-quiz-report-row]')

describe('AdminQuizReportsView (UC-2 AC15)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
    reportsApi.fetchQuizReports.mockResolvedValue({ items: ROWS, page: 1, size: 20, total: 1 })
  })

  afterEach(() => {
    mounted?.wrapper.unmount()
    document.body.innerHTML = ''
  })

  it('AC15 관리자 메뉴 "퀴즈 신고"이고 질문·표시된 정답·해설·근거·사유·설명을 보인다', async () => {
    const admin = routes.find((r) => r.path === '/admin')
    const child = admin.children.find((c) => c.path === 'quiz-reports')
    expect(child.meta.adminNav.label).toBe('퀴즈 신고')

    const { wrapper } = await mountView()

    expect(reportsApi.fetchQuizReports).toHaveBeenCalledWith({ status: 'OPEN', page: 1, size: 20 })
    const row = rows(wrapper)[0]
    expect(row.find('[data-part="question"]').text()).toBe('createArticle은 200을 반환한다.')
    expect(row.find('[data-answer]').text()).toContain('아니다')
    expect(row.text()).toContain('해설: status(201)로 201을 반환합니다.')
    expect(row.find('[data-part="evidence"]').text()).toContain('src/ArticlesApi.java')
    expect(row.findAll('[data-reason]').map((c) => c.text())).toEqual(['정답이 틀렸어요 2'])
    expect(row.find('[data-part="comments"]').text()).toContain('ok()를 반환합니다.')
  })

  it('AC15 "인정"은 확인 뒤 accept를 부르고 목록을 다시 받아 행이 빠진다', async () => {
    reportsApi.acceptQuizReport.mockResolvedValue()
    const { wrapper } = await mountView()
    reportsApi.fetchQuizReports.mockResolvedValue({ items: [], page: 1, size: 20, total: 0 })

    await rows(wrapper)[0].find('[data-action="accept-quiz-report"]').trigger('click')
    await flushPromises()
    dialogButton('인정').click()
    await flushPromises()

    expect(reportsApi.acceptQuizReport).toHaveBeenCalledWith(412)
    expect(rows(wrapper)).toHaveLength(0)
    expect(wrapper.text()).toContain('신고된 문항이 없어요')
  })

  it('AC15 "기각"은 reject를 부른다', async () => {
    reportsApi.rejectQuizReport.mockResolvedValue()
    const { wrapper } = await mountView()

    await rows(wrapper)[0].find('[data-action="reject-quiz-report"]').trigger('click')
    await flushPromises()
    dialogButton('기각').click()
    await flushPromises()

    expect(reportsApi.rejectQuizReport).toHaveBeenCalledWith(412)
  })

  it('AC15 상태 탭을 바꾸면 그 상태로 다시 받고 처리 버튼은 처리 전에만 보인다', async () => {
    const { wrapper } = await mountView()
    reportsApi.fetchQuizReports.mockResolvedValue({
      items: [{ ...ROWS[0], status: 'ACCEPTED' }],
      page: 1,
      size: 20,
      total: 1,
    })

    const tab = wrapper.findAll('[role="tab"]').find((t) => t.text() === '인정')
    await tab.trigger('click')
    await flushPromises()

    expect(reportsApi.fetchQuizReports).toHaveBeenLastCalledWith({
      status: 'ACCEPTED',
      page: 1,
      size: 20,
    })
    expect(wrapper.find('[data-action="accept-quiz-report"]').exists()).toBe(false)
  })
})
