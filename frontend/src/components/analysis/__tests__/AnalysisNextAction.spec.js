import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount, RouterLinkStub } from '@vue/test-utils'
import AnalysisNextAction from '@/components/analysis/AnalysisNextAction.vue'
import * as analysesApi from '@/api/analyses'
import * as quizzesApi from '@/api/quizzes'

vi.mock('@/api/analyses')
vi.mock('@/api/quizzes')

async function mountAction(props) {
  const w = mount(AnalysisNextAction, {
    props: { analysisId: 42, ...props },
    global: { stubs: { RouterLink: RouterLinkStub } },
  })
  await flushPromises()
  return w
}

const link = (w) => w.findComponent(RouterLinkStub)

describe('AnalysisNextAction (WP-5 AC11)', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  it('WP5_AC11 내 분석에 DONE 흐름이 없으면 "실행 흐름 하나 만들기 →"(흐름 탭)', async () => {
    analysesApi.fetchAnalysisFlows.mockResolvedValue([{ id: 1, status: 'FAILED' }])
    const w = await mountAction({ mine: true, quizStatus: 'READY' })
    expect(link(w).text()).toBe('실행 흐름 하나 만들기 →')
    expect(link(w).props('to')).toEqual({ query: { tab: 'flows' } })
    expect(quizzesApi.fetchAnalysisQuiz).not.toHaveBeenCalled()
  })

  it('WP5_AC11 흐름이 있고 퀴즈 READY인데 아직 안 풀었으면 "확인 퀴즈 풀기 →"', async () => {
    analysesApi.fetchAnalysisFlows.mockResolvedValue([{ id: 1, status: 'DONE' }])
    quizzesApi.fetchAnalysisQuiz.mockResolvedValue({ quizId: 3, lastAttempt: null })
    const w = await mountAction({ mine: true, quizStatus: 'READY' })
    expect(link(w).text()).toBe('확인 퀴즈 풀기 →')
    expect(link(w).props('to')).toEqual({ query: { tab: 'quiz' } })
  })

  it('UX-7 AC8 입문 분석은 흐름이 없어도 안 푼 퀴즈를 먼저 권하고, 퀴즈를 풀었으면 흐름 만들기로', async () => {
    analysesApi.fetchAnalysisFlows.mockResolvedValue([])
    quizzesApi.fetchAnalysisQuiz.mockResolvedValue({ quizId: 3, lastAttempt: null })
    const w = await mountAction({ mine: true, quizStatus: 'READY', level: 'BEGINNER' })
    expect(link(w).text()).toBe('확인 퀴즈 풀기 →')

    quizzesApi.fetchAnalysisQuiz.mockResolvedValue({ quizId: 3, lastAttempt: { attemptId: 9 } })
    const solved = await mountAction({ mine: true, quizStatus: 'READY', level: 'BEGINNER' })
    expect(link(solved).text()).toBe('실행 흐름 하나 만들기 →')
  })

  it('WP5_AC11 퀴즈를 풀었거나 READY가 아니면 "오늘 복습하기 →"(/review)', async () => {
    analysesApi.fetchAnalysisFlows.mockResolvedValue([{ id: 1, status: 'DONE' }])
    quizzesApi.fetchAnalysisQuiz.mockResolvedValue({ quizId: 3, lastAttempt: { attemptId: 9 } })
    const solved = await mountAction({ mine: true, quizStatus: 'READY' })
    expect(link(solved).text()).toBe('오늘 복습하기 →')
    expect(link(solved).props('to')).toBe('/review')

    const failed = await mountAction({ mine: true, quizStatus: 'FAILED' })
    expect(link(failed).text()).toBe('오늘 복습하기 →')
  })

  it('이슈466_AC1 퀴즈를 끝낸 내 분석의 다음 행동 끝에 개념 카드·이 프로젝트 면접 준비 링크가 붙는다', async () => {
    analysesApi.fetchAnalysisFlows.mockResolvedValue([{ id: 1, status: 'DONE' }])
    quizzesApi.fetchAnalysisQuiz.mockResolvedValue({ quizId: 3, lastAttempt: { attemptId: 9 } })
    const w = await mountAction({ mine: true, quizStatus: 'READY', projectId: 5 })
    expect(w.find('[data-next-extra]').exists()).toBe(true)
    const links = w.findAllComponents(RouterLinkStub)
    expect(links.map((l) => l.props('to'))).toEqual([
      '/review',
      { query: { tab: 'concepts' } },
      '/projects/5/interview',
    ])

    const noProject = await mountAction({ mine: true, quizStatus: 'READY' })
    expect(noProject.findAllComponents(RouterLinkStub).map((l) => l.props('to'))).toEqual([
      '/review',
      { query: { tab: 'concepts' } },
    ])
  })

  it('NU-2 AC1 640 미만에서는 끝 단계 링크를 숨기고 머리를 낮춰 탭 줄이 첫 화면에 들어오게 한다', async () => {
    analysesApi.fetchAnalysisFlows.mockResolvedValue([{ id: 1, status: 'DONE' }])
    quizzesApi.fetchAnalysisQuiz.mockResolvedValue({ quizId: 3, lastAttempt: { attemptId: 9 } })
    const w = await mountAction({ mine: true, quizStatus: 'READY', projectId: 5 })
    const extra = w.find('[data-next-extra]')
    expect(extra.classes()).toEqual(expect.arrayContaining(['hidden', 'sm:flex']))
    const section = w.find('[data-section="next-action"]')
    expect(section.classes()).toEqual(expect.arrayContaining(['py-3', 'sm:py-5']))
    expect(w.find('[data-e2e="next-action"]').classes()).toEqual(
      expect.arrayContaining(['min-h-11', 'sm:min-h-13']),
    )
  })

  it('이슈466_AC1 흐름·퀴즈가 남은 단계에서는 끝 단계 링크를 붙이지 않는다', async () => {
    analysesApi.fetchAnalysisFlows.mockResolvedValue([{ id: 1, status: 'DONE' }])
    quizzesApi.fetchAnalysisQuiz.mockResolvedValue({ quizId: 3, lastAttempt: null })
    const w = await mountAction({ mine: true, quizStatus: 'READY', projectId: 5 })
    expect(w.findAllComponents(RouterLinkStub)).toHaveLength(1)
  })

  it('WP5_AC11 남의 공개 분석은 "코드 지도 보기 →"만 보이고 아무것도 부르지 않는다', async () => {
    const w = await mountAction({ mine: false })
    expect(link(w).text()).toBe('코드 지도 보기 →')
    expect(link(w).props('to')).toEqual({ query: { tab: 'structure' } })
    expect(analysesApi.fetchAnalysisFlows).not.toHaveBeenCalled()
  })

  it('WP5_AC11 판단 전에는 그리지 않고, 흐름을 못 불러오면 그 조건을 건너뛴다', async () => {
    let resolve
    analysesApi.fetchAnalysisFlows.mockReturnValue(new Promise((r) => (resolve = r)))
    const w = mount(AnalysisNextAction, {
      props: { analysisId: 42, mine: true },
      global: { stubs: { RouterLink: RouterLinkStub } },
    })
    expect(w.find('[data-section="next-action"]').exists()).toBe(false)
    resolve([])
    await flushPromises()
    expect(link(w).text()).toBe('실행 흐름 하나 만들기 →')

    analysesApi.fetchAnalysisFlows.mockRejectedValue(new Error('x'))
    const failed = await mountAction({ mine: true, quizStatus: null })
    expect(link(failed).text()).toBe('오늘 복습하기 →')
  })

  it('WP5_AC11 흐름이 새로 끝나거나(refreshKey) 퀴즈 상태가 바뀌면 다시 판단한다 (Codex #434)', async () => {
    analysesApi.fetchAnalysisFlows.mockResolvedValue([])
    quizzesApi.fetchAnalysisQuiz.mockResolvedValue({ quizId: 3, lastAttempt: null })
    const w = await mountAction({ mine: true, quizStatus: 'FAILED' })
    expect(link(w).text()).toBe('실행 흐름 하나 만들기 →')

    analysesApi.fetchAnalysisFlows.mockResolvedValue([{ id: 1, status: 'DONE' }])
    await w.setProps({ refreshKey: 1 })
    await flushPromises()
    expect(link(w).text()).toBe('오늘 복습하기 →')

    await w.setProps({ quizStatus: 'READY' })
    await flushPromises()
    expect(link(w).text()).toBe('확인 퀴즈 풀기 →')
  })
})
