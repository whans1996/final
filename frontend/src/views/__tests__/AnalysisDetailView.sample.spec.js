// WP-4 AC16·AC17: 샘플 체험 목록에서 연 분석 상세(?sample=1)
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises } from '@vue/test-utils'
import * as analysesApi from '@/api/analyses'
import * as samplesApi from '@/api/samples'
import http from '@/api/http'
import { useAuthStore } from '@/stores/auth'
import { mountAt, RouterViewHost } from './viewTestUtils'

vi.mock('@/api/analyses')
vi.mock('@/api/samples')
vi.mock('@/api/jobs')
vi.mock('@/api/analysisExplanations')
vi.mock('@/api/challenges')
vi.mock('@/api/aiUsage', async () => {
  const { usage } = await import('@/components/usage/__tests__/fixtures')
  return { fetchAiUsage: vi.fn(() => Promise.resolve(usage())) }
})

function detail(partial) {
  return {
    id: 42,
    title: '샘플 todo',
    memo: null,
    mine: false,
    owner: { id: 7, nickname: 'vibenote' },
    project: null,
    version: null,
    projectName: 'todo-app',
    sourceType: 'ZIP',
    sourceUrl: null,
    level: 'BEGINNER',
    status: 'DONE',
    progress: 100,
    isPublic: true,
    maxFlows: 6,
    createdAt: '2026-12-01T10:00:00+09:00',
    fileCount: 2,
    explainedFileCount: 2,
    indexedFileCount: 2,
    droppedFileCount: 0,
    liteMode: false,
    quizStatus: 'READY',
    quizRegenerationsLeft: 0,
    overview: { summary: '요약', techStack: [], layers: [], readingOrder: [], apis: [] },
    ...partial,
  }
}

const quiz = {
  analysisId: 42,
  questions: [
    {
      id: 1,
      question: '질문',
      choices: ['가', '나'],
      answerIndex: 0,
      explanation: '해설',
      conceptId: null,
    },
  ],
}

async function mount(path, { login = false } = {}) {
  const mounted = await mountAt(RouterViewHost, path, {
    beforeNavigate: login
      ? () =>
          useAuthStore().setSession({
            accessToken: 'a',
            user: { id: 1, nickname: '회원', level: 'JUNIOR', role: 'USER' },
          })
      : undefined,
  })
  await flushPromises()
  return mounted
}

const tabNames = (wrapper) => wrapper.findAll('[role="tab"]').map((t) => t.text())

describe('AnalysisDetailView 샘플 체험 (WP-4 AC16·AC17)', () => {
  let post

  beforeEach(() => {
    vi.resetAllMocks()
    vi.useFakeTimers({ toFake: ['setTimeout', 'clearTimeout'] })
    analysesApi.fetchAnalysis.mockResolvedValue(detail())
    analysesApi.fetchAnalysisStatus.mockResolvedValue({
      analysisId: 42,
      status: 'DONE',
      progress: 100,
      errorCode: null,
      errorMessage: null,
    })
    analysesApi.fetchAnalysisConcepts.mockResolvedValue({
      items: [],
      pendingCount: 0,
      hiddenConcepts: [],
    })
    samplesApi.fetchSampleQuiz.mockResolvedValue(quiz)
    post = vi.spyOn(http, 'post')
  })

  afterEach(() => {
    vi.useRealTimers()
    vi.restoreAllMocks()
  })

  it('AC16 비회원은 띠를 보고, 3단계를 누르면 퀴즈 탭에서 샘플 퀴즈를 화면에서만 푼다', async () => {
    const { wrapper, router } = await mount('/analyses/42?sample=1')

    expect(wrapper.find('[data-section="sample-tour"]').exists()).toBe(true)
    // FR-1a AC11: 샘플 비회원도 방 네 개를 오간다
    expect(wrapper.findAll('[data-role="journey-rail"] [data-room]')).toHaveLength(4)
    expect(wrapper.find('[data-section="sample-tour"] [data-action="sample-cta"]').text()).toBe(
      '가입하고 내 코드로 분석하기',
    )

    await wrapper.findAll('[data-section="sample-tour"] [data-station]')[2].trigger('click')
    await flushPromises()
    expect(router.currentRoute.value.path).toBe('/analyses/42/learn')
    expect(router.currentRoute.value.query).toMatchObject({ sample: '1', tab: 'quiz' })
    expect(tabNames(wrapper)).toContain('퀴즈')
    expect(wrapper.find('[data-section="sample-quiz"]').exists()).toBe(true)
    expect(samplesApi.fetchSampleQuiz).toHaveBeenCalledWith(42, undefined)

    await wrapper.find('[data-question-id="1"] [data-choice="0"] input').trigger('change')
    await wrapper.find('[data-action="grade"]').trigger('click')
    expect(wrapper.find('[data-message="score"]').text()).toBe('1문제 중 1개 맞았어요')
    expect(post).not.toHaveBeenCalled()
  })

  it('AC16 ?sample=1이 없으면 띠도 남의 퀴즈 탭도 없다', async () => {
    const { wrapper } = await mount('/analyses/42/learn')
    expect(wrapper.find('[data-section="sample-tour"]').exists()).toBe(false)
    expect(tabNames(wrapper)).not.toContain('퀴즈')
  })

  it('AC17 회원도 같은 띠를 보되 끝 버튼은 "내 코드로 분석하기"이고, 퀴즈 탭은 내 퀴즈가 아니라 샘플 퀴즈다', async () => {
    const { wrapper } = await mount('/analyses/42?sample=1&tab=quiz', { login: true })

    const cta = wrapper.find('[data-section="sample-tour"] [data-action="sample-cta"]')
    expect(cta.text()).toBe('내 코드로 분석하기')
    expect(cta.attributes('href')).toBe('/analyses/new')
    expect(wrapper.find('[data-section="sample-quiz"]').exists()).toBe(true)
    expect(post).not.toHaveBeenCalled()
  })

  it('FR-1a AC11 샘플 비회원은 방 네 개를 LLM 호출 없이 열고, 서랍은 카드 탭만, 말하기 방은 가입 안내다', async () => {
    const { wrapper, router } = await mount('/analyses/42/talk?sample=1')

    expect(wrapper.get('[data-message="talk-signup"]').text()).toContain('가입하고 답해 보기')
    // 길잡이 버튼은 비회원에게 "개념 카드"이고, 서랍에 묻기 탭 대신 가입 안내가 있다
    const guide = wrapper.get('[data-action="open-drawer"]')
    expect(guide.text()).toBe('개념 카드')
    await guide.trigger('click')
    await flushPromises()
    expect(router.currentRoute.value.query).toMatchObject({ sample: '1', drawer: 'card' })
    const drawer = wrapper.get('aside[data-role="side-drawer"]')
    expect(drawer.findAll('[role="tab"]').map((t) => t.text())).toEqual(['개념 카드'])
    expect(drawer.find('[data-message="drawer-signup"]').exists()).toBe(true)
    // UX-17 AC39: 가입하면 보던 분석으로 돌아온다
    expect(drawer.get('[data-action="drawer-signup"]').attributes('href')).toMatch(
      /^\/signup\?redirect=\/analyses\/42/,
    )
    expect(wrapper.findComponent({ name: 'CodeQaPanel' }).exists()).toBe(false)

    for (const room of ['OVERVIEW', 'MAP', 'LEARN']) {
      await wrapper.get(`[data-role="journey-rail"] [data-room="${room}"]`).trigger('click')
      await flushPromises()
      expect(router.currentRoute.value.query.sample).toBe('1')
    }
    // 묻기·LLM을 부르는 쓰기 요청은 없다
    expect(post).not.toHaveBeenCalled()
  })
})
