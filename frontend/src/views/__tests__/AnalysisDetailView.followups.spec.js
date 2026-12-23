// FR-1a 후속: #580 지도 방이 열리면 첫 여정 "지도 보기" 칸, #589 방을 오가도 풀던 퀴즈 답 보존,
// #582 지도 방 개념 링크 → 서랍 카드(AC7)·지도·배우기·말하기 방의 사실/해석 표시(AC9)
import { afterEach, beforeAll, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises } from '@vue/test-utils'
import * as analysesApi from '@/api/analyses'
import * as samplesApi from '@/api/samples'
import * as quizzesApi from '@/api/quizzes'
import * as conceptsApi from '@/api/concepts'
import { useAuthStore } from '@/stores/auth'
import { resetJourneys } from '@/composables/useJourney'
import { mapSeen } from '@/utils/firstJourney'
import { mountAt, RouterViewHost } from './viewTestUtils'

vi.mock('@/api/analyses')
vi.mock('@/api/samples')
vi.mock('@/api/concepts')
vi.mock('@/api/quizzes')
vi.mock('@/api/challenges')
vi.mock('@/api/interviews')
vi.mock('@/api/analysisExplanations')
vi.mock('@/api/jobs')
vi.mock('@/components/graph/StructureGraph.vue', async () => {
  const { defineComponent, h } = await import('vue')
  return {
    __esModule: true,
    default: defineComponent({ name: 'StructureGraph', setup: () => () => h('div') }),
  }
})
vi.mock('@/api/aiUsage', async () => {
  const { usage } = await import('@/components/usage/__tests__/fixtures')
  return { fetchAiUsage: vi.fn(() => Promise.resolve(usage())) }
})

function login() {
  useAuthStore().setSession({
    accessToken: 'access-1',
    user: { id: 1, nickname: '코딩초보', level: 'JUNIOR', role: 'USER' },
  })
}

function detail(partial) {
  return {
    id: 42,
    title: 'todo-app',
    memo: null,
    mine: true,
    owner: { id: 1, nickname: '코딩초보' },
    projectName: 'todo-app',
    project: null,
    sourceType: 'ZIP',
    level: 'JUNIOR',
    status: 'DONE',
    progress: 100,
    isPublic: true,
    maxFlows: 6,
    fileCount: 2,
    explainedFileCount: 2,
    liteMode: false,
    quizStatus: 'READY',
    quizRegenerationsLeft: 0,
    overview: { summary: '요약', techStack: [], layers: [], readingOrder: [], apis: [] },
    ...partial,
  }
}

const sampleQuiz = (analysisId = 42) => ({
  analysisId,
  questions: [1, 2].map((id) => ({
    id,
    question: `질문 ${id}`,
    choices: ['가', '나'],
    answerIndex: 0,
    explanation: '해설',
    conceptId: null,
  })),
})

const memberQuiz = {
  quizId: 3,
  analysisId: 42,
  questions: [1, 2].map((n) => ({
    id: 20 + n,
    no: n,
    question: `질문 ${n}`,
    choices: ['a', 'b', 'c', 'd'],
  })),
  lastAttempt: null,
}

async function mountDetail(path, { guest = false, attachTo } = {}) {
  const mounted = await mountAt(RouterViewHost, path, {
    beforeNavigate: guest ? undefined : login,
    attachTo,
  })
  await flushPromises()
  return mounted
}

async function go(router, path) {
  await router.push(path)
  await flushPromises()
}

const checked = (wrapper, questionId, choice) =>
  wrapper.get(`[data-question-id="${questionId}"] [data-choice="${choice}"] input`).element.checked

// 방 화면을 미리 불러 둔다: 같은 PC에서 다른 검증이 함께 돌면 첫 테스트가 화면을 처음 불러오다 시간 제한을 넘는다 (#278)
beforeAll(
  () =>
    Promise.all([
      import('@/views/AnalysisDetailView.vue'),
      import('@/views/analysis/rooms/OverviewRoom.vue'),
      import('@/views/analysis/rooms/MapRoom.vue'),
      import('@/views/analysis/rooms/LearnRoom.vue'),
      import('@/views/analysis/rooms/TalkRoom.vue'),
    ]),
  60000,
)

beforeEach(() => {
  vi.resetAllMocks()
  resetJourneys()
  localStorage.clear()
  sessionStorage.clear()
  vi.useFakeTimers({ toFake: ['setTimeout', 'clearTimeout'] })
  analysesApi.fetchAnalysisStatus.mockImplementation((id) =>
    Promise.resolve({ analysisId: id, status: 'DONE', progress: 100 }),
  )
  analysesApi.fetchAnalysis.mockImplementation((id) => Promise.resolve(detail({ id })))
  analysesApi.fetchAnalysisFiles.mockResolvedValue([])
  analysesApi.fetchAnalysisFlows.mockResolvedValue([])
  analysesApi.fetchAnalysisConcepts.mockResolvedValue({ items: [], pendingCount: 0 })
  analysesApi.fetchFlowUnits.mockResolvedValue({ status: 'NONE', units: [], summary: null })
  analysesApi.fetchConversations.mockResolvedValue({ items: [], page: 1, size: 20, total: 0 })
  samplesApi.fetchSampleQuiz.mockImplementation((id) => Promise.resolve(sampleQuiz(id)))
  quizzesApi.fetchAnalysisQuiz.mockResolvedValue(memberQuiz)
  quizzesApi.fetchQuizAttempts.mockResolvedValue([])
})

afterEach(() => {
  vi.useRealTimers()
})

describe('지도 방이 열리면 첫 여정 "지도 보기" 칸을 채운다 (#580, FR-1g AC84)', () => {
  it('회원이 지도 방을 열면 이 브라우저에 회원별로 남긴다', async () => {
    await mountDetail('/analyses/42/map')
    expect(mapSeen(1)).toBe(true)
    expect(mapSeen(2)).toBe(false)
  })

  it('한눈에 방만 열어서는 남기지 않고, 지도 방으로 옮기면 남긴다', async () => {
    const { wrapper } = await mountDetail('/analyses/42')
    expect(mapSeen(1)).toBe(false)

    await wrapper.get('[data-role="journey-rail"] [data-room="MAP"]').trigger('click')
    await flushPromises()
    expect(mapSeen(1)).toBe(true)
  })

  it('비회원은 남기지 않는다', async () => {
    analysesApi.fetchAnalysis.mockResolvedValue(detail({ mine: false }))
    await mountDetail('/analyses/42/map?sample=1', { guest: true })
    expect(Object.keys(localStorage).filter((k) => k.includes('firstJourney'))).toEqual([])
  })

  it('회원이 샘플·남의 공개 분석의 지도 방을 구경해서는 남기지 않는다', async () => {
    analysesApi.fetchAnalysis.mockResolvedValue(
      detail({ mine: false, owner: { id: 7, nickname: '다른 회원' } }),
    )
    await mountDetail('/analyses/42/map?sample=1')
    expect(mapSeen(1)).toBe(false)
  })
})

describe('방을 오가도 풀던 답이 남는다 (#589)', () => {
  it('샘플 퀴즈에서 고른 답은 지도 방에 다녀와도 그대로다', async () => {
    const { wrapper, router } = await mountDetail('/analyses/42/learn?sample=1&tab=quiz', {
      guest: true,
    })
    await wrapper.get('[data-question-id="1"] [data-choice="1"] input').trigger('change')
    expect(checked(wrapper, 1, 1)).toBe(true)

    await wrapper.get('[data-role="journey-rail"] [data-room="MAP"]').trigger('click')
    await flushPromises()
    expect(router.currentRoute.value.path).toBe('/analyses/42/map')
    expect(wrapper.find('[data-section="sample-quiz"]').exists()).toBe(false)

    await go(router, '/analyses/42/learn?sample=1&tab=quiz')
    expect(checked(wrapper, 1, 1)).toBe(true)
    expect(checked(wrapper, 2, 0)).toBe(false)
    expect(wrapper.find('[data-message="score"]').exists()).toBe(false)
  })

  it('샘플 퀴즈 채점 결과도 방을 다녀오면 그대로고, "다시 풀기"로 지운 뒤에는 빈 채로 남는다', async () => {
    const { wrapper, router } = await mountDetail('/analyses/42/learn?sample=1&tab=quiz', {
      guest: true,
    })
    await wrapper.get('[data-question-id="1"] [data-choice="0"] input').trigger('change')
    await wrapper.get('[data-question-id="2"] [data-choice="1"] input').trigger('change')
    await wrapper.get('[data-action="grade"]').trigger('click')
    expect(wrapper.get('[data-message="score"]').text()).toBe('2문제 중 1개 맞았어요')

    await go(router, '/analyses/42/talk?sample=1')
    await go(router, '/analyses/42/learn?sample=1&tab=quiz')
    expect(wrapper.get('[data-message="score"]').text()).toBe('2문제 중 1개 맞았어요')
    expect(wrapper.get('[data-question-id="2"] [data-verdict]').attributes('data-verdict')).toBe(
      'wrong',
    )

    await wrapper.get('[data-action="retry-quiz"]').trigger('click')
    await go(router, '/analyses/42/map?sample=1')
    await go(router, '/analyses/42/learn?sample=1&tab=quiz')
    expect(wrapper.find('[data-message="score"]').exists()).toBe(false)
    expect(checked(wrapper, 1, 0)).toBe(false)
  })

  it('다른 분석으로 가면 풀던 답을 버린다 (같은 문항 번호여도 섞이지 않는다)', async () => {
    const { wrapper, router } = await mountDetail('/analyses/42/learn?sample=1&tab=quiz', {
      guest: true,
    })
    await wrapper.get('[data-question-id="1"] [data-choice="1"] input').trigger('change')

    await go(router, '/analyses/43/learn?sample=1&tab=quiz')
    expect(samplesApi.fetchSampleQuiz).toHaveBeenCalledWith(43, undefined)
    expect(checked(wrapper, 1, 1)).toBe(false)

    // 돌아와도 앞 분석에서 고른 답은 없다 (분석 화면을 떠난 것과 같다)
    await go(router, '/analyses/42/learn?sample=1&tab=quiz')
    expect(checked(wrapper, 1, 1)).toBe(false)
  })

  const pick = (wrapper, index) =>
    wrapper.get(`[data-question] input[type="radio"][value="${index}"]`).setValue(true)
  async function oneNext(wrapper) {
    await wrapper.get('[data-action="one-next"]').trigger('click')
    await flushPromises()
  }
  const picked = (wrapper, index) =>
    wrapper.get(`[data-question] input[type="radio"][value="${index}"]`).element.checked

  it('회원 퀴즈는 답을 고르다 지도 방에 다녀와도(떠나기 확인 뒤) 풀던 문항과 고른 답에서 이어진다', async () => {
    const { wrapper, router } = await mountDetail('/analyses/42/learn?tab=quiz', {
      attachTo: document.body,
    })
    await wrapper.get('[data-action="start-quiz"]').trigger('click')
    await pick(wrapper, 2)
    await oneNext(wrapper)
    await pick(wrapper, 1)
    expect(wrapper.get('[data-message="one-progress"]').text()).toContain('2 / 2')

    // 답을 고른 채 방을 옮기면 묻고, "떠나기"를 눌러야 옮긴다
    const moving = router.push('/analyses/42/map')
    await flushPromises()
    expect(router.currentRoute.value.path).toBe('/analyses/42/learn')
    const leave = [...document.body.querySelectorAll('[data-action="confirm"]')].find((b) =>
      b.textContent.includes('떠나기'),
    )
    leave.click()
    await moving
    await flushPromises()
    expect(router.currentRoute.value.path).toBe('/analyses/42/map')
    expect(wrapper.find('[data-section="quiz-one"]').exists()).toBe(false)

    await go(router, '/analyses/42/learn?tab=quiz')
    expect(wrapper.find('[data-action="start-quiz"]').exists()).toBe(false)
    expect(wrapper.get('[data-message="one-progress"]').text()).toContain('2 / 2')
    expect(picked(wrapper, 1)).toBe(true)
    await wrapper.get('[data-action="one-prev"]').trigger('click')
    expect(picked(wrapper, 2)).toBe(true)
    wrapper.unmount()
  })

  it('회원 퀴즈를 제출한 뒤 정답 보기 중에 근거 코드를 보러 지도 방에 다녀와도 보던 문항의 정답·해설이 남는다', async () => {
    const result = (questionId, selectedIndex, correct) => ({
      questionId,
      no: questionId - 20,
      question: `질문 ${questionId - 20}`,
      choices: ['a', 'b', 'c', 'd'],
      selectedIndex,
      answerIndex: correct ? selectedIndex : 3,
      correct,
      explanation: `해설 ${questionId - 20}`,
      concept: null,
      review: null,
      evidence: null,
    })
    quizzesApi.submitQuizAttempt.mockResolvedValue({
      attemptId: 9,
      score: 1,
      total: 2,
      createdAt: '2026-12-22T10:00:00+09:00',
      results: [result(21, 0, true), result(22, 1, false)],
      reviewAdded: [],
    })
    const { wrapper, router } = await mountDetail('/analyses/42/learn?tab=quiz')
    await wrapper.get('[data-action="start-quiz"]').trigger('click')
    await pick(wrapper, 0)
    await oneNext(wrapper)
    await pick(wrapper, 1)
    await oneNext(wrapper)
    expect(wrapper.get('[data-message="one-score"]').text()).toBe('2문항 중 1문항 맞혔어요')
    await oneNext(wrapper)
    expect(wrapper.get('[data-message="one-progress"]').text()).toContain('2 / 2')

    // 제출했으니 떠나기 확인 없이 옮긴다
    await go(router, '/analyses/42/map')
    expect(router.currentRoute.value.path).toBe('/analyses/42/map')
    await go(router, '/analyses/42/learn?tab=quiz')

    expect(quizzesApi.submitQuizAttempt).toHaveBeenCalledTimes(1)
    expect(wrapper.get('[data-message="one-score"]').text()).toBe('2문항 중 1문항 맞혔어요')
    expect(wrapper.get('[data-message="one-progress"]').text()).toContain('2 / 2')
    expect(wrapper.get('[data-message="one-progress"]').text()).toContain('정답 보기')
    expect(wrapper.get('[data-section="quiz-one"]').text()).toContain('해설 2')

    // 다시 풀기를 누르면 채점 결과를 버리고, 방을 다녀와도 새로 푸는 화면이다
    await oneNext(wrapper)
    await wrapper.get('[data-action="retry-all"]').trigger('click')
    await go(router, '/analyses/42/map')
    await go(router, '/analyses/42/learn?tab=quiz')
    expect(wrapper.find('[data-message="one-score"]').exists()).toBe(false)
    expect(wrapper.get('[data-message="one-progress"]').text()).toContain('1 / 2')
  })

  it('제출 뒤 방을 다녀온 사이 문항이 늘었으면(문항 더 만들기·숨김 풀기) 예전 채점 결과를 버리고 새로 푼다 (PR #600 Codex)', async () => {
    quizzesApi.submitQuizAttempt.mockResolvedValue({
      attemptId: 9,
      score: 2,
      total: 2,
      createdAt: '2026-12-22T10:00:00+09:00',
      results: [21, 22].map((questionId) => ({
        questionId,
        no: questionId - 20,
        question: `질문 ${questionId - 20}`,
        choices: ['a', 'b', 'c', 'd'],
        selectedIndex: 0,
        answerIndex: 0,
        correct: true,
        explanation: '해설',
        concept: null,
        review: null,
        evidence: null,
      })),
      reviewAdded: [],
    })
    const { wrapper, router } = await mountDetail('/analyses/42/learn?tab=quiz')
    await wrapper.get('[data-action="start-quiz"]').trigger('click')
    await pick(wrapper, 0)
    await oneNext(wrapper)
    await pick(wrapper, 0)
    await oneNext(wrapper)
    expect(wrapper.get('[data-message="one-score"]').text()).toBe('2문항 중 2문항 맞혔어요')

    // 다녀온 사이 문항이 하나 늘었다: 예전 결과의 문항은 모두 남아 있지만 목록이 달라졌다
    quizzesApi.fetchAnalysisQuiz.mockResolvedValue({
      ...memberQuiz,
      questions: [
        ...memberQuiz.questions,
        { id: 23, no: 3, question: '질문 3', choices: ['a', 'b', 'c', 'd'] },
      ],
    })
    await go(router, '/analyses/42/map')
    await go(router, '/analyses/42/learn?tab=quiz')

    expect(wrapper.find('[data-message="one-score"]').exists()).toBe(false)
    const progress = wrapper.get('[data-message="one-progress"]').text()
    expect(progress).toContain('1 / 3')
    expect(progress).not.toContain('정답 보기')
  })
})

describe('지도 방 개념 링크와 방마다 사실/해석 표시 (#582, FR-1a AC7·AC9)', () => {
  const node = (fileId, path, layer) => ({
    fileId,
    path,
    name: path.split('/').pop(),
    layer,
    role: null,
  })

  it('AC7 지도 방 파일 패널의 관련 개념을 누르면 화면을 옮기지 않고 서랍 카드가 열린다', async () => {
    analysesApi.fetchAnalysisStructure.mockResolvedValue({
      nodes: [
        node(101, 'src/main/java/com/example/todo/TodoController.java', 'controller'),
        node(102, 'src/main/java/com/example/todo/TodoService.java', 'service'),
      ],
      edges: [{ from: 101, to: 102, type: 'IMPORT', line: 18 }],
      unresolved: [],
      edgesTruncated: false,
      unresolvedTruncated: false,
    })
    analysesApi.fetchAnalysisConcepts.mockResolvedValue({
      items: [
        {
          concept: { id: 7, name: 'REST API' },
          fileId: 101,
          filePath: 'src/main/java/com/example/todo/TodoController.java',
          startLine: 3,
          endLine: 4,
          grade: 'CODE',
        },
      ],
      pendingCount: 0,
    })
    analysesApi.fetchFileSymbols.mockResolvedValue({ symbols: [] })
    analysesApi.fetchAnalysisFile.mockResolvedValue({ id: 101, content: 'a\nb\nc' })
    conceptsApi.fetchConcept.mockResolvedValue({
      id: 7,
      name: 'REST API',
      summary: '주소와 동작으로 자원을 다뤄요.',
      viewerLevel: 'JUNIOR',
      levels: [],
      appearances: [],
    })
    const { wrapper, router } = await mountDetail('/analyses/42/map')

    await wrapper.get('[data-study-node="101"]').trigger('click')
    await flushPromises()
    await wrapper
      .get('[data-panel="structure"] [data-section="file-concepts"] a[href="/concepts/7"]')
      .trigger('click')
    await flushPromises()

    expect(router.currentRoute.value.path).toBe('/analyses/42/map')
    expect(router.currentRoute.value.query).toMatchObject({ drawer: 'card', card: '7' })
    expect(conceptsApi.fetchConcept).toHaveBeenCalledWith(7)
    const card = wrapper.get('aside[data-role="side-drawer"] [data-section="drawer-card"]')
    expect(card.get('[data-field="drawer-card-name"]').text()).toBe('REST API')
  })

  it('AC9 지도 방은 코드에서 읽은 연결과 AI가 쓴 파일 설명을 같은 표시로 나눠 알린다', async () => {
    const { wrapper } = await mountDetail('/analyses/42/map')
    const facts = wrapper.findAll('[data-section="map-room"] [data-coach="map-room"] [data-fact]')
    expect(facts.map((f) => f.attributes('data-fact'))).toEqual(['code', 'ai'])
    expect(facts.map((f) => f.text())).toEqual(['■코드에서 확인', '□AI 설명'])
  })

  it('AC9 배우기 방 흐름 보기도 흐름 단계와 단계 설명을 같은 표시로 나눠 알린다', async () => {
    const { wrapper } = await mountDetail('/analyses/42/learn')
    const facts = wrapper.findAll('[data-section="learn-room"] p [data-fact]')
    expect(facts.map((f) => f.attributes('data-fact'))).toEqual(['code', 'ai'])
    expect(facts.map((f) => f.text())).toEqual(['■코드에서 확인', '□AI 설명'])
  })

  it('AC9 말하기 방은 면접 질문·피드백이 AI가 쓴 글임을 같은 표시로 알린다', async () => {
    const { wrapper } = await mountDetail('/analyses/42/talk')
    const note = wrapper.get('[data-section="talk-room"] [data-message="talk-ai-note"]')
    expect(note.text()).toContain('피드백')
    expect(note.findAll('[data-fact]').map((f) => f.attributes('data-fact'))).toEqual(['ai'])
    expect(note.get('[data-fact="ai"]').text()).toBe('□AI 설명')
  })
})
