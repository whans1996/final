// FR-1h AC97 (#596) 지도 방: ?team=&teamProject=이면 코드 지도 위에 팀 작성 × 이해를 겹친다
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises } from '@vue/test-utils'
import * as analysesApi from '@/api/analyses'
import * as teamsApi from '@/api/teams'
import { useAuthStore } from '@/stores/auth'
import { resetJourneys } from '@/composables/useJourney'
import { mountAt, RouterViewHost } from '@/views/__tests__/viewTestUtils'

vi.mock('@/api/analyses')
vi.mock('@/api/concepts')
vi.mock('@/api/quizzes')
vi.mock('@/api/challenges')
vi.mock('@/api/interviews')
vi.mock('@/api/analysisExplanations')
vi.mock('@/api/jobs')
vi.mock('@/api/teams')
vi.mock('@/api/aiUsage', async () => {
  const { usage } = await import('@/components/usage/__tests__/fixtures')
  return { fetchAiUsage: vi.fn(() => Promise.resolve(usage())) }
})

const MODULE = 'backend/src/main/java/com/demo/auth'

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
    sourceType: 'GITHUB',
    level: 'JUNIOR',
    status: 'DONE',
    progress: 100,
    isPublic: false,
    maxFlows: 6,
    fileCount: 2,
    explainedFileCount: 2,
    liteMode: false,
    overview: { summary: '요약', techStack: [], layers: [], readingOrder: [], apis: [] },
    ...partial,
  }
}

async function mountMap(path, { loggedIn = true } = {}) {
  const mounted = await mountAt(RouterViewHost, path, {
    beforeNavigate: loggedIn ? login : undefined,
  })
  await flushPromises()
  return mounted
}

beforeEach(() => {
  vi.resetAllMocks()
  resetJourneys()
  localStorage.clear()
  analysesApi.fetchAnalysisStatus.mockResolvedValue({
    analysisId: 42,
    status: 'DONE',
    progress: 100,
  })
  analysesApi.fetchAnalysis.mockResolvedValue(detail())
  analysesApi.fetchAnalysisFiles.mockResolvedValue([])
  analysesApi.fetchAnalysisFlows.mockResolvedValue([])
  analysesApi.fetchAnalysisConcepts.mockResolvedValue({ items: [], pendingCount: 0 })
  analysesApi.fetchConversations.mockResolvedValue({ items: [], page: 1, size: 20, total: 0 })
  teamsApi.fetchTeamAuthors.mockResolvedValue({
    canSync: true,
    syncedAt: null,
    me: { participating: true, githubLogin: null },
    files: [],
    modules: [
      {
        module: MODULE,
        authorCount: 1,
        explainerCount: 1,
        onlyAuthorsKnow: true,
        busFactorOne: true,
        gap: true,
        suggestedFlowUnit: null,
        askUserIds: [],
      },
    ],
  })
})

describe('지도 방 팀 작성 × 이해 겹치기 (FR-1h AC97)', () => {
  it('AC97 내 분석 지도 방에 team·teamProject 쿼리로 오면 코드 지도 위에 그 팀 프로젝트의 작성 × 이해를 겹친다', async () => {
    const { wrapper } = await mountMap('/analyses/42/map?team=12&teamProject=7')

    expect(teamsApi.fetchTeamAuthors).toHaveBeenCalledWith(12, 7, expect.anything())
    const overlay = wrapper.get('[data-panel="structure"] [data-component="team-map-overlay"]')
    expect(overlay.get(`[data-module="${MODULE}"]`).text()).toContain('만든 사람 1명')
    expect(overlay.find('[data-role="bus-factor"]').exists()).toBe(true)
    wrapper.unmount()
  })

  it('AC97 쿼리가 없거나 숫자가 아니면 겹치지 않고 팀 API도 부르지 않는다', async () => {
    const plain = await mountMap('/analyses/42/map')
    expect(plain.wrapper.find('[data-component="team-map-overlay"]').exists()).toBe(false)
    plain.wrapper.unmount()

    const bad = await mountMap('/analyses/42/map?team=abc&teamProject=7')
    expect(bad.wrapper.find('[data-component="team-map-overlay"]').exists()).toBe(false)
    expect(teamsApi.fetchTeamAuthors).not.toHaveBeenCalled()
    bad.wrapper.unmount()
  })

  it('AC97 남의 분석이면 쿼리가 있어도 겹치지 않는다', async () => {
    analysesApi.fetchAnalysis.mockResolvedValue(
      detail({ mine: false, isPublic: true, owner: { id: 9, nickname: '다른사람' } }),
    )
    const { wrapper } = await mountMap('/analyses/42/map?team=12&teamProject=7')

    expect(wrapper.find('[data-component="team-map-overlay"]').exists()).toBe(false)
    expect(teamsApi.fetchTeamAuthors).not.toHaveBeenCalled()
    wrapper.unmount()
  })
})
